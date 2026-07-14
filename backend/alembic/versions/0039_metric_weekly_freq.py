"""allow 'week' input frequency on kpi_metrics

Revision ID: 0039_metric_weekly_freq
Revises: 0038_add_kpi_metrics
Create Date: 2026-07-07
"""

from __future__ import annotations

from alembic import op


revision = "0039_metric_weekly_freq"
down_revision = "0038_add_kpi_metrics"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.drop_constraint("ck_kpi_metrics_input_frequency", "kpi_metrics", type_="check")
    op.create_check_constraint(
        "ck_kpi_metrics_input_frequency",
        "kpi_metrics",
        "input_frequency IN ('shift','day','week','month')",
    )


def downgrade() -> None:
    op.drop_constraint("ck_kpi_metrics_input_frequency", "kpi_metrics", type_="check")
    op.create_check_constraint(
        "ck_kpi_metrics_input_frequency",
        "kpi_metrics",
        "input_frequency IN ('shift','day','month')",
    )
