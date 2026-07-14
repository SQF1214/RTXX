"""add form categories and form layout

Revision ID: 0033_add_form_categories_and_layout
Revises: 0032_add_manual_forms
Create Date: 2026-07-04 15:00:00.000000
"""

from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql


revision = "0033_form_categories_layout"
down_revision = "0032_add_manual_forms"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "form_categories",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=80), nullable=False),
        sa.Column("color", sa.String(length=16), nullable=True),
        sa.Column("display_order", sa.Integer(), server_default="0", nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("name", name="uq_form_categories_name"),
    )

    op.add_column("manual_forms", sa.Column("category_id", sa.Integer(), nullable=True))
    op.add_column("manual_forms", sa.Column("layout", postgresql.JSONB(astext_type=sa.Text()), nullable=True))
    op.create_index("ix_manual_forms_category_id", "manual_forms", ["category_id"])
    op.create_foreign_key(
        "fk_manual_forms_category_id",
        "manual_forms",
        "form_categories",
        ["category_id"],
        ["id"],
        ondelete="SET NULL",
    )

    # Seed a starter set of categories so the Form Center is usable out of the box.
    op.execute(
        """
        INSERT INTO form_categories (name, color, display_order)
        VALUES
            ('Production', '#2563eb', 0),
            ('Safety', '#dc2626', 1),
            ('Quality', '#16a34a', 2),
            ('Finance', '#d97706', 3)
        ON CONFLICT (name) DO NOTHING
        """
    )


def downgrade() -> None:
    op.drop_constraint("fk_manual_forms_category_id", "manual_forms", type_="foreignkey")
    op.drop_index("ix_manual_forms_category_id", table_name="manual_forms")
    op.drop_column("manual_forms", "layout")
    op.drop_column("manual_forms", "category_id")
    op.drop_table("form_categories")
