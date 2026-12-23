from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException, Request
from sqlalchemy import select, update
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.chat_models import ChatConversation, ChatMessage, ChatMessageRequest, ChatModerationState, ChatReport
from app.chat_moderation import has_prohibited_language
from app.crypto import ensure_utc, device_key_fingerprint_aliases
from app.database import get_db
from app.models import DeviceBinding, Document, SecurityAuditEvent
from app.rate_limit import limiter
from app.schemas import (
    ChatConversationItem, ChatInboxResponse, ChatMessageCreate, ChatMessageItem,
    ChatMessagePreview, ChatPresenceResponse, ChatRequestCreate, ChatRequestItem,
    ChatTimelineResponse, OwnerActionResponse, ChatConversationStateResponse,
    ChatReportCreate, ChatReportInboxResponse, ChatReportItem, ChatReportReview,
)
from app.security import (
    AuthorizedDeviceContext, AuthorizedOwnerContext, require_authorized_device_with_pop,
    require_owner_session,
    ensure_device_not_banned, lock_device_key_policy,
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
    # First-contact requests can only originate from the Recipient. The opening
    # message is visible to the Recipient and to the Owner who must decide it.
    if message.moderation_status == "pending_review":
        return message.sender_role == "recipient" and message.message_request_id is not None
    if message.moderation_status == "rejected":
        return message.sender_role == viewer_role
    return message.moderation_status == "approved"


def _enforce_language(db: Session, grant_id: str, sender_role: str, body: str, fingerprint: str | None = None) -> None:
    if sender_role not in {"owner", "recipient"}:
        raise ValueError("Invalid chat sender role.")
    if not has_prohibited_language(body):
        return
    # Serialize the counter update with Owner policy-reset UPDATEs. Without
    # this row lock, an in-flight violation could write a stale count after the
    # Owner reset commits and unexpectedly re-ban chat.
    state = db.scalar(
        select(ChatModerationState)
        .where(
            ChatModerationState.grant_id == grant_id,
            ChatModerationState.sender_role == sender_role,
        )
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    now = _now()
    if state is None:
        candidate = ChatModerationState(
            grant_id=grant_id, sender_role=sender_role, violation_count=0,
            permanently_banned=False, device_key_fingerprint=None,
            created_at=now, updated_at=now,
        )
        # FOR UPDATE cannot lock a row that does not exist. Use a savepoint for
        # the first insert so a concurrent winner's unique-constraint conflict
        # does not poison the outer request transaction. Then lock and update
        # the winner's row so both first violations are counted exactly once.
        try:
            with db.begin_nested():
                db.add(candidate)
                db.flush()
            state = candidate
        except IntegrityError as insert_error:
            state = db.scalar(
                select(ChatModerationState)
                .where(
                    ChatModerationState.grant_id == grant_id,
                    ChatModerationState.sender_role == sender_role,
                )
                .with_for_update()
                .execution_options(populate_existing=True)
            )
            if state is None:
                # The insert failed for a reason other than the expected
                # concurrent first-row creation race.
                raise insert_error
    if state.permanently_banned:
        raise HTTPException(403, detail={"code": "CHAT_POLICY_BANNED", "message": "Messaging is blocked by Owner policy."})
    state.violation_count = (state.violation_count or 0) + 1
    state.updated_at = now
    if sender_role == "recipient" and fingerprint:
        state.device_key_fingerprint = fingerprint.strip().upper()
    if state.violation_count >= 3:
        state.permanently_banned = True
        db.commit()
        raise HTTPException(403, detail={"code": "CHAT_POLICY_BANNED", "message": "Messaging is blocked after repeated policy violations."})
    db.commit()
    raise HTTPException(422, detail={
        "code": "CHAT_LANGUAGE_WARNING",
        "message": f"Please keep messages respectful. Warning {state.violation_count} of 3.",
    })


def _assert_chat_writable(conversation: ChatConversation, role: str) -> None:
    if conversation.is_closed:
        raise HTTPException(409, detail={"code": "CHAT_CONVERSATION_CLOSED", "message": "This conversation is closed. Reopen it before sending or requesting messages."})
    if conversation.blocked_by_owner:
        raise HTTPException(403, detail={"code": "CHAT_BLOCKED_BY_OWNER", "message": "Messaging is blocked for this conversation by the Owner."})
    if conversation.blocked_by_recipient:
        raise HTTPException(403, detail={"code": "CHAT_BLOCKED_BY_RECIPIENT", "message": "Messaging is blocked for this conversation by the Recipient."})


def _latest_request_status(db: Session, conversation_id: str) -> str | None:
    latest = db.scalar(
        select(ChatMessageRequest)
        .where(ChatMessageRequest.conversation_id == conversation_id)
        .order_by(ChatMessageRequest.created_at.desc())
        .limit(1)
    )
    return latest.status if latest else None


def _state(conversation: ChatConversation) -> ChatConversationStateResponse:
    return ChatConversationStateResponse(
        conversation_id=conversation.id,
        is_closed=conversation.is_closed,
        closed_by_role=conversation.closed_by_role,
        closed_at=ensure_utc(conversation.closed_at) if conversation.closed_at else None,
        blocked_by_owner=conversation.blocked_by_owner,
        blocked_by_recipient=conversation.blocked_by_recipient,
    )


def _reject_pending_requests(db: Session, conversation: ChatConversation, role: str, now: datetime) -> None:
    pending = db.scalars(select(ChatMessageRequest).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.status == "pending",
    )).all()
    for item in pending:
        item.status = "rejected"
        item.reviewed_by_role = role
        item.reviewed_at = now
        _reject_chat_request_opening_message(db, item, now)


def _audit_chat_action(
    db: Session,
    owner: AuthorizedOwnerContext | None,
    event_type: str,
    subject_type: str,
    subject_id: str,
    reason: str,
    now: datetime,
) -> None:
    db.add(SecurityAuditEvent(
        event_type=event_type[:48],
        subject_type=subject_type[:24],
        subject_id=subject_id,
        reason=reason[:240],
        owner_session_id=owner.session.id if owner else None,
        created_at=now,
    ))


def _close_conversation(db: Session, conversation: ChatConversation, role: str, owner: AuthorizedOwnerContext | None = None) -> ChatConversationStateResponse:
    now = _now()
    if not conversation.is_closed:
        conversation.is_closed = True
        conversation.closed_by_role = role
        conversation.closed_at = now
        conversation.updated_at = now
        _reject_pending_requests(db, conversation, role, now)
        _audit_chat_action(db, owner, "CHAT_CONVERSATION_CLOSED", "chat_conversation", conversation.id, f"Conversation closed by {role}.", now)
        db.commit()
        db.refresh(conversation)
    return _state(conversation)


def _reopen_conversation(db: Session, conversation: ChatConversation, role: str, owner: AuthorizedOwnerContext | None = None) -> ChatConversationStateResponse:
    if conversation.is_closed:
        now = _now()
        conversation.is_closed = False
        conversation.closed_by_role = None
        conversation.closed_at = None
        conversation.updated_at = now
        _audit_chat_action(db, owner, "CHAT_CONVERSATION_REOPENED", "chat_conversation", conversation.id, f"Conversation reopened by {role}; any block remains in force.", now)
        db.commit()
        db.refresh(conversation)
    return _state(conversation)


def _set_conversation_block(db: Session, conversation: ChatConversation, role: str, blocked: bool, owner: AuthorizedOwnerContext | None = None) -> ChatConversationStateResponse:
    now = _now()
    field = "blocked_by_owner" if role == "owner" else "blocked_by_recipient"
    current = bool(getattr(conversation, field))
    if current != blocked:
        setattr(conversation, field, blocked)
        conversation.updated_at = now
        if blocked:
            _reject_pending_requests(db, conversation, role, now)
        action = "BLOCKED" if blocked else "UNBLOCKED"
        _audit_chat_action(db, owner, f"CHAT_CONVERSATION_{action}", "chat_conversation", conversation.id, f"Conversation messaging {action.lower()} by {role}.", now)
        db.commit()
        db.refresh(conversation)
    return _state(conversation)


def _get_conversation(db: Session, device: DeviceBinding, now: datetime) -> ChatConversation:
    record = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == device.id).with_for_update())
    if record is not None:
        return record

    # SELECT FOR UPDATE cannot lock a row that does not exist. Two first-chat
    # requests can therefore both observe the missing conversation and race to
    # insert the unique grant_id. Recover the losing insert by loading the
    # winner's row, rather than returning an avoidable HTTP 500.
    record = ChatConversation(grant_id=device.id, created_at=now, updated_at=now)
    db.add(record)
    try:
        db.flush()
    except IntegrityError as error:
        db.rollback()
        existing = db.scalar(
            select(ChatConversation)
            .where(ChatConversation.grant_id == device.id)
            .with_for_update()
        )
        if existing is None:
            # The integrity failure was not the expected first-conversation race.
            raise error
        return existing
    return record


