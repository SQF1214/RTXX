"""tree-created derived data points: explicit sources + agg config

Adds ``agg_method`` / ``temporal_period`` to ``kpi_definitions`` and a
``kpi_definition_sources`` link table so derived data points can be created
directly on a node in Data Connection with explicitly-selected sources.

Revision ID: 0041_kpi_explicit_sources
Revises: 0040_kpi_derivations
Create Date: 2026-07-08
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0041_kpi_explicit_sources"
down_revision = "0040_kpi_derivations"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("kpi_definitions", sa.Column("agg_method", sa.String(length=16), nullable=True))
    op.add_column("kpi_definitions", sa.Column("temporal_period", sa.String(length=16), nullable=True))

    op.create_table(
        "kpi_definition_sources",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("derived_id", sa.Integer(), nullable=False),
        sa.Column("source_id", sa.Integer(), nullable=False),
        sa.ForeignKeyConstraint(["derived_id"], ["kpi_definitions.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["source_id"], ["kpi_definitions.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("derived_id", "source_id", name="uq_kpi_definition_source"),
    )
    op.create_index("ix_kpi_definition_sources_derived_id", "kpi_definition_sources", ["derived_id"])
    op.create_index("ix_kpi_definition_sources_source_id", "kpi_definition_sources", ["source_id"])


def downgrade() -> None:
    op.drop_index("ix_kpi_definition_sources_source_id", table_name="kpi_definition_sources")
    op.drop_index("ix_kpi_definition_sources_derived_id", table_name="kpi_definition_sources")
    op.drop_table("kpi_definition_sources")
    op.drop_column("kpi_definitions", "temporal_period")
    op.drop_column("kpi_definitions", "agg_method")
