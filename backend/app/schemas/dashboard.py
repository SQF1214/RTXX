from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, Field, field_validator, model_validator

DashboardWidgetDisplayMode = Literal["today_summary", "last_value", "trend_chart", "period_bars"]
DashboardWidgetChartType = Literal["line", "bar"]
DashboardWidgetYAxisMode = Literal["auto", "zero", "tight"]

SUMMARY_SIZE_TEMPLATES: tuple[tuple[int, int], ...] = ((1, 2), (2, 2))
TREND_SIZE_TEMPLATES: tuple[tuple[int, int], ...] = (
    (2, 4),
    (2, 6),
    (2, 8),
    (3, 6),
    (3, 9),
    (3, 12),
)
PERIOD_BARS_SIZE_TEMPLATES: tuple[tuple[int, int], ...] = ((3, 8),)

GRID_ROW_COUNT = 10
GRID_COLUMN_COUNT = 16


class FunctionLocationSensorAlarmOut(BaseModel):
    id: int
    rule_name: str
    severity: str
    workflow_status: str
    kind: str
    value: float
    threshold_value: float
    triggered_at: datetime


class FunctionLocationSensorStatusOut(BaseModel):
    id: int
    sensor_id: str
    name: str
    unit: str | None = None
    latest_value: float | None = None
    latest_timestamp: datetime | None = None
    alarm_count: int = 0
    alarm_severity: str | None = None
    alarm_workflow_status: str | None = None
    alarms: list[FunctionLocationSensorAlarmOut]


class FunctionLocationEquipmentStatusOut(BaseModel):
    id: int
    name: str
    sensor_count: int
    alarm_count: int
    critical_count: int = 0
    warning_count: int = 0
    open_count: int = 0
    in_progress_count: int = 0
    to_be_closed_count: int = 0
    alarming_sensor_names: list[str]
    sensors: list[FunctionLocationSensorStatusOut]


class FunctionLocationStatusOut(BaseModel):
    id: int
    name: str
    display_order: int
    equipments: list[FunctionLocationEquipmentStatusOut]


class MachineFunctionLocationDashboardOut(BaseModel):
    machine_id: int
    machine_code: str
    function_locations: list[FunctionLocationStatusOut]


class MachineFunctionLocationAlarmSummaryOut(BaseModel):
    function_location_id: int
    critical_count: int = 0
    warning_count: int = 0
    open_count: int = 0
    in_progress_count: int = 0
    to_be_closed_count: int = 0
    red_equipment_count: int = 0
    yellow_equipment_count: int = 0


class MachineAlarmSummaryOut(BaseModel):
    machine_id: int
    critical_count: int = 0
    warning_count: int = 0
    open_count: int = 0
    in_progress_count: int = 0
    to_be_closed_count: int = 0
    function_locations: list[MachineFunctionLocationAlarmSummaryOut] = Field(
        default_factory=list
    )


def _allowed_sizes(display_mode: str) -> tuple[tuple[int, int], ...]:
    if display_mode in ("today_summary", "last_value"):
        return SUMMARY_SIZE_TEMPLATES
    if display_mode == "period_bars":
        return PERIOD_BARS_SIZE_TEMPLATES
    return TREND_SIZE_TEMPLATES


class DashboardWidgetKpiOut(BaseModel):
    id: int
    machine_id: int
    name: str
    unit: str
    min_value: float
    max_value: float
    is_live: bool

    model_config = {"from_attributes": True}


class MachineDashboardWidgetCreate(BaseModel):
    kpi_definition_id: int
    title: str | None = None
    display_mode: DashboardWidgetDisplayMode = "today_summary"
    chart_type: DashboardWidgetChartType = "line"
    time_window_days: int = Field(default=7, ge=1, le=30)
    date_offset: int = Field(default=-1, ge=-30, le=0)
    y_axis_mode: DashboardWidgetYAxisMode = "auto"
    grid_row: int = Field(default=1, ge=1, le=GRID_ROW_COUNT)
    grid_column: int = Field(default=1, ge=1, le=GRID_COLUMN_COUNT)
    grid_row_span: int = Field(default=1, ge=1, le=GRID_ROW_COUNT)
    grid_column_span: int = Field(default=1, ge=1, le=GRID_COLUMN_COUNT)

    @model_validator(mode="after")
    def validate_grid(self) -> MachineDashboardWidgetCreate:
        if self.grid_row + self.grid_row_span - 1 > GRID_ROW_COUNT:
            raise ValueError("grid row span exceeds dashboard bounds")
        if self.grid_column + self.grid_column_span - 1 > GRID_COLUMN_COUNT:
            raise ValueError("grid column span exceeds dashboard bounds")
        allowed = _allowed_sizes(self.display_mode)
        if (self.grid_row_span, self.grid_column_span) not in allowed:
            options = ", ".join(f"{row}x{column}" for row, column in allowed)
            raise ValueError(
                f"size {self.grid_row_span}x{self.grid_column_span} is not allowed for "
                f"{self.display_mode}; allowed: {options}"
            )
        return self

    @field_validator("title")
    @classmethod
    def normalize_title(cls, value: str | None) -> str | None:
        if value is None:
            return None
        normalized = value.strip()
        return normalized or None


