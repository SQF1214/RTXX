"""Add persisted current Team selection per Machine.

Revision ID: 0071_machine_current_team
Revises: 0070_team_shift
Create Date: 2026-08-15
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0071_machine_current_team"
down_revision = "0070_team_shift"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_current_teams",
        sa.Column(
            "machine_id",
            sa.Integer(),
            sa.ForeignKey("machines.id", ondelete="CASCADE"),
            primary_key=True,
        ),
        sa.Column("team_code", sa.String(length=1), nullable=False),
        sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id")),
        sa.Column(
            "created_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
        sa.CheckConstraint(
            "team_code IN ('A','B','C','D')",
            name="ck_machine_current_teams_code",
        ),
    )


def downgrade() -> None:
    op.drop_table("machine_current_teams")
