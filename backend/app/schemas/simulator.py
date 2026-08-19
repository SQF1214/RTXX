from __future__ import annotations

from datetime import datetime
from math import ceil, floor
from typing import Literal

from pydantic import BaseModel, Field, model_validator

KpiPattern = Literal["random_walk", "pure_random"]
KpiOwnerKind = Literal["plant", "mu", "hpt", "machine"]
KpiValueType = Literal["decimal", "integer"]
KpiZeroHandling = Literal["include_zero", "exclude_zero"]
KpiSourceType = Literal["automatic", "manual", "computed"]
KpiManualFrequency = Literal["shift", "daily", "weekly", "monthly"]
DerivedKind = Literal["rollup", "temporal"]
TemporalPeriod = Literal["mtd", "ytd", "monthly", "weekly"]
AlarmAction = Literal["ack_close", "investigation", "why_why"]


class AlarmPolicyFields(BaseModel):
    """Handling-workflow policy shared by the alarm/manual threshold payloads.

    ``red_action`` / ``yellow_action`` are the required resolution for a single
    alarm of that severity. The optional point-count escalation escalates the
    required action when, within the last ``*_escalation_window`` data points, at
    least ``*_escalation_count`` reached that severity's band.
    """

    red_action: AlarmAction = "why_why"
    yellow_action: AlarmAction = "ack_close"
    red_escalation_action: AlarmAction | None = None
    red_escalation_window: int | None = None
    red_escalation_count: int | None = None
    yellow_escalation_action: AlarmAction | None = None
    yellow_escalation_window: int | None = None
    yellow_escalation_count: int | None = None

    def _validate_policy(self) -> None:
        for sev in ("red", "yellow"):
            action = getattr(self, f"{sev}_escalation_action")
            window = getattr(self, f"{sev}_escalation_window")
            count = getattr(self, f"{sev}_escalation_count")
            if action is not None:
                if not window or window < 1:
                    raise ValueError(f"{sev}_escalation_window must be >= 1 when an escalation action is set")
                if not count or count < 1:
                    raise ValueError(f"{sev}_escalation_count must be >= 1 when an escalation action is set")
                if count > window:
                    raise ValueError(f"{sev}_escalation_count cannot exceed {sev}_escalation_window")


class SubtreeCandidateOut(BaseModel):
    id: int
    name: str
    owner_kind: str
    owner_label: str
    computation_kind: str


class DerivedKpiCreate(BaseModel):
    owner_kind: KpiOwnerKind
    owner_id: int
    name: str = ""
    unit: str = ""
    value_type: KpiValueType = "decimal"
    zero_handling: KpiZeroHandling = "exclude_zero"
    higher_better: bool = True
    computation_kind: DerivedKind
    agg_method: str  # rollup: sum|avg|min|max ; temporal: sum|avg|last
    temporal_period: TemporalPeriod | None = None
    source_ids: list[int] = []


class DerivedKpiUpdate(BaseModel):
    """Edit an existing derived (rollup/temporal) data point. The owner node and
    derivation kind are fixed at creation; only the sources, aggregation, and
    descriptive fields can change."""

    name: str = ""
    unit: str = ""
    value_type: KpiValueType = "decimal"
    zero_handling: KpiZeroHandling = "exclude_zero"
    higher_better: bool = True
    agg_method: str
    temporal_period: TemporalPeriod | None = None
    source_ids: list[int] = []


def has_integer_value_in_range(min_value: float, max_value: float) -> bool:
    return ceil(min_value) <= floor(max_value)


class DataBusinessAreaCreate(BaseModel):
    name: str
    is_active: bool = True
    display_order: int = 0

    @model_validator(mode="after")
    def validate_name(self) -> DataBusinessAreaCreate:
        if len(self.name.strip()) < 1:
            raise ValueError("name must not be empty")
        return self


class DataBusinessAreaUpdate(BaseModel):
    name: str | None = None
    is_active: bool | None = None
    display_order: int | None = None


class DataBusinessAreaOut(BaseModel):
    id: int
    name: str
    is_active: bool
    display_order: int
    created_at: datetime
    updated_at: datetime

    model_config = {"from_attributes": True}


class EvalConfigOut(BaseModel):
    window_days: int
    deadband_pct: float

    model_config = {"from_attributes": True}


class EvalConfigUpdate(BaseModel):
    window_days: int | None = Field(default=None, ge=1, le=365)
    deadband_pct: float | None = Field(default=None, ge=0, le=100)


