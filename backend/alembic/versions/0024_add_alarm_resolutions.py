"""add alarm resolution workflow (closed status, investigation, why-why)

Revision ID: 0024_add_alarm_resolutions
Revises: 0023_add_plant_layout
Create Date: 2026-06-15 04:00:00.000000
"""

from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql


revision = "0024_add_alarm_resolutions"
down_revision = "0023_add_plant_layout"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Extend alarm_events with resolution metadata and a 'closed' status.
    op.add_column("alarm_events", sa.Column("resolution_type", sa.String(length=20), nullable=True))
    op.add_column("alarm_events", sa.Column("closed_at", sa.DateTime(timezone=True), nullable=True))

    op.drop_constraint("ck_alarm_events_status", "alarm_events", type_="check")
    op.create_check_constraint(
        "ck_alarm_events_status",
        "alarm_events",
        "status IN ('open','acknowledged','closed')",
    )
    op.create_check_constraint(
        "ck_alarm_events_resolution_type",
        "alarm_events",
        "resolution_type IS NULL OR resolution_type IN ('quick_close','investigation','why_why')",
    )

    op.create_table(
        "alarm_investigations",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("alarm_event_id", sa.Integer(), nullable=False),
        sa.Column("problem_description", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("immediate_action", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("suspected_cause", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("corrective_action", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("responsible_person", sa.String(length=120), server_default="", nullable=False),
        sa.Column("target_date", sa.DateTime(timezone=True), nullable=True),
        sa.Column("status", sa.String(length=16), server_default="draft", nullable=False),
        sa.Column("submitted_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.ForeignKeyConstraint(["alarm_event_id"], ["alarm_events.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("alarm_event_id", name="uq_alarm_investigations_alarm"),
        sa.CheckConstraint("status IN ('draft','submitted')", name="ck_alarm_investigations_status"),
    )
    op.create_index(
        "ix_alarm_investigations_alarm_event_id", "alarm_investigations", ["alarm_event_id"]
    )

    op.create_table(
        "alarm_why_why_analyses",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("alarm_event_id", sa.Integer(), nullable=False),
        sa.Column("problem_statement", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("whys", postgresql.JSONB(astext_type=sa.Text()), server_default="[]", nullable=False),
        sa.Column("root_cause", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("corrective_action", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("preventive_action", sa.String(length=2000), server_default="", nullable=False),
        sa.Column("responsible_person", sa.String(length=120), server_default="", nullable=False),
        sa.Column("target_date", sa.DateTime(timezone=True), nullable=True),
        sa.Column("status", sa.String(length=16), server_default="draft", nullable=False),
        sa.Column("submitted_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.ForeignKeyConstraint(["alarm_event_id"], ["alarm_events.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("alarm_event_id", name="uq_alarm_why_why_alarm"),
        sa.CheckConstraint("status IN ('draft','submitted')", name="ck_alarm_why_why_status"),
    )
    op.create_index(
        "ix_alarm_why_why_analyses_alarm_event_id", "alarm_why_why_analyses", ["alarm_event_id"]
    )


def downgrade() -> None:
    op.drop_index("ix_alarm_why_why_analyses_alarm_event_id", table_name="alarm_why_why_analyses")
    op.drop_table("alarm_why_why_analyses")
    op.drop_index("ix_alarm_investigations_alarm_event_id", table_name="alarm_investigations")
    op.drop_table("alarm_investigations")

    op.drop_constraint("ck_alarm_events_resolution_type", "alarm_events", type_="check")
    op.drop_constraint("ck_alarm_events_status", "alarm_events", type_="check")
    op.create_check_constraint(
        "ck_alarm_events_status",
        "alarm_events",
        "status IN ('open','acknowledged')",
    )
    op.drop_column("alarm_events", "closed_at")
    op.drop_column("alarm_events", "resolution_type")
