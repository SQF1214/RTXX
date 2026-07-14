from __future__ import annotations

from datetime import datetime

from sqlalchemy import (
    Boolean,
    CheckConstraint,
    DateTime,
    Float,
    ForeignKey,
    Integer,
    String,
    Text,
    UniqueConstraint,
    func,
)
from sqlalchemy.dialects.postgresql import JSONB
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class WhyWhyMachineType(Base):
    """Top level of the Why-Why master-data tree (independent of plant hierarchy).

    ``hpt_id`` explicitly maps this Why-Why machine type to a master-data
    High-Performance-Team. That HPT (and the plant/MU above it) is the
    organisation anchor used for report approval routing.
    """

    __tablename__ = "whywhy_machine_types"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    code: Mapped[str | None] = mapped_column(String(64), nullable=True)
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    hpt_id: Mapped[int | None] = mapped_column(
        ForeignKey("high_performance_teams.id", ondelete="SET NULL"), index=True, nullable=True
    )
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    machines: Mapped[list[WhyWhyMachine]] = relationship(
        back_populates="machine_type", cascade="all, delete-orphan", order_by="WhyWhyMachine.sort_order"
    )


class WhyWhyMachine(Base):
    __tablename__ = "whywhy_machines"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_type_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_machine_types.id", ondelete="CASCADE"), index=True, nullable=False
    )
    code: Mapped[str] = mapped_column(String(64), nullable=False)
    name: Mapped[str | None] = mapped_column(String(120), nullable=True)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    machine_type: Mapped[WhyWhyMachineType] = relationship(back_populates="machines")
    components: Mapped[list[WhyWhyComponent]] = relationship(
        back_populates="machine", cascade="all, delete-orphan", order_by="WhyWhyComponent.sort_order"
    )


class WhyWhyComponent(Base):
    __tablename__ = "whywhy_components"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_machines.id", ondelete="CASCADE"), index=True, nullable=False
    )
    code: Mapped[str | None] = mapped_column(String(64), nullable=True)
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    machine: Mapped[WhyWhyMachine] = relationship(back_populates="components")
    equipments: Mapped[list[WhyWhyEquipment]] = relationship(
        back_populates="component", cascade="all, delete-orphan", order_by="WhyWhyEquipment.sort_order"
    )


class WhyWhyEquipment(Base):
    __tablename__ = "whywhy_equipments"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    component_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_components.id", ondelete="CASCADE"), index=True, nullable=False
    )
    code: Mapped[str] = mapped_column(String(64), nullable=False)
    name: Mapped[str | None] = mapped_column(String(120), nullable=True)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    component: Mapped[WhyWhyComponent] = relationship(back_populates="equipments")
    failure_modes: Mapped[list[WhyWhyFailureMode]] = relationship(
        back_populates="equipment", cascade="all, delete-orphan", order_by="WhyWhyFailureMode.sort_order"
    )


class WhyWhyFailureMode(Base):
    __tablename__ = "whywhy_failure_modes"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    equipment_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_equipments.id", ondelete="CASCADE"), index=True, nullable=False
    )
    code: Mapped[str | None] = mapped_column(String(64), nullable=True)
    failure_mode: Mapped[str] = mapped_column(String(200), nullable=False)
    description: Mapped[str | None] = mapped_column(Text, nullable=True)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    equipment: Mapped[WhyWhyEquipment] = relationship(back_populates="failure_modes")
    reports: Mapped[list[WhyWhyReport]] = relationship(
        back_populates="failure_mode", cascade="all, delete-orphan", order_by="WhyWhyReport.version"
    )