class KpiThresholdInput(BaseModel):
    """Optional two-level alarm threshold maintained together with a data point.

    Uses the multi-level ``warn_*`` (yellow) / ``crit_*`` (red) limits for both
    manual-input and automatic data. Every limit is optional — the whole object may
    be omitted or left empty.
    """

    warn_low: float | None = None
    warn_high: float | None = None
    crit_low: float | None = None
    crit_high: float | None = None
    is_enabled: bool = True

    def has_any(self) -> bool:
        return any(
            v is not None
            for v in (
                self.warn_low,
                self.warn_high,
                self.crit_low,
                self.crit_high,
            )
        )

    @model_validator(mode="after")
    def validate_threshold(self) -> KpiThresholdInput:
        if self.warn_low is not None and self.warn_high is not None and self.warn_low >= self.warn_high:
            raise ValueError("warn_low must be less than warn_high")
        if self.crit_low is not None and self.crit_high is not None and self.crit_low >= self.crit_high:
            raise ValueError("crit_low must be less than crit_high")
        return self


class KpiDefinitionCreate(BaseModel):
    owner_kind: KpiOwnerKind = "machine"
    owner_id: int | None = None
    machine_id: int | None = None
    data_business_area_id: int | None = None
    name: str
    unit: str
    min_value: float
    max_value: float
    value_type: KpiValueType = "decimal"
    zero_handling: KpiZeroHandling = "exclude_zero"
    higher_better: bool = True
    history_start: datetime
    history_end: datetime
    frequency_seconds: int
    pattern: KpiPattern = "random_walk"
    source_type: KpiSourceType = "automatic"
    is_simulated: bool = True
    data_hub_topic: str | None = None
    manual_frequency: KpiManualFrequency | None = None
    threshold: KpiThresholdInput | None = None

    @model_validator(mode="after")
    def validate_ranges(self) -> KpiDefinitionCreate:
        if self.owner_id is None and self.machine_id is None:
            raise ValueError("owner_id is required")
        if self.owner_id is not None and self.machine_id is not None:
            raise ValueError("provide owner_id or machine_id, not both")
        if len(self.name.strip()) < 2:
            raise ValueError("name must be at least 2 characters")
        if len(self.unit.strip()) < 1:
            raise ValueError("unit must not be empty")
        if self.source_type == "automatic" and self.is_simulated:
            if self.min_value >= self.max_value:
                raise ValueError("min_value must be less than max_value")
            if self.value_type == "integer" and not has_integer_value_in_range(self.min_value, self.max_value):
                raise ValueError("integer value range must include at least one whole number")
            if self.history_start >= self.history_end:
                raise ValueError("history_start must be before history_end")
            if self.frequency_seconds < 60:
                raise ValueError("frequency_seconds must be >= 60 (at least 1 minute)")
        return self


class KpiDefinitionUpdate(BaseModel):
    name: str | None = None
    unit: str | None = None
    data_business_area_id: int | None = None
    min_value: float | None = None
    max_value: float | None = None
    value_type: KpiValueType | None = None
    zero_handling: KpiZeroHandling | None = None
    higher_better: bool | None = None
    history_start: datetime | None = None
    history_end: datetime | None = None
    frequency_seconds: int | None = None
    pattern: KpiPattern | None = None
    source_type: KpiSourceType | None = None
    is_simulated: bool | None = None
    data_hub_topic: str | None = None
    manual_frequency: KpiManualFrequency | None = None


class KpiDefinitionOut(BaseModel):
    id: int
    owner_kind: KpiOwnerKind
    plant_id: int | None = None
    manufacturing_unit_id: int | None = None
    hpt_id: int | None = None
    machine_id: int | None = None
    data_business_area_id: int | None = None
    name: str
    unit: str
    min_value: float
    max_value: float
    value_type: KpiValueType
    zero_handling: KpiZeroHandling = "exclude_zero"
    higher_better: bool = True
    history_start: datetime
    history_end: datetime
    frequency_seconds: int
    pattern: str
    source_type: KpiSourceType
    is_simulated: bool
    data_hub_topic: str | None = None
    manual_frequency: KpiManualFrequency | None = None
    is_live: bool
    computation_kind: str = "input"
    agg_method: str | None = None
    temporal_period: str | None = None
    source_ids: list[int] = []
    data_point_count: int = 0
    latest_value: float | None = None
    latest_timestamp: datetime | None = None
    latest_is_complete: bool | None = None
    created_at: datetime
    updated_at: datetime

    model_config = {"from_attributes": True}


