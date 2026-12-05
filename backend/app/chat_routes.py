from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException, Request
from sqlalchemy import select, update
from sqlalchemy.orm import Session

from app.chat_models import ChatConversation, ChatMessage, ChatMessageRequest, ChatModerationState
from app.chat_moderation import has_prohibited_language
from app.crypto import ensure_utc
from app.database import get_db
from app.models import DeviceBinding, Document
from app.rate_limit import limiter
from app.schemas import (
    ChatConversationItem, ChatInboxResponse, ChatMessageCreate, ChatMessageItem,
    ChatMessagePreview, ChatPresenceResponse, ChatRequestCreate, ChatRequestItem,
    ChatTimelineResponse, OwnerActionResponse,
)
from app.security import (
    AuthorizedDeviceContext, AuthorizedOwnerContext, require_authorized_device_with_pop,
    require_owner_session,
)

router = APIRouter()


def _now() -> datetime:
    return datetime.now(timezone.utc)


def _presence(conversation: ChatConversation, now: datetime) -> ChatPresenceResponse:
    owner = ensure_utc(conversation.owner_last_active_at) if conversation.owner_last_active_at else None
    recipient = ensure_utc(conversation.recipient_last_active_at) if conversation.recipient_last_active_at else None
    return ChatPresenceResponse(
        owner_online=bool(owner and ensure_utc(now) - owner <= timedelta(seconds=120)),
        recipient_online=bool(recipient and ensure_utc(now) - recipient <= timedelta(seconds=120)),
        owner_last_active_at=owner,
        recipient_last_active_at=recipient,
        online_window_seconds=120,
    )


def _visible(message: ChatMessage, viewer_role: str) -> bool:
    # Pending first-contact request messages are shown to the opposite participant
    # so they can make an accept/reject decision. Other pending or declined material
    # remains visible only to its sender.
    if message.moderation_status == "pending_review":
        return message.sender_role == viewer_role or message.message_request_id is not None
    if message.moderation_status == "rejected":
        return message.sender_role == viewer_role
    return message.moderation_status == "approved"


def _enforce_language(db: Session, grant_id: str, sender_role: str, body: str, fingerprint: str | None = None) -> None:
    if sender_role not in {"owner", "recipient"}:
        raise ValueError("Invalid chat sender role.")
    if not has_prohibited_language(body):
        return
    state = db.scalar(select(ChatModerationState).where(
        ChatModerationState.grant_id == grant_id,
        ChatModerationState.sender_role == sender_role,
    ))
    now = _now()
    if state is None:
        state = ChatModerationState(
            grant_id=grant_id, sender_role=sender_role, violation_count=0,
            permanently_banned=False, device_key_fingerprint=None,
            created_at=now, updated_at=now,
        )
        db.add(state)
        db.flush()
    if state.permanently_banned:
        raise HTTPException(403, detail={"code": "DEVICE_POLICY_BANNED", "message": "Messaging is blocked by Owner policy."})
    state.violation_count = (state.violation_count or 0) + 1
    state.updated_at = now
    if sender_role == "recipient" and fingerprint:
        state.device_key_fingerprint = fingerprint.upper()[:32]
    if state.violation_count >= 3:
        state.permanently_banned = True
        db.commit()
        raise HTTPException(403, detail={"code": "DEVICE_POLICY_BANNED", "message": "Messaging is blocked after repeated policy violations."})
    db.commit()
    raise HTTPException(422, detail={
        "code": "CHAT_LANGUAGE_WARNING",
        "message": f"Please keep messages respectful. Warning {state.violation_count} of 3.",
    })


def _get_conversation(db: Session, device: DeviceBinding, now: datetime) -> ChatConversation:
    record = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == device.id))
    if record is None:
        record = ChatConversation(grant_id=device.id, created_at=now, updated_at=now)
        db.add(record)
        db.flush()
    return record


def _message(message: ChatMessage) -> ChatMessageItem:
    return ChatMessageItem(
        id=message.id, sender_role=message.sender_role, sender_label=message.sender_label,
        body=message.body, moderation_status=message.moderation_status,
        moderation_reason=message.moderation_reason,
        created_at=ensure_utc(message.created_at),
        read_at=ensure_utc(message.read_at) if message.read_at else None,
    )


