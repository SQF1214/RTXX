"""add manual_frequency to KPI definitions and manual form templates

Revision ID: 0032_add_manual_forms
Revises: 0031_add_manual_multi_thresholds
Create Date: 2026-07-02 10:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0032_add_manual_forms"
down_revision = "0031_add_manual_multi_thresholds"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("kpi_definitions", sa.Column("manual_frequency", sa.String(length=16), nullable=True))
    op.create_check_constraint(
        "ck_kpi_definitions_manual_frequency",
        "kpi_definitions",
        "manual_frequency IS NULL OR manual_frequency IN ('shift','daily','weekly','monthly')",
    )

    op.create_table(
        "manual_forms",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("description", sa.String(length=500), nullable=True),
        sa.Column("is_active", sa.Boolean(), server_default="true", nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
    )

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


def downgrade() -> None:
    op.drop_index("ix_manual_form_fields_kpi_definition_id", table_name="manual_form_fields")
    op.drop_index("ix_manual_form_fields_form_id", table_name="manual_form_fields")
    op.drop_table("manual_form_fields")
    op.drop_table("manual_forms")
    op.drop_constraint("ck_kpi_definitions_manual_frequency", "kpi_definitions", type_="check")
    op.drop_column("kpi_definitions", "manual_frequency")
