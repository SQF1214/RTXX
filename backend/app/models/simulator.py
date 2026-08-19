from __future__ import annotations

from datetime import datetime

from sqlalchemy import Boolean, CheckConstraint, DateTime, Float, ForeignKey, Integer, String, Text, UniqueConstraint, func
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
            "zero_handling IN ('include_zero','exclude_zero')",
            name="ck_kpi_definitions_zero_handling",
        ),
        CheckConstraint(
            "source_type IN ('automatic','manual','computed')",
            name="ck_kpi_definitions_source_type",
        ),
        CheckConstraint(
            "computation_kind IN ('input','rollup','formula','temporal')",
            name="ck_kpi_definitions_computation_kind",
        ),
        CheckConstraint(
            "manual_frequency IS NULL OR manual_frequency IN ('shift','daily','weekly','monthly')",
            name="ck_kpi_definitions_manual_frequency",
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
    # How zero values are treated in KPI aggregations/charts:
    # include_zero = 0 is a valid measurement; exclude_zero = 0 means "no production".
    zero_handling: Mapped[str] = mapped_column(
        String(16), nullable=False, default="exclude_zero", server_default="exclude_zero"
    )
    # Desired direction for this KPI: True = higher is better (e.g. OEE, output);
    # False = lower is better (e.g. downtime, losses). Used to judge whether a
    # countermeasure's before/after effect is positive or negative.
    higher_better: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, server_default="true")
    history_start: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    history_end: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    frequency_seconds: Mapped[int] = mapped_column(Integer, nullable=False, default=60)
    pattern: Mapped[str] = mapped_column(String(20), nullable=False, default="random_walk")
    source_type: Mapped[str] = mapped_column(
        String(16), nullable=False, default="automatic", server_default="automatic"
    )
    is_simulated: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, server_default="true")
    # Only meaningful for manual source_type: how often the value is collected via a form.
    manual_frequency: Mapped[str | None] = mapped_column(String(16), nullable=True)
    # How this instance is produced: manually/automatically entered (input),
    # aggregated up the org hierarchy (rollup), re-aggregated over time (temporal),
    # or derived from same-scope KPIs (formula).
    computation_kind: Mapped[str] = mapped_column(
        String(16), nullable=False, default="input", server_default="input"
    )
    # For tree-created (explicit-source) derived data points: the aggregation.
    # rollup: sum|avg|min|max ; temporal: sum|avg|last. (metric-materialized
    # instances instead carry their config on the derivation.)
    agg_method: Mapped[str | None] = mapped_column(String(16), nullable=True)
    temporal_period: Mapped[str | None] = mapped_column(String(16), nullable=True)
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


class KpiDefinitionSource(Base):
    """Explicit source link for a tree-created derived data point: a rollup
    aggregates many sources; a temporal has one source."""

    __tablename__ = "kpi_definition_sources"
    __table_args__ = (
        UniqueConstraint("derived_id", "source_id", name="uq_kpi_definition_source"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    derived_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=False
    )
    source_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=False
    )


class KpiAlarmThreshold(Base):
    __tablename__ = "kpi_alarm_thresholds"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    kpi_definition_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), unique=True, index=True, nullable=False
    )
    # Two-level limits used by every data point (yellow=warn, red=crit), for both
    # manual-input and automatic/simulated live evaluation. All optional; any subset
    # may be maintained.
    warn_low: Mapped[float | None] = mapped_column(Float, nullable=True)
    warn_high: Mapped[float | None] = mapped_column(Float, nullable=True)
    crit_low: Mapped[float | None] = mapped_column(Float, nullable=True)
    crit_high: Mapped[float | None] = mapped_column(Float, nullable=True)
    is_enabled: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, server_default="true")
    # ── Handling workflow ────────────────────────────────────────────────
    # Required resolution for a single alarm of each severity: one of
    # ``ack_close`` / ``investigation`` / ``why_why``.
    red_action: Mapped[str] = mapped_column(
        String(16), nullable=False, default="why_why", server_default="why_why"
    )
    yellow_action: Mapped[str] = mapped_column(
        String(16), nullable=False, default="ack_close", server_default="ack_close"
    )
    # Point-count escalation: within the last ``*_escalation_window`` data points,
    # if at least ``*_escalation_count`` reached that severity's band, the alarm's
    # required action escalates to ``*_escalation_action``. Null action disables it.
    red_escalation_action: Mapped[str | None] = mapped_column(String(16), nullable=True)
    red_escalation_window: Mapped[int | None] = mapped_column(Integer, nullable=True)
    red_escalation_count: Mapped[int | None] = mapped_column(Integer, nullable=True)
    yellow_escalation_action: Mapped[str | None] = mapped_column(String(16), nullable=True)
    yellow_escalation_window: Mapped[int | None] = mapped_column(Integer, nullable=True)
    yellow_escalation_count: Mapped[int | None] = mapped_column(Integer, nullable=True)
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
        CheckConstraint("severity IN ('warning','critical')", name="ck_alarm_events_severity"),
        CheckConstraint(
            "status IN ('open','acknowledged','to_be_closed','closed')",
            name="ck_alarm_events_status",
        ),
        CheckConstraint(
            "resolution_type IS NULL OR resolution_type IN ('quick_close','investigation','why_why','whywhy_report')",
            name="ck_alarm_events_resolution_type",
        ),
        CheckConstraint(
            "(kpi_definition_id IS NOT NULL) <> (equipment_alarm_rule_id IS NOT NULL)",
            name="ck_alarm_events_exact_source",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    kpi_definition_id: Mapped[int | None] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=True
    )
    equipment_alarm_rule_id: Mapped[int | None] = mapped_column(
        ForeignKey("equipment_alarm_rules.id", ondelete="CASCADE"), index=True, nullable=True
    )
    assigned_user_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id", ondelete="SET NULL"), index=True, nullable=True
    )
    handling_person_id: Mapped[int | None] = mapped_column(
        ForeignKey("shift_workers.id", ondelete="SET NULL"), index=True, nullable=True
    )
    kind: Mapped[str] = mapped_column(String(8), nullable=False)
    # Which band was breached: warning (yellow) or critical (red).
    severity: Mapped[str] = mapped_column(
        String(8), nullable=False, default="critical", server_default="critical"
    )
    threshold_value: Mapped[float] = mapped_column(Float, nullable=False)
    value: Mapped[float] = mapped_column(Float, nullable=False)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="open", server_default="open")
    resolution_type: Mapped[str | None] = mapped_column(String(20), nullable=True)
    closure_cause: Mapped[str | None] = mapped_column(String(2000), nullable=True)
    checklist_data: Mapped[dict[str, bool]] = mapped_column(
        JSONB, nullable=False, default=dict, server_default="{}"
    )
    handling_description: Mapped[str | None] = mapped_column(Text, nullable=True)
    root_cause: Mapped[str | None] = mapped_column(String(2000), nullable=True)
    # Required resolution action derived from the KPI's handling policy at the time
    # the alarm was raised/updated: ack_close / investigation / why_why (or null when
    # the KPI has no policy — the UI then shows the generic Resolve menu).
    required_action: Mapped[str | None] = mapped_column(String(16), nullable=True)
    # Optional link to a standalone Why-Why Report (Close Loop → Why-Why workspace).
    # When set, the alarm can only close once that report is completed.
    whywhy_report_id: Mapped[int | None] = mapped_column(
        ForeignKey("whywhy_reports.id", ondelete="SET NULL"), index=True, nullable=True
    )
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

    kpi_definition: Mapped[KpiDefinition | None] = relationship()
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
