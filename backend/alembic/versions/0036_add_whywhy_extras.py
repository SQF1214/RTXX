"""add Why-Why countermeasure levels, task fields, photos and activity logs

Revision ID: 0036_add_whywhy_extras
Revises: 0035_add_whywhy_approval
Create Date: 2026-07-06
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op
from sqlalchemy.dialects import postgresql

revision = "0036_add_whywhy_extras"
down_revision = "0035_add_whywhy_approval"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # --- Countermeasure levels -------------------------------------------- #
    op.create_table(
        "whywhy_countermeasure_levels",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("level_no", sa.Integer(), nullable=False),
        sa.Column("description", sa.String(length=300), nullable=False),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )

    # --- Task extra fields ------------------------------------------------ #
    op.add_column("whywhy_tasks", sa.Column("cm_ladder", sa.Text(), nullable=True))
    op.add_column("whywhy_tasks", sa.Column("countermeasure_level_id", sa.Integer(), nullable=True))
    op.create_foreign_key(
        "fk_whywhy_tasks_cm_level_id",
        "whywhy_tasks",
        "whywhy_countermeasure_levels",
        ["countermeasure_level_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_index("ix_whywhy_tasks_cm_level_id", "whywhy_tasks", ["countermeasure_level_id"])

    # --- Photos (report / node / task) ------------------------------------ #
    op.create_table(
        "whywhy_report_photos",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("report_id", sa.Integer(), sa.ForeignKey("whywhy_reports.id", ondelete="CASCADE"), nullable=False),
        sa.Column("kind", sa.String(length=20), nullable=False, server_default="impact"),
        sa.Column("original_filename", sa.String(length=255), nullable=True),
        sa.Column("stored_filename", sa.String(length=255), nullable=False),
        sa.Column("content_type", sa.String(length=100), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_whywhy_report_photos_report_id", "whywhy_report_photos", ["report_id"])

    op.create_table(
        "whywhy_node_photos",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("why_node_id", sa.Integer(), sa.ForeignKey("whywhy_nodes.id", ondelete="CASCADE"), nullable=False),
        sa.Column("original_filename", sa.String(length=255), nullable=True),
        sa.Column("stored_filename", sa.String(length=255), nullable=False),
        sa.Column("content_type", sa.String(length=100), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_whywhy_node_photos_why_node_id", "whywhy_node_photos", ["why_node_id"])

    op.create_table(
        "whywhy_task_photos",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("task_id", sa.Integer(), sa.ForeignKey("whywhy_tasks.id", ondelete="CASCADE"), nullable=False),
        sa.Column("original_filename", sa.String(length=255), nullable=True),
        sa.Column("stored_filename", sa.String(length=255), nullable=False),
        sa.Column("content_type", sa.String(length=100), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_whywhy_task_photos_task_id", "whywhy_task_photos", ["task_id"])

    # --- Activity log ----------------------------------------------------- #
    op.create_table(
        "whywhy_report_logs",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("report_id", sa.Integer(), sa.ForeignKey("whywhy_reports.id", ondelete="CASCADE"), nullable=False),
        sa.Column("action", sa.String(length=60), nullable=False),
        sa.Column("field_name", sa.String(length=120), nullable=True),
        sa.Column("old_value", sa.Text(), nullable=True),
        sa.Column("new_value", sa.Text(), nullable=True),
        sa.Column("actor_id", sa.Integer(), sa.ForeignKey("users.id", ondelete="SET NULL"), nullable=True),
        sa.Column("extra_json", postgresql.JSONB(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_whywhy_report_logs_report_id", "whywhy_report_logs", ["report_id"])


def downgrade() -> None:
    op.drop_index("ix_whywhy_report_logs_report_id", table_name="whywhy_report_logs")
    op.drop_table("whywhy_report_logs")

    op.drop_index("ix_whywhy_task_photos_task_id", table_name="whywhy_task_photos")
    op.drop_table("whywhy_task_photos")
    op.drop_index("ix_whywhy_node_photos_why_node_id", table_name="whywhy_node_photos")
    op.drop_table("whywhy_node_photos")
    op.drop_index("ix_whywhy_report_photos_report_id", table_name="whywhy_report_photos")
    op.drop_table("whywhy_report_photos")

    op.drop_index("ix_whywhy_tasks_cm_level_id", table_name="whywhy_tasks")
    op.drop_constraint("fk_whywhy_tasks_cm_level_id", "whywhy_tasks", type_="foreignkey")
    op.drop_column("whywhy_tasks", "countermeasure_level_id")
    op.drop_column("whywhy_tasks", "cm_ladder")

    op.drop_table("whywhy_countermeasure_levels")