class MachineDashboardWidgetUpdate(BaseModel):
    kpi_definition_id: int | None = None
    title: str | None = None
    display_mode: DashboardWidgetDisplayMode | None = None
    chart_type: DashboardWidgetChartType | None = None
    time_window_days: int | None = Field(default=None, ge=1, le=30)
    date_offset: int | None = Field(default=None, ge=-30, le=0)
    y_axis_mode: DashboardWidgetYAxisMode | None = None
    grid_row: int | None = Field(default=None, ge=1, le=GRID_ROW_COUNT)
    grid_column: int | None = Field(default=None, ge=1, le=GRID_COLUMN_COUNT)
    grid_row_span: int | None = Field(default=None, ge=1, le=GRID_ROW_COUNT)
    grid_column_span: int | None = Field(default=None, ge=1, le=GRID_COLUMN_COUNT)

    @field_validator("title")
    @classmethod
    def normalize_title(cls, value: str | None) -> str | None:
        if value is None:
            return None
        normalized = value.strip()
        return normalized or None


class MachineDashboardWidgetOut(BaseModel):
    id: int
    machine_id: int
    kpi_definition_id: int
    title: str | None
    display_mode: DashboardWidgetDisplayMode
    chart_type: DashboardWidgetChartType
    time_window_days: int
    date_offset: int
    y_axis_mode: DashboardWidgetYAxisMode
    grid_row: int
    grid_column: int
    grid_row_span: int
    grid_column_span: int
    order_index: int
    created_at: datetime
    updated_at: datetime
    kpi: DashboardWidgetKpiOut

    model_config = {"from_attributes": True}


class MachineDashboardWidgetOrderUpdate(BaseModel):
    widget_ids: list[int]

    @model_validator(mode="after")
    def validate_widget_ids(self) -> MachineDashboardWidgetOrderUpdate:
        if not self.widget_ids:
            raise ValueError("widget_ids must not be empty")
        if len(set(self.widget_ids)) != len(self.widget_ids):
            raise ValueError("widget_ids must be unique")
        return self


class DashboardWidgetSummaryOut(BaseModel):
    latest: float
    min: float
    max: float
    avg: float
    count: int


class DashboardWidgetSeriesPointOut(BaseModel):
    timestamp: datetime
    value: float


class MachineDashboardWidgetDataOut(BaseModel):
    widget_id: int
    range_start: datetime
    range_end: datetime
    total_points: int
    summary: DashboardWidgetSummaryOut | None = None
    series: list[DashboardWidgetSeriesPointOut]


# ---- MIXING HPT OEE2 machine cards (real OEE2 Database data) ----


class Oee2TrendPoint(BaseModel):
    date: str  # ISO date (day)
    value: float


class Oee2Metric(BaseModel):
    value: float | None = None
    unit: str = ""
    # Latest-value status vs the KPI's alarm threshold: ok | warn | crit | none.
    status: str = "none"
    # The applicable alarm limits (yellow / red) for this KPI's direction, plus
    # whether higher is better — shown in the card's threshold box.
    warn_limit: float | None = None
    crit_limit: float | None = None
    higher_better: bool | None = None
    # 7-day trend: signed change (latest non-zero − first non-zero in the window),
    # its direction, whether that direction is "good", and the baseline it is
    # measured from (the first non-zero value in the window ≈ 7 days ago).
    trend_delta: float | None = None
    trend_dir: str = "flat"  # up | down | flat
    improving: bool | None = None
    trend_from: float | None = None
    trend: list[Oee2TrendPoint] = []


class Oee2MachineCard(BaseModel):
    machine_id: int
    machine_code: str
    name: str | None = None
    latest_date: str | None = None  # ISO date of the most recent (non-zero) data
    open_alarms: int = 0  # unclosed close-loop alarms across this machine's KPIs
    ar: Oee2Metric | None = None
    pr: Oee2Metric | None = None
    qr: Oee2Metric | None = None
    oee2: Oee2Metric | None = None
    output: Oee2Metric | None = None
    bd: Oee2Metric | None = None
    minor_stop: Oee2Metric | None = None
    # OEE2 status vs its alarm threshold: ok | warn | crit | none
    oee2_status: str = "none"


