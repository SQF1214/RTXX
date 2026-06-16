"""align plant KPI categories with MU/HPT categories

Revision ID: 0018_align_plant_kpi_categories
Revises: 0017_add_display_order
Create Date: 2026-06-09 00:00:00.000000
"""

from alembic import op


revision = "0018_align_plant_kpi_categories"
down_revision = "0017_add_display_order"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.execute("ALTER TABLE plant_kpi_records DROP CONSTRAINT IF EXISTS ck_plant_kpi_records_category")
    op.execute("ALTER TABLE plant_kpi_records DROP CONSTRAINT IF EXISTS ck_plant_kpi_category")
    op.execute("UPDATE plant_kpi_records SET category = 'quality' WHERE category = 'quality_waste'")
    op.execute("UPDATE plant_kpi_records SET category = 'cost_waste' WHERE category = 'cost'")
    op.create_check_constraint(
        "ck_plant_kpi_category",
        "plant_kpi_records",
        "category IN ('safety','quality','delivery','cost_waste','people')",
    )


def downgrade() -> None:
    op.execute("ALTER TABLE plant_kpi_records DROP CONSTRAINT IF EXISTS ck_plant_kpi_category")
    op.execute("UPDATE plant_kpi_records SET category = 'quality_waste' WHERE category = 'quality'")
    op.execute("UPDATE plant_kpi_records SET category = 'cost' WHERE category = 'cost_waste'")
    op.execute("DELETE FROM plant_kpi_records WHERE category = 'people'")
    op.create_check_constraint(
        "ck_plant_kpi_category",
        "plant_kpi_records",
        "category IN ('safety','quality_waste','delivery','cost')",
    )