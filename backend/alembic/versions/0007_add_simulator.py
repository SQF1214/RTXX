"""add kpi simulator tables

Revision ID: 0007
Revises: 0006
Create Date: 2026-06-03
"""

import sqlalchemy as sa
from alembic import op

revision = "0007"
down_revision = "0006"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "kpi_definitions",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "machine_id",
            sa.Integer(),
            sa.ForeignKey("machines.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("name", sa.String(120), nullable=False),
        sa.Column("unit", sa.String(32), nullable=False),
        sa.Column("min_value", sa.Float(), nullable=False),
        sa.Column("max_value", sa.Float(), nullable=False),
        sa.Column("history_start", sa.DateTime(timezone=True), nullable=False),
        sa.Column("history_end", sa.DateTime(timezone=True), nullable=False),
        sa.Column("frequency_seconds", sa.Integer(), nullable=False, server_default="60"),
        sa.Column("is_live", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column(
            "created_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.text("now()"),
        ),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.text("now()"),
        ),
    )
    op.create_index("ix_kpi_definitions_machine_id", "kpi_definitions", ["machine_id"], if_not_exists=True)

    op.create_table(
        "kpi_data_points",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "kpi_definition_id",
            sa.Integer(),
            sa.ForeignKey("kpi_definitions.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("timestamp", sa.DateTime(timezone=True), nullable=False),
        sa.Column("value", sa.Float(), nullable=False),
    )
    op.create_index("ix_kpi_data_points_kpi_definition_id", "kpi_data_points", ["kpi_definition_id"], if_not_exists=True)
    op.create_index("ix_kpi_data_points_timestamp", "kpi_data_points", ["timestamp"], if_not_exists=True)


def downgrade() -> None:
    op.drop_table("kpi_data_points")
    op.drop_table("kpi_definitions")
