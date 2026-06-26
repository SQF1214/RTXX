"""add code column to whywhy machine-type, component, failure-mode

Revision ID: 0030_add_whywhy_node_code
Revises: 0029_add_whywhy_report
Create Date: 2026-06-23 10:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0030_add_whywhy_node_code"
down_revision = "0029_add_whywhy_report"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("whywhy_machine_types", sa.Column("code", sa.String(64), nullable=True))
    op.add_column("whywhy_components", sa.Column("code", sa.String(64), nullable=True))
    op.add_column("whywhy_failure_modes", sa.Column("code", sa.String(64), nullable=True))


def downgrade() -> None:
    op.drop_column("whywhy_failure_modes", "code")
    op.drop_column("whywhy_components", "code")
    op.drop_column("whywhy_machine_types", "code")
