from __future__ import annotations

from pydantic import BaseModel, Field


class FormCategoryCreate(BaseModel):
    name: str = Field(min_length=1, max_length=80)
    color: str | None = Field(default=None, max_length=16)
    display_order: int = 0


class FormCategoryUpdate(BaseModel):
    name: str | None = Field(default=None, min_length=1, max_length=80)
    color: str | None = Field(default=None, max_length=16)
    display_order: int | None = None


class FormCategoryOut(BaseModel):
    id: int
    name: str
    color: str | None = None
    display_order: int
    form_count: int = 0


# ---- Built-in form entry grids (scoped to Data Connection manual data points by name) ----


class RowThreshold(BaseModel):
    """Enabled alarm limits for a grid row, so entry cells can be tinted by band."""

    warn_low: float | None = None
    warn_high: float | None = None
    crit_low: float | None = None
    crit_high: float | None = None


class FormInputRow(BaseModel):
    kpi_definition_id: int
    node_kind: str
    node_label: str
    values: dict[int, float]  # day-of-month -> value
    threshold: RowThreshold | None = None


class FormInputGridOut(BaseModel):
    name: str
    unit: str
    value_type: str
    base_level: str
    year: int
    month: int
    days_in_month: int
    rows: list[FormInputRow]


class FormEntryItem(BaseModel):
    kpi_definition_id: int
    day: int = Field(ge=1, le=31)
    value: float | None = None


class FormEntrySubmit(BaseModel):
    year: int = Field(ge=2000, le=2100)
    month: int = Field(ge=1, le=12)
    items: list[FormEntryItem] = []


class FormEntryResult(BaseModel):
    written: int
    deleted: int


class FormWeeklyCol(BaseModel):
    week_start: str  # ISO date (Monday)
    iso_week: int
    label: str
    month_label: str
    is_current: bool


class FormWeeklyRow(BaseModel):
    kpi_definition_id: int
    node_kind: str
    node_label: str
    values: dict[str, float]  # week_start ISO -> value
    threshold: RowThreshold | None = None


class FormWeeklyGridOut(BaseModel):
    name: str
    unit: str
    value_type: str
    base_level: str
    weeks: list[FormWeeklyCol]
    rows: list[FormWeeklyRow]


class FormWeeklyEntryItem(BaseModel):
    kpi_definition_id: int
    week_start: str  # ISO date
    value: float | None = None


class FormWeeklyEntrySubmit(BaseModel):
    items: list[FormWeeklyEntryItem] = []


class FormAreaRow(BaseModel):
    kpi_definition_id: int
    name: str
    unit: str
    node_kind: str
    node_label: str
    values: dict[int, float]  # day-of-month -> value
    threshold: RowThreshold | None = None


class FormAreaGridOut(BaseModel):
    area_id: int
    area_name: str
    year: int
    month: int
    days_in_month: int
    rows: list[FormAreaRow]
