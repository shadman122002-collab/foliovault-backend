from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException, Request, status
from pydantic import BaseModel, Field
from sqlalchemy import delete, func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.config import Settings, get_settings
from app.activation_policy import document_recovery_fingerprint_or_raise
from app.crypto import device_key_fingerprint_aliases, generate_activation_code, generate_activation_ref, hash_activation_code
from app.database import get_db
from app.models import (
    ActivationCode,
    GlobalDeviceBan,
    AuthChallenge,
    DeviceBinding,
    Document,
    DocumentPreparation,
    Folder,
    PreparedPage,
    PreparedPageCleanup,
    RenewalRequest,
    SecurityAuditEvent,
    UsedRequestNonce,
    VaultNotification,
)
from app.chat_models import ChatConversation, ChatMessage, ChatMessageRequest, ChatModerationState, ChatReport
from app.rate_limit import limiter
from app.schemas import OwnerActionResponse
from app.security import AuthorizedOwnerContext, require_owner_session
from app.storage import get_blob_store
from app.source_blob_cleanup import invalidate_storage_inventory


router = APIRouter()


class FolderNameRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=80)


class MoveDocumentFolderRequest(BaseModel):
    folder_id: str | None = Field(default=None, max_length=36)


class FolderDocumentItem(BaseModel):
    document_id: str
    title: str
    recipient_label: str
    folder_id: str | None = None
    folder_name: str | None = None
    is_enabled: bool
    active_device_count: int
    created_at: datetime


class OwnerFolderItem(BaseModel):
    folder_id: str
    name: str
    document_count: int
    created_at: datetime
    updated_at: datetime
    documents: list[FolderDocumentItem] = Field(default_factory=list)


class FolderAssignmentCode(BaseModel):
    document_id: str
    document_title: str
    activation_ref: str
    activation_code: str
    expires_at: datetime


class FolderAssignmentResponse(BaseModel):
    folder_id: str
    folder_name: str
    recipient_label: str
    codes: list[FolderAssignmentCode]


def _active_device_count(db: Session, document_id: str) -> int:
    document = db.get(Document, document_id)
    if document is None or not document.is_enabled or document.is_recipient_banned:
        return 0
    devices = db.scalars(
        select(DeviceBinding).where(
            DeviceBinding.document_id == document_id,
            DeviceBinding.is_revoked.is_(False),
            DeviceBinding.is_document_banned.is_(False),
        )
    ).all()
    if not devices:
        return 0
    active_bans = {
        value.strip().upper()
        for value in db.scalars(
            select(GlobalDeviceBan.key_fingerprint).where(GlobalDeviceBan.unbanned_at.is_(None))
        ).all()
    }
    count = 0
    for device in devices:
        try:
            aliases = set(device_key_fingerprint_aliases(device.public_key_spki_b64))
        except (TypeError, ValueError):
            # The dashboard must not count a malformed identity as an
            # authorized device. Protected API routes independently fail closed.
            continue
        if (device.key_fingerprint or "").strip().upper() not in aliases:
            continue
        if not aliases.intersection(active_bans):
            count += 1
    return count


def _audit(
    db: Session,
    owner: AuthorizedOwnerContext,
    event_type: str,
    subject_type: str,
    subject_id: str,
    reason: str,
    now: datetime,
) -> None:
    db.add(
        SecurityAuditEvent(
            event_type=event_type,
            subject_type=subject_type,
            subject_id=subject_id,
            reason=reason[:240],
            owner_session_id=owner.session.id,
            created_at=now,
        )
    )


