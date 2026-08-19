"""Remove the retired PCVC/SPC process-control data model.

Revision ID: 0060_remove_pcvc
Revises: 0059_spc_capability_alarms
Create Date: 2026-08-12
"""

from __future__ import annotations

from alembic import op


revision = "0060_remove_pcvc"
down_revision = "0059_spc_capability_alarms"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.drop_table("run_alarm_factor_actions")
    op.drop_table("production_run_pass_rate_alarms")
    op.drop_table("characteristic_measurements")
    op.drop_table("production_runs")
    op.drop_table("process_characteristics")
    op.drop_table("machine_pass_rate_alarm_thresholds")
    op.drop_table("machine_characteristic_tolerances")
    op.drop_table("product_recipes")
    op.drop_table("machine_products")


def downgrade() -> None:
    raise RuntimeError(
        "0060_remove_pcvc is intentionally irreversible; restore a pre-migration "
        "database backup to recover the retired PCVC/SPC model."
    )
