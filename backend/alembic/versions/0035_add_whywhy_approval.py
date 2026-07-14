"""add Why-Why approval workflow (YY levels, approval flows, report approval fields)

Revision ID: 0035_add_whywhy_approval
Revises: 0034_add_form_scope
Create Date: 2026-07-05
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op

revision = "0035_add_whywhy_approval"
down_revision = "0034_add_form_scope"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # --- YY levels --------------------------------------------------------- #
    op.create_table(
        "whywhy_yy_levels",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("name", sa.String(length=100), nullable=False),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_whywhy_yy_levels_name", "whywhy_yy_levels", ["name"], unique=True)

    # --- Approval flows (1 per YY level) ----------------------------------- #
    op.create_table(
        "whywhy_approval_flows",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "yy_level_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_yy_levels.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index(
        "ix_whywhy_approval_flows_yy_level_id", "whywhy_approval_flows", ["yy_level_id"], unique=True
    )

    # --- Approval flow steps ---------------------------------------------- #
    op.create_table(
        "whywhy_approval_flow_steps",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "flow_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_approval_flows.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("step_order", sa.Integer(), nullable=False),
        sa.Column("scope_level", sa.String(length=10), nullable=False, server_default="hpt"),
        sa.Column(
            "job_title_id",
            sa.Integer(),
            sa.ForeignKey("job_titles.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.CheckConstraint("scope_level IN ('plant','mu','hpt')", name="ck_whywhy_flow_step_scope"),
        sa.UniqueConstraint("flow_id", "step_order", "job_title_id", name="uq_whywhy_flow_step"),
    )
    op.create_index("ix_whywhy_approval_flow_steps_flow_id", "whywhy_approval_flow_steps", ["flow_id"])
    op.create_index(
        "ix_whywhy_approval_flow_steps_job_title_id", "whywhy_approval_flow_steps", ["job_title_id"]
    )

    # --- Report approval records ------------------------------------------ #
    op.create_table(
        "whywhy_report_approvals",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "report_id",
            sa.Integer(),
            sa.ForeignKey("whywhy_reports.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("step_order", sa.Integer(), nullable=False),
        sa.Column("scope_level", sa.String(length=10), nullable=False, server_default="hpt"),
        sa.Column("job_title_id", sa.Integer(), sa.ForeignKey("job_titles.id", ondelete="SET NULL"), nullable=True),
        sa.Column("approver_id", sa.Integer(), sa.ForeignKey("users.id", ondelete="SET NULL"), nullable=True),
        sa.Column("comment", sa.Text(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_whywhy_report_approvals_report_id", "whywhy_report_approvals", ["report_id"])

    # --- Machine type → HPT mapping --------------------------------------- #
    op.add_column(
        "whywhy_machine_types",
        sa.Column("hpt_id", sa.Integer(), nullable=True),
    )
    op.create_foreign_key(
        "fk_whywhy_machine_types_hpt_id",
        "whywhy_machine_types",
        "high_performance_teams",
        ["hpt_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_index("ix_whywhy_machine_types_hpt_id", "whywhy_machine_types", ["hpt_id"])

    # --- Report approval fields ------------------------------------------- #
    op.add_column("whywhy_reports", sa.Column("yy_level_id", sa.Integer(), nullable=True))
    op.add_column("whywhy_reports", sa.Column("md_machine_id", sa.Integer(), nullable=True))
    op.add_column("whywhy_reports", sa.Column("approval_current_step", sa.Integer(), nullable=True))
    op.create_foreign_key(
        "fk_whywhy_reports_yy_level_id",
        "whywhy_reports",
        "whywhy_yy_levels",
        ["yy_level_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_foreign_key(
        "fk_whywhy_reports_md_machine_id",
        "whywhy_reports",
        "machines",
        ["md_machine_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_index("ix_whywhy_reports_yy_level_id", "whywhy_reports", ["yy_level_id"])
    op.create_index("ix_whywhy_reports_md_machine_id", "whywhy_reports", ["md_machine_id"])

    # Migrate the status domain: submitted → pending_approval, then swap the check.
    op.drop_constraint("ck_whywhy_reports_status", "whywhy_reports", type_="check")
    op.execute("UPDATE whywhy_reports SET status = 'pending_approval' WHERE status = 'submitted'")
    op.create_check_constraint(
        "ck_whywhy_reports_status",
        "whywhy_reports",
        "status IN ('draft','pending_approval','approved','revision_required')",
    )


def downgrade() -> None:
    op.drop_constraint("ck_whywhy_reports_status", "whywhy_reports", type_="check")
    op.execute("UPDATE whywhy_reports SET status = 'submitted' WHERE status IN ('pending_approval','approved','revision_required')")
    op.create_check_constraint(
        "ck_whywhy_reports_status",
        "whywhy_reports",
        "status IN ('draft','submitted')",
    )

    op.drop_index("ix_whywhy_reports_md_machine_id", table_name="whywhy_reports")
    op.drop_index("ix_whywhy_reports_yy_level_id", table_name="whywhy_reports")
    op.drop_constraint("fk_whywhy_reports_md_machine_id", "whywhy_reports", type_="foreignkey")
    op.drop_constraint("fk_whywhy_reports_yy_level_id", "whywhy_reports", type_="foreignkey")
    op.drop_column("whywhy_reports", "approval_current_step")
    op.drop_column("whywhy_reports", "md_machine_id")
    op.drop_column("whywhy_reports", "yy_level_id")

    op.drop_index("ix_whywhy_machine_types_hpt_id", table_name="whywhy_machine_types")
    op.drop_constraint("fk_whywhy_machine_types_hpt_id", "whywhy_machine_types", type_="foreignkey")
    op.drop_column("whywhy_machine_types", "hpt_id")

    op.drop_index("ix_whywhy_report_approvals_report_id", table_name="whywhy_report_approvals")
    op.drop_table("whywhy_report_approvals")

    op.drop_index("ix_whywhy_approval_flow_steps_job_title_id", table_name="whywhy_approval_flow_steps")
    op.drop_index("ix_whywhy_approval_flow_steps_flow_id", table_name="whywhy_approval_flow_steps")
    op.drop_table("whywhy_approval_flow_steps")

    op.drop_index("ix_whywhy_approval_flows_yy_level_id", table_name="whywhy_approval_flows")
    op.drop_table("whywhy_approval_flows")

    op.drop_index("ix_whywhy_yy_levels_name", table_name="whywhy_yy_levels")
    op.drop_table("whywhy_yy_levels")