def _recipient_conversation(
    db: Session,
    auth: AuthorizedDeviceContext,
    document_id: str,
) -> ChatConversation:
    # Keep Recipient messaging scoped to the exact protected grant authorized by
    # the signed request. A document path supplied by the caller cannot select
    # another grant or create a conversation implicitly.
    if auth.document.id != document_id or auth.device.document_id != document_id:
        raise HTTPException(
            403,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Wrong document grant."},
        )

    conversation = db.scalar(
        select(ChatConversation)
        .where(ChatConversation.grant_id == auth.device.id)
        .with_for_update()
    )
    if conversation is None:
        raise HTTPException(
            404,
            detail={
                "code": "CHAT_NOT_FOUND",
                "message": "Start a chat request before using this conversation.",
            },
        )
    return conversation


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
    # Use the same Document -> DeviceBinding ordering as disable, document-ban,
    # global-ban and preparation-worker transactions. The initial lookups only
    # discover stable IDs; all mutable policy state is then re-read under locks.
    initial_conversation = db.scalar(
        select(ChatConversation)
        .where(ChatConversation.id == conversation_id)
        .execution_options(populate_existing=True)
    )
    if initial_conversation is None:
        raise HTTPException(404, detail={"code": "CHAT_NOT_FOUND", "message": "Conversation not found."})

    device_id = initial_conversation.grant_id
    document_id = db.scalar(
        select(DeviceBinding.document_id).where(DeviceBinding.id == device_id)
    )
    if document_id is None:
        raise HTTPException(404, detail={"code": "CHAT_NOT_FOUND", "message": "Conversation grant not found."})

    document = db.scalar(
        select(Document)
        .where(Document.id == document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    conversation = db.scalar(
        select(ChatConversation)
        .where(ChatConversation.id == conversation_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if (
        not conversation
        or not device
        or not document
        or conversation.grant_id != device.id
        or device.document_id != document.id
    ):
        raise HTTPException(404, detail={"code": "CHAT_NOT_FOUND", "message": "Conversation not found."})
    if device.is_revoked or not document.is_enabled:
        raise HTTPException(403, detail={"code": "CHAT_GRANT_INACTIVE", "message": "Messaging is unavailable for this grant."})
    return conversation, device, document



def _assert_owner_grant_chat_active(db: Session, device: DeviceBinding, document: Document) -> None:
    if (
        device.is_revoked
        or device.is_document_banned
        or document.is_recipient_banned
        or not document.is_enabled
    ):
        raise HTTPException(
            403,
            detail={"code": "CHAT_GRANT_INACTIVE", "message": "Messaging is unavailable because this document grant is blocked or inactive."},
        )
    lock_device_key_policy(db, device.key_fingerprint)
    try:
        ensure_device_not_banned(db, device.key_fingerprint, device.public_key_spki_b64)
    except HTTPException as exc:
        if exc.status_code == 403:
            raise HTTPException(
                403,
                detail={"code": "CHAT_GRANT_INACTIVE", "message": "Messaging is unavailable because this device is globally banned."},
            ) from exc
        raise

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
    # Legacy Owner-originated requests are intentionally excluded. New chat
    # requests are Recipient-originated and Owner-reviewed only.
    requests = db.scalars(select(ChatMessageRequest).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.sender_role == "recipient",
    ).order_by(ChatMessageRequest.created_at.desc()).limit(25)).all()
    db.commit()
    return ChatTimelineResponse(
        conversation_id=conversation.id,
        request_status=requests[0].status if requests else None,
        messages=[_message(m) for m in visible],
        requests=[_request(db, r) for r in requests],
        presence=_presence(conversation, now),
        is_closed=conversation.is_closed,
        closed_by_role=conversation.closed_by_role,
        blocked_by_owner=conversation.blocked_by_owner,
        blocked_by_recipient=conversation.blocked_by_recipient,
    )


def _create_request(db: Session, conversation: ChatConversation, role: str, label: str, body: str, fingerprint: str | None):
    if role != "recipient":
        raise HTTPException(403, detail={"code": "CHAT_REQUEST_RECIPIENT_ONLY", "message": "Only the Recipient can initiate a chat request."})
    # Serialize the pending-request check with creation. Without locking the
    # conversation row, two Recipient retries after a prior rejection can both
    # observe no pending request and insert duplicate pending requests.
    conversation = db.scalar(
        select(ChatConversation)
        .where(ChatConversation.id == conversation.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if conversation is None:
        raise HTTPException(404, detail={"code": "CHAT_CONVERSATION_NOT_FOUND", "message": "Chat conversation not found."})
    _assert_chat_writable(conversation, role)
    pending = db.scalar(select(ChatMessageRequest).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.sender_role == "recipient",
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
    if reviewer != "owner":
        raise HTTPException(403, detail={"code": "CHAT_REQUEST_OWNER_DECISION_ONLY", "message": "Only the Owner can accept or reject a chat request."})
    item = db.scalar(select(ChatMessageRequest).where(ChatMessageRequest.id == request_id).with_for_update())
    if not item or item.conversation_id != conversation.id or item.sender_role != "recipient":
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
            recipient_label=document.recipient_label,
            status="closed" if conversation.is_closed else (pending.status if pending else "active"),
            last_message=preview,
            unread_count=len(unread),
            is_closed=conversation.is_closed,
            closed_by_role=conversation.closed_by_role,
            blocked_by_owner=conversation.blocked_by_owner,
            blocked_by_recipient=conversation.blocked_by_recipient,
            updated_at=ensure_utc(conversation.updated_at),
        ))
    return ChatInboxResponse(conversations=items)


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
    conversation, device, document = _owner_context(db, conversation_id)
    _assert_owner_grant_chat_active(db, device, document)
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
    _assert_chat_writable(conversation, "recipient")
    if _latest_request_status(db, conversation.id) != "accepted":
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
    conversation, device, document = _owner_context(db, conversation_id)
    _assert_owner_grant_chat_active(db, device, document)
    _assert_chat_writable(conversation, "owner")
    if _latest_request_status(db, conversation.id) != "accepted":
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
    fingerprint_aliases = device_key_fingerprint_aliases(device.public_key_spki_b64)
    result = db.execute(update(ChatModerationState).where(
        ChatModerationState.device_key_fingerprint.in_(fingerprint_aliases),
    ).values(
        permanently_banned=False, violation_count=0, device_key_fingerprint=None, updated_at=_now(),
    ))
    db.commit()
    return OwnerActionResponse(status="device_policy_reset", affected_records=result.rowcount or 0)



def _report_item(db: Session, report: ChatReport) -> ChatReportItem | None:
    conversation = db.get(ChatConversation, report.conversation_id)
    device = db.get(DeviceBinding, conversation.grant_id) if conversation else None
    document = db.get(Document, device.document_id) if device else None
    if not conversation or not device or not document:
        return None
    message = db.get(ChatMessage, report.message_id) if report.message_id else None
    return ChatReportItem(
        id=report.id,
        conversation_id=conversation.id,
        document_id=document.id,
        document_title=document.title,
        recipient_label=document.recipient_label,
        message_id=report.message_id,
        message_body=message.body if message else None,
        reporter_role=report.reporter_role,
        category=report.category,
        details=report.details,
        status=report.status,
        created_at=ensure_utc(report.created_at),
        reviewed_at=ensure_utc(report.reviewed_at) if report.reviewed_at else None,
        review_note=report.review_note,
    )


@limiter.limit("5/hour")
@router.post("/api/v1/documents/{document_id}/chat/reports", response_model=ChatReportItem, status_code=201)
def recipient_report_chat(
    request: Request,
    document_id: str,
    body: ChatReportCreate,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    conversation = _recipient_conversation(db, auth, document_id)
    if body.message_id:
        message = db.scalar(select(ChatMessage).where(ChatMessage.id == body.message_id).with_for_update())
        if not message or message.conversation_id != conversation.id:
            raise HTTPException(404, detail={"code": "CHAT_MESSAGE_NOT_FOUND", "message": "The reported message was not found in this conversation."})
        if message.sender_role != "owner":
            raise HTTPException(422, detail={"code": "CHAT_REPORT_TARGET_INVALID", "message": "A Recipient can report only an Owner-authored message."})
    report = ChatReport(
        conversation_id=conversation.id,
        message_id=body.message_id,
        reporter_role="recipient",
        category=body.category,
        details=body.details.strip(),
        status="open",
        created_at=_now(),
    )
    db.add(report)
    db.commit()
    db.refresh(report)
    result = _report_item(db, report)
    if result is None:
        raise HTTPException(500, detail={"code": "CHAT_REPORT_CONTEXT_MISSING", "message": "The report was saved but its conversation context could not be loaded."})
    return result


@limiter.limit("60/minute")
@router.get("/api/v1/owner/chat/reports", response_model=ChatReportInboxResponse)
def owner_chat_reports(
    request: Request,
    status_filter: str = "open",
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    if status_filter not in {"open", "resolved", "dismissed", "all"}:
        raise HTTPException(422, detail={"code": "INVALID_REPORT_STATUS", "message": "Report status must be open, resolved, dismissed or all."})
    query = select(ChatReport).order_by(ChatReport.created_at.desc()).limit(100)
    if status_filter != "all":
        query = query.where(ChatReport.status == status_filter)
    reports = db.scalars(query).all()
    items = [item for report in reports if (item := _report_item(db, report)) is not None]
    return ChatReportInboxResponse(reports=items)


@limiter.limit("20/hour")
@router.post("/api/v1/owner/chat/reports/{report_id}/review", response_model=ChatReportItem)
def owner_review_chat_report(
    request: Request,
    report_id: str,
    body: ChatReportReview,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    report = db.scalar(select(ChatReport).where(ChatReport.id == report_id).with_for_update())
    if report is None:
        raise HTTPException(404, detail={"code": "CHAT_REPORT_NOT_FOUND", "message": "Chat report not found."})
    if report.status != "open":
        raise HTTPException(409, detail={"code": "CHAT_REPORT_ALREADY_REVIEWED", "message": "This report has already been reviewed."})
    conversation = db.scalar(select(ChatConversation).where(ChatConversation.id == report.conversation_id).with_for_update())
    if conversation is None:
        raise HTTPException(404, detail={"code": "CHAT_NOT_FOUND", "message": "Reported conversation no longer exists."})
    now = _now()
    if body.decision == "hide_message":
        if not report.message_id:
            raise HTTPException(409, detail={"code": "CHAT_REPORT_HAS_NO_MESSAGE", "message": "This report does not target a specific message."})
        message = db.scalar(select(ChatMessage).where(ChatMessage.id == report.message_id).with_for_update())
        if message is None or message.conversation_id != conversation.id:
            raise HTTPException(404, detail={"code": "CHAT_MESSAGE_NOT_FOUND", "message": "The reported message no longer exists."})
        message.moderation_status = "rejected"
        message.moderation_reason = "owner_moderated"
        message.read_at = message.read_at or now
    elif body.decision == "block_conversation":
        conversation.blocked_by_owner = True
        conversation.updated_at = now
        _reject_pending_requests(db, conversation, "owner", now)
    report.status = "dismissed" if body.decision == "dismiss" else "resolved"
    report.review_note = body.review_note.strip()
    report.reviewed_by_owner_session_id = owner.session.id
    report.reviewed_at = now
    _audit_chat_action(
        db, owner, "CHAT_REPORT_REVIEWED", "chat_report", report.id,
        f"Owner decision: {body.decision}.",
        now,
    )
    db.commit()
    db.refresh(report)
    result = _report_item(db, report)
    if result is None:
        raise HTTPException(500, detail={"code": "CHAT_REPORT_CONTEXT_MISSING", "message": "The report was reviewed but its conversation context could not be loaded."})
    return result


# Owner conversation lifecycle and blocking controls. Unblocking never reopens a closed conversation.
@limiter.limit("20/hour")
@router.post("/api/v1/owner/chat/conversations/{conversation_id}/close", response_model=ChatConversationStateResponse)
def owner_close_chat(request: Request, conversation_id: str, owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db)):
    conversation, _, _ = _owner_context(db, conversation_id)
    return _close_conversation(db, conversation, "owner", owner)


@limiter.limit("20/hour")
@router.post("/api/v1/owner/chat/conversations/{conversation_id}/reopen", response_model=ChatConversationStateResponse)
def owner_reopen_chat(request: Request, conversation_id: str, owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db)):
    conversation, _, _ = _owner_context(db, conversation_id)
    return _reopen_conversation(db, conversation, "owner", owner)


@limiter.limit("20/hour")
@router.post("/api/v1/owner/chat/conversations/{conversation_id}/block", response_model=ChatConversationStateResponse)
def owner_block_chat(request: Request, conversation_id: str, owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db)):
    conversation, _, _ = _owner_context(db, conversation_id)
    return _set_conversation_block(db, conversation, "owner", True, owner)


@limiter.limit("20/hour")
@router.post("/api/v1/owner/chat/conversations/{conversation_id}/unblock", response_model=ChatConversationStateResponse)
def owner_unblock_chat(request: Request, conversation_id: str, owner: AuthorizedOwnerContext = Depends(require_owner_session), db: Session = Depends(get_db)):
    conversation, _, _ = _owner_context(db, conversation_id)
    return _set_conversation_block(db, conversation, "owner", False, owner)


# Recipient lifecycle controls are scoped to the currently proof-of-possession-authorized document grant.
@limiter.limit("20/hour")
@router.post("/api/v1/documents/{document_id}/chat/close", response_model=ChatConversationStateResponse)
def recipient_close_chat(request: Request, document_id: str, auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db)):
    conversation = _recipient_conversation(db, auth, document_id)
    return _close_conversation(db, conversation, "recipient")


@limiter.limit("20/hour")
@router.post("/api/v1/documents/{document_id}/chat/reopen", response_model=ChatConversationStateResponse)
def recipient_reopen_chat(request: Request, document_id: str, auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db)):
    conversation = _recipient_conversation(db, auth, document_id)
    return _reopen_conversation(db, conversation, "recipient")


@limiter.limit("20/hour")
@router.post("/api/v1/documents/{document_id}/chat/block", response_model=ChatConversationStateResponse)
def recipient_block_chat(request: Request, document_id: str, auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db)):
    conversation = _recipient_conversation(db, auth, document_id)
    return _set_conversation_block(db, conversation, "recipient", True)


@limiter.limit("20/hour")
@router.post("/api/v1/documents/{document_id}/chat/unblock", response_model=ChatConversationStateResponse)
def recipient_unblock_chat(request: Request, document_id: str, auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db)):
    conversation = _recipient_conversation(db, auth, document_id)
    return _set_conversation_block(db, conversation, "recipient", False)
