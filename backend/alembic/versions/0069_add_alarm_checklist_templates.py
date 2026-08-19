"""Add alarm checklist templates.

Revision ID: 0069_alarm_checklists
Revises: 0068_sensor_alert_types
Create Date: 2026-08-15
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0069_alarm_checklists"
down_revision = "0068_sensor_alert_types"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "alarm_checklist_templates",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("name", sa.String(length=120), nullable=False, unique=True),
        sa.Column("sensor_type_id", sa.Integer(), nullable=True),
        sa.Column("alert_type_id", sa.Integer(), nullable=True),
        sa.Column("description", sa.Text(), nullable=True),
        sa.Column(
            "is_active",
            sa.Boolean(),
            nullable=False,
            server_default=sa.text("true"),
        ),
        sa.Column(
            "created_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
        sa.CheckConstraint(
            "sensor_type_id IS NOT NULL OR alert_type_id IS NOT NULL",
            name="ck_alarm_checklist_templates_scope",
        ),
        sa.ForeignKeyConstraint(
            ["sensor_type_id"], ["sensor_types.id"], ondelete="RESTRICT"
        ),
        sa.ForeignKeyConstraint(
            ["alert_type_id"], ["alert_types.id"], ondelete="RESTRICT"
        ),
    )
    op.create_index(
        "ix_alarm_checklist_templates_sensor_type_id",
        "alarm_checklist_templates",
        ["sensor_type_id"],
    )
    op.create_index(
        "ix_alarm_checklist_templates_alert_type_id",
        "alarm_checklist_templates",
        ["alert_type_id"],
    )
    op.create_table(
        "alarm_checklist_template_items",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("template_id", sa.Integer(), nullable=False),
        sa.Column("label", sa.String(length=300), nullable=False),
        sa.Column(
            "display_order", sa.Integer(), nullable=False, server_default="0"
        ),
        sa.Column(
            "is_required",
            sa.Boolean(),
            nullable=False,
            server_default=sa.text("false"),
        ),
        sa.ForeignKeyConstraint(
            ["template_id"],
            ["alarm_checklist_templates.id"],
            ondelete="CASCADE",
        ),
    )
    op.create_index(
        "ix_alarm_checklist_template_items_template_id",
        "alarm_checklist_template_items",
        ["template_id"],
    )


def downgrade() -> None:
    op.drop_index(
        "ix_alarm_checklist_template_items_template_id",
        table_name="alarm_checklist_template_items",
    )
    op.drop_table("alarm_checklist_template_items")
    op.drop_index(
        "ix_alarm_checklist_templates_alert_type_id",
        table_name="alarm_checklist_templates",
    )
    op.drop_index(
        "ix_alarm_checklist_templates_sensor_type_id",
        table_name="alarm_checklist_templates",
    )
    op.drop_table("alarm_checklist_templates")
