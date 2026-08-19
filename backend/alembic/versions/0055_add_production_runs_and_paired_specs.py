"""Store production runs and pair each actual value with its spec.

Revision ID: 0055_run_paired_specs
Revises: 0054_product_recipe_scope
Create Date: 2026-07-29
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0055_run_paired_specs"
down_revision = "0054_product_recipe_scope"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # EXT03 measurements are reproducible from the controlled workbook and are
    # re-imported after replacing standard master versions with paired specs.
    op.drop_table("characteristic_measurements")
    op.drop_table("characteristic_standard_versions")

    op.create_table(
        "production_runs",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("product_recipe_id", sa.Integer(), nullable=False),
        sa.Column("run_number", sa.String(length=40), nullable=False),
        sa.Column("line_in_prod", sa.Integer(), nullable=False),
        sa.Column("started_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("ended_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["product_recipe_id"], ["product_recipes.id"], ondelete="CASCADE"),
        sa.UniqueConstraint(
            "product_recipe_id",
            "run_number",
            "line_in_prod",
            name="uq_production_runs_recipe_run_line",
        ),
    )
    op.create_index(
        "ix_production_runs_product_recipe_id", "production_runs", ["product_recipe_id"]
    )

    op.create_table(
        "characteristic_measurements",
        sa.Column("id", sa.BigInteger(), primary_key=True, autoincrement=True),
        sa.Column("characteristic_id", sa.Integer(), nullable=False),
        sa.Column("production_run_id", sa.Integer(), nullable=False),
        sa.Column("measured_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("value", sa.Float(), nullable=False),
        sa.Column("spec_value", sa.Float(), nullable=False),
        sa.Column("imported_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["characteristic_id"], ["process_characteristics.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["production_run_id"], ["production_runs.id"], ondelete="CASCADE"),
    )
    op.create_index(
        "ix_characteristic_measurements_production_run_id",
        "characteristic_measurements",
        ["production_run_id"],
    )
    op.create_index(
        "ix_characteristic_measurements_characteristic_time",
        "characteristic_measurements",
        ["characteristic_id", "measured_at"],
    )


def downgrade() -> None:
    op.drop_table("characteristic_measurements")
    op.drop_table("production_runs")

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
