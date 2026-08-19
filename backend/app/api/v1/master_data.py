from __future__ import annotations

from typing import TypeVar

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.machine_structure import (
    MachineEquipment,
    MachineFunctionLocation,
    MachineStructureAssignment,
)
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.user import User
from app.schemas.master_data import (
    HighPerformanceTeamOut,
    MachineCreate,
    MachineOut,
    ManufacturingUnitOut,
    MasterDataHierarchy,
    MasterDataSummary,
    NamedMasterDataCreate,
    NamedMasterDataUpdate,
    PlantOut,
    MachineUpdate,
)

router = APIRouter()

MasterEntity = TypeVar("MasterEntity", Plant, ManufacturingUnit, HighPerformanceTeam, Machine)


def normalize_code(value: str) -> str:
    return value.strip().upper()


def commit_or_conflict(db: Session) -> None:
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Master data code or machine id already exists in this parent scope",
        ) from None


def require_entity(db: Session, model: type[MasterEntity], entity_id: int, label: str) -> MasterEntity:
    entity = db.get(model, entity_id)
    if entity is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"{label} not found")
    return entity


def apply_named_update(entity: Plant | ManufacturingUnit | HighPerformanceTeam, payload: NamedMasterDataUpdate, user_id: int) -> None:
    if payload.code is not None:
        entity.code = normalize_code(payload.code)
    if payload.name is not None:
        entity.name = payload.name.strip()
    if payload.is_active is not None:
        entity.is_active = payload.is_active
    if payload.display_order is not None and hasattr(entity, "display_order"):
        entity.display_order = payload.display_order  # type: ignore[assignment]
    entity.updated_by_id = user_id


