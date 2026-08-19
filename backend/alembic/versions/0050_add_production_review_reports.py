"""Add production_review_reports for Dashboard V2 investigation reports.

Revision ID: 0050_add_production_review_reports
Revises: 0049_add_kpi_zero_handling
Create Date: 2026-07-16
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0050_production_reviews"
down_revision = "0049_add_kpi_zero_handling"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "production_review_reports",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("plant_id", sa.Integer(), nullable=False),
        sa.Column("kpi_definition_id", sa.Integer(), nullable=True),
        sa.Column("kpi_name", sa.String(length=200), nullable=True),
        sa.Column("title", sa.String(length=200), nullable=False, server_default=""),
        sa.Column("problem_description", sa.String(length=2000), nullable=False, server_default=""),
        sa.Column("responsible_person", sa.String(length=120), nullable=False, server_default=""),
        sa.Column("target_date", sa.DateTime(timezone=True), nullable=True),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="open"),
        sa.Column("outcome", sa.String(length=2000), nullable=False, server_default=""),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("closed_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.CheckConstraint("status IN ('open','closed')", name="ck_production_review_reports_status"),
        sa.ForeignKeyConstraint(["plant_id"], ["plants.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["kpi_definition_id"], ["kpi_definitions.id"], ondelete="SET NULL"),
    )
    op.create_index(
        "ix_production_review_reports_plant_id", "production_review_reports", ["plant_id"]
    )
    op.create_index(
        "ix_production_review_reports_kpi_definition_id",
        "production_review_reports",
        ["kpi_definition_id"],
    )


def downgrade() -> None:
    op.drop_index("ix_production_review_reports_kpi_definition_id", table_name="production_review_reports")
    op.drop_index("ix_production_review_reports_plant_id", table_name="production_review_reports")
    op.drop_table("production_review_reports")
