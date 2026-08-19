"""Add minor_stop_records event-log form table.

Revision ID: 0051_minor_stop_records
Revises: 0050_production_reviews
Create Date: 2026-07-19
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0051_minor_stop_records"
down_revision = "0050_production_reviews"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "minor_stop_records",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("plant_id", sa.Integer(), nullable=False),
        sa.Column("machine_id", sa.Integer(), nullable=True),
        sa.Column("machine_label", sa.String(length=64), nullable=False, server_default=""),
        sa.Column("year", sa.Integer(), nullable=False),
        sa.Column("month", sa.Integer(), nullable=False),
        sa.Column("day", sa.Integer(), nullable=False),
        sa.Column("shift", sa.String(length=32), nullable=False, server_default=""),
        sa.Column("team", sa.String(length=16), nullable=False, server_default=""),
        sa.Column("operator_name", sa.String(length=64), nullable=False, server_default=""),
        sa.Column("loss_category", sa.String(length=32), nullable=False, server_default=""),
        sa.Column("stop_type", sa.String(length=32), nullable=False, server_default="小停机"),
        sa.Column("stop_classification", sa.String(length=64), nullable=False, server_default=""),
        sa.Column("functional_location", sa.String(length=64), nullable=False, server_default=""),
        sa.Column("fault_part", sa.String(length=64), nullable=False, server_default=""),
        sa.Column("fault_description", sa.String(length=500), nullable=False, server_default=""),
        sa.Column("owner", sa.String(length=32), nullable=False, server_default=""),
        sa.Column("duration_min", sa.Float(), nullable=True),
        sa.Column("direct_cause", sa.String(length=500), nullable=False, server_default=""),
        sa.Column("temp_action", sa.String(length=500), nullable=False, server_default=""),
        sa.Column("pillar", sa.String(length=32), nullable=False, server_default=""),
        sa.Column("trigger_whywhy", sa.String(length=16), nullable=False, server_default=""),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["plant_id"], ["plants.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="SET NULL"),
    )
    op.create_index("ix_minor_stop_records_plant_id", "minor_stop_records", ["plant_id"])
    op.create_index("ix_minor_stop_records_machine_id", "minor_stop_records", ["machine_id"])
    op.create_index("ix_minor_stop_records_year", "minor_stop_records", ["year"])
    op.create_index("ix_minor_stop_records_month", "minor_stop_records", ["month"])


def downgrade() -> None:
    op.drop_index("ix_minor_stop_records_month", table_name="minor_stop_records")
    op.drop_index("ix_minor_stop_records_year", table_name="minor_stop_records")
    op.drop_index("ix_minor_stop_records_machine_id", table_name="minor_stop_records")
    op.drop_index("ix_minor_stop_records_plant_id", table_name="minor_stop_records")
    op.drop_table("minor_stop_records")
