from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field

from app.schemas.machine_structure import MachineStructureOut

CODE_PATTERN = r"^[A-Z0-9][A-Z0-9_-]{1,31}$"
MACHINE_ID_PATTERN = r"^[A-Z0-9][A-Z0-9_.-]{1,63}$"

# 3D model variants available in the Plant Digital Twin. ``None`` renders a
# plain block. Keep in sync with the frontend machine catalog.
MachineType = Literal["mixing", "extruder", "calendar", "assembly", "curing"]


class NamedMasterDataCreate(BaseModel):
    code: str = Field(min_length=2, max_length=32, pattern=CODE_PATTERN)
    name: str = Field(min_length=2, max_length=120)
    display_order: int = Field(default=0, ge=0)


class NamedMasterDataUpdate(BaseModel):
    code: str | None = Field(default=None, min_length=2, max_length=32, pattern=CODE_PATTERN)
    name: str | None = Field(default=None, min_length=2, max_length=120)
    display_order: int | None = Field(default=None, ge=0)
    is_active: bool | None = None


class MachineCreate(BaseModel):
    machine_id: str = Field(min_length=2, max_length=64, pattern=MACHINE_ID_PATTERN)
    name: str | None = Field(default=None, max_length=120)
    serial_number: str | None = Field(default=None, max_length=120)
    machine_type: MachineType | None = None
    display_order: int = Field(default=0, ge=0)


class MachineUpdate(BaseModel):
    machine_id: str | None = Field(default=None, min_length=2, max_length=64, pattern=MACHINE_ID_PATTERN)
    name: str | None = Field(default=None, max_length=120)
    serial_number: str | None = Field(default=None, max_length=120)
    machine_type: MachineType | None = None
    display_order: int | None = Field(default=None, ge=0)
    is_active: bool | None = None


class MachineOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    hpt_id: int
    machine_id: str
    name: str | None = None
    serial_number: str | None = None
    machine_type: str | None = None
    display_order: int = 0
    is_active: bool
    updated_at: datetime
    structure_assignment: MachineStructureOut | None = None


class HighPerformanceTeamOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    manufacturing_unit_id: int
    code: str
    name: str
    display_order: int = 0
    is_active: bool
    updated_at: datetime
    machines: list[MachineOut] = Field(default_factory=list)


class ManufacturingUnitOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    plant_id: int
    code: str
    name: str
    display_order: int = 0
    is_active: bool
    updated_at: datetime
    hpts: list[HighPerformanceTeamOut] = Field(default_factory=list)


class PlantOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str
    name: str
    is_active: bool
    updated_at: datetime
    manufacturing_units: list[ManufacturingUnitOut] = Field(default_factory=list)


class MasterDataSummary(BaseModel):
    plants: int
    manufacturing_units: int
    hpts: int
    machines: int


class MasterDataHierarchy(BaseModel):
    items: list[PlantOut]
    total: int
    limit: int
    offset: int
    summary: MasterDataSummary
