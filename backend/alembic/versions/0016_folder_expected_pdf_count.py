"""Track expected PDF count so incomplete Folder uploads cannot be assigned."""

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0016_folder_expected_pdf_count"
down_revision: Union[str, None] = "0015_pending_renewal_unique"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "folders",
        sa.Column("expected_pdf_count", sa.Integer(), nullable=True),
    )


def downgrade() -> None:
    op.drop_column("folders", "expected_pdf_count")
