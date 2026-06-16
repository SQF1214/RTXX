"""add data business area for simulator KPI definitions

Revision ID: 0020_add_data_business_area
Revises: 0019_add_simulator_value_type
Create Date: 2026-06-12 00:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0020_add_data_business_area"
down_revision = "0019_add_simulator_value_type"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "data_business_areas",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("is_active", sa.Boolean(), server_default=sa.text("true"), nullable=False),
        sa.Column("display_order", sa.Integer(), server_default="0", nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("name", name="uq_data_business_areas_name"),
    )
    op.add_column(
        "kpi_definitions",
        sa.Column("data_business_area_id", sa.Integer(), nullable=True),
    )
    op.create_index(
        "ix_kpi_definitions_data_business_area_id",
        "kpi_definitions",
        ["data_business_area_id"],
    )
    op.create_foreign_key(
        "fk_kpi_definitions_data_business_area_id",
        "kpi_definitions",
        "data_business_areas",
        ["data_business_area_id"],
        ["id"],
        ondelete="SET NULL",
    )


def downgrade() -> None:
    op.drop_constraint("fk_kpi_definitions_data_business_area_id", "kpi_definitions", type_="foreignkey")
    op.drop_index("ix_kpi_definitions_data_business_area_id", table_name="kpi_definitions")
    op.drop_column("kpi_definitions", "data_business_area_id")
    op.drop_table("data_business_areas")
