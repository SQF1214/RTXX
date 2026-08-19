from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, model_validator


class EquipmentSensorCreate(BaseModel):
    sensor_id: str = Field(min_length=1, max_length=64)
    name: str = Field(min_length=1, max_length=120)
    sensor_type_id: int = Field(ge=1)
    unit: str | None = Field(default=None, max_length=32)
    simulation_min: float
    simulation_max: float
    simulation_pattern: Literal["random_walk", "pure_random"] = "random_walk"
    decimal_places: int = Field(default=2, ge=0, le=8)
    frequency_seconds: int = Field(default=1, ge=1, le=86400)
    notes: str | None = Field(default=None, max_length=2000)
    is_active: bool = True

    @model_validator(mode="after")
    def valid_range(self):
        if self.simulation_min >= self.simulation_max:
            raise ValueError("Simulation minimum must be below maximum")
        return self


class EquipmentSensorUpdate(BaseModel):
    sensor_id: str | None = Field(default=None, min_length=1, max_length=64)
    name: str | None = Field(default=None, min_length=1, max_length=120)
    sensor_type_id: int | None = Field(default=None, ge=1)
    unit: str | None = Field(default=None, max_length=32)
    simulation_min: float | None = None
    simulation_max: float | None = None
    simulation_pattern: Literal["random_walk", "pure_random"] | None = None
    decimal_places: int | None = Field(default=None, ge=0, le=8)
    frequency_seconds: int | None = Field(default=None, ge=1, le=86400)
    notes: str | None = Field(default=None, max_length=2000)
    is_active: bool | None = None


class EquipmentSensorOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    machine_equipment_id: int
    sensor_id: str
    name: str
    sensor_type_id: int | None
    sensor_type_name: str | None
    unit: str | None
    simulation_min: float
    simulation_max: float
    simulation_pattern: str
    decimal_places: int
    frequency_seconds: int
    is_live: bool
    notes: str | None
    is_active: bool
    created_at: datetime
    updated_at: datetime


class EquipmentSensorDataPointOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    equipment_sensor_id: int
    timestamp: datetime
    value: float


class EquipmentAlarmRuleInput(BaseModel):
    name: str = Field(min_length=1, max_length=120)
    alert_type_id: int | None = Field(default=None, ge=1)
    rule_type: Literal["single", "difference"]
    primary_sensor_id: int
    secondary_sensor_id: int | None = None
    warn_low: float | None = None
    warn_high: float | None = None
    crit_low: float | None = None
    crit_high: float | None = None
    trigger_mode: Literal[
        "consecutive_points", "continuous_duration", "exceedances_in_window"
    ]
    trigger_count: int | None = Field(default=None, ge=1, le=100000)
    trigger_duration_seconds: int | None = Field(default=None, ge=1, le=86400)
    trigger_window_minutes: int | None = Field(default=None, ge=1, le=10080)
    recovery_mode: Literal[
        "immediate", "consecutive_points", "continuous_duration"
    ]
    recovery_count: int | None = Field(default=None, ge=1, le=100000)
    recovery_duration_seconds: int | None = Field(default=None, ge=1, le=86400)
    is_enabled: bool = True

    @model_validator(mode="after")
    def valid_rule(self):
        if self.rule_type == "difference":
            if self.secondary_sensor_id is None:
                raise ValueError("Difference rules require a second Sensor")
            if self.secondary_sensor_id == self.primary_sensor_id:
                raise ValueError("Comparison Sensors must be different")
        if all(
            value is None
            for value in (self.warn_low, self.warn_high, self.crit_low, self.crit_high)
        ):
            raise ValueError("At least one yellow or red threshold is required")
        if self.warn_low is not None and self.crit_low is not None:
            if self.crit_low >= self.warn_low:
                raise ValueError("Red low must be below yellow low")
        if self.warn_high is not None and self.crit_high is not None:
            if self.crit_high <= self.warn_high:
                raise ValueError("Red high must be above yellow high")
        if self.trigger_mode == "consecutive_points" and self.trigger_count is None:
            raise ValueError("Consecutive-point trigger requires a point count")
        if (
            self.trigger_mode == "continuous_duration"
            and self.trigger_duration_seconds is None
        ):
            raise ValueError("Continuous trigger requires a duration")
        if self.trigger_mode == "exceedances_in_window" and (
            self.trigger_count is None or self.trigger_window_minutes is None
        ):
            raise ValueError("Window trigger requires count and minutes")
        if self.recovery_mode == "consecutive_points" and self.recovery_count is None:
            raise ValueError("Consecutive-point recovery requires a point count")
        if (
            self.recovery_mode == "continuous_duration"
            and self.recovery_duration_seconds is None
        ):
            raise ValueError("Continuous recovery requires a duration")
        return self


class EquipmentAlarmRuleOut(EquipmentAlarmRuleInput):
    model_config = ConfigDict(from_attributes=True)

    id: int
    machine_equipment_id: int
    alert_type_name: str | None
    created_at: datetime
    updated_at: datetime
