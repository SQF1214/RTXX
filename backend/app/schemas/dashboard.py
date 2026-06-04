from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, Field, field_validator, model_validator

DashboardWidgetDisplayMode = Literal["today_summary", "trend_chart"]
DashboardWidgetChartType = Literal["line", "bar"]


class DashboardWidgetKpiOut(BaseModel):
    id: int
    machine_id: int
    name: str
    unit: str
    min_value: float
    max_value: float

    model_config = {"from_attributes": True}


class MachineDashboardWidgetCreate(BaseModel):
    kpi_definition_id: int
    title: str | None = None
    display_mode: DashboardWidgetDisplayMode = "today_summary"
    chart_type: DashboardWidgetChartType = "line"
    time_window_days: int = Field(default=7, ge=1, le=30)
    column_span: int = Field(default=1, ge=1, le=2)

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
    column_span: int | None = Field(default=None, ge=1, le=2)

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
    column_span: int
    order_index: int
    created_at: datetime
    updated_at: datetime
    kpi: DashboardWidgetKpiOut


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
