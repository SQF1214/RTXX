"""Add persistent PCVC products, characteristics, standards, and measurements.

Revision ID: 0053_process_control_data
Revises: 0052_remove_legacy_ui_data
Create Date: 2026-07-29
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0053_process_control_data"
down_revision = "0052_remove_legacy_ui_data"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_products",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.Column("product_code", sa.String(length=64), nullable=False),
        sa.Column("recipe_name", sa.String(length=120), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.UniqueConstraint("machine_id", "product_code", name="uq_machine_products_machine_code"),
    )
    op.create_index("ix_machine_products_machine_id", "machine_products", ["machine_id"])

    op.create_table(
        "process_characteristics",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_product_id", sa.Integer(), nullable=False),
        sa.Column("code", sa.String(length=80), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("unit", sa.String(length=32), nullable=False, server_default=""),
        sa.Column("display_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["machine_product_id"], ["machine_products.id"], ondelete="CASCADE"),
        sa.UniqueConstraint(
            "machine_product_id", "code", name="uq_process_characteristics_product_code"
        ),
    )
    op.create_index(
        "ix_process_characteristics_machine_product_id",
        "process_characteristics",
        ["machine_product_id"],
    )

    op.create_table(
        "characteristic_standard_versions",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("characteristic_id", sa.Integer(), nullable=False),
        sa.Column("target_value", sa.Float(), nullable=False),
        sa.Column("effective_from", sa.DateTime(timezone=True), nullable=False),
        sa.Column("effective_to", sa.DateTime(timezone=True), nullable=True),
        sa.Column("source", sa.String(length=32), nullable=False, server_default="manual"),
        sa.Column("source_recipe_name", sa.String(length=120), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["characteristic_id"], ["process_characteristics.id"], ondelete="CASCADE"),
        sa.UniqueConstraint(
            "characteristic_id",
            "effective_from",
            name="uq_characteristic_standard_effective_from",
        ),
    )
    op.create_index(
        "ix_characteristic_standard_versions_characteristic_id",
        "characteristic_standard_versions",
        ["characteristic_id"],
    )

    op.create_table(
        "characteristic_measurements",
        sa.Column("id", sa.BigInteger(), primary_key=True, autoincrement=True),
        sa.Column("characteristic_id", sa.Integer(), nullable=False),
        sa.Column("standard_version_id", sa.Integer(), nullable=True),
        sa.Column("measured_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("value", sa.Float(), nullable=False),
        sa.Column("run_num", sa.String(length=40), nullable=True),
        sa.Column("line_in_prod", sa.Integer(), nullable=True),
        sa.Column("recipe_name", sa.String(length=120), nullable=True),
        sa.Column("imported_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["characteristic_id"], ["process_characteristics.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(
            ["standard_version_id"], ["characteristic_standard_versions.id"], ondelete="SET NULL"
        ),
    )
    op.create_index(
        "ix_characteristic_measurements_standard_version_id",
        "characteristic_measurements",
        ["standard_version_id"],
    )
    op.create_index(
        "ix_characteristic_measurements_characteristic_time",
        "characteristic_measurements",
        ["characteristic_id", "measured_at"],
    )


def downgrade() -> None:
    op.drop_table("characteristic_measurements")
    op.drop_table("characteristic_standard_versions")
    op.drop_table("process_characteristics")
    op.drop_table("machine_products")
