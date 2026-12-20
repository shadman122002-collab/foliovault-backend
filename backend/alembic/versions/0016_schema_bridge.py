"""Reconcile the legacy staging schema with the canonical FolioVault models.

Revision ID: 0016_schema_bridge
Revises: 0015_capture_policy_state

This migration is deliberately forward-only.  The legacy and canonical histories
reuse revision 0015, so this revision performs a guarded, additive reconciliation
instead of assuming that the version stamp proves schema equivalence.
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0016_schema_bridge"
down_revision: Union[str, None] = "0015_capture_policy_state"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def _bind():
    return op.get_bind()


def _inspector():
    return sa.inspect(_bind())


def _has_table(name: str) -> bool:
    return _inspector().has_table(name)


def _columns(table: str) -> dict[str, dict]:
    return {column["name"]: column for column in _inspector().get_columns(table)}


def _widen_alembic_version() -> None:
    """Make legacy 0015 databases able to store the longer current revision IDs."""
    if not _has_table("alembic_version"):
        return

    version_column = _columns("alembic_version").get("version_num")
    if version_column is None:
        raise RuntimeError("alembic_version.version_num is missing")
    version_type = version_column["type"]
    if not isinstance(version_type, sa.String):
        raise RuntimeError("alembic_version.version_num is not a string column")

    current_length = version_type.length
    if current_length is None or current_length >= 128:
        return

    # Use batch mode so the same forward-only bridge works on legacy SQLite
    # fixtures and PostgreSQL staging without relying on an old 0003a ancestor.
    with op.batch_alter_table("alembic_version") as batch:
        batch.alter_column(
            "version_num",
            existing_type=version_type,
            existing_nullable=version_column["nullable"],
            type_=sa.String(length=128),
        )


def _add_column(table: str, column: sa.Column) -> None:
    if column.name not in _columns(table):
        op.add_column(table, column)


def _set_nullable(table: str, column: str, nullable: bool) -> None:
    info = _columns(table).get(column)
    if info is None or bool(info["nullable"]) == nullable:
        return
    with op.batch_alter_table(table) as batch:
        batch.alter_column(
            column,
            existing_type=info["type"],
            existing_nullable=info["nullable"],
            nullable=nullable,
        )


def _ensure_index(
    name: str,
    table: str,
    columns: list[str],
    *,
    unique: bool = False,
    postgresql_where=None,
    sqlite_where=None,
) -> None:
    existing = {item["name"] for item in _inspector().get_indexes(table)}
    if name not in existing:
        op.create_index(
            name,
            table,
            columns,
            unique=unique,
            postgresql_where=postgresql_where,
            sqlite_where=sqlite_where,
        )


def _ensure_foreign_key(
    table: str,
    column: str,
    referred_table: str,
    name: str,
    *,
    ondelete: str = "CASCADE",
) -> None:
    current = [
        fk for fk in _inspector().get_foreign_keys(table)
        if fk.get("constrained_columns") == [column]
    ]
    if len(current) == 1:
        existing = current[0]
        options = existing.get("options") or {}
        existing_ondelete = (options.get("ondelete") or "").strip().upper().replace("_", " ")
        expected_ondelete = ondelete.strip().upper().replace("_", " ")
        if (
            existing.get("referred_table") == referred_table
            and existing.get("referred_columns") == ["id"]
            and existing_ondelete == expected_ondelete
        ):
            return
    naming_convention = {
        "fk": "fk_%(table_name)s_%(column_0_name)s_%(referred_table_name)s"
    }
    with op.batch_alter_table(table, naming_convention=naming_convention) as batch:
        for fk in current:
            constraint_name = fk.get("name") or (
                f"fk_{table}_{column}_{fk['referred_table']}"
            )
            batch.drop_constraint(constraint_name, type_="foreignkey")
        batch.create_foreign_key(
            name,
            referred_table,
            [column],
            ["id"],
            ondelete=ondelete,
        )


def _is_legacy_lineage() -> bool:
    """Detect the old recipient-grant schema before applying the legacy data guard."""
    inspector = _inspector()
    if inspector.has_table("recipient_grants"):
        return True

    legacy_columns = (
        ("activation_codes", "grant_id"),
        ("auth_challenges", "grant_id"),
        ("device_bindings", "grant_id"),
        ("chat_message_requests", "initial_message"),
        ("renewal_requests", "grant_id"),
    )
    for table, column in legacy_columns:
        if inspector.has_table(table) and column in _columns(table):
            return True

    for table in ("chat_conversations", "chat_moderation_states"):
        if inspector.has_table(table):
            if any(
                fk.get("referred_table") == "recipient_grants"
                for fk in inspector.get_foreign_keys(table)
            ):
                return True
    return False


def _assert_empty_legacy_state() -> None:
    """Do not guess how legacy grants, identities, chat, or bans map forward."""
    guarded_tables = (
        "recipient_grants",
        "documents",
        "activation_codes",
        "device_bindings",
        "auth_challenges",
        "used_request_nonces",
        "renewal_requests",
        "chat_conversations",
        "chat_message_requests",
        "chat_messages",
        "chat_moderation_states",
        "device_policy_states",
        "capture_policy_states",
    )
    inspector = _inspector()
    for table in guarded_tables:
        if not inspector.has_table(table):
            continue
        count = _bind().execute(sa.text(f'SELECT COUNT(*) FROM "{table}"')).scalar_one()
        if int(count):
            raise RuntimeError(
                "Refusing 0016 schema reconciliation: legacy table "
                f"{table!r} contains {count} row(s). Preserve the data and prepare "
                "an explicit, reviewed identity/security-state mapping before retrying."
            )


def _require_core_tables() -> None:
    required = (
        "owner_credentials",
        "owner_sessions",
        "documents",
        "folders",
        "activation_codes",
        "device_bindings",
        "chat_conversations",
        "chat_message_requests",
        "chat_messages",
        "chat_moderation_states",
        "renewal_requests",
    )
    missing = [name for name in required if not _has_table(name)]
    if missing:
        raise RuntimeError(
            "Refusing 0016 reconciliation because required core tables are absent: "
            + ", ".join(missing)
        )


def _create_missing_tables() -> None:
    if not _has_table("global_device_bans"):
        op.create_table(
            "global_device_bans",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("key_fingerprint", sa.String(32), nullable=False, unique=True),
            sa.Column("reason", sa.String(240), nullable=False, server_default="Owner security policy"),
            sa.Column("banned_at", sa.DateTime(timezone=True), nullable=False),
            sa.Column("unbanned_at", sa.DateTime(timezone=True), nullable=True),
            sa.Column(
                "banned_by_owner_session_id", sa.String(36),
                sa.ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True,
            ),
        )
    _ensure_index(
        "ix_global_device_bans_key_fingerprint",
        "global_device_bans",
        ["key_fingerprint"],
        unique=True,
    )

    if not _has_table("security_audit_events"):
        op.create_table(
            "security_audit_events",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("event_type", sa.String(48), nullable=False),
            sa.Column("subject_type", sa.String(24), nullable=False),
            sa.Column("subject_id", sa.String(36), nullable=False),
            sa.Column("key_fingerprint", sa.String(32), nullable=True),
            sa.Column("reason", sa.String(240), nullable=False),
            sa.Column(
                "owner_session_id", sa.String(36),
                sa.ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True,
            ),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )
    _ensure_index("ix_security_audit_events_created_at", "security_audit_events", ["created_at"])
    _ensure_index(
        "ix_security_audit_events_subject", "security_audit_events", ["subject_type", "subject_id"]
    )

    if not _has_table("document_preparations"):
        op.create_table(
            "document_preparations",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("device_id", sa.String(36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, unique=True),
            sa.Column("document_id", sa.String(36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
            sa.Column("status", sa.String(16), nullable=False, server_default="pending"),
            sa.Column("total_pages", sa.Integer(), nullable=False),
            sa.Column("prepared_pages", sa.Integer(), nullable=False, server_default="0"),
            sa.Column("attempt_count", sa.Integer(), nullable=False, server_default="0"),
            sa.Column("worker_token", sa.String(36), nullable=True),
            sa.Column("last_error", sa.String(500), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
            sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        )
    _ensure_index("ix_document_preparations_document_id", "document_preparations", ["document_id"])

    if not _has_table("prepared_pages"):
        op.create_table(
            "prepared_pages",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("device_id", sa.String(36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
            sa.Column("document_id", sa.String(36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
            sa.Column("page_number", sa.Integer(), nullable=False),
            sa.Column("blob_key", sa.String(255), nullable=False, unique=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
            sa.UniqueConstraint("device_id", "page_number", name="uq_prepared_pages_device_page"),
        )
    _ensure_index("ix_prepared_pages_device_id", "prepared_pages", ["device_id"])
    _ensure_index("ix_prepared_pages_document_id", "prepared_pages", ["document_id"])
    _ensure_index(
        "ix_prepared_pages_document_device", "prepared_pages", ["document_id", "device_id"]
    )

    if not _has_table("prepared_page_cleanups"):
        op.create_table(
            "prepared_page_cleanups",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("device_id", sa.String(36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
            sa.Column("document_id", sa.String(36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
            sa.Column("blob_key", sa.String(255), nullable=False, unique=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )
    _ensure_index(
        "ix_prepared_page_cleanups_device", "prepared_page_cleanups", ["device_id"]
    )

    if not _has_table("chat_reports"):
        op.create_table(
            "chat_reports",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("conversation_id", sa.String(36), sa.ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False),
            sa.Column("message_id", sa.String(36), sa.ForeignKey("chat_messages.id", ondelete="SET NULL"), nullable=True),
            sa.Column("reporter_role", sa.String(16), nullable=False),
            sa.Column("category", sa.String(32), nullable=False),
            sa.Column("details", sa.Text(), nullable=False, server_default=""),
            sa.Column("status", sa.String(16), nullable=False, server_default="open"),
            sa.Column("review_note", sa.String(500), nullable=False, server_default=""),
            sa.Column("reviewed_by_owner_session_id", sa.String(36), sa.ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True),
            sa.Column("reviewed_at", sa.DateTime(timezone=True), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )
    _ensure_index("ix_chat_reports_status_created", "chat_reports", ["status", "created_at"])
    _ensure_index(
        "ix_chat_reports_conversation_created", "chat_reports", ["conversation_id", "created_at"]
    )
    _ensure_index("ix_chat_reports_message_id", "chat_reports", ["message_id"])

    if not _has_table("vault_notifications"):
        op.create_table(
            "vault_notifications",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("device_id", sa.String(36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
            sa.Column("audience", sa.String(12), nullable=False),
            sa.Column("notification_type", sa.String(48), nullable=False),
            sa.Column("title", sa.String(160), nullable=False),
            sa.Column("body", sa.String(500), nullable=False),
            sa.Column("related_id", sa.String(36), nullable=True),
            sa.Column("read_at", sa.DateTime(timezone=True), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )
    _ensure_index("ix_vault_notifications_device_id", "vault_notifications", ["device_id"])
    _ensure_index(
        "ix_vault_notifications_audience_created", "vault_notifications", ["audience", "created_at"]
    )
    _ensure_index(
        "ix_vault_notifications_device_created", "vault_notifications", ["device_id", "created_at"]
    )

    if not _has_table("source_blob_cleanups"):
        op.create_table(
            "source_blob_cleanups",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("blob_key", sa.String(255), nullable=False, unique=True),
            sa.Column("attempt_count", sa.Integer(), nullable=False, server_default="0"),
            sa.Column("cleanup_after", sa.DateTime(timezone=True), nullable=False),
            sa.Column("last_error_code", sa.String(48), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
            sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        )
    _ensure_index(
        "ix_source_blob_cleanups_cleanup_after", "source_blob_cleanups", ["cleanup_after"]
    )

    if not _has_table("storage_quota_locks"):
        op.create_table(
            "storage_quota_locks",
            sa.Column("id", sa.Integer(), primary_key=True),
            sa.Column("managed_bytes", sa.BigInteger(), nullable=False, server_default="0"),
            sa.Column("last_reconciled_at", sa.DateTime(timezone=True), nullable=True),
            sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("CURRENT_TIMESTAMP")),
        )
    lock_exists = _bind().execute(
        sa.text("SELECT 1 FROM storage_quota_locks WHERE id = 1")
    ).first()
    if lock_exists is None:
        _bind().execute(
            sa.text(
                "INSERT INTO storage_quota_locks (id, managed_bytes, updated_at) "
                "VALUES (1, 0, CURRENT_TIMESTAMP)"
            )
        )


def upgrade() -> None:
    _require_core_tables()
    # The data guard applies only to the legacy schema. A canonical 0015
    # database can already contain valid documents/devices/chat rows; in that
    # case this compatibility revision must not block ordinary upgrades.
    if _is_legacy_lineage():
        _assert_empty_legacy_state()

    # Some legacy 0015 databases did not execute the historical
    # 0003a_version_width revision. Widen before later migrations record
    # 0021_device_fingerprint_compatibility (which exceeds VARCHAR(32)).
    _widen_alembic_version()

    # Bring current application fields into the legacy base tables.  Legacy
    # fields are retained rather than dropped so no old schema object is lost.
    for column in (
        sa.Column("is_recipient_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("recipient_banned_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("recipient_ban_reason", sa.String(240), nullable=True),
        sa.Column("global_ban_recovery_fingerprint", sa.String(32), nullable=True),
    ):
        _add_column("documents", column)

    _add_column(
        "activation_codes",
        sa.Column("required_key_fingerprint", sa.String(32), nullable=True),
    )

    for column in (
        sa.Column("is_document_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("document_banned_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("document_ban_reason", sa.String(240), nullable=True),
        sa.Column("is_global_ban_recovery_pending", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("global_ban_recovery_confirmed_at", sa.DateTime(timezone=True), nullable=True),
    ):
        _add_column("device_bindings", column)

    _add_column("chat_conversations", sa.Column("closed_by_role", sa.String(16), nullable=True))
    _add_column("chat_conversations", sa.Column("closed_at", sa.DateTime(timezone=True), nullable=True))
    _add_column("chat_conversations", sa.Column("blocked_by_owner", sa.Boolean(), nullable=False, server_default=sa.false()))
    _add_column("chat_conversations", sa.Column("blocked_by_recipient", sa.Boolean(), nullable=False, server_default=sa.false()))

    _add_column("chat_message_requests", sa.Column("sender_role", sa.String(16), nullable=False, server_default="recipient"))
    _add_column("chat_message_requests", sa.Column("reviewed_by_role", sa.String(16), nullable=True))
    _add_column("chat_message_requests", sa.Column("reviewed_at", sa.DateTime(timezone=True), nullable=True))

    _add_column("renewal_requests", sa.Column("document_id", sa.String(36), nullable=True))
    _add_column("renewal_requests", sa.Column("decision_deadline", sa.DateTime(timezone=True), nullable=True))
    _add_column("renewal_requests", sa.Column("approved_until", sa.DateTime(timezone=True), nullable=True))
    _add_column("renewal_requests", sa.Column("decided_by_owner_session_id", sa.String(36), nullable=True))

    # Current ORM columns must not be blocked by legacy required columns.
    for table, column in (
        ("activation_codes", "grant_id"),
        ("auth_challenges", "grant_id"),
        ("device_bindings", "grant_id"),
        ("chat_message_requests", "grant_id"),
        ("chat_message_requests", "initial_message"),
        ("renewal_requests", "grant_id"),
        ("device_bindings", "access_expires_at"),
    ):
        if column in _columns(table):
            _set_nullable(table, column, True)

    # The new renewal workflow uses document identity and a deadline; old
    # grant/decision columns remain present but no longer constrain new rows.
    _ensure_foreign_key(
        "renewal_requests", "document_id", "documents",
        "fk_renewal_requests_document_id_documents",
    )
    _ensure_foreign_key(
        "renewal_requests", "decided_by_owner_session_id", "owner_sessions",
        "fk_renewal_requests_decided_by_owner_session_id_owner_sessions",
        ondelete="SET NULL",
    )
    _set_nullable("renewal_requests", "document_id", False)
    _set_nullable("renewal_requests", "decision_deadline", False)

    # Chat historical grant_id now identifies the current DeviceBinding.
    _ensure_foreign_key(
        "chat_conversations", "grant_id", "device_bindings",
        "fk_chat_conversations_grant_id_device_bindings",
    )
    _ensure_foreign_key(
        "chat_moderation_states", "grant_id", "device_bindings",
        "fk_chat_moderation_states_grant_id_device_bindings",
    )

    # Replace the obsolete per-recipient-grant uniqueness rule with the
    # canonical one-active-device-per-document invariant.
    indexes = {item["name"] for item in _inspector().get_indexes("device_bindings")}
    if "uq_device_bindings_one_active_per_grant" in indexes:
        op.drop_index("uq_device_bindings_one_active_per_grant", table_name="device_bindings")
    _ensure_index(
        "uq_device_bindings_one_active_per_document",
        "device_bindings",
        ["document_id"],
        unique=True,
        postgresql_where=sa.text("is_revoked = false"),
        sqlite_where=sa.text("is_revoked = 0"),
    )

    _ensure_index("ix_folders_created_at", "folders", ["created_at"])
    _ensure_index("ix_chat_conversations_grant_id", "chat_conversations", ["grant_id"])
    _ensure_index("ix_chat_message_requests_conversation_id", "chat_message_requests", ["conversation_id"])
    _ensure_index(
        "ix_chat_message_requests_conversation_status",
        "chat_message_requests",
        ["conversation_id", "status"],
    )
    _ensure_index("ix_chat_moderation_states_grant_id", "chat_moderation_states", ["grant_id"])
    _ensure_index(
        "ix_chat_moderation_device_fingerprint",
        "chat_moderation_states",
        ["device_key_fingerprint"],
    )
    _ensure_index("ix_renewal_requests_device_id", "renewal_requests", ["device_id"])
    _ensure_index("ix_renewal_requests_document_id", "renewal_requests", ["document_id"])
    _ensure_index(
        "ix_renewal_requests_status_deadline",
        "renewal_requests",
        ["status", "decision_deadline"],
    )
    _ensure_index(
        "uq_renewal_one_pending_per_device",
        "renewal_requests",
        ["device_id"],
        unique=True,
        postgresql_where=sa.text("status = 'pending'"),
        sqlite_where=sa.text("status = 'pending'"),
    )
    _ensure_index("ix_chat_messages_conversation_id", "chat_messages", ["conversation_id"])
    _ensure_index("ix_chat_messages_message_request_id", "chat_messages", ["message_request_id"])
    _ensure_index(
        "ix_chat_messages_conversation_created",
        "chat_messages",
        ["conversation_id", "created_at"],
    )

    _create_missing_tables()


def downgrade() -> None:
    raise RuntimeError(
        "0016_schema_bridge is forward-only. Reversing it could reactivate legacy "
        "grant/ban semantics or remove the canonical schema; use a separately reviewed forward repair."
    )
