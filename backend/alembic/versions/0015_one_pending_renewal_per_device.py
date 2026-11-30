"""Enforce one pending renewal request per approved device.

Revision ID: 0015_one_pending_renewal_per_device
Revises: 0014_folders_renewal_notifications
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0015_one_pending_renewal_per_device"
down_revision: Union[str, None] = "0014_folders_renewal_notifications"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_index(
        "uq_renewal_requests_one_pending_device",
        "renewal_requests",
        ["device_id"],
        unique=True,
        postgresql_where=sa.text("status = 'PENDING'"),
        sqlite_where=sa.text("status = 'PENDING'"),
    )


def downgrade() -> None:
    op.drop_index("uq_renewal_requests_one_pending_device", table_name="renewal_requests")
