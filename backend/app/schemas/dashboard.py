from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, Field, field_validator, model_validator

DashboardWidgetDisplayMode = Literal["today_summary", "trend_chart"]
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

GRID_ROW_COUNT = 10
GRID_COLUMN_COUNT = 16


def _allowed_sizes(display_mode: str) -> tuple[tuple[int, int], ...]:
    return SUMMARY_SIZE_TEMPLATES if display_mode == "today_summary" else TREND_SIZE_TEMPLATES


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
