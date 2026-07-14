"""add applicable scope (owner_kind/owner_id) to manual forms

Revision ID: 0034_add_form_scope
Revises: 0033_form_categories_layout
Create Date: 2026-07-05
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op

revision = "0034_add_form_scope"
down_revision = "0033_form_categories_layout"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("manual_forms", sa.Column("owner_kind", sa.String(length=16), nullable=True))
    op.add_column("manual_forms", sa.Column("owner_id", sa.Integer(), nullable=True))
    op.create_check_constraint(
        "ck_manual_forms_owner_kind",
        "manual_forms",
        "owner_kind IS NULL OR owner_kind IN ('plant','mu','hpt','machine')",
    )


def downgrade() -> None:
    op.drop_constraint("ck_manual_forms_owner_kind", "manual_forms", type_="check")
    op.drop_column("manual_forms", "owner_id")
    op.drop_column("manual_forms", "owner_kind")
