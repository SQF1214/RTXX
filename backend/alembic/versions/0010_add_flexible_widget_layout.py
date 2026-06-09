"""add flexible widget layout: date_offset, row_height, scale

Revision ID: 0010
Revises: 0009
Create Date: 2026-06-04
"""

import sqlalchemy as sa
from alembic import op

revision = "0010"
down_revision = "0009"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "machine_dashboard_widgets",
        sa.Column("date_offset", sa.Integer(), nullable=False, server_default="-1"),
    )
    op.add_column(
        "machine_dashboard_widgets",
        sa.Column("row_height", sa.Integer(), nullable=False, server_default="200"),
    )
    op.add_column(
        "machine_dashboard_widgets",
        sa.Column("scale", sa.Float(), nullable=False, server_default="1.0"),
    )
    op.alter_column("machine_dashboard_widgets", "date_offset", server_default=None)
    op.alter_column("machine_dashboard_widgets", "row_height", server_default=None)
    op.alter_column("machine_dashboard_widgets", "scale", server_default=None)


def downgrade() -> None:
    op.drop_column("machine_dashboard_widgets", "scale")
    op.drop_column("machine_dashboard_widgets", "row_height")
    op.drop_column("machine_dashboard_widgets", "date_offset")
