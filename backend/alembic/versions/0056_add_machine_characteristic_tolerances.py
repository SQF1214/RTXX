"""Add machine-level Actual versus Spec tolerance settings.

Revision ID: 0056_machine_tolerances
Revises: 0055_run_paired_specs
Create Date: 2026-07-30
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0056_machine_tolerances"
down_revision = "0055_run_paired_specs"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_characteristic_tolerances",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.Column("characteristic_code", sa.String(length=80), nullable=False),
        sa.Column("tolerance_mode", sa.String(length=20), nullable=False),
        sa.Column("tolerance_value", sa.Float(), nullable=False),
        sa.Column("updated_by_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.CheckConstraint(
            "tolerance_mode IN ('percentage', 'absolute')",
            name="ck_machine_characteristic_tolerances_mode",
        ),
        sa.CheckConstraint(
            "tolerance_value > 0",
            name="ck_machine_characteristic_tolerances_positive",
        ),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["updated_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.UniqueConstraint(
            "machine_id",
            "characteristic_code",
            name="uq_machine_characteristic_tolerances_machine_code",
        ),
    )
    op.create_index(
        "ix_machine_characteristic_tolerances_machine_id",
        "machine_characteristic_tolerances",
        ["machine_id"],
    )


def downgrade() -> None:
    op.drop_table("machine_characteristic_tolerances")
