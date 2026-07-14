"""link alarm events to standalone Why-Why reports

Adds a nullable ``whywhy_report_id`` FK on ``alarm_events`` so an alarm can be
resolved by a standalone Why-Why Report (Close Loop → Why-Why workspace), and
extends the ``resolution_type`` check constraint with the ``whywhy_report`` value
used for that flow. The alarm auto-closes only once the linked report is
completed (approved with every countermeasure task verified).

Revision ID: 0043_link_alarm_whywhy_report
Revises: 0042_two_level_alarms
Create Date: 2026-07-08
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0043_link_alarm_whywhy_report"
down_revision = "0042_two_level_alarms"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "alarm_events",
        sa.Column("whywhy_report_id", sa.Integer(), nullable=True),
    )
    op.create_index(
        "ix_alarm_events_whywhy_report_id", "alarm_events", ["whywhy_report_id"]
    )
    op.create_foreign_key(
        "fk_alarm_events_whywhy_report_id",
        "alarm_events",
        "whywhy_reports",
        ["whywhy_report_id"],
        ["id"],
        ondelete="SET NULL",
    )

    op.drop_constraint("ck_alarm_events_resolution_type", "alarm_events", type_="check")
    op.create_check_constraint(
        "ck_alarm_events_resolution_type",
        "alarm_events",
        "resolution_type IS NULL OR resolution_type IN "
        "('quick_close','investigation','why_why','whywhy_report')",
    )


def downgrade() -> None:
    op.execute(
        "UPDATE alarm_events SET resolution_type = NULL "
        "WHERE resolution_type = 'whywhy_report'"
    )
    op.drop_constraint("ck_alarm_events_resolution_type", "alarm_events", type_="check")
    op.create_check_constraint(
        "ck_alarm_events_resolution_type",
        "alarm_events",
        "resolution_type IS NULL OR resolution_type IN "
        "('quick_close','investigation','why_why')",
    )

    op.drop_constraint("fk_alarm_events_whywhy_report_id", "alarm_events", type_="foreignkey")
    op.drop_index("ix_alarm_events_whywhy_report_id", table_name="alarm_events")
    op.drop_column("alarm_events", "whywhy_report_id")
