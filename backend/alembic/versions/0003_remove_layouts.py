"""remove layouts feature tables

Revision ID: 0003
Revises: 0002
Create Date: 2026-05-26
"""
from alembic import op

revision = "0003"
down_revision = "0002"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.execute("DROP TABLE IF EXISTS layouts CASCADE")


def downgrade() -> None:
    pass