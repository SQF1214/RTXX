"""allow simulator KPIs on any master-data hierarchy level

Revision ID: 0016_scoped_simulator_kpis
Revises: 0015_add_mu_hpt_kpi
Create Date: 2026-06-09 14:50:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0016_scoped_simulator_kpis"
down_revision = "0015_add_mu_hpt_kpi"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "kpi_definitions",
        sa.Column("owner_kind", sa.String(length=16), nullable=False, server_default="machine"),
    )
    op.add_column("kpi_definitions", sa.Column("plant_id", sa.Integer(), nullable=True))
    op.add_column("kpi_definitions", sa.Column("manufacturing_unit_id", sa.Integer(), nullable=True))
    op.add_column("kpi_definitions", sa.Column("hpt_id", sa.Integer(), nullable=True))
    op.alter_column("kpi_definitions", "machine_id", existing_type=sa.Integer(), nullable=True)

    op.create_foreign_key(
        "fk_kpi_definitions_plant_id_plants",
        "kpi_definitions",
        "plants",
        ["plant_id"],
        ["id"],
        ondelete="CASCADE",
    )
    op.create_foreign_key(
        "fk_kpi_definitions_manufacturing_unit_id_mus",
        "kpi_definitions",
        "manufacturing_units",
        ["manufacturing_unit_id"],
        ["id"],
        ondelete="CASCADE",
    )
    op.create_foreign_key(
        "fk_kpi_definitions_hpt_id_hpts",
        "kpi_definitions",
        "high_performance_teams",
        ["hpt_id"],
        ["id"],
        ondelete="CASCADE",
    )
    op.create_index("ix_kpi_definitions_plant_id", "kpi_definitions", ["plant_id"])
    op.create_index(
        "ix_kpi_definitions_manufacturing_unit_id",
        "kpi_definitions",
        ["manufacturing_unit_id"],
    )
    op.create_index("ix_kpi_definitions_hpt_id", "kpi_definitions", ["hpt_id"])
    op.create_index("ix_kpi_definitions_owner_kind", "kpi_definitions", ["owner_kind"])

    op.create_check_constraint(
        "ck_kpi_definitions_owner_kind",
        "kpi_definitions",
        "owner_kind IN ('plant','mu','hpt','machine')",
    )
    op.create_check_constraint(
        "ck_kpi_definitions_exact_owner",
        "kpi_definitions",
        """
        (
            owner_kind = 'plant'
            AND plant_id IS NOT NULL
            AND manufacturing_unit_id IS NULL
            AND hpt_id IS NULL
            AND machine_id IS NULL
        )
        OR (
            owner_kind = 'mu'
            AND plant_id IS NULL
            AND manufacturing_unit_id IS NOT NULL
            AND hpt_id IS NULL
            AND machine_id IS NULL
        )
        OR (
            owner_kind = 'hpt'
            AND plant_id IS NULL
            AND manufacturing_unit_id IS NULL
            AND hpt_id IS NOT NULL
            AND machine_id IS NULL
        )
        OR (
            owner_kind = 'machine'
            AND plant_id IS NULL
            AND manufacturing_unit_id IS NULL
            AND hpt_id IS NULL
            AND machine_id IS NOT NULL
        )
        """,
    )


def downgrade() -> None:
    op.drop_constraint("ck_kpi_definitions_exact_owner", "kpi_definitions", type_="check")
    op.drop_constraint("ck_kpi_definitions_owner_kind", "kpi_definitions", type_="check")
    op.drop_index("ix_kpi_definitions_owner_kind", table_name="kpi_definitions")
    op.drop_index("ix_kpi_definitions_hpt_id", table_name="kpi_definitions")
    op.drop_index("ix_kpi_definitions_manufacturing_unit_id", table_name="kpi_definitions")
    op.drop_index("ix_kpi_definitions_plant_id", table_name="kpi_definitions")
    op.drop_constraint("fk_kpi_definitions_hpt_id_hpts", "kpi_definitions", type_="foreignkey")
    op.drop_constraint("fk_kpi_definitions_manufacturing_unit_id_mus", "kpi_definitions", type_="foreignkey")
    op.drop_constraint("fk_kpi_definitions_plant_id_plants", "kpi_definitions", type_="foreignkey")
    op.alter_column("kpi_definitions", "machine_id", existing_type=sa.Integer(), nullable=False)
    op.drop_column("kpi_definitions", "hpt_id")
    op.drop_column("kpi_definitions", "manufacturing_unit_id")
    op.drop_column("kpi_definitions", "plant_id")
    op.drop_column("kpi_definitions", "owner_kind")
