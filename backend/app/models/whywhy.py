from __future__ import annotations

from datetime import datetime

from sqlalchemy import (
    Boolean,
    CheckConstraint,
    DateTime,
    ForeignKey,
    Integer,
    String,
    Text,
    func,
)
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class WhyWhyMachineType(Base):
    """Top level of the Why-Why master-data tree (independent of plant hierarchy)."""

    __tablename__ = "whywhy_machine_types"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    code: Mapped[str | None] = mapped_column(String(64), nullable=True)
    name: Mapped[str] = mapped_column(String(120), nullable=False)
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
            "status IN ('draft','submitted')", name="ck_whywhy_reports_status"
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    failure_mode_id: Mapped[int] = mapped_column(
        ForeignKey("whywhy_failure_modes.id", ondelete="CASCADE"), index=True, nullable=False
    )
    title: Mapped[str] = mapped_column(String(200), nullable=False, default="Why-Why Report")
    version: Mapped[int] = mapped_column(Integer, nullable=False, default=1)
    incident_description: Mapped[str | None] = mapped_column(Text, nullable=True)
    problem_statement: Mapped[str | None] = mapped_column(Text, nullable=True)
    occurred_at: Mapped[str | None] = mapped_column(String(50), nullable=True)
    downtime_minutes: Mapped[int | None] = mapped_column(Integer, nullable=True)
    impact: Mapped[str | None] = mapped_column(Text, nullable=True)
    yy_summary: Mapped[str | None] = mapped_column(Text, nullable=True)
    reporter: Mapped[str | None] = mapped_column(String(100), nullable=True)
    shift: Mapped[str | None] = mapped_column(String(20), nullable=True)
    occurrence_trend: Mapped[str | None] = mapped_column(String(20), nullable=True)
    status: Mapped[str] = mapped_column(String(20), nullable=False, default="draft", server_default="draft")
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
    countermeasure_type: Mapped[str | None] = mapped_column(String(20), nullable=True)
    countermeasure_level: Mapped[int | None] = mapped_column(Integer, nullable=True)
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
