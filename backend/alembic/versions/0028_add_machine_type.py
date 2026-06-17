"""add machine_type to machines (Plant Digital Twin 3D model mapping)

Revision ID: 0028_add_machine_type
Revises: 0027_add_alarm_dedup_fields
Create Date: 2026-06-17 08:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0028_add_machine_type"
down_revision = "0027_add_alarm_dedup_fields"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("machines", sa.Column("machine_type", sa.String(length=32), nullable=True))


def downgrade() -> None:
    op.drop_column("machines", "machine_type")
