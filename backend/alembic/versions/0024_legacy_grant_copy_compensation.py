"""Allow durable object-copy checkpoints to record exact compensation.

Revision ID: 0024_legacy_grant_copy_compensation
Revises: 0023_legacy_grant_provenance_archive
"""
from __future__ import annotations

from typing import Sequence, Union
import re

from alembic import op
import sqlalchemy as sa


revision: str = "0024_legacy_grant_copy_compensation"
down_revision: Union[str, None] = "0023_legacy_grant_provenance_archive"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None

_TABLE = "legacy_grant_copy_checkpoints"
_CONSTRAINT = "ck_legacy_grant_copy_checkpoint_status"
_OLD_STATUS_CHECK = "status IN ('planned', 'pending_upload', 'complete')"
_NEW_STATUS_CHECK = "status IN ('planned', 'pending_upload', 'complete', 'compensated')"


def _status_values(expression: str) -> set[str] | None:
    """Extract the literal status allow-list across SQLite/PostgreSQL renderings."""
    if not re.search(r"\\bstatus\\b", expression, flags=re.IGNORECASE):
        return None
    values = set(re.findall(r"'((?:''|[^'])*)'", expression))
    if not values:
        return None
    return values


def upgrade() -> None:
    inspector = sa.inspect(op.get_bind())
    if not inspector.has_table(_TABLE):
        raise RuntimeError("Refusing 0024 because the durable legacy grant checkpoint table is missing.")

    checks = {
        item.get("name"): item.get("sqltext", "")
        for item in inspector.get_check_constraints(_TABLE)
    }
    current = checks.get(_CONSTRAINT)
    if not isinstance(current, str) or not current.strip():
        raise RuntimeError("Refusing 0024 because the named checkpoint status constraint is missing or malformed.")

    current_values = _status_values(current)
    old_values = _status_values(_OLD_STATUS_CHECK)
    new_values = _status_values(_NEW_STATUS_CHECK)
    if current_values == new_values:
        return
    if current_values != old_values:
        raise RuntimeError(
            "Refusing 0024 because the existing checkpoint status constraint has an unexpected expression."
        )

    # Batch mode recreates the table on SQLite and alters the named constraint
    # on PostgreSQL. All existing checkpoint identities, lease tokens, verified
    # digests and states are preserved by Alembic's batch-copy operation.
    with op.batch_alter_table(_TABLE) as batch:
        batch.drop_constraint(_CONSTRAINT, type_="check")
        batch.create_check_constraint(_CONSTRAINT, _NEW_STATUS_CHECK)


def downgrade() -> None:
    raise RuntimeError(
        "Migration 0024 is forward-only. Reverting the compensated state contract "
        "could make an object that was deliberately deleted appear copyable again."
    )
