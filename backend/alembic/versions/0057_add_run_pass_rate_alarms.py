"""Add run-end pass-rate alarm configuration and events.

Revision ID: 0057_run_pass_rate_alarms
Revises: 0056_machine_tolerances
Create Date: 2026-07-30
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0057_run_pass_rate_alarms"
down_revision = "0056_machine_tolerances"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_pass_rate_alarm_thresholds",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.Column("characteristic_code", sa.String(length=80), nullable=False),
        sa.Column(
            "pass_rate_threshold",
            sa.Float(),
            nullable=False,
            server_default="0.8",
        ),
        sa.Column("updated_by_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.CheckConstraint(
            "pass_rate_threshold >= 0 AND pass_rate_threshold <= 1",
            name="ck_machine_pass_rate_alarm_thresholds_range",
        ),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["updated_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.UniqueConstraint(
            "machine_id",
            "characteristic_code",
            name="uq_machine_pass_rate_alarm_thresholds_machine_code",
        ),
    )
    op.create_index(
        "ix_machine_pass_rate_alarm_thresholds_machine_id",
        "machine_pass_rate_alarm_thresholds",
        ["machine_id"],
    )
    op.execute(
        """
        INSERT INTO machine_pass_rate_alarm_thresholds
            (machine_id, characteristic_code, pass_rate_threshold)
        SELECT DISTINCT p.machine_id, c.code, 0.8
        FROM process_characteristics c
        JOIN product_recipes r ON r.id = c.product_recipe_id
        JOIN machine_products p ON p.id = r.machine_product_id
        ON CONFLICT (machine_id, characteristic_code) DO NOTHING
        """
    )

    op.create_table(
        "production_run_pass_rate_alarms",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("production_run_id", sa.Integer(), nullable=False),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.Column("product_recipe_id", sa.Integer(), nullable=False),
        sa.Column("run_number", sa.String(length=40), nullable=False),
        sa.Column("line_in_prod", sa.Integer(), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="open"),
        sa.Column("worst_pass_rate", sa.Float(), nullable=False),
        sa.Column("failing_factor_count", sa.Integer(), nullable=False),
        sa.Column("failing_factors", sa.JSON(), nullable=False),
        sa.Column("triggered_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.CheckConstraint(
            "status IN ('open','acknowledged','closed')",
            name="ck_production_run_pass_rate_alarms_status",
        ),
        sa.ForeignKeyConstraint(["production_run_id"], ["production_runs.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["product_recipe_id"], ["product_recipes.id"], ondelete="CASCADE"),
        sa.UniqueConstraint(
            "production_run_id",
            name="uq_production_run_pass_rate_alarms_run",
        ),
    )
    op.create_index(
        "ix_production_run_pass_rate_alarms_production_run_id",
        "production_run_pass_rate_alarms",
        ["production_run_id"],
    )
    op.create_index(
        "ix_production_run_pass_rate_alarms_machine_id",
        "production_run_pass_rate_alarms",
        ["machine_id"],
    )
    op.create_index(
        "ix_production_run_pass_rate_alarms_triggered_at",
        "production_run_pass_rate_alarms",
        ["triggered_at"],
    )


def downgrade() -> None:
    op.drop_table("production_run_pass_rate_alarms")
    op.drop_table("machine_pass_rate_alarm_thresholds")
