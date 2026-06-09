"""dashboard size templates + y axis mode

Revision ID: 0012_dashboard_size_templates
Revises: 0011_add_dashboard_grid_layout
Create Date: 2026-06-04 12:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0012_dashboard_size_templates"
down_revision = "0011_add_dashboard_grid_layout"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "machine_dashboard_widgets",
        sa.Column("y_axis_mode", sa.String(length=10), nullable=False, server_default="auto"),
    )
    op.alter_column("machine_dashboard_widgets", "y_axis_mode", server_default=None)

    # Normalize existing widgets to the smallest template for their display mode.
    op.execute(
        """
        UPDATE machine_dashboard_widgets
        SET grid_row_span = 1, grid_column_span = 2
        WHERE display_mode = 'today_summary'
        """
    )
    op.execute(
        """
        UPDATE machine_dashboard_widgets
        SET grid_row_span = 2, grid_column_span = 4
        WHERE display_mode <> 'today_summary'
        """
    )

    op.drop_column("machine_dashboard_widgets", "row_height")
    op.drop_column("machine_dashboard_widgets", "scale")


def downgrade() -> None:
    op.add_column(
        "machine_dashboard_widgets",
        sa.Column("scale", sa.Float(), nullable=False, server_default="1.0"),
    )
    op.add_column(
        "machine_dashboard_widgets",
        sa.Column("row_height", sa.Integer(), nullable=False, server_default="200"),
    )
    op.alter_column("machine_dashboard_widgets", "scale", server_default=None)
    op.alter_column("machine_dashboard_widgets", "row_height", server_default=None)
    op.drop_column("machine_dashboard_widgets", "y_axis_mode")
