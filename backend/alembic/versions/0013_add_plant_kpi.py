"""add plant kpi records

Revision ID: 0013_add_plant_kpi
Revises: 0012_dashboard_size_templates
Create Date: 2026-06-06 00:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0013_add_plant_kpi"
down_revision = "0012_dashboard_size_templates"
branch_labels = None
depends_on = None


MONTH_COLUMNS = (
    "jan", "feb", "mar", "apr", "may", "jun",
    "jul", "aug", "sep", "oct", "nov", "dec",
)


def upgrade() -> None:
    op.create_table(
        "plant_kpi_records",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("year", sa.Integer(), nullable=False),
        sa.Column("category", sa.String(length=20), nullable=False),
        sa.Column("name", sa.String(length=160), nullable=False),
        sa.Column("goal", sa.String(length=120), nullable=True),
        sa.Column("unit", sa.String(length=32), nullable=True),
        sa.Column("prev_year_2_value", sa.Float(), nullable=True),
        sa.Column("prev_year_1_value", sa.Float(), nullable=True),
        *[sa.Column(m, sa.Float(), nullable=True) for m in MONTH_COLUMNS],
        sa.Column("comments", sa.Text(), nullable=True),
        sa.Column("display_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.UniqueConstraint("year", "category", "name", name="uq_plant_kpi_year_category_name"),
        sa.CheckConstraint(
            "category IN ('safety','quality_waste','delivery','cost')",
            name="ck_plant_kpi_category",
        ),
    )
    op.create_index("ix_plant_kpi_records_year", "plant_kpi_records", ["year"])
    op.create_index("ix_plant_kpi_records_category", "plant_kpi_records", ["category"])


def downgrade() -> None:
    op.drop_index("ix_plant_kpi_records_category", table_name="plant_kpi_records")
    op.drop_index("ix_plant_kpi_records_year", table_name="plant_kpi_records")
    op.drop_table("plant_kpi_records")