class Oee2HptCardsOut(BaseModel):
    hpt_id: int
    days: int
    machines: list[Oee2MachineCard]


class Oee2NamedMetric(BaseModel):
    """A named HPT KPI metric (for the 'other' KPIs shown alongside the chart)."""
    name: str
    metric: Oee2Metric


class KpiHighlight(BaseModel):
    """A single KPI highlight for the Plant-level MEC box: today's HPT-level value
    (with its alarm status), the 7-day daily average, and the 7-day + 30-day
    linear-regression trend directions. Zero values are excluded throughout."""
    key: str  # oee2 | schedule | bd | minor_stop
    name: str
    unit: str = ""
    today: float | None = None
    today_status: str = "none"  # ok | warn | crit | none (same rule as HPT alarms)
    avg_7d: float | None = None
    trend_7d: str = "flat"  # improving | worsening | flat
    trend_7d_slope: float | None = None
    trend_30d: str = "flat"  # improving | worsening | flat
    trend_30d_slope: float | None = None
    higher_better: bool = True


class HptKpiHighlightsOut(BaseModel):
    hpt_id: int
    days_avg: int
    days_trend_short: int
    days_trend_long: int
    flat_eps: float  # |slope / window mean| below this per day counts as "flat"
    latest_date: str | None = None  # ISO date of the latest (non-zero) OEE2 data point
    open_alarms: int = 0  # unclosed close-loop alarms across the HPT's KPIs
    highlights: list[KpiHighlight]


class Oee2HptSummaryOut(BaseModel):
    """HPT-level OEE2 summary, sourced from the HPT's own manual KPIs (not rolled
    up from machines): OEE2 / AR / PR / QR metrics with 7-day trend + daily series,
    plus the HPT's other manual KPIs (OEE1, schedule rate, losses, ...)."""
    hpt_id: int
    days: int
    latest_date: str | None = None  # ISO date of the most recent (non-zero) data
    open_alarms: int = 0  # unclosed close-loop alarms across the HPT's KPIs
    machine_open_alarms: int = 0  # unclosed alarms across the HPT's machines' KPIs
    oee2: Oee2Metric | None = None
    ar: Oee2Metric | None = None
    pr: Oee2Metric | None = None
    qr: Oee2Metric | None = None
    oee2_status: str = "none"
    others: list[Oee2NamedMetric] = []


class Oee2BarPoint(BaseModel):
    label: str
    value: float | None = None
    status: str | None = None  # daily bars only: crit | warn | ok | none (by alarm threshold)


class Oee2ProductionV2Series(BaseModel):
    """One metric's OEE2-style bar data (year / month / week / day)."""

    kind: str  # oee2 | ar | pr | qr
    label: str  # OEE2 / AR / PR / QR
    unit: str = "%"
    ytd_avg: float | None = None
    months: list[Oee2BarPoint] = []
    weeks: list[Oee2BarPoint] = []
    last5: list[Oee2BarPoint] = []


class Oee2ProductionV2Out(BaseModel):
    """OEE2 / AR / PR / QR bar-chart data for the Production View v2 MIXING box.

    Per metric, bars left → right: this year's YTD avg, each month's avg
    (Jan … current month), this month's weekly avgs (W1 = the week of the month's
    first Monday, then W2 … up to today, Monday-based), and the last 5 days' daily
    values. All averages exclude zero-value days (0 = no production)."""

    hpt_id: int
    year: int
    metrics: list[Oee2ProductionV2Series] = []


class WidgetPeriodBarsOut(BaseModel):
    """Single-KPI year / month / week / day bar data for a machine widget."""

    widget_id: int
    kpi_definition_id: int
    kpi_name: str
    year: int
    unit: str
    ytd_avg: float | None = None
    months: list[Oee2BarPoint] = []
    weeks: list[Oee2BarPoint] = []
    last5: list[Oee2BarPoint] = []


class HptMachinePeriodBarsCardOut(BaseModel):
    machine_id: int
    machine_code: str
    name: str | None = None
    latest_date: str | None = None
    open_alarms: int = 0
    series: Oee2ProductionV2Series | None = None


class HptMachinePeriodBarsOut(BaseModel):
    hpt_id: int
    year: int
    kpi_kind: str
    machines: list[HptMachinePeriodBarsCardOut] = []