class WhyWhyReport(Base):
    """A versioned Why-Why (5-Why) root-cause analysis report for a failure mode."""

    __tablename__ = "whywhy_reports"
    __table_args__ = (
        CheckConstraint(
            "status IN ('draft','pending_approval','approved','revision_required')",
            name="ck_whywhy_reports_status",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    failure_mode_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_failure_modes.id", ondelete="CASCADE"), index=True, nullable=False
    )
    yy_level_id: Mapped[int | None] = mapped_column(
        ForeignKey("whywhy_yy_levels.id", ondelete="SET NULL"), index=True, nullable=True
    )
    title: Mapped[str] = mapped_column(String(200), nullable=False, default="Why-Why Report")
    version: Mapped[int] = mapped_column(Integer, nullable=False, default=1)
    incident_description: Mapped[str | None] = mapped_column(Text, nullable=True)
    problem_statement: Mapped[str | None] = mapped_column(Text, nullable=True)
    occurred_at: Mapped[str | None] = mapped_column(String(50), nullable=True)
    downtime_minutes: Mapped[int | None] = mapped_column(Integer, nullable=True)
    impact: Mapped[str | None] = mapped_column(Text, nullable=True)
    yy_summary: Mapped[str | None] = mapped_column(Text, nullable=True)
    # Free-text note recording what triggered this Why-Why. Auto-filled with the
    # alarm details when started from a KPI alarm; blank for manual reports.
    # Purely informational — it drives no downstream logic.
    trigger_note: Mapped[str | None] = mapped_column(Text, nullable=True)
    reporter: Mapped[str | None] = mapped_column(String(100), nullable=True)
    shift: Mapped[str | None] = mapped_column(String(20), nullable=True)
    occurrence_trend: Mapped[str | None] = mapped_column(String(20), nullable=True)
    status: Mapped[str] = mapped_column(String(20), nullable=False, default="draft", server_default="draft")
    approval_current_step: Mapped[int | None] = mapped_column(Integer, nullable=True)
    # Set when a "need re-evaluation" report is reviewed and manually closed (no
    # approval). Once set, the report counts as closed regardless of CM effect.
    reeval_confirmed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    submitted_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    failure_mode: Mapped[WhyWhyFailureMode] = relationship(back_populates="reports")
    why_nodes: Mapped[list[WhyWhyNode]] = relationship(
        back_populates="report", cascade="all, delete-orphan"
    )
    tasks: Mapped[list[WhyWhyTask]] = relationship(
        back_populates="report", cascade="all, delete-orphan"
    )
    approvals: Mapped[list[WhyWhyReportApproval]] = relationship(
        back_populates="report", cascade="all, delete-orphan"
    )
    machine_links: Mapped[list[WhyWhyReportMachine]] = relationship(
        back_populates="report", cascade="all, delete-orphan"
    )


class WhyWhyReportMachine(Base):
    """Analysis target: the master-data machines a Why-Why report covers.

    A report may target one or more machines (all under the same HPT that the
    report's Why-Why machine type maps to)."""

    __tablename__ = "whywhy_report_machines"
    __table_args__ = (
        UniqueConstraint("report_id", "machine_id", name="uq_whywhy_report_machine"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    report_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_reports.id", ondelete="CASCADE"), index=True, nullable=False
    )
    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=False
    )

    report: Mapped[WhyWhyReport] = relationship(back_populates="machine_links")


class WhyWhyNode(Base):
    """A node in the 5-Why tree. Root node has parent_id NULL and level 1."""

    __tablename__ = "whywhy_nodes"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    report_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_reports.id", ondelete="CASCADE"), index=True, nullable=False
    )
    parent_id: Mapped[int | None] = mapped_column(
        ForeignKey("whywhy_nodes.id", ondelete="CASCADE"), index=True, nullable=True
    )
    level: Mapped[int] = mapped_column(Integer, nullable=False, default=1)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    title: Mapped[str] = mapped_column(String(300), nullable=False)
    description: Mapped[str | None] = mapped_column(Text, nullable=True)
    is_irrelevant: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    is_root_cause: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    report: Mapped[WhyWhyReport] = relationship(back_populates="why_nodes")


