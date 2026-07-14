"""unify alarm thresholds to two-level (yellow/red) + alarm severity

Drops the single-band ``low_value`` / ``high_value`` from ``kpi_alarm_thresholds``
so every data point (manual and automatic) uses the two-level ``warn_*`` (yellow) /
``crit_*`` (red) limits, and clears any threshold rows that only carried the old
single-band values. Adds a ``severity`` column to ``alarm_events`` (warning / critical).

Revision ID: 0042_two_level_alarms
Revises: 0041_kpi_explicit_sources
Create Date: 2026-07-08
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0042_two_level_alarms"
down_revision = "0041_kpi_explicit_sources"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Clear thresholds that only carried the deprecated single-band limits.
    op.execute(
        "DELETE FROM kpi_alarm_thresholds "
        "WHERE warn_low IS NULL AND warn_high IS NULL "
        "AND crit_low IS NULL AND crit_high IS NULL"
    )
    op.drop_column("kpi_alarm_thresholds", "low_value")
    op.drop_column("kpi_alarm_thresholds", "high_value")

    op.add_column(
        "alarm_events",
        sa.Column("severity", sa.String(length=8), nullable=False, server_default="critical"),
    )
    op.create_check_constraint(
        "ck_alarm_events_severity", "alarm_events", "severity IN ('warning','critical')"
    )


def downgrade() -> None:
    op.drop_constraint("ck_alarm_events_severity", "alarm_events", type_="check")
    op.drop_column("alarm_events", "severity")
    op.add_column("kpi_alarm_thresholds", sa.Column("high_value", sa.Float(), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("low_value", sa.Float(), nullable=True))
