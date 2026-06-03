"""remove master data descriptions

Revision ID: 0005
Revises: 0004
Create Date: 2026-05-26
"""
from alembic import op
import sqlalchemy as sa

revision = "0005"
down_revision = "0004"
branch_labels = None
depends_on = None


TABLES = ("machine_types", "high_performance_teams", "manufacturing_units", "plants")


def upgrade() -> None:
    for table_name in TABLES:
        op.drop_column(table_name, "description")


def downgrade() -> None:
    for table_name in reversed(TABLES):
        op.add_column(table_name, sa.Column("description", sa.Text(), nullable=True))