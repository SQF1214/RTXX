"""add machine dashboard widgets

Revision ID: 0009
Revises: 0008
Create Date: 2026-06-04
"""

import sqlalchemy as sa
from alembic import op

revision = "0009"
down_revision = "0008"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_dashboard_widgets",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.Column("kpi_definition_id", sa.Integer(), nullable=False),
        sa.Column("title", sa.String(length=120), nullable=True),
        sa.Column("display_mode", sa.String(length=20), nullable=False, server_default="today_summary"),
        sa.Column("chart_type", sa.String(length=10), nullable=False, server_default="line"),
        sa.Column("time_window_days", sa.Integer(), nullable=False, server_default="7"),
        sa.Column("column_span", sa.Integer(), nullable=False, server_default="1"),
        sa.Column("order_index", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("created_by_id", sa.Integer(), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["created_by_id"], ["users.id"]),
        sa.ForeignKeyConstraint(["kpi_definition_id"], ["kpi_definitions.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["updated_by_id"], ["users.id"]),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index(op.f("ix_machine_dashboard_widgets_machine_id"), "machine_dashboard_widgets", ["machine_id"], unique=False)
    op.create_index(
        op.f("ix_machine_dashboard_widgets_kpi_definition_id"),
        "machine_dashboard_widgets",
        ["kpi_definition_id"],
        unique=False,
    )


def downgrade() -> None:
    op.drop_index(op.f("ix_machine_dashboard_widgets_kpi_definition_id"), table_name="machine_dashboard_widgets")
    op.drop_index(op.f("ix_machine_dashboard_widgets_machine_id"), table_name="machine_dashboard_widgets")
    op.drop_table("machine_dashboard_widgets")
