"""rebuild KPI tables: plant, mu, hpt + daily child tables

Revision ID: 0014_kpi_full_schema
Revises: 0013_add_plant_kpi
Create Date: 2026-06-06 12:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0014_kpi_full_schema"
down_revision = "0013_add_plant_kpi"
branch_labels = None
depends_on = None


MONTH_COLS = ("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")


def _common_columns():
    cols = [
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("year", sa.Integer(), nullable=False),
        sa.Column("category", sa.String(length=20), nullable=False),
        sa.Column("name", sa.String(length=160), nullable=False),
        sa.Column("kpi_type", sa.String(length=16), nullable=False, server_default="monthly"),
        sa.Column("owner", sa.String(length=120), nullable=True),
        sa.Column("unit", sa.String(length=32), nullable=True),
        sa.Column("prev_y2_actual", sa.Float(), nullable=True),
        sa.Column("prev_y2_goal", sa.Float(), nullable=True),
        sa.Column("prev_y1_actual", sa.Float(), nullable=True),
        sa.Column("prev_y1_goal", sa.Float(), nullable=True),
        sa.Column("ytd_actual", sa.Float(), nullable=True),
        sa.Column("ytd_goal", sa.Float(), nullable=True),
    ]
    for m in MONTH_COLS:
        cols.append(sa.Column(f"{m}_actual", sa.Float(), nullable=True))
    for m in MONTH_COLS:
        cols.append(sa.Column(f"{m}_goal", sa.Float(), nullable=True))
    cols.extend(
        [
            sa.Column("comments", sa.Text(), nullable=True),
            sa.Column("display_order", sa.Integer(), nullable=False, server_default="0"),
            sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
            sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
            sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        ]
    )
    return cols


def _create_kpi_table(table: str, parent_col: str, parent_fk: str, categories: tuple[str, ...]) -> None:
    cat_in = ",".join(f"'{c}'" for c in categories)
    op.create_table(
        table,
        sa.Column(parent_col, sa.Integer(), sa.ForeignKey(parent_fk, ondelete="CASCADE"), nullable=False),
        *_common_columns(),
        sa.UniqueConstraint(parent_col, "year", "category", "name", name=f"uq_{table}_parent_year_cat_name"),
        sa.CheckConstraint(f"category IN ({cat_in})", name=f"ck_{table}_category"),
        sa.CheckConstraint("kpi_type IN ('daily','weekly','monthly')", name=f"ck_{table}_type"),
    )
    op.create_index(f"ix_{table}_{parent_col}", table, [parent_col])
    op.create_index(f"ix_{table}_year", table, ["year"])
    op.create_index(f"ix_{table}_category", table, ["category"])


def _create_daily_table(table: str, parent_table: str) -> None:
    op.create_table(
        table,
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("kpi_id", sa.Integer(), sa.ForeignKey(f"{parent_table}.id", ondelete="CASCADE"), nullable=False),
        sa.Column("year", sa.Integer(), nullable=False),
        sa.Column("month", sa.Integer(), nullable=False),
        sa.Column("day", sa.Integer(), nullable=False),
        sa.Column("actual", sa.Float(), nullable=True),
        sa.Column("goal", sa.Float(), nullable=True),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.UniqueConstraint("kpi_id", "year", "month", "day", name=f"uq_{table}_kpi_ymd"),
        sa.CheckConstraint("month BETWEEN 1 AND 12", name=f"ck_{table}_month"),
        sa.CheckConstraint("day BETWEEN 1 AND 31", name=f"ck_{table}_day"),
    )
    op.create_index(f"ix_{table}_kpi_id", table, ["kpi_id"])


def upgrade() -> None:
    # Drop the old plant_kpi_records table entirely (user confirmed test data may be discarded).
    op.execute("DROP TABLE IF EXISTS plant_kpi_records CASCADE")

    _create_kpi_table(
        "plant_kpi_records",
        parent_col="plant_id",
        parent_fk="plants.id",
        categories=("safety", "quality_waste", "delivery", "cost"),
    )
    _create_kpi_table(
        "mu_kpi_records",
        parent_col="mu_id",
        parent_fk="manufacturing_units.id",
        categories=("safety", "quality", "delivery", "cost", "people"),
    )
    _create_kpi_table(
        "hpt_kpi_records",
        parent_col="hpt_id",
        parent_fk="high_performance_teams.id",
        categories=("safety", "quality", "delivery", "cost", "people"),
    )

    _create_daily_table("plant_kpi_daily_values", "plant_kpi_records")
    _create_daily_table("mu_kpi_daily_values", "mu_kpi_records")
    _create_daily_table("hpt_kpi_daily_values", "hpt_kpi_records")


def downgrade() -> None:
    for table in (
        "plant_kpi_daily_values",
        "mu_kpi_daily_values",
        "hpt_kpi_daily_values",
        "hpt_kpi_records",
        "mu_kpi_records",
        "plant_kpi_records",
    ):
        op.execute(f"DROP TABLE IF EXISTS {table} CASCADE")