def _request(db: Session, item: ChatMessageRequest) -> ChatRequestItem:
    opening = db.scalar(select(ChatMessage).where(ChatMessage.message_request_id == item.id))
    preview = None
    if opening:
        preview = ChatMessagePreview(
            id=opening.id, sender_role=opening.sender_role, sender_label=opening.sender_label,
            body=opening.body, moderation_status=opening.moderation_status,
            created_at=ensure_utc(opening.created_at),
        )
    return ChatRequestItem(
        id=item.id, conversation_id=item.conversation_id, sender_role=item.sender_role,
        status=item.status, created_at=ensure_utc(item.created_at), initial_message=preview,
    )


def _reject_chat_request_opening_message(db: Session, item: ChatMessageRequest, now: datetime) -> None:
    opening = db.scalar(select(ChatMessage).where(ChatMessage.message_request_id == item.id))
    if opening:
        opening.read_at = now
        opening.moderation_status = "rejected"
        opening.moderation_reason = "request_declined"


def _owner_context(db: Session, conversation_id: str):
    conversation = db.get(ChatConversation, conversation_id)
    device = db.get(DeviceBinding, conversation.grant_id) if conversation else None
    document = db.get(Document, device.document_id) if device else None
    if not conversation or not device or not document:
        raise HTTPException(404, detail={"code": "CHAT_NOT_FOUND", "message": "Conversation not found."})
    if device.is_revoked or not document.is_enabled:
        raise HTTPException(403, detail={"code": "CHAT_GRANT_INACTIVE", "message": "Messaging is unavailable for this grant."})
    return conversation, device, document


def _timeline(db: Session, conversation: ChatConversation, role: str, now: datetime) -> ChatTimelineResponse:
    incoming = "recipient" if role == "owner" else "owner"
    if role == "owner":
        conversation.owner_last_active_at = now
    else:
        conversation.recipient_last_active_at = now
    conversation.updated_at = now
    messages = db.scalars(select(ChatMessage).where(
        ChatMessage.conversation_id == conversation.id
    ).order_by(ChatMessage.created_at.asc())).all()
    visible = [m for m in messages if _visible(m, role)]
    for message in visible:
        if message.sender_role == incoming and message.read_at is None and message.moderation_status == "approved":
            message.read_at = now
    requests = db.scalars(select(ChatMessageRequest).where(
        ChatMessageRequest.conversation_id == conversation.id
    ).order_by(ChatMessageRequest.created_at.desc()).limit(25)).all()
    db.commit()
    return ChatTimelineResponse(
        conversation_id=conversation.id,
        request_status=requests[0].status if requests else None,
        messages=[_message(m) for m in visible],
        requests=[_request(db, r) for r in requests],
        presence=_presence(conversation, now),
    )


def _create_request(db: Session, conversation: ChatConversation, role: str, label: str, body: str, fingerprint: str | None):
    pending = db.scalar(select(ChatMessageRequest).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.status == "pending",
    ))
    if pending:
        raise HTTPException(409, detail={"code": "CHAT_REQUEST_PENDING", "message": "A chat request is awaiting a decision."})
    _enforce_language(db, conversation.grant_id, role, body, fingerprint)
    now = _now()
    request_item = ChatMessageRequest(
        conversation_id=conversation.id, sender_role=role, status="pending", created_at=now,
    )
    db.add(request_item)
    db.flush()
    db.add(ChatMessage(
        conversation_id=conversation.id, message_request_id=request_item.id,
        sender_role=role, sender_label=label[:120], body=body.strip(),
        moderation_status="pending_review", created_at=now,
    ))
    if role == "owner":
        conversation.owner_last_active_at = now
    else:
        conversation.recipient_last_active_at = now
    conversation.updated_at = now
    db.commit()
    db.refresh(request_item)
    return _request(db, request_item)


def _decide(db: Session, conversation: ChatConversation, request_id: str, reviewer: str, accept: bool):
    item = db.get(ChatMessageRequest, request_id)
    expected = "recipient" if reviewer == "owner" else "owner"
    if not item or item.conversation_id != conversation.id or item.sender_role != expected:
        raise HTTPException(404, detail={"code": "CHAT_REQUEST_NOT_FOUND", "message": "Chat request not found."})
    if item.status != "pending":
        raise HTTPException(409, detail={"code": "CHAT_REQUEST_ALREADY_DECIDED", "message": "Chat request was already decided."})
    now = _now()
    item.status = "accepted" if accept else "rejected"
    item.reviewed_by_role = reviewer
    item.reviewed_at = now
    opening = db.scalar(select(ChatMessage).where(ChatMessage.message_request_id == item.id))
    if accept and opening:
        opening.moderation_status = "approved"
        opening.moderation_reason = None
    elif not accept:
        _reject_chat_request_opening_message(db, item, now)
    conversation.updated_at = now
    db.commit()
    db.refresh(item)
    return _request(db, item)


