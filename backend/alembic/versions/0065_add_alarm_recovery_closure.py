"""Add To Be Closed alarm state and closure cause.

Revision ID: 0065_alarm_recovery_close
Revises: 0064_sensor_alarm_rules
Create Date: 2026-08-12
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0065_alarm_recovery_close"
down_revision = "0064_sensor_alarm_rules"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.drop_constraint("ck_alarm_events_status", "alarm_events", type_="check")
    op.create_check_constraint(
        "ck_alarm_events_status",
        "alarm_events",
        "status IN ('open','acknowledged','to_be_closed','closed')",
    )
    op.add_column(
        "alarm_events",
        sa.Column("closure_cause", sa.String(length=2000), nullable=True),
    )
    op.execute(
        "UPDATE alarm_events SET status = 'to_be_closed' "
        "WHERE recovered_at IS NOT NULL AND status IN ('open', 'acknowledged')"
    )


def downgrade() -> None:
    op.execute(
        "UPDATE alarm_events SET status = 'acknowledged' "
        "WHERE status = 'to_be_closed'"
    )
    op.drop_column("alarm_events", "closure_cause")
    op.drop_constraint("ck_alarm_events_status", "alarm_events", type_="check")
    op.create_check_constraint(
        "ck_alarm_events_status",
        "alarm_events",
        "status IN ('open','acknowledged','closed')",
    )
