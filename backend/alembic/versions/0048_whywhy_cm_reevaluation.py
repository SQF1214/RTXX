"""Why-Why: CM effectiveness re-evaluation (higher_better, eval config, reeval flag)

- ``kpi_definitions.higher_better`` (bool, default true) \u2014 desired KPI direction,
  used to judge whether a countermeasure's before/after effect is positive.
- ``whywhy_reports.reeval_confirmed_at`` \u2014 set when a "need re-evaluation" report
  is manually reviewed and closed (no approval).
- ``whywhy_eval_config`` \u2014 singleton config (window_days, deadband_pct) for the
  before/after effectiveness computation, editable in Data Connection.

Revision ID: 0048_whywhy_cm_reevaluation
Revises: 0047_whywhy_multi_machine_cm_kpi
Create Date: 2026-07-13
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0048_whywhy_cm_reevaluation"
down_revision = "0047_whywhy_multi_machine_cm_kpi"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "kpi_definitions",
        sa.Column("higher_better", sa.Boolean(), nullable=False, server_default="true"),
    )
    op.add_column(
        "whywhy_reports",
        sa.Column("reeval_confirmed_at", sa.DateTime(timezone=True), nullable=True),
    )
    op.create_table(
        "whywhy_eval_config",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("window_days", sa.Integer(), nullable=False, server_default="30"),
        sa.Column("deadband_pct", sa.Float(), nullable=False, server_default="2.0"),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.execute(
        "INSERT INTO whywhy_eval_config (id, window_days, deadband_pct) VALUES (1, 30, 2.0)"
    )


def downgrade() -> None:
    op.drop_table("whywhy_eval_config")
    op.drop_column("whywhy_reports", "reeval_confirmed_at")
    op.drop_column("kpi_definitions", "higher_better")
