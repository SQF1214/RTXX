"""unify derivations: kpi_metric_derivations + drop metric rollup/temporal columns

Moves roll-up config off ``kpi_metrics`` into a ``kpi_metric_derivations`` table
(a metric can have N derivations: rollup / temporal). Adds
``kpi_definitions.derivation_id`` and allows ``computation_kind = 'temporal'``.
Existing computed (rollup) instances are dropped — they are re-created when the
user adds derivations (project is in test; no data migration required).

Revision ID: 0040_kpi_derivations
Revises: 0039_metric_weekly_freq
Create Date: 2026-07-07
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0040_kpi_derivations"
down_revision = "0039_metric_weekly_freq"
branch_labels = None
depends_on = None


def upgrade() -> None:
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

    # Allow temporal computed instances.
    op.drop_constraint("ck_kpi_definitions_computation_kind", "kpi_definitions", type_="check")
    op.create_check_constraint(
        "ck_kpi_definitions_computation_kind",
        "kpi_definitions",
        "computation_kind IN ('input','rollup','formula','temporal')",
    )

    # Drop computed instances (roll-ups); they are recreated from derivations.
    op.execute("DELETE FROM kpi_definitions WHERE computation_kind IN ('rollup','temporal')")

    # Roll-up config now lives on derivations.
    op.drop_column("kpi_metrics", "spatial_rollup_method")
    op.drop_column("kpi_metrics", "rollup_to_level")
    op.drop_column("kpi_metrics", "temporal_agg")


def downgrade() -> None:
    op.add_column("kpi_metrics", sa.Column("temporal_agg", sa.String(length=16), server_default="sum", nullable=False))
    op.add_column("kpi_metrics", sa.Column("rollup_to_level", sa.String(length=16), nullable=True))
    op.add_column("kpi_metrics", sa.Column("spatial_rollup_method", sa.String(length=16), nullable=True))

    op.drop_constraint("ck_kpi_definitions_computation_kind", "kpi_definitions", type_="check")
    op.create_check_constraint(
        "ck_kpi_definitions_computation_kind",
        "kpi_definitions",
        "computation_kind IN ('input','rollup','formula')",
    )
    op.drop_constraint("fk_kpi_definitions_derivation_id", "kpi_definitions", type_="foreignkey")
    op.drop_index("ix_kpi_definitions_derivation_id", table_name="kpi_definitions")
    op.drop_column("kpi_definitions", "derivation_id")

    op.drop_index("ix_kpi_metric_derivations_metric_id", table_name="kpi_metric_derivations")
    op.drop_table("kpi_metric_derivations")