def _recipient_conversation(db: Session, auth: AuthorizedDeviceContext, document_id: str):
    if auth.document.id != document_id:
        raise HTTPException(403, detail={"code": "FORBIDDEN_DOCUMENT", "message": "Wrong document grant."})
    conversation = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == auth.device.id))
    if not conversation:
        raise HTTPException(404, detail={"code": "CHAT_NOT_FOUND", "message": "Conversation not found."})
    return conversation


@limiter.limit("60/minute")
@router.get("/api/v1/owner/chat/conversations", response_model=ChatInboxResponse)
def owner_chat_inbox(request: Request, _owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db)):
    conversations = db.scalars(select(ChatConversation).order_by(ChatConversation.updated_at.desc()).limit(200)).all()
    items = []
    for conversation in conversations:
        device = db.get(DeviceBinding, conversation.grant_id)
        document = db.get(Document, device.document_id) if device else None
        if not device or not document or device.is_revoked or not document.is_enabled:
            continue
        last = db.scalar(select(ChatMessage).where(
            ChatMessage.conversation_id == conversation.id, ChatMessage.moderation_status == "approved"
        ).order_by(ChatMessage.created_at.desc()).limit(1))
        pending = db.scalar(select(ChatMessageRequest).where(
            ChatMessageRequest.conversation_id == conversation.id, ChatMessageRequest.status == "pending"
        ).order_by(ChatMessageRequest.created_at.desc()).limit(1))
        unread = db.scalars(select(ChatMessage).where(
            ChatMessage.conversation_id == conversation.id, ChatMessage.sender_role == "recipient",
            ChatMessage.moderation_status == "approved", ChatMessage.read_at.is_(None),
        )).all()
        preview = ChatMessagePreview(
            id=last.id, sender_role=last.sender_role, sender_label=last.sender_label,
            body=last.body, moderation_status=last.moderation_status, created_at=ensure_utc(last.created_at),
        ) if last else None
        items.append(ChatConversationItem(
            id=conversation.id, document_id=document.id, document_title=document.title,
            recipient_label=document.recipient_label, status=pending.status if pending else "active",
            last_message=preview, unread_count=len(unread), updated_at=ensure_utc(conversation.updated_at),
        ))
    return ChatInboxResponse(conversations=items)


@limiter.limit("20/hour")
@router.post("/api/v1/owner/chat/grants/{grant_id}/requests", response_model=ChatRequestItem, status_code=201)
def owner_create_chat_request(
    request: Request,
    grant_id: str, body: ChatRequestCreate,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db),
):
    device = db.get(DeviceBinding, grant_id)
    document = db.get(Document, device.document_id) if device else None
    if not device or not document or device.is_revoked or not document.is_enabled:
        raise HTTPException(404, detail={"code": "CHAT_GRANT_NOT_FOUND", "message": "Active recipient grant not found."})
    conversation = _get_conversation(db, device, _now())
    return _create_request(db, conversation, "owner", "Owner", body.initial_message, None)


@limiter.limit("20/hour")
@router.post("/api/v1/documents/{document_id}/chat/requests", response_model=ChatRequestItem, status_code=201)
def recipient_create_chat_request(
    request: Request,
    document_id: str, body: ChatRequestCreate,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db),
):
    if auth.document.id != document_id:
        raise HTTPException(403, detail={"code": "FORBIDDEN_DOCUMENT", "message": "Wrong document grant."})
    conversation = _get_conversation(db, auth.device, _now())
    return _create_request(db, conversation, "recipient", auth.document.recipient_label, body.initial_message, auth.device.key_fingerprint)


@limiter.limit("60/minute")
@router.post("/api/v1/owner/chat/conversations/{conversation_id}/requests/{request_id}/accept", response_model=ChatRequestItem)
def owner_accept_request(
    request: Request,
    conversation_id: str, request_id: str,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db),
):
    conversation, _, _ = _owner_context(db, conversation_id)
    return _decide(db, conversation, request_id, "owner", True)


@limiter.limit("60/minute")
@router.post("/api/v1/owner/chat/conversations/{conversation_id}/requests/{request_id}/reject", response_model=ChatRequestItem)
def owner_reject_request(
    request: Request,
    conversation_id: str, request_id: str,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db),
):
    conversation, _, _ = _owner_context(db, conversation_id)
    return _decide(db, conversation, request_id, "owner", False)


