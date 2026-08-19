"""Add SPC and capability alarm thresholds.

Revision ID: 0059_spc_capability_alarms
Revises: 0058_run_alarm_actions
Create Date: 2026-08-03
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0059_spc_capability_alarms"
down_revision = "0058_run_alarm_actions"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "machine_pass_rate_alarm_thresholds",
        sa.Column(
            "spc_ooc_rate_threshold",
            sa.Float(),
            nullable=False,
            server_default="0.01",
        ),
    )
    op.add_column(
        "machine_pass_rate_alarm_thresholds",
        sa.Column(
            "cpk_min_threshold",
            sa.Float(),
            nullable=False,
            server_default="1.33",
        ),
    )
    op.add_column(
        "machine_pass_rate_alarm_thresholds",
        sa.Column(
            "ppk_min_threshold",
            sa.Float(),
            nullable=False,
            server_default="1.33",
        ),
    )
    op.create_check_constraint(
        "ck_machine_spc_ooc_alarm_thresholds_range",
        "machine_pass_rate_alarm_thresholds",
        "spc_ooc_rate_threshold >= 0 AND spc_ooc_rate_threshold <= 1",
    )
    op.create_check_constraint(
        "ck_machine_capability_alarm_thresholds_positive",
        "machine_pass_rate_alarm_thresholds",
        "cpk_min_threshold > 0 AND ppk_min_threshold > 0",
    )


def downgrade() -> None:
    op.drop_constraint(
        "ck_machine_capability_alarm_thresholds_positive",
        "machine_pass_rate_alarm_thresholds",
        type_="check",
    )
    op.drop_constraint(
        "ck_machine_spc_ooc_alarm_thresholds_range",
        "machine_pass_rate_alarm_thresholds",
        type_="check",
    )
    op.drop_column("machine_pass_rate_alarm_thresholds", "ppk_min_threshold")
    op.drop_column("machine_pass_rate_alarm_thresholds", "cpk_min_threshold")
    op.drop_column("machine_pass_rate_alarm_thresholds", "spc_ooc_rate_threshold")
