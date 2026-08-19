"""Add persisted alarm handling form.

Revision ID: 0067_alarm_handling_form
Revises: 0066_alarm_assignee
Create Date: 2026-08-13
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op
from sqlalchemy.dialects import postgresql


revision = "0067_alarm_handling_form"
down_revision = "0066_alarm_assignee"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "alarm_events",
        sa.Column(
            "checklist_data",
            postgresql.JSONB(astext_type=sa.Text()),
            server_default=sa.text("'{}'::jsonb"),
            nullable=False,
        ),
    )
    op.add_column(
        "alarm_events",
        sa.Column("handling_description", sa.Text(), nullable=True),
    )
    op.add_column(
        "alarm_events",
        sa.Column("root_cause", sa.String(length=2000), nullable=True),
    )


def downgrade() -> None:
    op.drop_column("alarm_events", "root_cause")
    op.drop_column("alarm_events", "handling_description")
    op.drop_column("alarm_events", "checklist_data")