class WhyWhyTask(Base):
    """A countermeasure / action task linked to a (root-cause) why node."""

    __tablename__ = "whywhy_tasks"
    __table_args__ = (
        CheckConstraint(
            "verification_status IN ('open','pending_verification','verified')",
            name="ck_whywhy_tasks_verification_status",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    report_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_reports.id", ondelete="CASCADE"), index=True, nullable=False
    )
    why_node_id: Mapped[int | None] = mapped_column(
        ForeignKey("whywhy_nodes.id", ondelete="SET NULL"), index=True, nullable=True
    )
    corrective_action: Mapped[str | None] = mapped_column(Text, nullable=True)
    cm_ladder: Mapped[str | None] = mapped_column(Text, nullable=True)
    countermeasure_type: Mapped[str | None] = mapped_column(String(20), nullable=True)
    countermeasure_level: Mapped[int | None] = mapped_column(Integer, nullable=True)
    countermeasure_level_id: Mapped[int | None] = mapped_column(
        ForeignKey("whywhy_countermeasure_levels.id", ondelete="SET NULL"), index=True, nullable=True
    )
    responsible: Mapped[str | None] = mapped_column(String(100), nullable=True)
    verifier: Mapped[str | None] = mapped_column(String(100), nullable=True)
    due_date: Mapped[str | None] = mapped_column(String(20), nullable=True)
    completion_date: Mapped[str | None] = mapped_column(String(20), nullable=True)
    verification_date: Mapped[str | None] = mapped_column(String(20), nullable=True)
    completion_summary: Mapped[str | None] = mapped_column(Text, nullable=True)
    verification: Mapped[str | None] = mapped_column(Text, nullable=True)
    verification_status: Mapped[str] = mapped_column(
        String(40), nullable=False, default="open", server_default="open"
    )
    is_completed: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    report: Mapped[WhyWhyReport] = relationship(back_populates="tasks")
    machine_links: Mapped[list[WhyWhyTaskMachine]] = relationship(
        back_populates="task", cascade="all, delete-orphan"
    )
    kpi_links: Mapped[list[WhyWhyTaskKpi]] = relationship(
        back_populates="task", cascade="all, delete-orphan"
    )


class WhyWhyTaskMachine(Base):
    """Machines a countermeasure task relates to (defaults to the report's
    machines, editable within that set)."""

    __tablename__ = "whywhy_task_machines"
    __table_args__ = (
        UniqueConstraint("task_id", "machine_id", name="uq_whywhy_task_machine"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    task_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_tasks.id", ondelete="CASCADE"), index=True, nullable=False
    )
    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=False
    )

    task: Mapped[WhyWhyTask] = relationship(back_populates="machine_links")


class WhyWhyTaskKpi(Base):
    """KPIs a countermeasure task is explicitly associated with. Drives which
    countermeasures surface in the KPI History & Countermeasures analysis."""

    __tablename__ = "whywhy_task_kpis"
    __table_args__ = (
        UniqueConstraint("task_id", "kpi_definition_id", name="uq_whywhy_task_kpi"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    task_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_tasks.id", ondelete="CASCADE"), index=True, nullable=False
    )
    kpi_definition_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=False
    )

    task: Mapped[WhyWhyTask] = relationship(back_populates="kpi_links")


class WhyWhyEvalConfig(Base):
    """Singleton config for countermeasure effectiveness evaluation.

    ``window_days`` is the before/after averaging window; ``deadband_pct`` is the
    relative change (percent) within which a KPI is considered unchanged ("no
    effect"). A single row (id=1) is maintained."""

    __tablename__ = "whywhy_eval_config"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    window_days: Mapped[int] = mapped_column(Integer, nullable=False, default=30, server_default="30")
    deadband_pct: Mapped[float] = mapped_column(Float, nullable=False, default=2.0, server_default="2.0")
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )


class WhyWhyCountermeasureLevel(Base):
    """Lookup table for countermeasure levels (e.g. L1/L2 with a description)."""

    __tablename__ = "whywhy_countermeasure_levels"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    level_no: Mapped[int] = mapped_column(Integer, nullable=False)
    description: Mapped[str] = mapped_column(String(300), nullable=False)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )


class WhyWhyReportPhoto(Base):
    __tablename__ = "whywhy_report_photos"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    report_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_reports.id", ondelete="CASCADE"), index=True, nullable=False
    )
    kind: Mapped[str] = mapped_column(String(20), nullable=False, default="impact", server_default="impact")
    original_filename: Mapped[str | None] = mapped_column(String(255), nullable=True)
    stored_filename: Mapped[str] = mapped_column(String(255), nullable=False)
    content_type: Mapped[str | None] = mapped_column(String(100), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())


class WhyWhyNodePhoto(Base):
    __tablename__ = "whywhy_node_photos"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    why_node_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_nodes.id", ondelete="CASCADE"), index=True, nullable=False
    )
    original_filename: Mapped[str | None] = mapped_column(String(255), nullable=True)
    stored_filename: Mapped[str] = mapped_column(String(255), nullable=False)
    content_type: Mapped[str | None] = mapped_column(String(100), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())


