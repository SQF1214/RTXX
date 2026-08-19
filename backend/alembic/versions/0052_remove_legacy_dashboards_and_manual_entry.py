"""Remove legacy dashboard V2 and manual-entry storage.

Revision ID: 0052_remove_legacy_ui_data
Revises: 0051_minor_stop_records
Create Date: 2026-07-29
"""

from __future__ import annotations

from alembic import op


revision = "0052_remove_legacy_ui_data"
down_revision = "0051_minor_stop_records"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # These tables belong exclusively to the retired KPI Record, Form Center,
    # minor-stop form, and Dashboard V2 modules. Shared SPC-ready KPI storage
    # (kpi_definitions and kpi_data_points) is intentionally retained.
    for table_name in (
        "plant_kpi_daily_values",
        "mu_kpi_daily_values",
        "hpt_kpi_daily_values",
        "mu_hpt_kpi_daily_values",
        "plant_kpi_records",
        "mu_kpi_records",
        "hpt_kpi_records",
        "mu_hpt_kpi_records",
        "minor_stop_records",
        "form_categories",
        "production_review_reports",
    ):
        op.execute(f'DROP TABLE IF EXISTS "{table_name}" CASCADE')


def downgrade() -> None:
    # The migration intentionally deletes user-entered records. Recreating empty
    # legacy tables would not restore that data or the removed application code.
    pass
