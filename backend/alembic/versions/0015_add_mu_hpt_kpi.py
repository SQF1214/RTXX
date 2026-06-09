"""add mu_hpt KPI tables + rename cost -> cost_waste on mu/hpt categories

Revision ID: 0015_add_mu_hpt_kpi
Revises: 0014_kpi_full_schema
Create Date: 2026-06-08 12:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0015_add_mu_hpt_kpi"
down_revision = "0014_kpi_full_schema"
branch_labels = None
depends_on = None


MONTH_COLS = ("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")


def _common_columns():
    cols = [
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("year", sa.Integer(), nullable=False),
        sa.Column("category", sa.String(length=20), nullable=False),
        sa.Column("name", sa.String(length=160), nullable=False),
        sa.Column("kpi_type", sa.String(length=16), nullable=False, server_default="daily"),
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


def _rename_cost_to_cost_waste(table: str) -> None:
    """Drop old check constraint, update rows, add new constraint with cost_waste."""
    op.execute(f"ALTER TABLE {table} DROP CONSTRAINT IF EXISTS ck_{table}_category")
    op.execute(f"UPDATE {table} SET category = 'cost_waste' WHERE category = 'cost'")
    op.create_check_constraint(
        f"ck_{table}_category",
        table,
        "category IN ('safety','quality','delivery','cost_waste','people')",
    )


def _revert_cost_waste_to_cost(table: str) -> None:
    op.execute(f"ALTER TABLE {table} DROP CONSTRAINT IF EXISTS ck_{table}_category")
    op.execute(f"UPDATE {table} SET category = 'cost' WHERE category = 'cost_waste'")
    op.create_check_constraint(
        f"ck_{table}_category",
        table,
        "category IN ('safety','quality','delivery','cost','people')",
    )


def upgrade() -> None:
    # 1) Rename cost -> cost_waste in MU and HPT existing tables
    _rename_cost_to_cost_waste("mu_kpi_records")
    _rename_cost_to_cost_waste("hpt_kpi_records")

    # 2) Create mu_hpt_kpi_records (HPT-scoped data accessed via MU page)
    op.create_table(
        "mu_hpt_kpi_records",
        sa.Column(
            "hpt_id",
            sa.Integer(),
            sa.ForeignKey("high_performance_teams.id", ondelete="CASCADE"),
            nullable=False,
        ),
        *_common_columns(),
        sa.UniqueConstraint(
            "hpt_id", "year", "category", "name",
            name="uq_mu_hpt_kpi_records_parent_year_cat_name",
        ),
        sa.CheckConstraint(
            "category IN ('safety','quality','delivery','cost_waste','people')",
            name="ck_mu_hpt_kpi_records_category",
        ),
        sa.CheckConstraint(
            "kpi_type IN ('daily','weekly','monthly')",
            name="ck_mu_hpt_kpi_records_type",
        ),
    )
    op.create_index("ix_mu_hpt_kpi_records_hpt_id", "mu_hpt_kpi_records", ["hpt_id"])
    op.create_index("ix_mu_hpt_kpi_records_year", "mu_hpt_kpi_records", ["year"])
    op.create_index("ix_mu_hpt_kpi_records_category", "mu_hpt_kpi_records", ["category"])

    # 3) Daily-value child table for the above
    op.create_table(
        "mu_hpt_kpi_daily_values",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "kpi_id",
            sa.Integer(),
            sa.ForeignKey("mu_hpt_kpi_records.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("year", sa.Integer(), nullable=False),
        sa.Column("month", sa.Integer(), nullable=False),
        sa.Column("day", sa.Integer(), nullable=False),
        sa.Column("actual", sa.Float(), nullable=True),
        sa.Column("goal", sa.Float(), nullable=True),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.text("now()"),
        ),
        sa.UniqueConstraint(
            "kpi_id", "year", "month", "day",
            name="uq_mu_hpt_kpi_daily_values_kpi_ymd",
        ),
        sa.CheckConstraint("month BETWEEN 1 AND 12", name="ck_mu_hpt_kpi_daily_values_month"),
        sa.CheckConstraint("day BETWEEN 1 AND 31", name="ck_mu_hpt_kpi_daily_values_day"),
    )
    op.create_index(
        "ix_mu_hpt_kpi_daily_values_kpi_id",
        "mu_hpt_kpi_daily_values",
        ["kpi_id"],
    )


def downgrade() -> None:
    op.execute("DROP TABLE IF EXISTS mu_hpt_kpi_daily_values CASCADE")
    op.execute("DROP TABLE IF EXISTS mu_hpt_kpi_records CASCADE")
    _revert_cost_waste_to_cost("hpt_kpi_records")
    _revert_cost_waste_to_cost("mu_kpi_records")
