"""add KPI metric master data + kpi_definitions metric linkage

Adds the ``kpi_metrics`` / ``kpi_metric_members`` tables and links materialized
instances via ``kpi_definitions.metric_id`` + ``computation_kind``. Also extends
the source_type check to allow 'computed' (roll-up / formula instances).

Revision ID: 0038_add_kpi_metrics
Revises: 0037_remove_manual_forms
Create Date: 2026-07-06
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0038_add_kpi_metrics"
down_revision = "0037_remove_manual_forms"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "kpi_metrics",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("unit", sa.String(length=32), server_default="", nullable=False),
        sa.Column("value_type", sa.String(length=16), server_default="decimal", nullable=False),
        sa.Column("base_level", sa.String(length=16), nullable=False),
        sa.Column("input_frequency", sa.String(length=16), server_default="day", nullable=False),
        sa.Column("temporal_agg", sa.String(length=16), server_default="sum", nullable=False),
        sa.Column("spatial_rollup_method", sa.String(length=16), nullable=True),
        sa.Column("rollup_to_level", sa.String(length=16), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("name", name="uq_kpi_metrics_name"),
        sa.CheckConstraint("base_level IN ('plant','mu','hpt','machine')", name="ck_kpi_metrics_base_level"),
        sa.CheckConstraint("input_frequency IN ('shift','day','month')", name="ck_kpi_metrics_input_frequency"),
        sa.CheckConstraint("value_type IN ('decimal','integer')", name="ck_kpi_metrics_value_type"),
        sa.CheckConstraint("temporal_agg IN ('sum','avg','last')", name="ck_kpi_metrics_temporal_agg"),
        sa.CheckConstraint(
            "spatial_rollup_method IS NULL OR spatial_rollup_method IN ('sum','avg','min','max')",
            name="ck_kpi_metrics_spatial_rollup_method",
        ),
        sa.CheckConstraint(
            "rollup_to_level IS NULL OR rollup_to_level IN ('plant','mu','hpt')",
            name="ck_kpi_metrics_rollup_to_level",
        ),
    )

    op.create_table(
        "kpi_metric_members",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("metric_id", sa.Integer(), nullable=False),
        sa.Column("node_kind", sa.String(length=16), nullable=False),
        sa.Column("node_id", sa.Integer(), nullable=False),
        sa.ForeignKeyConstraint(["metric_id"], ["kpi_metrics.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("metric_id", "node_kind", "node_id", name="uq_kpi_metric_member"),
        sa.CheckConstraint("node_kind IN ('plant','mu','hpt','machine')", name="ck_kpi_metric_members_node_kind"),
    )
    op.create_index("ix_kpi_metric_members_metric_id", "kpi_metric_members", ["metric_id"])

    op.add_column("kpi_definitions", sa.Column("metric_id", sa.Integer(), nullable=True))
    op.add_column(
        "kpi_definitions",
        sa.Column("computation_kind", sa.String(length=16), server_default="input", nullable=False),
    )
    op.create_index("ix_kpi_definitions_metric_id", "kpi_definitions", ["metric_id"])
    op.create_foreign_key(
        "fk_kpi_definitions_metric_id",
        "kpi_definitions",
        "kpi_metrics",
        ["metric_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_check_constraint(
        "ck_kpi_definitions_computation_kind",
        "kpi_definitions",
        "computation_kind IN ('input','rollup','formula')",
    )
    # Allow 'computed' source_type for roll-up / formula instances.
    op.drop_constraint("ck_kpi_definitions_source_type", "kpi_definitions", type_="check")
    op.create_check_constraint(
        "ck_kpi_definitions_source_type",
        "kpi_definitions",
        "source_type IN ('automatic','manual','computed')",
    )


def downgrade() -> None:
    op.drop_constraint("ck_kpi_definitions_source_type", "kpi_definitions", type_="check")
    op.create_check_constraint(
        "ck_kpi_definitions_source_type",
        "kpi_definitions",
        "source_type IN ('automatic','manual')",
    )
    op.drop_constraint("ck_kpi_definitions_computation_kind", "kpi_definitions", type_="check")
    op.drop_constraint("fk_kpi_definitions_metric_id", "kpi_definitions", type_="foreignkey")
    op.drop_index("ix_kpi_definitions_metric_id", table_name="kpi_definitions")
    op.drop_column("kpi_definitions", "computation_kind")
    op.drop_column("kpi_definitions", "metric_id")

    op.drop_index("ix_kpi_metric_members_metric_id", table_name="kpi_metric_members")
    op.drop_table("kpi_metric_members")
    op.drop_table("kpi_metrics")
