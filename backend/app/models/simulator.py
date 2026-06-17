from __future__ import annotations

from datetime import datetime

from sqlalchemy import Boolean, CheckConstraint, DateTime, Float, ForeignKey, Integer, String, func
from sqlalchemy.dialects.postgresql import JSONB
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class DataBusinessArea(Base):
    __tablename__ = "data_business_areas"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    name: Mapped[str] = mapped_column(String(120), nullable=False, unique=True)
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, server_default="true")
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    kpi_definitions: Mapped[list[KpiDefinition]] = relationship(back_populates="data_business_area")


class KpiDefinition(Base):
    __tablename__ = "kpi_definitions"
    __table_args__ = (
        CheckConstraint(
            "owner_kind IN ('plant','mu','hpt','machine')",
            name="ck_kpi_definitions_owner_kind",
        ),
        CheckConstraint(
            "value_type IN ('decimal','integer')",
            name="ck_kpi_definitions_value_type",
        ),
        CheckConstraint(
            "source_type IN ('automatic','manual')",
            name="ck_kpi_definitions_source_type",
        ),
        CheckConstraint(
            """
            (
                owner_kind = 'plant'
                AND plant_id IS NOT NULL
                AND manufacturing_unit_id IS NULL
                AND hpt_id IS NULL
                AND machine_id IS NULL
            )
            OR (
                owner_kind = 'mu'
                AND plant_id IS NULL
                AND manufacturing_unit_id IS NOT NULL
                AND hpt_id IS NULL
                AND machine_id IS NULL
            )
            OR (
                owner_kind = 'hpt'
                AND plant_id IS NULL
                AND manufacturing_unit_id IS NULL
                AND hpt_id IS NOT NULL
                AND machine_id IS NULL
            )
            OR (
                owner_kind = 'machine'
                AND plant_id IS NULL
                AND manufacturing_unit_id IS NULL
                AND hpt_id IS NULL
                AND machine_id IS NOT NULL
            )
            """,
            name="ck_kpi_definitions_exact_owner",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    owner_kind: Mapped[str] = mapped_column(String(16), nullable=False, default="machine", server_default="machine")
    plant_id: Mapped[int | None] = mapped_column(
        ForeignKey("plants.id", ondelete="CASCADE"), index=True, nullable=True
    )
    manufacturing_unit_id: Mapped[int | None] = mapped_column(
        ForeignKey("manufacturing_units.id", ondelete="CASCADE"), index=True, nullable=True
    )
    hpt_id: Mapped[int | None] = mapped_column(
        ForeignKey("high_performance_teams.id", ondelete="CASCADE"), index=True, nullable=True
    )
    machine_id: Mapped[int | None] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=True
    )
    data_business_area_id: Mapped[int | None] = mapped_column(
        ForeignKey("data_business_areas.id", ondelete="SET NULL"), index=True, nullable=True
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    unit: Mapped[str] = mapped_column(String(32), nullable=False)
    min_value: Mapped[float] = mapped_column(Float, nullable=False)
    max_value: Mapped[float] = mapped_column(Float, nullable=False)
    value_type: Mapped[str] = mapped_column(String(16), nullable=False, default="decimal", server_default="decimal")
    history_start: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    history_end: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    frequency_seconds: Mapped[int] = mapped_column(Integer, nullable=False, default=60)
    pattern: Mapped[str] = mapped_column(String(20), nullable=False, default="random_walk")
    source_type: Mapped[str] = mapped_column(
        String(16), nullable=False, default="automatic", server_default="automatic"
    )
    is_simulated: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, server_default="true")
    data_hub_topic: Mapped[str | None] = mapped_column(String(255), nullable=True)
    is_live: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    data_points: Mapped[list[KpiDataPoint]] = relationship(
        back_populates="kpi_definition", cascade="all, delete-orphan"
    )
    data_business_area: Mapped[DataBusinessArea | None] = relationship(back_populates="kpi_definitions")


class KpiDataPoint(Base):
    __tablename__ = "kpi_data_points"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    kpi_definition_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=False
    )
    timestamp: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, index=True)
    value: Mapped[float] = mapped_column(Float, nullable=False)

    kpi_definition: Mapped[KpiDefinition] = relationship(back_populates="data_points")


