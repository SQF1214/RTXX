from __future__ import annotations

from datetime import datetime
from math import ceil, floor
from typing import Literal

from pydantic import BaseModel, model_validator

KpiPattern = Literal["random_walk", "pure_random"]
KpiOwnerKind = Literal["plant", "mu", "hpt", "machine"]
KpiValueType = Literal["decimal", "integer"]
KpiSourceType = Literal["automatic", "manual"]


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
    history_start: datetime
    history_end: datetime
    frequency_seconds: int
    pattern: KpiPattern = "random_walk"
    source_type: KpiSourceType = "automatic"
    is_simulated: bool = True
    data_hub_topic: str | None = None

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
    history_start: datetime | None = None
    history_end: datetime | None = None
    frequency_seconds: int | None = None
    pattern: KpiPattern | None = None
    source_type: KpiSourceType | None = None
    is_simulated: bool | None = None
    data_hub_topic: str | None = None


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
    history_start: datetime
    history_end: datetime
    frequency_seconds: int
    pattern: str
    source_type: KpiSourceType
    is_simulated: bool
    data_hub_topic: str | None = None
    is_live: bool
    data_point_count: int = 0
    latest_value: float | None = None
    latest_timestamp: datetime | None = None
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


class KpiAlarmThresholdUpdate(BaseModel):
    low_value: float | None = None
    high_value: float | None = None
    is_enabled: bool = True

    @model_validator(mode="after")
    def validate_threshold(self) -> KpiAlarmThresholdUpdate:
        if self.low_value is None and self.high_value is None:
            raise ValueError("at least one of low_value or high_value is required")
        if self.low_value is not None and self.high_value is not None and self.low_value >= self.high_value:
            raise ValueError("low_value must be less than high_value")
        return self


class KpiAlarmThresholdOut(BaseModel):
    id: int
    kpi_definition_id: int
    low_value: float | None = None
    high_value: float | None = None
    is_enabled: bool
    created_at: datetime
    updated_at: datetime

    model_config = {"from_attributes": True}


class KpiAlarmThresholdRow(BaseModel):
    kpi_id: int
    kpi_name: str
    unit: str
    min_value: float
    max_value: float
    threshold: KpiAlarmThresholdOut | None = None


class AlarmEventOut(BaseModel):
    id: int
    kpi_definition_id: int
    kpi_name: str
    unit: str
    kind: str
    threshold_value: float
    value: float
    status: str
    triggered_at: datetime
    acknowledged_at: datetime | None = None
    closed_at: datetime | None = None
    resolution_type: str | None = None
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

    model_config = {"from_attributes": True}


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
