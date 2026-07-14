"""remove KPI Master Data (kpi_metrics) module

All KPI master-data maintenance now lives in Data Connection (the tree of
``kpi_definitions``). This drops the metric layer: the ``metric_id`` /
``derivation_id`` linkage columns on ``kpi_definitions`` and the three metric
tables (``kpi_metric_derivations``, ``kpi_metric_members``, ``kpi_metrics``).

Data safety: entered values live on ``kpi_definitions`` / ``kpi_data_points`` and
are preserved. Metric-materialized derived instances are computed on read (none
exist at the time of this migration), so only the redundant metric linkage is
removed. Downgrade recreates the (empty) tables + columns.

Revision ID: 0045_remove_kpi_metrics
Revises: 0044_alarm_handling_policy
Create Date: 2026-07-10
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0045_remove_kpi_metrics"
down_revision = "0044_alarm_handling_policy"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Detach kpi_definitions from the metric layer.
    op.drop_constraint("fk_kpi_definitions_derivation_id", "kpi_definitions", type_="foreignkey")
    op.drop_index("ix_kpi_definitions_derivation_id", table_name="kpi_definitions")
    op.drop_column("kpi_definitions", "derivation_id")

    op.drop_constraint("fk_kpi_definitions_metric_id", "kpi_definitions", type_="foreignkey")
    op.drop_index("ix_kpi_definitions_metric_id", table_name="kpi_definitions")
    op.drop_column("kpi_definitions", "metric_id")

    # Drop the metric tables (children first).
    op.drop_index("ix_kpi_metric_derivations_metric_id", table_name="kpi_metric_derivations")
    op.drop_table("kpi_metric_derivations")
    op.drop_index("ix_kpi_metric_members_metric_id", table_name="kpi_metric_members")
    op.drop_table("kpi_metric_members")
    op.drop_table("kpi_metrics")


def downgrade() -> None:
    op.create_table(
        "kpi_metrics",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("unit", sa.String(length=32), server_default="", nullable=False),
        sa.Column("value_type", sa.String(length=16), server_default="decimal", nullable=False),
        sa.Column("base_level", sa.String(length=16), nullable=False),
        sa.Column("input_frequency", sa.String(length=16), server_default="day", nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("name", name="uq_kpi_metrics_name"),
        sa.CheckConstraint("base_level IN ('plant','mu','hpt','machine')", name="ck_kpi_metrics_base_level"),
        sa.CheckConstraint(
            "input_frequency IN ('shift','day','week','month')", name="ck_kpi_metrics_input_frequency"
        ),
        sa.CheckConstraint("value_type IN ('decimal','integer')", name="ck_kpi_metrics_value_type"),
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

    op.create_table(
        "kpi_metric_derivations",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("metric_id", sa.Integer(), nullable=False),
        sa.Column("kind", sa.String(length=16), nullable=False),
        sa.Column("rollup_method", sa.String(length=16), nullable=True),
        sa.Column("rollup_to_level", sa.String(length=16), nullable=True),
        sa.Column("period", sa.String(length=16), nullable=True),
        sa.Column("temporal_agg", sa.String(length=16), nullable=True),
        sa.Column("source_derivation_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.ForeignKeyConstraint(["metric_id"], ["kpi_metrics.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["source_derivation_id"], ["kpi_metric_derivations.id"], ondelete="CASCADE"),
        sa.CheckConstraint("kind IN ('rollup','temporal')", name="ck_kpi_derivations_kind"),
        sa.CheckConstraint(
            "rollup_method IS NULL OR rollup_method IN ('sum','avg','min','max')",
            name="ck_kpi_derivations_rollup_method",
        ),
        sa.CheckConstraint(
            "rollup_to_level IS NULL OR rollup_to_level IN ('plant','mu','hpt')",
            name="ck_kpi_derivations_rollup_to_level",
        ),
        sa.CheckConstraint(
            "period IS NULL OR period IN ('mtd','ytd','monthly','weekly')",
            name="ck_kpi_derivations_period",
        ),
        sa.CheckConstraint(
            "temporal_agg IS NULL OR temporal_agg IN ('sum','avg','last')",
            name="ck_kpi_derivations_temporal_agg",
        ),
    )
    op.create_index("ix_kpi_metric_derivations_metric_id", "kpi_metric_derivations", ["metric_id"])

    op.add_column("kpi_definitions", sa.Column("metric_id", sa.Integer(), nullable=True))
    op.create_index("ix_kpi_definitions_metric_id", "kpi_definitions", ["metric_id"])
    op.create_foreign_key(
        "fk_kpi_definitions_metric_id",
        "kpi_definitions",
        "kpi_metrics",
        ["metric_id"],
        ["id"],
        ondelete="SET NULL",
    )

    op.add_column("kpi_definitions", sa.Column("derivation_id", sa.Integer(), nullable=True))
    op.create_index("ix_kpi_definitions_derivation_id", "kpi_definitions", ["derivation_id"])
    op.create_foreign_key(
        "fk_kpi_definitions_derivation_id",
        "kpi_definitions",
        "kpi_metric_derivations",
        ["derivation_id"],
        ["id"],
        ondelete="SET NULL",
    )
