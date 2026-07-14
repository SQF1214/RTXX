"""add multi-level (warn/crit) threshold columns for manual data points

Revision ID: 0031_add_manual_multi_thresholds
Revises: 0030_add_whywhy_node_code
Create Date: 2026-07-01 10:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0031_add_manual_multi_thresholds"
down_revision = "0030_add_whywhy_node_code"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("kpi_alarm_thresholds", sa.Column("warn_low", sa.Float(), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("warn_high", sa.Float(), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("crit_low", sa.Float(), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("crit_high", sa.Float(), nullable=True))


def downgrade() -> None:
    op.drop_column("kpi_alarm_thresholds", "crit_high")
    op.drop_column("kpi_alarm_thresholds", "crit_low")
    op.drop_column("kpi_alarm_thresholds", "warn_high")
    op.drop_column("kpi_alarm_thresholds", "warn_low")