class KpiAlarmThreshold(Base):
    __tablename__ = "kpi_alarm_thresholds"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    kpi_definition_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), unique=True, index=True, nullable=False
    )
    low_value: Mapped[float | None] = mapped_column(Float, nullable=True)
    high_value: Mapped[float | None] = mapped_column(Float, nullable=True)
    is_enabled: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, server_default="true")
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    kpi_definition: Mapped[KpiDefinition] = relationship()


class AlarmEvent(Base):
    __tablename__ = "alarm_events"
    __table_args__ = (
        CheckConstraint("kind IN ('low','high')", name="ck_alarm_events_kind"),
        CheckConstraint("status IN ('open','acknowledged','closed')", name="ck_alarm_events_status"),
        CheckConstraint(
            "resolution_type IS NULL OR resolution_type IN ('quick_close','investigation','why_why')",
            name="ck_alarm_events_resolution_type",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    kpi_definition_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=False
    )
    kind: Mapped[str] = mapped_column(String(8), nullable=False)
    threshold_value: Mapped[float] = mapped_column(Float, nullable=False)
    value: Mapped[float] = mapped_column(Float, nullable=False)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="open", server_default="open")
    resolution_type: Mapped[str | None] = mapped_column(String(20), nullable=True)
    triggered_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, index=True)
    acknowledged_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    closed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    # Edge-trigger dedup: while an alarm is active these track the ongoing breach so we
    # do not create a new row on every breaching data point.
    breach_count: Mapped[int] = mapped_column(Integer, nullable=False, default=1, server_default="1")
    last_value: Mapped[float | None] = mapped_column(Float, nullable=True)
    last_triggered_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    recovered_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )

    kpi_definition: Mapped[KpiDefinition] = relationship()
    investigation: Mapped[AlarmInvestigation | None] = relationship(
        back_populates="alarm_event", cascade="all, delete-orphan", uselist=False
    )
    why_why: Mapped[AlarmWhyWhy | None] = relationship(
        back_populates="alarm_event", cascade="all, delete-orphan", uselist=False
    )


class AlarmInvestigation(Base):
    """Lightweight investigation report attached to an alarm event."""

    __tablename__ = "alarm_investigations"
    __table_args__ = (
        CheckConstraint("status IN ('draft','submitted')", name="ck_alarm_investigations_status"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    alarm_event_id: Mapped[int] = mapped_column(
        ForeignKey("alarm_events.id", ondelete="CASCADE"), index=True, unique=True, nullable=False
    )
    problem_description: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    immediate_action: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    suspected_cause: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    corrective_action: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    responsible_person: Mapped[str] = mapped_column(String(120), nullable=False, default="")
    target_date: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="draft", server_default="draft")
    submitted_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    alarm_event: Mapped[AlarmEvent] = relationship(back_populates="investigation")


class AlarmWhyWhy(Base):
    """Detailed 5-why root cause analysis attached to an alarm event."""

    __tablename__ = "alarm_why_why_analyses"
    __table_args__ = (
        CheckConstraint("status IN ('draft','submitted')", name="ck_alarm_why_why_status"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    alarm_event_id: Mapped[int] = mapped_column(
        ForeignKey("alarm_events.id", ondelete="CASCADE"), index=True, unique=True, nullable=False
    )
    problem_statement: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    whys: Mapped[list[str]] = mapped_column(JSONB, nullable=False, default=list)
    root_cause: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    corrective_action: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    preventive_action: Mapped[str] = mapped_column(String(2000), nullable=False, default="")
    responsible_person: Mapped[str] = mapped_column(String(120), nullable=False, default="")
    target_date: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="draft", server_default="draft")
    submitted_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    alarm_event: Mapped[AlarmEvent] = relationship(back_populates="why_why")
