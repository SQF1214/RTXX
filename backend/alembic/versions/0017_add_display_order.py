"""add display_order to manufacturing_units, high_performance_teams, machines

Revision ID: 0017_add_display_order
Revises: 0016_scoped_simulator_kpis
Create Date: 2026-06-09 15:25:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0017_add_display_order"
down_revision = "0016_scoped_simulator_kpis"
branch_labels = None
depends_on = None


def upgrade() -> None:
    for table in ("manufacturing_units", "high_performance_teams", "machines"):
        op.add_column(
            table,
            sa.Column(
                "display_order",
                sa.Integer(),
                nullable=False,
                server_default="0",
            ),
        )


def downgrade() -> None:
    for table in ("manufacturing_units", "high_performance_teams", "machines"):
        op.drop_column(table, "display_order")
