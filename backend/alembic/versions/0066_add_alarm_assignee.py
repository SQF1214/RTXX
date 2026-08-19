"""Add alarm assignee.

Revision ID: 0066_alarm_assignee
Revises: 0065_alarm_recovery_close
Create Date: 2026-08-13
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0066_alarm_assignee"
down_revision = "0065_alarm_recovery_close"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "alarm_events",
        sa.Column("assigned_user_id", sa.Integer(), nullable=True),
    )
    op.create_foreign_key(
        "fk_alarm_events_assigned_user",
        "alarm_events",
        "users",
        ["assigned_user_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_index(
        "ix_alarm_events_assigned_user_id",
        "alarm_events",
        ["assigned_user_id"],
    )


def downgrade() -> None:
    op.drop_index("ix_alarm_events_assigned_user_id", table_name="alarm_events")
    op.drop_constraint(
        "fk_alarm_events_assigned_user",
        "alarm_events",
        type_="foreignkey",
    )
    op.drop_column("alarm_events", "assigned_user_id")
