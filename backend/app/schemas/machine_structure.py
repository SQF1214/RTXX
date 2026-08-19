from __future__ import annotations

from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field


class EquipmentInput(BaseModel):
    id: int | None = Field(default=None, ge=1)
    name: str = Field(min_length=1, max_length=120)
    display_order: int = Field(default=0, ge=0)


class FunctionLocationInput(BaseModel):
    id: int | None = Field(default=None, ge=1)
    name: str = Field(min_length=1, max_length=120)
    display_order: int = Field(default=0, ge=0)
    equipments: list[EquipmentInput] = Field(default_factory=list, max_length=500)


class MachineStructureTemplateInput(BaseModel):
    name: str = Field(min_length=2, max_length=120)
    description: str | None = Field(default=None, max_length=2000)
    function_locations: list[FunctionLocationInput] = Field(
        default_factory=list, max_length=100
    )


class EquipmentOut(EquipmentInput):
    model_config = ConfigDict(from_attributes=True)

    id: int
    sensor_count: int = 0


class FunctionLocationOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    name: str
    display_order: int
    equipments: list[EquipmentOut] = Field(default_factory=list)


class MachineStructureTemplateOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    hpt_id: int
    name: str
    description: str | None
    created_at: datetime
    updated_at: datetime
    function_locations: list[FunctionLocationOut] = Field(default_factory=list)


class AssignMachineStructureInput(BaseModel):
    template_id: int


class MachineStructureUpdate(BaseModel):
    function_locations: list[FunctionLocationInput] = Field(
        default_factory=list, max_length=100
    )


class MachineStructureOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    machine_id: int
    source_template_id: int | None
    source_template_name: str
    assigned_at: datetime
    updated_at: datetime
    function_locations: list[FunctionLocationOut] = Field(default_factory=list)