@router.get("/plants", response_model=MasterDataHierarchy)
def list_plants(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
    limit: int = Query(default=50, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    search: str | None = Query(default=None, min_length=1, max_length=80),
) -> MasterDataHierarchy:
    del current_user
    stmt = select(Plant).options(
        selectinload(Plant.manufacturing_units)
        .selectinload(ManufacturingUnit.hpts)
        .selectinload(HighPerformanceTeam.machines)
        .selectinload(Machine.structure_assignment)
        .selectinload(MachineStructureAssignment.function_locations)
        .selectinload(MachineFunctionLocation.equipments)
        .selectinload(MachineEquipment.sensors)
    )
    count_stmt = select(func.count()).select_from(Plant)
    if search:
        term = f"%{search.strip()}%"
        stmt = stmt.where((Plant.name.ilike(term)) | (Plant.code.ilike(term)))
        count_stmt = count_stmt.where((Plant.name.ilike(term)) | (Plant.code.ilike(term)))

    plants = db.scalars(stmt.order_by(Plant.name).offset(offset).limit(limit)).unique().all()
    total = db.scalar(count_stmt) or 0
    summary = MasterDataSummary(
        plants=db.scalar(select(func.count()).select_from(Plant)) or 0,
        manufacturing_units=db.scalar(select(func.count()).select_from(ManufacturingUnit)) or 0,
        hpts=db.scalar(select(func.count()).select_from(HighPerformanceTeam)) or 0,
        machines=db.scalar(select(func.count()).select_from(Machine)) or 0,
    )
    return MasterDataHierarchy(items=list(plants), total=total, limit=limit, offset=offset, summary=summary)


@router.post("/plants", response_model=PlantOut, status_code=status.HTTP_201_CREATED)
def create_plant(
    payload: NamedMasterDataCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Plant:
    plant = Plant(
        code=normalize_code(payload.code),
        name=payload.name.strip(),
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    db.add(plant)
    commit_or_conflict(db)
    db.refresh(plant)
    return plant


@router.delete("/plants/{plant_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_plant(
    plant_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    plant = require_entity(db, Plant, plant_id, "Plant")
    db.delete(plant)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.patch("/plants/{plant_id}", response_model=PlantOut)
def update_plant(
    plant_id: int,
    payload: NamedMasterDataUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Plant:
    plant = require_entity(db, Plant, plant_id, "Plant")
    apply_named_update(plant, payload, current_user.id)
    commit_or_conflict(db)
    db.refresh(plant)
    return plant


@router.post("/plants/{plant_id}/manufacturing-units", response_model=ManufacturingUnitOut, status_code=status.HTTP_201_CREATED)
def create_manufacturing_unit(
    plant_id: int,
    payload: NamedMasterDataCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> ManufacturingUnit:
    require_entity(db, Plant, plant_id, "Plant")
    manufacturing_unit = ManufacturingUnit(
        plant_id=plant_id,
        code=normalize_code(payload.code),
        name=payload.name.strip(),
        display_order=payload.display_order,
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    db.add(manufacturing_unit)
    commit_or_conflict(db)
    db.refresh(manufacturing_unit)
    return manufacturing_unit


@router.delete("/manufacturing-units/{manufacturing_unit_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_manufacturing_unit(
    manufacturing_unit_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    manufacturing_unit = require_entity(db, ManufacturingUnit, manufacturing_unit_id, "Manufacturing unit")
    db.delete(manufacturing_unit)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.patch("/manufacturing-units/{manufacturing_unit_id}", response_model=ManufacturingUnitOut)
def update_manufacturing_unit(
    manufacturing_unit_id: int,
    payload: NamedMasterDataUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> ManufacturingUnit:
    manufacturing_unit = require_entity(db, ManufacturingUnit, manufacturing_unit_id, "Manufacturing unit")
    apply_named_update(manufacturing_unit, payload, current_user.id)
    commit_or_conflict(db)
    db.refresh(manufacturing_unit)
    return manufacturing_unit


@router.post("/manufacturing-units/{manufacturing_unit_id}/hpts", response_model=HighPerformanceTeamOut, status_code=status.HTTP_201_CREATED)
def create_hpt(
    manufacturing_unit_id: int,
    payload: NamedMasterDataCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> HighPerformanceTeam:
    require_entity(db, ManufacturingUnit, manufacturing_unit_id, "Manufacturing unit")
    hpt = HighPerformanceTeam(
        manufacturing_unit_id=manufacturing_unit_id,
        code=normalize_code(payload.code),
        name=payload.name.strip(),
        display_order=payload.display_order,
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    db.add(hpt)
    commit_or_conflict(db)
    db.refresh(hpt)
    return hpt


@router.delete("/hpts/{hpt_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_hpt(
    hpt_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    hpt = require_entity(db, HighPerformanceTeam, hpt_id, "HPT")
    db.delete(hpt)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.patch("/hpts/{hpt_id}", response_model=HighPerformanceTeamOut)
def update_hpt(
    hpt_id: int,
    payload: NamedMasterDataUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> HighPerformanceTeam:
    hpt = require_entity(db, HighPerformanceTeam, hpt_id, "HPT")
    apply_named_update(hpt, payload, current_user.id)
    commit_or_conflict(db)
    db.refresh(hpt)
    return hpt


@router.post("/hpts/{hpt_id}/machines", response_model=MachineOut, status_code=status.HTTP_201_CREATED)
def create_machine(
    hpt_id: int,
    payload: MachineCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Machine:
    require_entity(db, HighPerformanceTeam, hpt_id, "HPT")
    machine = Machine(
        hpt_id=hpt_id,
        machine_id=normalize_code(payload.machine_id),
        name=payload.name.strip() if payload.name else None,
        serial_number=payload.serial_number.strip() if payload.serial_number else None,
        machine_type=payload.machine_type,
        display_order=payload.display_order,
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    db.add(machine)
    commit_or_conflict(db)
    db.refresh(machine)
    return machine


@router.patch("/machines/{machine_pk}", response_model=MachineOut)
def update_machine(
    machine_pk: int,
    payload: MachineUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Machine:
    machine = require_entity(db, Machine, machine_pk, "Machine")
    if payload.machine_id is not None:
        machine.machine_id = normalize_code(payload.machine_id)
    if payload.name is not None:
        machine.name = payload.name.strip() or None
    if payload.serial_number is not None:
        machine.serial_number = payload.serial_number.strip() or None
    if "machine_type" in payload.model_fields_set:
        machine.machine_type = payload.machine_type
    if payload.is_active is not None:
        machine.is_active = payload.is_active
    if payload.display_order is not None:
        machine.display_order = payload.display_order
    machine.updated_by_id = current_user.id
    commit_or_conflict(db)
    db.refresh(machine)
    return machine


@router.delete("/machines/{machine_pk}", status_code=status.HTTP_204_NO_CONTENT)
def delete_machine(
    machine_pk: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    machine = require_entity(db, Machine, machine_pk, "Machine")
    db.delete(machine)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
