"""add dashboard grid layout fields

Revision ID: 0011_add_dashboard_grid_layout
Revises: 0010
Create Date: 2026-06-04 00:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


# revision identifiers, used by Alembic.
revision = "0011_add_dashboard_grid_layout"
down_revision = "0010"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("machine_dashboard_widgets", sa.Column("grid_row", sa.Integer(), nullable=False, server_default="1"))
    op.add_column("machine_dashboard_widgets", sa.Column("grid_column", sa.Integer(), nullable=False, server_default="1"))
    op.add_column("machine_dashboard_widgets", sa.Column("grid_row_span", sa.Integer(), nullable=False, server_default="1"))
    op.add_column(
        "machine_dashboard_widgets",
        sa.Column("grid_column_span", sa.Integer(), nullable=False, server_default="1"),
    )
    op.alter_column("machine_dashboard_widgets", "grid_row", server_default=None)
    op.alter_column("machine_dashboard_widgets", "grid_column", server_default=None)
    op.alter_column("machine_dashboard_widgets", "grid_row_span", server_default=None)
    op.alter_column("machine_dashboard_widgets", "grid_column_span", server_default=None)


def downgrade() -> None:
    op.drop_column("machine_dashboard_widgets", "grid_column_span")
    op.drop_column("machine_dashboard_widgets", "grid_row_span")
    op.drop_column("machine_dashboard_widgets", "grid_column")
    op.drop_column("machine_dashboard_widgets", "grid_row")