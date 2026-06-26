"""add whywhy report feature tables

Revision ID: 0029_add_whywhy_report
Revises: 0028_add_machine_type
Create Date: 2026-06-23 09:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0029_add_whywhy_report"
down_revision = "0028_add_machine_type"
branch_labels = None
depends_on = None


def _timestamps() -> list[sa.Column]:
    return [
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
    ]


def upgrade() -> None:
    op.create_table(
        "whywhy_machine_types",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("name", sa.String(120), nullable=False),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        *_timestamps(),
    )

    op.create_table(
        "whywhy_machines",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "machine_type_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_machine_types.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("code", sa.String(64), nullable=False),
        sa.Column("name", sa.String(120), nullable=True),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        *_timestamps(),
    )
    op.create_index("ix_whywhy_machines_machine_type_id", "whywhy_machines", ["machine_type_id"])

    op.create_table(
        "whywhy_components",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "machine_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_machines.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("name", sa.String(120), nullable=False),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        *_timestamps(),
    )
    op.create_index("ix_whywhy_components_machine_id", "whywhy_components", ["machine_id"])

    op.create_table(
        "whywhy_equipments",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "component_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_components.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("code", sa.String(64), nullable=False),
        sa.Column("name", sa.String(120), nullable=True),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        *_timestamps(),
    )
    op.create_index("ix_whywhy_equipments_component_id", "whywhy_equipments", ["component_id"])

    op.create_table(
        "whywhy_failure_modes",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "equipment_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_equipments.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("failure_mode", sa.String(200), nullable=False),
        sa.Column("description", sa.Text(), nullable=True),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        *_timestamps(),
    )
    op.create_index("ix_whywhy_failure_modes_equipment_id", "whywhy_failure_modes", ["equipment_id"])

    op.create_table(
        "whywhy_reports",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "failure_mode_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_failure_modes.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("title", sa.String(200), nullable=False, server_default="Why-Why Report"),
        sa.Column("version", sa.Integer(), nullable=False, server_default="1"),
        sa.Column("incident_description", sa.Text(), nullable=True),
        sa.Column("problem_statement", sa.Text(), nullable=True),
        sa.Column("occurred_at", sa.String(50), nullable=True),
        sa.Column("downtime_minutes", sa.Integer(), nullable=True),
        sa.Column("impact", sa.Text(), nullable=True),
        sa.Column("yy_summary", sa.Text(), nullable=True),
        sa.Column("reporter", sa.String(100), nullable=True),
        sa.Column("shift", sa.String(20), nullable=True),
        sa.Column("occurrence_trend", sa.String(20), nullable=True),
        sa.Column("status", sa.String(20), nullable=False, server_default="draft"),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("submitted_at", sa.DateTime(timezone=True), nullable=True),
        *_timestamps(),
        sa.CheckConstraint("status IN ('draft','submitted')", name="ck_whywhy_reports_status"),
    )
    op.create_index("ix_whywhy_reports_failure_mode_id", "whywhy_reports", ["failure_mode_id"])

    op.create_table(
        "whywhy_nodes",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "report_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_reports.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column(
            "parent_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_nodes.id", ondelete="CASCADE"),
            nullable=True,
        ),
        sa.Column("level", sa.Integer(), nullable=False, server_default="1"),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("title", sa.String(300), nullable=False),
        sa.Column("description", sa.Text(), nullable=True),
        sa.Column("is_irrelevant", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("is_root_cause", sa.Boolean(), nullable=False, server_default=sa.false()),
        *_timestamps(),
    )
    op.create_index("ix_whywhy_nodes_report_id", "whywhy_nodes", ["report_id"])
    op.create_index("ix_whywhy_nodes_parent_id", "whywhy_nodes", ["parent_id"])

    op.create_table(
        "whywhy_tasks",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "report_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_reports.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column(
            "why_node_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_nodes.id", ondelete="SET NULL"),
            nullable=True,
        ),
        sa.Column("corrective_action", sa.Text(), nullable=True),
        sa.Column("countermeasure_type", sa.String(20), nullable=True),
        sa.Column("countermeasure_level", sa.Integer(), nullable=True),
        sa.Column("responsible", sa.String(100), nullable=True),
        sa.Column("verifier", sa.String(100), nullable=True),
        sa.Column("due_date", sa.String(20), nullable=True),
        sa.Column("completion_date", sa.String(20), nullable=True),
        sa.Column("verification_date", sa.String(20), nullable=True),
        sa.Column("completion_summary", sa.Text(), nullable=True),
        sa.Column("verification", sa.Text(), nullable=True),
        sa.Column("verification_status", sa.String(40), nullable=False, server_default="open"),
        sa.Column("is_completed", sa.Boolean(), nullable=False, server_default=sa.false()),
        *_timestamps(),
        sa.CheckConstraint(
            "verification_status IN ('open','pending_verification','verified')",
            name="ck_whywhy_tasks_verification_status",
        ),
    )
    op.create_index("ix_whywhy_tasks_report_id", "whywhy_tasks", ["report_id"])
    op.create_index("ix_whywhy_tasks_why_node_id", "whywhy_tasks", ["why_node_id"])


def downgrade() -> None:
    op.drop_table("whywhy_tasks")
    op.drop_table("whywhy_nodes")
    op.drop_table("whywhy_reports")
    op.drop_table("whywhy_failure_modes")
    op.drop_table("whywhy_equipments")
    op.drop_table("whywhy_components")
    op.drop_table("whywhy_machines")
    op.drop_table("whywhy_machine_types")