class KpiDataPointOut(BaseModel):
    id: int
    kpi_definition_id: int
    timestamp: datetime
    value: float
    is_complete: bool = True

    model_config = {"from_attributes": True}


class KpiDataResponse(BaseModel):
    kpi_id: int
    total: int
    items: list[KpiDataPointOut]


class KpiAlarmThresholdUpdate(AlarmPolicyFields):
    """Two-level (yellow=warn, red=crit) alarm thresholds for a data point.

    Every limit is optional; at least one must be provided.
    """

    warn_low: float | None = None
    warn_high: float | None = None
    crit_low: float | None = None
    crit_high: float | None = None
    is_enabled: bool = True

    @model_validator(mode="after")
    def validate_threshold(self) -> KpiAlarmThresholdUpdate:
        if (
            self.warn_low is None
            and self.warn_high is None
            and self.crit_low is None
            and self.crit_high is None
        ):
            raise ValueError("at least one threshold limit is required")
        if self.warn_low is not None and self.warn_high is not None and self.warn_low >= self.warn_high:
            raise ValueError("warn_low must be less than warn_high")
        if self.crit_low is not None and self.crit_high is not None and self.crit_low >= self.crit_high:
            raise ValueError("crit_low must be less than crit_high")
        self._validate_policy()
        return self


class KpiAlarmThresholdOut(BaseModel):
    id: int
    kpi_definition_id: int
    warn_low: float | None = None
    warn_high: float | None = None
    crit_low: float | None = None
    crit_high: float | None = None
    is_enabled: bool
    red_action: AlarmAction = "why_why"
    yellow_action: AlarmAction = "ack_close"
    red_escalation_action: AlarmAction | None = None
    red_escalation_window: int | None = None
    red_escalation_count: int | None = None
    yellow_escalation_action: AlarmAction | None = None
    yellow_escalation_window: int | None = None
    yellow_escalation_count: int | None = None
    created_at: datetime
    updated_at: datetime

    model_config = {"from_attributes": True}


class KpiManualThresholdUpdate(AlarmPolicyFields):
    """Multi-level (yellow=warn, red=crit) thresholds for manual-input and computed
    data points, plus the shared handling-workflow policy.

    Every limit is optional; any subset may be maintained.
    """

    warn_low: float | None = None
    warn_high: float | None = None
    crit_low: float | None = None
    crit_high: float | None = None
    is_enabled: bool = True

    @model_validator(mode="after")
    def validate_threshold(self) -> KpiManualThresholdUpdate:
        if (
            self.warn_low is None
            and self.warn_high is None
            and self.crit_low is None
            and self.crit_high is None
        ):
            raise ValueError("at least one threshold limit is required")
        if self.warn_low is not None and self.warn_high is not None and self.warn_low >= self.warn_high:
            raise ValueError("warn_low must be less than warn_high")
        if self.crit_low is not None and self.crit_high is not None and self.crit_low >= self.crit_high:
            raise ValueError("crit_low must be less than crit_high")
        self._validate_policy()
        return self


class KpiReplicateResult(BaseModel):
    """Outcome of replicating a data point to all immediate child nodes."""

    child_kind: KpiOwnerKind
    created: int
    created_kpi_ids: list[int]



class KpiAlarmThresholdRow(BaseModel):
    kpi_id: int
    kpi_name: str
    unit: str
    min_value: float
    max_value: float
    threshold: KpiAlarmThresholdOut | None = None


class AlarmEvaluationResult(BaseModel):
    """Summary of a manual alarm-evaluation sweep across all thresholded KPIs."""

    evaluated: int
    triggered: int
    warning: int
    critical: int


class AlarmChecklistItemOut(BaseModel):
    key: str
    label: str
    is_required: bool = False


