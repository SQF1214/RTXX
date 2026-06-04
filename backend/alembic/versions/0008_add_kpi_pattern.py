"""add pattern column to kpi_definitions

Revision ID: 0008
Revises: 0007
Create Date: 2026-06-04
"""

import sqlalchemy as sa
from alembic import op

revision = "0008"
down_revision = "0007"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "kpi_definitions",
        sa.Column("pattern", sa.String(20), nullable=False, server_default="random_walk"),
    )


def downgrade() -> None:
    op.drop_column("kpi_definitions", "pattern")
