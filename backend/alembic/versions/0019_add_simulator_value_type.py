"""add value_type to simulator KPI definitions

Revision ID: 0019_add_simulator_value_type
Revises: 0018_align_plant_kpi_categories
Create Date: 2026-06-11 00:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0019_add_simulator_value_type"
down_revision = "0018_align_plant_kpi_categories"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "kpi_definitions",
        sa.Column("value_type", sa.String(length=16), nullable=False, server_default="decimal"),
    )
    op.create_check_constraint(
        "ck_kpi_definitions_value_type",
        "kpi_definitions",
        "value_type IN ('decimal','integer')",
    )


def downgrade() -> None:
    op.drop_constraint("ck_kpi_definitions_value_type", "kpi_definitions", type_="check")
    op.drop_column("kpi_definitions", "value_type")