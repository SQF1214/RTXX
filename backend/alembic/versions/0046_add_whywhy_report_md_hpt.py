"""add md_hpt_id (HPT-level analysis target) to whywhy_reports

A Why-Why report's "analysis target" can now be either a specific master-data
machine (``md_machine_id``) or the whole HPT (``md_hpt_id``). HPT-level reports
surface their countermeasures in the KPI-vs-countermeasure analysis of every
machine KPI under that HPT.

Revision ID: 0046_add_whywhy_report_md_hpt
Revises: 0045_remove_kpi_metrics
Create Date: 2026-07-11
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0046_add_whywhy_report_md_hpt"
down_revision = "0045_remove_kpi_metrics"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("whywhy_reports", sa.Column("md_hpt_id", sa.Integer(), nullable=True))
    op.create_index("ix_whywhy_reports_md_hpt_id", "whywhy_reports", ["md_hpt_id"])
    op.create_foreign_key(
        "fk_whywhy_reports_md_hpt_id",
        "whywhy_reports",
        "high_performance_teams",
        ["md_hpt_id"],
        ["id"],
        ondelete="SET NULL",
    )


def downgrade() -> None:
    op.drop_constraint("fk_whywhy_reports_md_hpt_id", "whywhy_reports", type_="foreignkey")
    op.drop_index("ix_whywhy_reports_md_hpt_id", table_name="whywhy_reports")
    op.drop_column("whywhy_reports", "md_hpt_id")