@limiter.limit("60/minute")
@router.post("/api/v1/documents/{document_id}/chat/requests/{request_id}/accept", response_model=ChatRequestItem)
def recipient_accept_request(
    request: Request,
    document_id: str, request_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db),
):
    return _decide(db, _recipient_conversation(db, auth, document_id), request_id, "recipient", True)


@limiter.limit("60/minute")
@router.post("/api/v1/documents/{document_id}/chat/requests/{request_id}/reject", response_model=ChatRequestItem)
def recipient_reject_request(
    request: Request,
    document_id: str, request_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db),
):
    return _decide(db, _recipient_conversation(db, auth, document_id), request_id, "recipient", False)


@limiter.limit("60/minute")
@router.get("/api/v1/documents/{document_id}/chat", response_model=ChatTimelineResponse)
def recipient_timeline(
    request: Request,
    document_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db),
):
    if auth.document.id != document_id:
        raise HTTPException(403, detail={"code": "FORBIDDEN_DOCUMENT", "message": "Wrong document grant."})
    now = _now()
    return _timeline(db, _get_conversation(db, auth.device, now), "recipient", now)


@limiter.limit("60/minute")
@router.get("/api/v1/owner/chat/conversations/{conversation_id}", response_model=ChatTimelineResponse)
def owner_timeline(
    request: Request,
    conversation_id: str, _owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db),
):
    conversation, _, _ = _owner_context(db, conversation_id)
    return _timeline(db, conversation, "owner", _now())


@limiter.limit("30/minute")
@router.post("/api/v1/documents/{document_id}/chat/messages", response_model=ChatMessageItem, status_code=201)
def recipient_send_message(
    request: Request,
    document_id: str, body: ChatMessageCreate,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db),
):
    conversation = _recipient_conversation(db, auth, document_id)
    accepted = db.scalar(select(ChatMessageRequest).where(
        ChatMessageRequest.conversation_id == conversation.id, ChatMessageRequest.status == "accepted",
    ))
    if not accepted:
        raise HTTPException(403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Chat request must be accepted first."})
    _enforce_language(db, auth.device.id, "recipient", body.body, auth.device.key_fingerprint)
    now = _now()
    message = ChatMessage(
        conversation_id=conversation.id, sender_role="recipient",
        sender_label=auth.document.recipient_label, body=body.body.strip(),
        moderation_status="approved", created_at=now,
    )
    db.add(message)
    conversation.recipient_last_active_at = now
    conversation.updated_at = now
    db.commit()
    db.refresh(message)
    return _message(message)


@limiter.limit("30/minute")
@router.post("/api/v1/owner/chat/conversations/{conversation_id}/messages", response_model=ChatMessageItem, status_code=201)
def owner_send_message(
    request: Request,
    conversation_id: str, body: ChatMessageCreate,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db),
):
    conversation, device, _ = _owner_context(db, conversation_id)
    accepted = db.scalar(select(ChatMessageRequest).where(
        ChatMessageRequest.conversation_id == conversation.id, ChatMessageRequest.status == "accepted",
    ))
    if not accepted:
        raise HTTPException(403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Chat request must be accepted first."})
    _enforce_language(db, device.id, "owner", body.body)
    now = _now()
    message = ChatMessage(
        conversation_id=conversation.id, sender_role="owner", sender_label="Owner",
        body=body.body.strip(), moderation_status="approved", created_at=now,
    )
    db.add(message)
    conversation.owner_last_active_at = now
    conversation.updated_at = now
    db.commit()
    db.refresh(message)
    return _message(message)


@limiter.limit("5/hour")
@router.post("/api/v1/owner/devices/{device_id}/policy-reset", response_model=OwnerActionResponse)
def owner_reset_device_policy(
    request: Request,
    device_id: str, _owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db),
):
    device = db.get(DeviceBinding, device_id)
    if not device:
        raise HTTPException(404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device not found."})
    result = db.execute(update(ChatModerationState).where(
        ChatModerationState.device_key_fingerprint == device.key_fingerprint,
    ).values(
        permanently_banned=False, violation_count=0, device_key_fingerprint=None, updated_at=_now(),
    ))
    db.commit()
    return OwnerActionResponse(status="device_policy_reset", revoked_sessions=result.rowcount or 0)
