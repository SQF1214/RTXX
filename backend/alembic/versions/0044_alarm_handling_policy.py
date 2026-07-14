"""alarm handling policy (per-severity required action + point-count escalation)

Adds a handling-workflow policy to ``kpi_alarm_thresholds``: a required resolution
action per severity (``red_action`` / ``yellow_action`` = ack_close / investigation
/ why_why) plus an optional point-count escalation per severity (within the last
``*_escalation_window`` data points, if ``*_escalation_count`` reached that band the
alarm escalates to ``*_escalation_action``). Also stores the derived
``required_action`` on each ``alarm_events`` row so Close Loop can replace the
generic Resolve menu with the single required workflow button.

Revision ID: 0044_alarm_handling_policy
Revises: 0043_link_alarm_whywhy_report
Create Date: 2026-07-08
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0044_alarm_handling_policy"
down_revision = "0043_link_alarm_whywhy_report"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "kpi_alarm_thresholds",
        sa.Column("red_action", sa.String(length=16), nullable=False, server_default="why_why"),
    )
    op.add_column(
        "kpi_alarm_thresholds",
        sa.Column("yellow_action", sa.String(length=16), nullable=False, server_default="ack_close"),
    )
    op.add_column("kpi_alarm_thresholds", sa.Column("red_escalation_action", sa.String(length=16), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("red_escalation_window", sa.Integer(), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("red_escalation_count", sa.Integer(), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("yellow_escalation_action", sa.String(length=16), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("yellow_escalation_window", sa.Integer(), nullable=True))
    op.add_column("kpi_alarm_thresholds", sa.Column("yellow_escalation_count", sa.Integer(), nullable=True))

    op.add_column("alarm_events", sa.Column("required_action", sa.String(length=16), nullable=True))


def downgrade() -> None:
    op.drop_column("alarm_events", "required_action")
    op.drop_column("kpi_alarm_thresholds", "yellow_escalation_count")
    op.drop_column("kpi_alarm_thresholds", "yellow_escalation_window")
    op.drop_column("kpi_alarm_thresholds", "yellow_escalation_action")
    op.drop_column("kpi_alarm_thresholds", "red_escalation_count")
    op.drop_column("kpi_alarm_thresholds", "red_escalation_window")
    op.drop_column("kpi_alarm_thresholds", "red_escalation_action")
    op.drop_column("kpi_alarm_thresholds", "yellow_action")
    op.drop_column("kpi_alarm_thresholds", "red_action")
