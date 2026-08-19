"""Add KPI zero_handling setting for chart/aggregation behavior.

Revision ID: 0049_add_kpi_zero_handling
Revises: 0048_whywhy_cm_reevaluation
Create Date: 2026-07-15
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0049_add_kpi_zero_handling"
down_revision = "0048_whywhy_cm_reevaluation"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "kpi_definitions",
        sa.Column("zero_handling", sa.String(length=16), nullable=False, server_default="exclude_zero"),
    )
    op.create_check_constraint(
        "ck_kpi_definitions_zero_handling",
        "kpi_definitions",
        "zero_handling IN ('include_zero','exclude_zero')",
    )


def downgrade() -> None:
    op.drop_constraint("ck_kpi_definitions_zero_handling", "kpi_definitions", type_="check")
    op.drop_column("kpi_definitions", "zero_handling")
