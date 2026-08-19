"""Add per-Factor actions for Production Run alarms.

Revision ID: 0058_run_alarm_actions
Revises: 0057_run_pass_rate_alarms
Create Date: 2026-07-31
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0058_run_alarm_actions"
down_revision = "0057_run_pass_rate_alarms"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "run_alarm_factor_actions",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("alarm_id", sa.Integer(), nullable=False),
        sa.Column("characteristic_code", sa.String(length=80), nullable=False),
        sa.Column("characteristic_name", sa.String(length=160), nullable=False),
        sa.Column("action_text", sa.String(length=2000), nullable=False),
        sa.Column("responsible_person", sa.String(length=120), nullable=False),
        sa.Column("target_date", sa.DateTime(timezone=True), nullable=False),
        sa.Column("conclusion", sa.String(length=2000), nullable=True),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="in_progress"),
        sa.Column("created_by_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("closed_at", sa.DateTime(timezone=True), nullable=True),
        sa.CheckConstraint(
            "status IN ('in_progress','closed')",
            name="ck_run_alarm_factor_actions_status",
        ),
        sa.ForeignKeyConstraint(
            ["alarm_id"],
            ["production_run_pass_rate_alarms.id"],
            ondelete="CASCADE",
        ),
        sa.ForeignKeyConstraint(["created_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.UniqueConstraint(
            "alarm_id",
            "characteristic_code",
            name="uq_run_alarm_factor_actions_alarm_code",
        ),
    )
    op.create_index(
        "ix_run_alarm_factor_actions_alarm_id",
        "run_alarm_factor_actions",
        ["alarm_id"],
    )


def downgrade() -> None:
    op.drop_table("run_alarm_factor_actions")
