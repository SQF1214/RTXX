from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Query, status
from sqlalchemy import select
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.plant_twin import PlantLayout
from app.models.user import User
from app.schemas.plant_twin import (
    V3Building,
    V3HptGroup,
    V3LayoutOut,
    V3LayoutUpdate,
    V3MachineOption,
    V3MachineOptions,
    V3MachinePlacementOut,
    V3Model,
    V3Site,
    V3Underlay,
)

router = APIRouter()

DEFAULT_SITE = {"width": 1000.0, "depth": 750.0}
DEFAULT_UNDERLAY = {"visible": True, "opacity": 0.95}


def _require_plant(db: Session, plant_id: int) -> Plant:
    plant = db.get(Plant, plant_id)
    if plant is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Plant not found")
    return plant


def _plant_machine_index(db: Session, plant_id: int) -> dict[int, dict[str, object]]:
    """Map master ``machines.id`` -> resolved fields for every machine in a plant."""
    rows = db.execute(
        select(Machine, HighPerformanceTeam, ManufacturingUnit)
        .join(HighPerformanceTeam, Machine.hpt_id == HighPerformanceTeam.id)
        .join(ManufacturingUnit, HighPerformanceTeam.manufacturing_unit_id == ManufacturingUnit.id)
        .where(ManufacturingUnit.plant_id == plant_id)
    ).all()
    index: dict[int, dict[str, object]] = {}
    for machine, hpt, mu in rows:
        index[machine.id] = {
            "machine_id": machine.machine_id,
            "name": machine.name or machine.machine_id,
            "machine_type": machine.machine_type,
            "hpt_id": hpt.id,
            "hpt_name": hpt.name,
            "mu_name": mu.name,
        }
    return index


def _build_layout_out(plant_id: int, data: dict, machine_index: dict[int, dict[str, object]]) -> V3LayoutOut:
    site = V3Site(**{**DEFAULT_SITE, **(data.get("site") or {})})
    underlay = V3Underlay(**{**DEFAULT_UNDERLAY, **(data.get("underlay") or {})})

    buildings = [V3Building(**b) for b in (data.get("buildings") or [])]
    models = [V3Model(**m) for m in (data.get("models") or [])]

    machines: list[V3MachinePlacementOut] = []
    for raw in data.get("machines") or []:
        master_id = raw.get("master_machine_id")
        resolved = machine_index.get(master_id)
        # Drop placements whose master-data machine no longer exists in this plant.
        if resolved is None:
            continue
        machines.append(
            V3MachinePlacementOut(
                id=raw["id"],
                master_machine_id=master_id,
                x=raw["x"],
                z=raw["z"],
                width=raw["width"],
                depth=raw["depth"],
                height=raw["height"],
                rotation=raw.get("rotation", 0),
                color=raw["color"],
                locked=raw.get("locked", False),
                machine_id=resolved["machine_id"],
                name=resolved["name"],
                hpt_id=resolved["hpt_id"],
                hpt_name=resolved["hpt_name"],
                mu_name=resolved["mu_name"],
                machine_type=resolved["machine_type"],
            )
        )

    return V3LayoutOut(
        plant_id=plant_id,
        site=site,
        underlay=underlay,
        buildings=buildings,
        models=models,
        machines=machines,
    )


@router.get("/machine-options", response_model=V3MachineOptions)
def list_machine_options(
    plant_id: int = Query(..., ge=1),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> V3MachineOptions:
    """Master-data machines for a plant, grouped by HPT, for the placement picker."""
    del current_user
    _require_plant(db, plant_id)

    mus = db.scalars(
        select(ManufacturingUnit)
        .where(ManufacturingUnit.plant_id == plant_id)
        .options(selectinload(ManufacturingUnit.hpts).selectinload(HighPerformanceTeam.machines))
        .order_by(ManufacturingUnit.display_order, ManufacturingUnit.name)
    ).all()

    groups: list[V3HptGroup] = []
    for mu in mus:
        for hpt in sorted(mu.hpts, key=lambda h: (h.display_order, h.name)):
            machines = [
                V3MachineOption(id=m.id, machine_id=m.machine_id, name=m.name, machine_type=m.machine_type)
                for m in sorted(hpt.machines, key=lambda m: (m.display_order, m.machine_id))
                if m.is_active
            ]
            if not machines:
                continue
            groups.append(
                V3HptGroup(hpt_id=hpt.id, hpt_name=hpt.name, mu_name=mu.name, machines=machines)
            )

    return V3MachineOptions(plant_id=plant_id, groups=groups)


@router.get("/layout", response_model=V3LayoutOut)
def get_layout(
    plant_id: int = Query(..., ge=1),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> V3LayoutOut:
    """The shared layout for a plant. Returns an empty default if none exists yet."""
    del current_user
    _require_plant(db, plant_id)

    layout = db.scalar(select(PlantLayout).where(PlantLayout.plant_id == plant_id))
    data = layout.data if layout else {}
    machine_index = _plant_machine_index(db, plant_id)
    return _build_layout_out(plant_id, data, machine_index)


@router.put("/layout", response_model=V3LayoutOut)
def save_layout(
    payload: V3LayoutUpdate,
    plant_id: int = Query(..., ge=1),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> V3LayoutOut:
    """Replace the shared layout for a plant.

    Validates that every placed machine references a real master-data machine in
    this plant and that no machine is placed more than once.
    """
    _require_plant(db, plant_id)
    machine_index = _plant_machine_index(db, plant_id)

    seen: set[int] = set()
    for placement in payload.machines:
        if placement.master_machine_id not in machine_index:
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="A placed machine does not belong to this plant",
            )
        if placement.master_machine_id in seen:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="A machine cannot be placed more than once",
            )
        seen.add(placement.master_machine_id)

    data = payload.model_dump(mode="json")

    layout = db.scalar(select(PlantLayout).where(PlantLayout.plant_id == plant_id))
    if layout is None:
        layout = PlantLayout(plant_id=plant_id, data=data, updated_by_id=current_user.id)
        db.add(layout)
    else:
        layout.data = data
        layout.updated_by_id = current_user.id
    db.commit()

    return _build_layout_out(plant_id, data, machine_index)
