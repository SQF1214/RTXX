"""add alarm dedup fields (edge-trigger / recovery tracking)

Revision ID: 0027_add_alarm_dedup_fields
Revises: 0026_add_user_org_scopes
Create Date: 2026-06-16 08:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0027_add_alarm_dedup_fields"
down_revision = "0026_add_user_org_scopes"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "alarm_events",
        sa.Column("breach_count", sa.Integer(), server_default="1", nullable=False),
    )
    op.add_column("alarm_events", sa.Column("last_value", sa.Float(), nullable=True))
    op.add_column(
        "alarm_events", sa.Column("last_triggered_at", sa.DateTime(timezone=True), nullable=True)
    )
    op.add_column(
        "alarm_events", sa.Column("recovered_at", sa.DateTime(timezone=True), nullable=True)
    )


def downgrade() -> None:
    op.drop_column("alarm_events", "recovered_at")
    op.drop_column("alarm_events", "last_triggered_at")
    op.drop_column("alarm_events", "last_value")
    op.drop_column("alarm_events", "breach_count")
