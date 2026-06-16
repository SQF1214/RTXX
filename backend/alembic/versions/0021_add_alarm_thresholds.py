"""add KPI alarm thresholds and alarm events

Revision ID: 0021_add_alarm_thresholds
Revises: 0020_add_data_business_area
Create Date: 2026-06-12 01:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0021_add_alarm_thresholds"
down_revision = "0020_add_data_business_area"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "kpi_alarm_thresholds",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("kpi_definition_id", sa.Integer(), nullable=False),
        sa.Column("low_value", sa.Float(), nullable=True),
        sa.Column("high_value", sa.Float(), nullable=True),
        sa.Column("is_enabled", sa.Boolean(), server_default=sa.text("true"), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.ForeignKeyConstraint(["kpi_definition_id"], ["kpi_definitions.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("kpi_definition_id", name="uq_kpi_alarm_thresholds_kpi"),
    )
    op.create_index(
        "ix_kpi_alarm_thresholds_kpi_definition_id",
        "kpi_alarm_thresholds",
        ["kpi_definition_id"],
    )

    op.create_table(
        "alarm_events",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("kpi_definition_id", sa.Integer(), nullable=False),
        sa.Column("kind", sa.String(length=8), nullable=False),
        sa.Column("threshold_value", sa.Float(), nullable=False),
        sa.Column("value", sa.Float(), nullable=False),
        sa.Column("status", sa.String(length=16), server_default="open", nullable=False),
        sa.Column("triggered_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("acknowledged_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.ForeignKeyConstraint(["kpi_definition_id"], ["kpi_definitions.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.CheckConstraint("kind IN ('low','high')", name="ck_alarm_events_kind"),
        sa.CheckConstraint("status IN ('open','acknowledged')", name="ck_alarm_events_status"),
    )
    op.create_index("ix_alarm_events_kpi_definition_id", "alarm_events", ["kpi_definition_id"])
    op.create_index("ix_alarm_events_triggered_at", "alarm_events", ["triggered_at"])


def downgrade() -> None:
    op.drop_index("ix_alarm_events_triggered_at", table_name="alarm_events")
    op.drop_index("ix_alarm_events_kpi_definition_id", table_name="alarm_events")
    op.drop_table("alarm_events")
    op.drop_index("ix_kpi_alarm_thresholds_kpi_definition_id", table_name="kpi_alarm_thresholds")
    op.drop_table("kpi_alarm_thresholds")
