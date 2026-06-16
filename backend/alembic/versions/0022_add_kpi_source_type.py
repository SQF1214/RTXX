"""add source_type / is_simulated / data_hub_topic to simulator KPI definitions

Revision ID: 0022_add_kpi_source_type
Revises: 0021_add_alarm_thresholds
Create Date: 2026-06-13 00:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0022_add_kpi_source_type"
down_revision = "0021_add_alarm_thresholds"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "kpi_definitions",
        sa.Column("source_type", sa.String(length=16), nullable=False, server_default="automatic"),
    )
    op.add_column(
        "kpi_definitions",
        sa.Column("is_simulated", sa.Boolean(), nullable=False, server_default=sa.text("true")),
    )
    op.add_column(
        "kpi_definitions",
        sa.Column("data_hub_topic", sa.String(length=255), nullable=True),
    )
    op.create_check_constraint(
        "ck_kpi_definitions_source_type",
        "kpi_definitions",
        "source_type IN ('automatic','manual')",
    )


def downgrade() -> None:
    op.drop_constraint("ck_kpi_definitions_source_type", "kpi_definitions", type_="check")
    op.drop_column("kpi_definitions", "data_hub_topic")
    op.drop_column("kpi_definitions", "is_simulated")
    op.drop_column("kpi_definitions", "source_type")
