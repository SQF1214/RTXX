"""Add confirmed members to the current Machine Team.

Revision ID: 0072_current_team_members
Revises: 0071_machine_current_team
Create Date: 2026-08-15
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0072_current_team_members"
down_revision = "0071_machine_current_team"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_current_team_members",
        sa.Column(
            "machine_id",
            sa.Integer(),
            sa.ForeignKey("machine_current_teams.machine_id", ondelete="CASCADE"),
            primary_key=True,
        ),
        sa.Column(
            "worker_id",
            sa.Integer(),
            sa.ForeignKey("shift_workers.id", ondelete="CASCADE"),
            primary_key=True,
        ),
    )


def downgrade() -> None:
    op.drop_table("machine_current_team_members")
