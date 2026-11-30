"""Add global device-key language-policy state.

Revision ID: 0013_device_policy_state
Revises: 0012_device_policy_ban
"""
import base64
from collections import defaultdict
from datetime import datetime, timezone
import hashlib
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0013_device_policy_state"
down_revision: Union[str, None] = "0012_device_policy_ban"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def _backfill_legacy_device_policy_fingerprints(bind) -> None:
    """Re-key pre-0013 16-hex fingerprints to full SHA-256 and preserve Recipient strikes."""
    bindings = bind.execute(
        sa.text("SELECT id, public_key_spki_b64, key_fingerprint FROM device_bindings")
    ).mappings().all()

    full_by_legacy_prefix: dict[str, set[str]] = defaultdict(set)
    for row in bindings:
        try:
            spki_der = base64.b64decode(row["public_key_spki_b64"], validate=True)
        except Exception as exc:
            raise RuntimeError(
                f"Cannot migrate device binding {row['id']}: invalid public-key SPKI encoding"
            ) from exc
        full_fingerprint = hashlib.sha256(spki_der).hexdigest().upper()
        legacy_prefix = str(row["key_fingerprint"]).upper()
        full_by_legacy_prefix[legacy_prefix].add(full_fingerprint)
        full_by_legacy_prefix[full_fingerprint[:16]].add(full_fingerprint)
        if legacy_prefix != full_fingerprint:
            bind.execute(
                sa.text("UPDATE device_bindings SET key_fingerprint = :fingerprint WHERE id = :id"),
                {"fingerprint": full_fingerprint, "id": row["id"]},
            )

    now = datetime.now(timezone.utc)
    aggregates: dict[str, dict[str, object]] = {}
    legacy_states = bind.execute(
        sa.text(
            "SELECT id, device_key_fingerprint, violation_count, permanently_banned, last_violation_at "
            "FROM chat_moderation_states WHERE device_key_fingerprint IS NOT NULL"
        )
    ).mappings().all()

    for row in legacy_states:
        legacy_value = str(row["device_key_fingerprint"]).upper()
        if len(legacy_value) == 64:
            candidates = {legacy_value}
        else:
            candidates = full_by_legacy_prefix.get(legacy_value, set())

        if len(candidates) == 1:
            bind.execute(
                sa.text(
                    "UPDATE chat_moderation_states SET device_key_fingerprint = :fingerprint WHERE id = :id"
                ),
                {"fingerprint": next(iter(candidates)), "id": row["id"]},
            )

        # An old 64-bit prefix collision is extremely unlikely, but preserve a legacy
        # ban conservatively for every full key sharing that prefix rather than allowing
        # one previously banned key to evade the new full-length identity.
        for fingerprint in candidates:
            state = aggregates.setdefault(
                fingerprint,
                {"violation_count": 0, "permanently_banned": False, "last_violation_at": None},
            )
            state["violation_count"] = int(state["violation_count"]) + int(row["violation_count"] or 0)
            state["permanently_banned"] = bool(state["permanently_banned"]) or bool(row["permanently_banned"])
            last_seen = row["last_violation_at"]
            if last_seen is not None:
                current_last = state["last_violation_at"]
                if current_last is None or str(last_seen) > str(current_last):
                    state["last_violation_at"] = last_seen

    for fingerprint, state in aggregates.items():
        strike_count = int(state["violation_count"])
        banned = bool(state["permanently_banned"]) or strike_count >= 3
        bind.execute(
            sa.text(
                "INSERT INTO device_policy_states "
                "(id, key_fingerprint, violation_count, permanently_banned, last_violation_at, created_at, updated_at) "
                "VALUES (:id, :fingerprint, :count, :banned, :last_seen, :created_at, :updated_at)"
            ),
            {
                "id": hashlib.sha256(fingerprint.encode("ascii")).hexdigest()[:32],
                "fingerprint": fingerprint,
                "count": strike_count,
                "banned": banned,
                "last_seen": state["last_violation_at"],
                "created_at": now,
                "updated_at": now,
            },
        )


def upgrade() -> None:
    with op.batch_alter_table("device_bindings") as batch_op:
        batch_op.alter_column(
            "key_fingerprint",
            existing_type=sa.String(length=32),
            type_=sa.String(length=64),
            existing_nullable=False,
        )

    op.create_table(
        "device_policy_states",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("key_fingerprint", sa.String(length=64), nullable=False),
        sa.Column("violation_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("permanently_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("last_violation_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("key_fingerprint", name="uq_device_policy_key_fingerprint"),
    )
    op.create_index(
        "ix_device_policy_ban",
        "device_policy_states",
        ["key_fingerprint", "permanently_banned"],
    )
    _backfill_legacy_device_policy_fingerprints(op.get_bind())


def downgrade() -> None:
    bind = op.get_bind()
    active_policy_rows = bind.execute(
        sa.text("SELECT COUNT(*) FROM device_policy_states")
    ).scalar_one()
    if active_policy_rows:
        raise RuntimeError(
            "Refusing to downgrade 0013 while Recipient strike/ban state exists. "
            "Use a forward migration so device policy history is not silently discarded."
        )
    op.drop_index("ix_device_policy_ban", table_name="device_policy_states")
    op.drop_table("device_policy_states")