class AlarmEventOut(BaseModel):
    id: int
    kpi_definition_id: int | None = None
    equipment_alarm_rule_id: int | None = None
    source_type: str = "kpi"
    kpi_name: str
    unit: str
    kind: str
    severity: str = "critical"
    threshold_value: float
    value: float
    status: str
    triggered_at: datetime
    # Date (no time) of the KPI data point that triggered the alarm.
    kpi_date: str | None = None
    # How the alarm fired: "single" (one value crossed a band) or "escalation"
    # (the repeated-breach point-count rule was met), with the rule's count/window.
    trigger_kind: str = "single"
    escalation_count: int | None = None
    escalation_window: int | None = None
    # The yellow (warning) and red (critical) limits for the breached direction.
    yellow_value: float | None = None
    red_value: float | None = None
    acknowledged_at: datetime | None = None
    closed_at: datetime | None = None
    resolution_type: str | None = None
    closure_cause: str | None = None
    handling_person_id: int | None = None
    handling_person_name: str | None = None
    handling_person_code: str | None = None
    checklist_data: dict[str, bool] = Field(default_factory=dict)
    checklist_items: list[AlarmChecklistItemOut] = Field(default_factory=list)
    checklist_template_names: list[str] = Field(default_factory=list)
    handling_description: str | None = None
    root_cause: str | None = None
    required_action: str | None = None
    breach_count: int = 1
    last_value: float | None = None
    last_triggered_at: datetime | None = None
    recovered_at: datetime | None = None
    owner_kind: str
    plant_name: str | None = None
    mu_name: str | None = None
    hpt_name: str | None = None
    machine_code: str | None = None
    machine_name: str | None = None
    function_location_name: str | None = None
    equipment_name: str | None = None
    primary_sensor_name: str | None = None
    secondary_sensor_name: str | None = None
    # Standalone Why-Why report linkage (Close Loop → Why-Why workspace).
    whywhy_report_id: int | None = None
    whywhy_report_status: str | None = None
    whywhy_report_title: str | None = None

    model_config = {"from_attributes": True}


class AlarmCloseWithCauseIn(BaseModel):
    cause: str = Field(min_length=1, max_length=2000)


class AlarmAssigneeIn(BaseModel):
    user_id: int | None = None


class AlarmHandlingUpdateIn(BaseModel):
    handling_person_id: int | None = None
    checklist_data: dict[str, bool] = Field(default_factory=dict)
    description: str | None = Field(default=None, max_length=4000)
    root_cause: str | None = Field(default=None, max_length=2000)


class AlarmHandlingPersonOut(BaseModel):
    id: int
    worker_code: str
    name: str
    team_code: str


class AlarmSeriesPointOut(BaseModel):
    timestamp: datetime
    value: float


class AlarmSeriesOut(BaseModel):
    name: str
    unit: str
    expected_interval_seconds: int
    points: list[AlarmSeriesPointOut]


class AlarmDetailChartOut(BaseModel):
    start: datetime
    end: datetime
    source_type: str
    series: list[AlarmSeriesOut]
    warn_low: float | None = None
    warn_high: float | None = None
    crit_low: float | None = None
    crit_high: float | None = None


class AlarmWhyWhyReportStart(BaseModel):
    """Start / link a standalone Why-Why report from an alarm event. Provide either
    an existing ``report_id`` or a ``failure_mode_id`` to create a fresh report."""

    report_id: int | None = None
    failure_mode_id: int | None = None
    title: str | None = None


class AlarmInvestigationIn(BaseModel):
    problem_description: str = ""
    immediate_action: str = ""
    suspected_cause: str = ""
    corrective_action: str = ""
    responsible_person: str = ""
    target_date: datetime | None = None
    submit: bool = False


class AlarmInvestigationOut(BaseModel):
    id: int
    alarm_event_id: int
    problem_description: str
    immediate_action: str
    suspected_cause: str
    corrective_action: str
    responsible_person: str
    target_date: datetime | None = None
    status: str
    submitted_at: datetime | None = None

    model_config = {"from_attributes": True}


class InvestigationListItemOut(BaseModel):
    """One row of the Investigation Report query list: the report plus its source
    alarm + KPI + location context."""
    id: int
    alarm_event_id: int
    kpi_name: str
    unit: str
    severity: str
    kind: str
    value: float
    threshold_value: float
    triggered_at: datetime
    alarm_status: str  # open | acknowledged | closed
    status: str  # draft | submitted
    submitted_at: datetime | None = None
    updated_at: datetime | None = None
    responsible_person: str
    target_date: datetime | None = None
    problem_description: str
    corrective_action: str
    plant_name: str | None = None
    mu_name: str | None = None
    hpt_name: str | None = None
    machine_code: str | None = None
    machine_name: str | None = None


class AlarmWhyWhyIn(BaseModel):
    problem_statement: str = ""
    whys: list[str] = []
    root_cause: str = ""
    corrective_action: str = ""
    preventive_action: str = ""
    responsible_person: str = ""
    target_date: datetime | None = None
    submit: bool = False


class AlarmWhyWhyOut(BaseModel):
    id: int
    alarm_event_id: int
    problem_statement: str
    whys: list[str]
    root_cause: str
    corrective_action: str
    preventive_action: str
    responsible_person: str
    target_date: datetime | None = None
    status: str
    submitted_at: datetime | None = None

    model_config = {"from_attributes": True}
