"""Merge the canonical preparation and legacy recipient-grant revision branches.

Revision ID: 0006_merge_legacy_and_preparation_lineages
Revises: 0005_document_preparation, 0005_device_access_expiry
"""
from typing import Sequence, Union

revision: str = "0006_merge_legacy_and_preparation_lineages"
down_revision: Union[str, Sequence[str], None] = (
    "0005_document_preparation",
    "0005_device_access_expiry",
)
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Merge-only revision. Schema changes remain in their owning revisions.
    pass


def downgrade() -> None:
    # Alembic downgrades to both independent branch heads; each owns its schema.
    pass