@router.post(
    "/api/v1/owner/folders",
    response_model=OwnerFolderItem,
    status_code=status.HTTP_201_CREATED,
)
@limiter.limit("30/hour")
def create_folder(
    request: Request,
    body: FolderNameRequest,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    name = body.name.strip()
    if not name:
        raise HTTPException(status_code=422, detail={"code": "INVALID_FOLDER_NAME", "message": "Folder name cannot be blank."})
    duplicate = db.scalar(select(Folder.id).where(func.lower(Folder.name) == name.lower()).limit(1))
    if duplicate is not None:
        raise HTTPException(status_code=409, detail={"code": "FOLDER_NAME_EXISTS", "message": "A folder with this name already exists."})
    now = datetime.now(timezone.utc)
    folder = Folder(name=name, created_at=now, updated_at=now)
    db.add(folder)
    try:
        db.flush()
        _audit(db, owner, "FOLDER_CREATED", "folder", folder.id, "Owner created a document folder.", now)
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        duplicate = db.scalar(
            select(Folder.id)
            .where(func.lower(Folder.name) == name.lower())
            .limit(1)
        )
        if duplicate is not None:
            raise HTTPException(
                status_code=409,
                detail={"code": "FOLDER_NAME_EXISTS", "message": "A folder with this name already exists."},
            ) from exc
        raise
    db.refresh(folder)
    return OwnerFolderItem(
        folder_id=folder.id,
        name=folder.name,
        document_count=0,
        created_at=folder.created_at,
        updated_at=folder.updated_at,
        documents=[],
    )


@router.get("/api/v1/owner/folders", response_model=list[OwnerFolderItem])
@limiter.limit("60/minute")
def list_owner_folders(
    request: Request,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    folders = db.scalars(select(Folder).order_by(Folder.created_at.desc())).all()
    if not folders:
        return []
    folder_ids = [folder.id for folder in folders]
    documents = db.scalars(
        select(Document).where(Document.folder_id.in_(folder_ids)).order_by(Document.created_at.desc())
    ).all()
    document_ids = [document.id for document in documents]
    candidate_devices = (
        db.scalars(
            select(DeviceBinding)
            .join(Document, Document.id == DeviceBinding.document_id)
            .where(
                DeviceBinding.document_id.in_(document_ids),
                DeviceBinding.is_revoked.is_(False),
                DeviceBinding.is_document_banned.is_(False),
                Document.is_enabled.is_(True),
                Document.is_recipient_banned.is_(False),
            )
        ).all()
        if document_ids
        else []
    )
    active_bans = {
        value.strip().upper()
        for value in db.scalars(
            select(GlobalDeviceBan.key_fingerprint).where(GlobalDeviceBan.unbanned_at.is_(None))
        ).all()
    }
    active_devices = []
    for device in candidate_devices:
        try:
            aliases = set(device_key_fingerprint_aliases(device.public_key_spki_b64))
        except (TypeError, ValueError):
            continue
        if (device.key_fingerprint or "").strip().upper() not in aliases:
            continue
        if not aliases.intersection(active_bans):
            active_devices.append(device)
    active_counts: dict[str, int] = {}
    for device in active_devices:
        active_counts[device.document_id] = active_counts.get(device.document_id, 0) + 1
    grouped: dict[str, list[FolderDocumentItem]] = {folder_id: [] for folder_id in folder_ids}
    for document in documents:
        folder = next((item for item in folders if item.id == document.folder_id), None)
        if folder is None:
            continue
        grouped[folder.id].append(
            FolderDocumentItem(
                document_id=document.id,
                title=document.title,
                recipient_label=document.recipient_label,
                folder_id=folder.id,
                folder_name=folder.name,
                is_enabled=document.is_enabled,
                active_device_count=active_counts.get(document.id, 0),
                created_at=document.created_at,
            )
        )
    return [
        OwnerFolderItem(
            folder_id=folder.id,
            name=folder.name,
            document_count=len(grouped[folder.id]),
            created_at=folder.created_at,
            updated_at=folder.updated_at,
            documents=grouped[folder.id],
        )
        for folder in folders
    ]


@router.patch("/api/v1/owner/folders/{folder_id}", response_model=OwnerFolderItem)
@limiter.limit("30/hour")
def rename_folder(
    request: Request,
    folder_id: str,
    body: FolderNameRequest,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    name = body.name.strip()
    if not name:
        raise HTTPException(status_code=422, detail={"code": "INVALID_FOLDER_NAME", "message": "Folder name cannot be blank."})
    duplicate = db.scalar(
        select(Folder.id).where(func.lower(Folder.name) == name.lower(), Folder.id != folder_id).limit(1)
    )
    if duplicate is not None:
        raise HTTPException(status_code=409, detail={"code": "FOLDER_NAME_EXISTS", "message": "A folder with this name already exists."})
    now = datetime.now(timezone.utc)
    folder.name = name
    folder.updated_at = now
    _audit(db, owner, "FOLDER_RENAMED", "folder", folder.id, "Owner renamed a document folder.", now)
    documents = db.scalars(select(Document).where(Document.folder_id == folder.id).order_by(Document.created_at.desc())).all()
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        duplicate = db.scalar(
            select(Folder.id)
            .where(func.lower(Folder.name) == name.lower(), Folder.id != folder_id)
            .limit(1)
        )
        if duplicate is not None:
            raise HTTPException(
                status_code=409,
                detail={"code": "FOLDER_NAME_EXISTS", "message": "A folder with this name already exists."},
            ) from exc
        raise
    db.refresh(folder)
    return OwnerFolderItem(
        folder_id=folder.id,
        name=folder.name,
        document_count=len(documents),
        created_at=folder.created_at,
        updated_at=folder.updated_at,
        documents=[
            FolderDocumentItem(
                document_id=document.id,
                title=document.title,
                recipient_label=document.recipient_label,
                folder_id=folder.id,
                folder_name=folder.name,
                is_enabled=document.is_enabled,
                active_device_count=_active_device_count(db, document.id),
                created_at=document.created_at,
            )
            for document in documents
        ],
    )


@router.patch("/api/v1/owner/documents/{document_id}/folder", response_model=FolderDocumentItem)
@limiter.limit("60/minute")
def move_document_to_folder(
    request: Request,
    document_id: str,
    body: MoveDocumentFolderRequest,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    # Read the current folder without locking, then lock both affected folder
    # rows in deterministic order before locking the document. Upload, move and
    # folder-delete paths use folder -> document lock ordering.
    document_snapshot = db.get(Document, document_id)
    if document_snapshot is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    previous_folder_id = document_snapshot.folder_id
    folder_ids = sorted({value for value in (previous_folder_id, body.folder_id) if value})
    locked_folders = (
        db.scalars(select(Folder).where(Folder.id.in_(folder_ids)).order_by(Folder.id).with_for_update()).all()
        if folder_ids
        else []
    )
    folders_by_id = {item.id: item for item in locked_folders}
    folder = folders_by_id.get(body.folder_id) if body.folder_id else None
    if body.folder_id and folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})

    document = db.scalar(select(Document).where(Document.id == document_id).with_for_update())
    if document is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    if document.folder_id != previous_folder_id:
        raise HTTPException(
            status_code=409,
            detail={
                "code": "DOCUMENT_FOLDER_CHANGED",
                "message": "This PDF's folder changed during the request. Refresh the folder list and try again.",
            },
        )

    if folder:
        folder_documents = db.scalars(
            select(Document)
            .where(Document.folder_id == folder.id, Document.id != document.id)
            .order_by(Document.id)
            .with_for_update()
        ).all()
        recipient_key = document.recipient_label.strip().casefold()
        if any(item.recipient_label.strip().casefold() != recipient_key for item in folder_documents):
            raise HTTPException(
                status_code=409,
                detail={
                    "code": "FOLDER_RECIPIENT_MISMATCH",
                    "message": "All PDFs in a folder must belong to the same Recipient. Move this PDF to a matching folder or an empty folder.",
                },
            )

    document.folder_id = folder.id if folder else None
    now = datetime.now(timezone.utc)
    document_folder_reason = "Owner moved a document into a folder." if folder else "Owner removed a document from its folder."
    _audit(db, owner, "DOCUMENT_FOLDER_CHANGED", "document", document.id, document_folder_reason, now)
    if previous_folder_id:
        previous = folders_by_id.get(previous_folder_id)
        if previous:
            previous.updated_at = now
    if folder:
        folder.updated_at = now
    active_count = _active_device_count(db, document.id)
    db.commit()
    return FolderDocumentItem(
        document_id=document.id,
        title=document.title,
        recipient_label=document.recipient_label,
        folder_id=document.folder_id,
        folder_name=folder.name if folder else None,
        is_enabled=document.is_enabled,
        active_device_count=active_count,
        created_at=document.created_at,
    )


@router.delete("/api/v1/owner/folders/{folder_id}", response_model=OwnerActionResponse)
@limiter.limit("30/hour")
def delete_folder(
    request: Request,
    folder_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    documents = db.scalars(select(Document).where(Document.folder_id == folder_id).with_for_update()).all()
    for document in documents:
        document.folder_id = None
    _audit(
        db,
        owner,
        "FOLDER_DELETED",
        "folder",
        folder.id,
        "Owner deleted the folder; documents were preserved and moved to the unfiled library.",
        datetime.now(timezone.utc),
    )
    db.delete(folder)
    db.commit()
    return OwnerActionResponse(status="deleted", affected_records=len(documents))


@router.post(
    "/api/v1/owner/folders/{folder_id}/activation-codes",
    response_model=FolderAssignmentResponse,
)
@limiter.limit("20/hour")
def issue_folder_activation_codes(
    request: Request,
    folder_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    documents = db.scalars(
        select(Document).where(Document.folder_id == folder_id).order_by(Document.id).with_for_update()
    ).all()
    if not documents:
        raise HTTPException(status_code=409, detail={"code": "FOLDER_EMPTY", "message": "Add at least one PDF before issuing folder codes."})
    recipient_labels = {document.recipient_label.strip().casefold() for document in documents}
    if len(recipient_labels) != 1:
        raise HTTPException(
            status_code=409,
            detail={"code": "FOLDER_RECIPIENT_MISMATCH", "message": "All PDFs in a folder must belong to the same Recipient. Separate documents into recipient-specific folders before issuing codes."},
        )
    recovery_fingerprints: dict[str, str | None] = {}
    for document in documents:
        if not document.is_enabled:
            raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": f"Enable '{document.title}' before issuing folder codes."})
        if document.is_recipient_banned:
            raise HTTPException(status_code=403, detail={"code": "DOCUMENT_GRANT_BANNED", "message": f"Unban '{document.title}' before issuing folder codes."})
        recovery_fingerprints[document.id] = document_recovery_fingerprint_or_raise(db, document)
        active_device = db.scalar(
            select(DeviceBinding.id).where(
                DeviceBinding.document_id == document.id,
                DeviceBinding.is_revoked.is_(False),
            ).limit(1)
        )
        if active_device is not None:
            raise HTTPException(
                status_code=409,
                detail={"code": "DOCUMENT_ALREADY_BOUND", "message": f"'{document.title}' already has an active device. Revoke it before issuing a replacement code."},
            )
    locked_fingerprints = {
        fingerprint for fingerprint in recovery_fingerprints.values() if fingerprint is not None
    }
    if len(locked_fingerprints) > 1:
        raise HTTPException(
            status_code=409,
            detail={
                "code": "FOLDER_RECOVERY_IDENTITY_MISMATCH",
                "message": (
                    "These PDFs are locked to different previously approved device keys. "
                    "Issue recovery codes separately for each original device identity."
                ),
            },
        )

    now = datetime.now(timezone.utc)
    recipient_label = documents[0].recipient_label
    results: list[FolderAssignmentCode] = []
    for document in documents:
        old_codes = db.scalars(
            select(ActivationCode).where(
                ActivationCode.document_id == document.id,
                ActivationCode.is_consumed.is_(False),
                ActivationCode.is_invalidated.is_(False),
            )
        ).all()
        for old_code in old_codes:
            old_code.is_invalidated = True
            _audit(db, owner, "ACTIVATION_CODE_INVALIDATED", "activation_code", old_code.id, "A folder activation batch superseded this unused code.", now)
        plaintext_code = generate_activation_code()
        activation_ref = generate_activation_ref()
        expires_at = now + timedelta(hours=24)
        entry = ActivationCode(
            document_id=document.id,
            code_hash=hash_activation_code(plaintext_code, settings.activation_pepper_bytes),
            activation_ref=activation_ref,
            required_key_fingerprint=recovery_fingerprints[document.id],
            expires_at=expires_at,
            created_at=now,
        )
        db.add(entry)
        db.flush()
        _audit(
            db, owner, "ACTIVATION_CODE_ISSUED", "activation_code", entry.id,
            "Owner issued a single-use 24-hour folder code, preserving any original-device recovery restriction.",
            now,
        )
        results.append(
            FolderAssignmentCode(
                document_id=document.id,
                document_title=document.title,
                activation_ref=activation_ref,
                activation_code=plaintext_code,
                expires_at=expires_at,
            )
        )
    _audit(db, owner, "FOLDER_ACTIVATION_BATCH_ISSUED", "folder", folder.id, f"Owner issued one activation code for each of {len(results)} folder documents.", now)
    db.commit()
    return FolderAssignmentResponse(
        folder_id=folder.id,
        folder_name=folder.name,
        recipient_label=recipient_label,
        codes=results,
    )


@router.delete("/api/v1/owner/documents/{document_id}", response_model=OwnerActionResponse)
@limiter.limit("20/hour")
def delete_document_from_server(
    request: Request,
    document_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    # Match the shared Document -> DeviceBinding -> Preparation lock order
    # used by Owner bans, token renewal and preparation publication.
    document = db.scalar(
        select(Document)
        .where(Document.id == document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if document is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    device_ids = db.scalars(
        select(DeviceBinding.id).where(DeviceBinding.document_id == document_id).order_by(DeviceBinding.id)
    ).all()
    devices = (
        db.scalars(
            select(DeviceBinding)
            .where(DeviceBinding.id.in_(device_ids))
            .order_by(DeviceBinding.id)
            .with_for_update()
            .execution_options(populate_existing=True)
        ).all()
        if device_ids
        else []
    )
    now = datetime.now(timezone.utc)
    source_blob_key = document.blob_key
    document.is_enabled = False
    for device in devices:
        device.is_revoked = True
        device.revoked_at = device.revoked_at or now
    activation_codes = db.scalars(select(ActivationCode).where(ActivationCode.document_id == document_id)).all()
    for code in activation_codes:
        if not code.is_consumed and not code.is_invalidated:
            code.is_invalidated = True
    jobs = db.scalars(
        select(DocumentPreparation).where(
            DocumentPreparation.document_id == document_id,
            DocumentPreparation.status.in_(["pending", "processing"]),
        )
    ).all()
    for job in jobs:
        job.status = "cancelled"
        job.worker_token = None
        job.last_error = "The Owner deleted this document."
        job.updated_at = now
    _audit(db, owner, "DOCUMENT_DELETE_STARTED", "document", document_id, "Owner requested permanent server-side document deletion; access was disabled and device grants revoked first.", now)
    db.commit()

    blob_keys = {source_blob_key}
    blob_keys.update(db.scalars(select(PreparedPage.blob_key).where(PreparedPage.document_id == document_id)).all())
    blob_keys.update(db.scalars(select(PreparedPageCleanup.blob_key).where(PreparedPageCleanup.document_id == document_id)).all())
    failures: list[str] = []
    deleted_any_blob = False
    try:
        blob_store = get_blob_store(settings)
        for blob_key in sorted(blob_keys):
            try:
                blob_store.delete_encrypted_blob(blob_key)
            except Exception:
                failures.append(blob_key)
            else:
                deleted_any_blob = True
    except Exception:
        failures.extend(sorted(blob_keys))

    if deleted_any_blob:
        invalidate_storage_inventory(db)

    if failures:
        _audit(
            db,
            owner,
            "DOCUMENT_DELETE_FAILED",
            "document",
            document_id,
            f"Storage cleanup failed for {len(failures)} object(s); the document remains disabled and all device grants remain revoked. Retry deletion.",
            datetime.now(timezone.utc),
        )
        db.commit()
        raise HTTPException(
            status_code=503,
            detail={"code": "DOCUMENT_DELETE_STORAGE_FAILED", "message": "Access has been revoked, but encrypted storage cleanup is incomplete. Retry server deletion."},
        )

    # Explicitly remove grant-scoped dependants so local SQLite test databases
    # and PostgreSQL both end without orphaned chat, renewal, notification or
    # preparation rows even if SQLite foreign-key pragmas differ.
    conversation_ids = db.scalars(
        select(ChatConversation.id).where(ChatConversation.grant_id.in_(device_ids))
    ).all() if device_ids else []
    if conversation_ids:
        db.execute(delete(ChatReport).where(ChatReport.conversation_id.in_(conversation_ids)))
        db.execute(delete(ChatMessage).where(ChatMessage.conversation_id.in_(conversation_ids)))
        db.execute(delete(ChatMessageRequest).where(ChatMessageRequest.conversation_id.in_(conversation_ids)))
        db.execute(delete(ChatConversation).where(ChatConversation.id.in_(conversation_ids)))
        db.execute(delete(ChatModerationState).where(ChatModerationState.grant_id.in_(device_ids)))
    if device_ids:
        db.execute(delete(AuthChallenge).where(AuthChallenge.device_id.in_(device_ids)))
        db.execute(delete(UsedRequestNonce).where(UsedRequestNonce.device_id.in_(device_ids)))
        db.execute(delete(VaultNotification).where(VaultNotification.device_id.in_(device_ids)))
    db.execute(delete(RenewalRequest).where(RenewalRequest.document_id == document_id))
    db.execute(delete(DocumentPreparation).where(DocumentPreparation.document_id == document_id))
    db.execute(delete(PreparedPage).where(PreparedPage.document_id == document_id))
    db.execute(delete(PreparedPageCleanup).where(PreparedPageCleanup.document_id == document_id))
    db.delete(document)
    _audit(db, owner, "DOCUMENT_DELETED", "document", document_id, "Encrypted source and prepared-page objects were removed; document and grant-scoped records were deleted.", datetime.now(timezone.utc))
    db.commit()
    return OwnerActionResponse(status="deleted", affected_records=1)
