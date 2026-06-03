from __future__ import annotations

from datetime import datetime

from pydantic import BaseModel, model_validator


class KpiDefinitionCreate(BaseModel):
    machine_id: int
    name: str
    unit: str
    min_value: float
    max_value: float
    history_start: datetime
    history_end: datetime
    frequency_seconds: int

    @model_validator(mode="after")
    def validate_ranges(self) -> KpiDefinitionCreate:
        if len(self.name.strip()) < 2:
            raise ValueError("name must be at least 2 characters")
        if len(self.unit.strip()) < 1:
            raise ValueError("unit must not be empty")
        if self.min_value >= self.max_value:
            raise ValueError("min_value must be less than max_value")
        if self.history_start >= self.history_end:
            raise ValueError("history_start must be before history_end")
        if self.frequency_seconds < 1:
            raise ValueError("frequency_seconds must be >= 1")
        return self


class KpiDefinitionUpdate(BaseModel):
    name: str | None = None
    unit: str | None = None
    min_value: float | None = None
    max_value: float | None = None
    history_start: datetime | None = None
    history_end: datetime | None = None
    frequency_seconds: int | None = None


class KpiDefinitionOut(BaseModel):
    id: int
    machine_id: int
    name: str
    unit: str
    min_value: float
    max_value: float
    history_start: datetime
    history_end: datetime
    frequency_seconds: int
    is_live: bool
    data_point_count: int = 0
    created_at: datetime
    updated_at: datetime

    model_config = {"from_attributes": True}


class KpiDataPointOut(BaseModel):
    id: int
    kpi_definition_id: int
    timestamp: datetime
    value: float

    model_config = {"from_attributes": True}


class KpiDataResponse(BaseModel):
    kpi_id: int
    total: int
    items: list[KpiDataPointOut]
