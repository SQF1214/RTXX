"""Assign Alarm handling to a confirmed Shift Worker.

Revision ID: 0073_alarm_handling_person
Revises: 0072_current_team_members
Create Date: 2026-08-15
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0073_alarm_handling_person"
down_revision = "0072_current_team_members"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "alarm_events",
        sa.Column("handling_person_id", sa.Integer(), nullable=True),
    )
    op.create_index(
        "ix_alarm_events_handling_person_id",
        "alarm_events",
        ["handling_person_id"],
    )
    op.create_foreign_key(
        "fk_alarm_events_handling_person_id",
        "alarm_events",
        "shift_workers",
        ["handling_person_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.execute("UPDATE alarm_events SET assigned_user_id = NULL")


def downgrade() -> None:
    op.drop_constraint(
        "fk_alarm_events_handling_person_id",
        "alarm_events",
        type_="foreignkey",
    )
    op.drop_index(
        "ix_alarm_events_handling_person_id",
        table_name="alarm_events",
    )
    op.drop_column("alarm_events", "handling_person_id")
