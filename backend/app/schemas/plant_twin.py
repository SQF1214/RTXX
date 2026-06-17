from __future__ import annotations

from pydantic import BaseModel, ConfigDict, Field

# ── Site / underlay ───────────────────────────────────────────────────────────


class V3Site(BaseModel):
    width: float = Field(ge=50, le=5000)
    depth: float = Field(ge=50, le=5000)


class V3Underlay(BaseModel):
    visible: bool = True
    opacity: float = Field(default=0.95, ge=0, le=1)


# ── Free annotations (not bound to master data) ──────────────────────────────


class V3Building(BaseModel):
    id: str = Field(min_length=1, max_length=64)
    name: str = Field(min_length=1, max_length=120)
    x: float
    z: float
    width: float = Field(gt=0, le=5000)
    depth: float = Field(gt=0, le=5000)
    color: str = Field(min_length=1, max_length=16)
    locked: bool = False


class V3Model(BaseModel):
    id: str = Field(min_length=1, max_length=64)
    type: str = Field(min_length=1, max_length=32)
    name: str = Field(min_length=1, max_length=120)
    x: float
    z: float
    rotation: float = 0
    scale: float = Field(default=3, ge=0.2, le=20)
    locked: bool = False


# ── Master-data-bound machine placements ─────────────────────────────────────


class V3MachinePlacementIn(BaseModel):
    """A machine placement as sent by the client. Bound to a master-data machine."""

    id: str = Field(min_length=1, max_length=64)
    master_machine_id: int
    x: float
    z: float
    width: float = Field(gt=0, le=5000)
    depth: float = Field(gt=0, le=5000)
    height: float = Field(gt=0, le=2000)
    rotation: float = 0
    color: str = Field(min_length=1, max_length=16)
    locked: bool = False


class V3MachinePlacementOut(V3MachinePlacementIn):
    """A placement enriched with resolved master-data fields for display."""

    machine_id: str
    name: str
    hpt_id: int
    hpt_name: str
    mu_name: str
    # 3D model variant resolved from master data; None -> plain block.
    machine_type: str | None = None


# ── Layout request / response ────────────────────────────────────────────────


class V3LayoutUpdate(BaseModel):
    site: V3Site
    underlay: V3Underlay
    buildings: list[V3Building] = Field(default_factory=list, max_length=500)
    models: list[V3Model] = Field(default_factory=list, max_length=500)
    machines: list[V3MachinePlacementIn] = Field(default_factory=list, max_length=2000)


class V3LayoutOut(BaseModel):
    plant_id: int
    site: V3Site
    underlay: V3Underlay
    buildings: list[V3Building] = Field(default_factory=list)
    models: list[V3Model] = Field(default_factory=list)
    machines: list[V3MachinePlacementOut] = Field(default_factory=list)


# ── Machine catalog (HPT-grouped) for the placement picker ───────────────────


class V3MachineOption(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    machine_id: str
    name: str | None = None
    machine_type: str | None = None


class V3HptGroup(BaseModel):
    hpt_id: int
    hpt_name: str
    mu_name: str
    machines: list[V3MachineOption] = Field(default_factory=list)


class V3MachineOptions(BaseModel):
    plant_id: int
    groups: list[V3HptGroup] = Field(default_factory=list)