class WhyWhyTaskPhoto(Base):
    __tablename__ = "whywhy_task_photos"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    task_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_tasks.id", ondelete="CASCADE"), index=True, nullable=False
    )
    original_filename: Mapped[str | None] = mapped_column(String(255), nullable=True)
    stored_filename: Mapped[str] = mapped_column(String(255), nullable=False)
    content_type: Mapped[str | None] = mapped_column(String(100), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())


class WhyWhyReportLog(Base):
    """Append-only activity log for a report (field changes, submit, approval, tasks, nodes)."""

    __tablename__ = "whywhy_report_logs"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    report_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_reports.id", ondelete="CASCADE"), index=True, nullable=False
    )
    action: Mapped[str] = mapped_column(String(60), nullable=False)
    field_name: Mapped[str | None] = mapped_column(String(120), nullable=True)
    old_value: Mapped[str | None] = mapped_column(Text, nullable=True)
    new_value: Mapped[str | None] = mapped_column(Text, nullable=True)
    actor_id: Mapped[int | None] = mapped_column(ForeignKey("users.id", ondelete="SET NULL"), nullable=True)
    extra_json: Mapped[dict | None] = mapped_column(JSONB, nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())


class WhyWhyYYLevel(Base):
    """A Why-Why analysis level (e.g. YY1/YY2). Each level may own an approval flow."""

    __tablename__ = "whywhy_yy_levels"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    name: Mapped[str] = mapped_column(String(100), unique=True, index=True, nullable=False)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    flow: Mapped[WhyWhyApprovalFlow | None] = relationship(
        back_populates="yy_level", cascade="all, delete-orphan", uselist=False
    )


class WhyWhyApprovalFlow(Base):
    """One approval flow per YY level; owns an ordered list of steps."""

    __tablename__ = "whywhy_approval_flows"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    yy_level_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_yy_levels.id", ondelete="CASCADE"), unique=True, index=True, nullable=False
    )
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    yy_level: Mapped[WhyWhyYYLevel] = relationship(back_populates="flow")
    steps: Mapped[list[WhyWhyApprovalFlowStep]] = relationship(
        back_populates="flow", cascade="all, delete-orphan", order_by="WhyWhyApprovalFlowStep.step_order"
    )


class WhyWhyApprovalFlowStep(Base):
    """One ordered approval step: an org scope level + a required job title.

    ``scope_level`` is one of ``plant`` / ``mu`` / ``hpt``. A user can act on the
    step when their job title matches and they hold an org-scope grant at that
    level that covers the report's plant/MU/HPT.
    """

    __tablename__ = "whywhy_approval_flow_steps"
    __table_args__ = (
        CheckConstraint("scope_level IN ('plant','mu','hpt')", name="ck_whywhy_flow_step_scope"),
        UniqueConstraint("flow_id", "step_order", "job_title_id", name="uq_whywhy_flow_step"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    flow_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_approval_flows.id", ondelete="CASCADE"), index=True, nullable=False
    )
    step_order: Mapped[int] = mapped_column(Integer, nullable=False)
    scope_level: Mapped[str] = mapped_column(String(10), nullable=False, default="hpt")
    job_title_id: Mapped[int] = mapped_column(
        ForeignKey("job_titles.id", ondelete="CASCADE"), index=True, nullable=False
    )
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())

    flow: Mapped[WhyWhyApprovalFlow] = relationship(back_populates="steps")


class WhyWhyReportApproval(Base):
    """An append-only record of one approval action taken on a report step."""

    __tablename__ = "whywhy_report_approvals"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    report_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_reports.id", ondelete="CASCADE"), index=True, nullable=False
    )
    step_order: Mapped[int] = mapped_column(Integer, nullable=False)
    scope_level: Mapped[str] = mapped_column(String(10), nullable=False, default="hpt")
    job_title_id: Mapped[int | None] = mapped_column(
        ForeignKey("job_titles.id", ondelete="SET NULL"), nullable=True
    )
    approver_id: Mapped[int | None] = mapped_column(ForeignKey("users.id", ondelete="SET NULL"), nullable=True)
    comment: Mapped[str | None] = mapped_column(Text, nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())

    report: Mapped[WhyWhyReport] = relationship(back_populates="approvals")