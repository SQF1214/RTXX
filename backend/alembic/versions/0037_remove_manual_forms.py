"""remove flexible custom forms (drop manual_forms and manual_form_fields)

Drops the flexible custom-form builder tables. The ``form_categories`` table and
``kpi_definitions.manual_frequency`` (manual data-point support in Data
Connection) are intentionally kept. Category-based forms will be reintroduced
separately.

Revision ID: 0037_remove_manual_forms
Revises: 0036_add_whywhy_extras
Create Date: 2026-07-06
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op
from sqlalchemy.dialects import postgresql


revision = "0037_remove_manual_forms"
down_revision = "0036_add_whywhy_extras"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.drop_index("ix_manual_form_fields_kpi_definition_id", table_name="manual_form_fields")
    op.drop_index("ix_manual_form_fields_form_id", table_name="manual_form_fields")
    op.drop_table("manual_form_fields")
    op.drop_index("ix_manual_forms_category_id", table_name="manual_forms")
    op.drop_table("manual_forms")


def downgrade() -> None:
    op.create_table(
        "manual_forms",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("description", sa.String(length=500), nullable=True),
        sa.Column("category_id", sa.Integer(), nullable=True),
        sa.Column("owner_kind", sa.String(length=16), nullable=True),
        sa.Column("owner_id", sa.Integer(), nullable=True),
        sa.Column("is_active", sa.Boolean(), server_default="true", nullable=False),
        sa.Column("layout", postgresql.JSONB(astext_type=sa.Text()), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.ForeignKeyConstraint(
            ["category_id"], ["form_categories.id"], name="fk_manual_forms_category_id", ondelete="SET NULL"
        ),
        sa.CheckConstraint(
            "owner_kind IS NULL OR owner_kind IN ('plant','mu','hpt','machine')",
            name="ck_manual_forms_owner_kind",
        ),
    )
    op.create_index("ix_manual_forms_category_id", "manual_forms", ["category_id"])

    op.create_table(
        "manual_form_fields",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("form_id", sa.Integer(), nullable=False),
        sa.Column("kpi_definition_id", sa.Integer(), nullable=False),
        sa.Column("display_order", sa.Integer(), nullable=False),
        sa.ForeignKeyConstraint(["form_id"], ["manual_forms.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["kpi_definition_id"], ["kpi_definitions.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("form_id", "kpi_definition_id", name="uq_manual_form_field"),
    )
    op.create_index("ix_manual_form_fields_form_id", "manual_form_fields", ["form_id"])
    op.create_index(
        "ix_manual_form_fields_kpi_definition_id", "manual_form_fields", ["kpi_definition_id"]
    )
