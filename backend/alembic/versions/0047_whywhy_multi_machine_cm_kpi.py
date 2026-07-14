"""Why-Why: multi-machine analysis target + countermeasure ↔ machine/KPI links

Replaces the single ``md_machine_id`` / ``md_hpt_id`` analysis target on a
Why-Why report with a many-to-many set of target machines
(``whywhy_report_machines``). Adds:

- ``whywhy_report_machines`` — the machines a report covers (multi-select).
- ``whywhy_task_machines`` — machines related to a countermeasure task.
- ``whywhy_task_kpis`` — KPIs a countermeasure is explicitly associated with;
  this drives the KPI History & Countermeasures analysis (the previous
  alarm/HPT auto-spread is dropped).
- ``whywhy_reports.trigger_note`` — free-text note for what triggered the
  Why-Why (auto-filled from an alarm when started from one).

Existing Why-Why reports are wiped (per product decision) so the new
multi-machine model starts clean.

Revision ID: 0047_whywhy_multi_machine_cm_kpi
Revises: 0046_add_whywhy_report_md_hpt
Create Date: 2026-07-13
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0047_whywhy_multi_machine_cm_kpi"
down_revision = "0046_add_whywhy_report_md_hpt"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Wipe existing reports (cascades to nodes/tasks/photos/logs/approvals).
    op.execute("DELETE FROM whywhy_reports")

    # New free-text trigger note.
    op.add_column("whywhy_reports", sa.Column("trigger_note", sa.Text(), nullable=True))

    # Drop the single-target columns.
    op.drop_index("ix_whywhy_reports_md_hpt_id", table_name="whywhy_reports")
    op.drop_constraint("fk_whywhy_reports_md_hpt_id", "whywhy_reports", type_="foreignkey")
    op.drop_column("whywhy_reports", "md_hpt_id")

    op.drop_index("ix_whywhy_reports_md_machine_id", table_name="whywhy_reports")
    op.drop_constraint("fk_whywhy_reports_md_machine_id", "whywhy_reports", type_="foreignkey")
    op.drop_column("whywhy_reports", "md_machine_id")

    # Report ↔ machines (analysis target).
    op.create_table(
        "whywhy_report_machines",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("report_id", sa.Integer(), nullable=False),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.ForeignKeyConstraint(["report_id"], ["whywhy_reports.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.UniqueConstraint("report_id", "machine_id", name="uq_whywhy_report_machine"),
    )
    op.create_index("ix_whywhy_report_machines_report_id", "whywhy_report_machines", ["report_id"])
    op.create_index("ix_whywhy_report_machines_machine_id", "whywhy_report_machines", ["machine_id"])

    # Task ↔ machines (related machines for a countermeasure).
    op.create_table(
        "whywhy_task_machines",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("task_id", sa.Integer(), nullable=False),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.ForeignKeyConstraint(["task_id"], ["whywhy_tasks.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.UniqueConstraint("task_id", "machine_id", name="uq_whywhy_task_machine"),
    )
    op.create_index("ix_whywhy_task_machines_task_id", "whywhy_task_machines", ["task_id"])
    op.create_index("ix_whywhy_task_machines_machine_id", "whywhy_task_machines", ["machine_id"])

    # Task ↔ KPIs (explicit countermeasure ↔ KPI association).
    op.create_table(
        "whywhy_task_kpis",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("task_id", sa.Integer(), nullable=False),
        sa.Column("kpi_definition_id", sa.Integer(), nullable=False),
        sa.ForeignKeyConstraint(["task_id"], ["whywhy_tasks.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["kpi_definition_id"], ["kpi_definitions.id"], ondelete="CASCADE"),
        sa.UniqueConstraint("task_id", "kpi_definition_id", name="uq_whywhy_task_kpi"),
    )
    op.create_index("ix_whywhy_task_kpis_task_id", "whywhy_task_kpis", ["task_id"])
    op.create_index("ix_whywhy_task_kpis_kpi_definition_id", "whywhy_task_kpis", ["kpi_definition_id"])


def downgrade() -> None:
    op.drop_index("ix_whywhy_task_kpis_kpi_definition_id", table_name="whywhy_task_kpis")
    op.drop_index("ix_whywhy_task_kpis_task_id", table_name="whywhy_task_kpis")
    op.drop_table("whywhy_task_kpis")

    op.drop_index("ix_whywhy_task_machines_machine_id", table_name="whywhy_task_machines")
    op.drop_index("ix_whywhy_task_machines_task_id", table_name="whywhy_task_machines")
    op.drop_table("whywhy_task_machines")

    op.drop_index("ix_whywhy_report_machines_machine_id", table_name="whywhy_report_machines")
    op.drop_index("ix_whywhy_report_machines_report_id", table_name="whywhy_report_machines")
    op.drop_table("whywhy_report_machines")

    op.add_column("whywhy_reports", sa.Column("md_machine_id", sa.Integer(), nullable=True))
    op.create_foreign_key(
        "fk_whywhy_reports_md_machine_id",
        "whywhy_reports",
        "machines",
        ["md_machine_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_index("ix_whywhy_reports_md_machine_id", "whywhy_reports", ["md_machine_id"])

    op.add_column("whywhy_reports", sa.Column("md_hpt_id", sa.Integer(), nullable=True))
    op.create_foreign_key(
        "fk_whywhy_reports_md_hpt_id",
        "whywhy_reports",
        "high_performance_teams",
        ["md_hpt_id"],
        ["id"],
        ondelete="SET NULL",
    )
    op.create_index("ix_whywhy_reports_md_hpt_id", "whywhy_reports", ["md_hpt_id"])

    op.drop_column("whywhy_reports", "trigger_note")
