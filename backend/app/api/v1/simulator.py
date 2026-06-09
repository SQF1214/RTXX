from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.simulator import KpiDataPoint, KpiDefinition
from app.models.user import User
from app.schemas.simulator import (
    KpiDataResponse,
    KpiDataPointOut,
    KpiDefinitionCreate,
    KpiDefinitionOut,
    KpiDefinitionUpdate,
)
from app.services.simulator import generate_history, generate_next_point, task_manager

router = APIRouter()


def _require_kpi(db: Session, kpi_id: int) -> KpiDefinition:
    kpi = db.get(KpiDefinition, kpi_id)
    if kpi is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI definition not found")
    return kpi


def _kpi_out(db: Session, kpi: KpiDefinition) -> KpiDefinitionOut:
    count = db.execute(
        select(func.count()).where(KpiDataPoint.kpi_definition_id == kpi.id)
    ).scalar_one()
    out = KpiDefinitionOut.model_validate(kpi)
    out.data_point_count = count
    return out


@router.get("/kpis", response_model=list[KpiDefinitionOut])
def list_kpis(
    machine_id: int | None = Query(default=None),
    owner_kind: str | None = Query(default=None, pattern="^(plant|mu|hpt|machine)$"),
    owner_id: int | None = Query(default=None),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[KpiDefinitionOut]:
    q = select(KpiDefinition).order_by(KpiDefinition.name)
    if machine_id is not None:
        q = q.where(KpiDefinition.owner_kind == "machine").where(KpiDefinition.machine_id == machine_id)
    if owner_kind is not None or owner_id is not None:
        if owner_kind is None or owner_id is None:
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="owner_kind and owner_id must be provided together",
            )
        q = q.where(KpiDefinition.owner_kind == owner_kind)
        if owner_kind == "plant":
            q = q.where(KpiDefinition.plant_id == owner_id)
        elif owner_kind == "mu":
            q = q.where(KpiDefinition.manufacturing_unit_id == owner_id)
        elif owner_kind == "hpt":
            q = q.where(KpiDefinition.hpt_id == owner_id)
        else:
            q = q.where(KpiDefinition.machine_id == owner_id)
    kpis = db.execute(q).scalars().all()
    return [_kpi_out(db, k) for k in kpis]


@router.post("/kpis", response_model=KpiDefinitionOut, status_code=status.HTTP_201_CREATED)
def create_kpi(
    payload: KpiDefinitionCreate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    owner_id = payload.owner_id if payload.owner_id is not None else payload.machine_id
    if owner_id is None:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="owner_id is required")

    owner_fields: dict[str, int | str] = {"owner_kind": payload.owner_kind}
    if payload.owner_kind == "plant":
        if db.get(Plant, owner_id) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Plant not found")
        owner_fields["plant_id"] = owner_id
    elif payload.owner_kind == "mu":
        if db.get(ManufacturingUnit, owner_id) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Manufacturing Unit not found")
        owner_fields["manufacturing_unit_id"] = owner_id
    elif payload.owner_kind == "hpt":
        if db.get(HighPerformanceTeam, owner_id) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="HPT not found")
        owner_fields["hpt_id"] = owner_id
    else:
        if db.get(Machine, owner_id) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Machine not found")
        owner_fields["machine_id"] = owner_id

    kpi_payload = payload.model_dump(exclude={"owner_id", "machine_id", "owner_kind"})
    kpi = KpiDefinition(**kpi_payload, **owner_fields)
    db.add(kpi)
    db.commit()
    db.refresh(kpi)
    return _kpi_out(db, kpi)


@router.get("/kpis/{kpi_id}", response_model=KpiDefinitionOut)
def get_kpi(
    kpi_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    return _kpi_out(db, _require_kpi(db, kpi_id))


@router.put("/kpis/{kpi_id}", response_model=KpiDefinitionOut)
def update_kpi(
    kpi_id: int,
    payload: KpiDefinitionUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    kpi = _require_kpi(db, kpi_id)
    for field, value in payload.model_dump(exclude_none=True).items():
        setattr(kpi, field, value)
    if kpi.min_value >= kpi.max_value:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="min_value must be less than max_value")
    if kpi.history_start >= kpi.history_end:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="history_start must be before history_end")
    if kpi.frequency_seconds < 60:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="frequency must be at least 1 minute")
    db.commit()
    db.refresh(kpi)
    if kpi.is_live:
        task_manager.stop(kpi_id)
        task_manager.start(kpi_id, kpi.frequency_seconds)
    return _kpi_out(db, kpi)


@router.delete("/kpis/{kpi_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_kpi(
    kpi_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Response:
    kpi = _require_kpi(db, kpi_id)
    task_manager.stop(kpi_id)
    db.delete(kpi)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.post("/kpis/{kpi_id}/generate", response_model=KpiDefinitionOut)
def generate_kpi_history(
    kpi_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    kpi = _require_kpi(db, kpi_id)
    generate_history(db, kpi)
    db.refresh(kpi)
    return _kpi_out(db, kpi)


@router.post("/kpis/{kpi_id}/live/start", response_model=KpiDefinitionOut)
def start_live(
    kpi_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    kpi = _require_kpi(db, kpi_id)
    kpi.is_live = True
    db.commit()
    db.refresh(kpi)
    try:
        generate_next_point(db, kpi)
        task_manager.start(kpi_id, kpi.frequency_seconds)
    except RuntimeError as exc:
        kpi.is_live = False
        db.commit()
        raise HTTPException(status_code=status.HTTP_500_INTERNAL_SERVER_ERROR, detail=str(exc)) from exc
    db.refresh(kpi)
    return _kpi_out(db, kpi)


@router.post("/kpis/{kpi_id}/live/stop", response_model=KpiDefinitionOut)
def stop_live(
    kpi_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    kpi = _require_kpi(db, kpi_id)
    kpi.is_live = False
    db.commit()
    db.refresh(kpi)
    task_manager.stop(kpi_id)
    return _kpi_out(db, kpi)


@router.get("/kpis/{kpi_id}/data", response_model=KpiDataResponse)
def get_kpi_data(
    kpi_id: int,
    limit: int = Query(default=100, ge=1, le=1000),
    since: str | None = Query(default=None, description="ISO datetime filter (>=)"),
    until: str | None = Query(default=None, description="ISO datetime filter (<=)"),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDataResponse:
    _require_kpi(db, kpi_id)
    q = select(KpiDataPoint).where(KpiDataPoint.kpi_definition_id == kpi_id)
    if since:
        from datetime import datetime
        q = q.where(KpiDataPoint.timestamp >= datetime.fromisoformat(since))
    if until:
        from datetime import datetime
        q = q.where(KpiDataPoint.timestamp <= datetime.fromisoformat(until))
    total = db.execute(
        select(func.count()).where(KpiDataPoint.kpi_definition_id == kpi_id)
    ).scalar_one()
    items = db.execute(
        q.order_by(KpiDataPoint.timestamp.desc()).limit(limit)
    ).scalars().all()
    return KpiDataResponse(
        kpi_id=kpi_id,
        total=total,
        items=[KpiDataPointOut.model_validate(p) for p in items],
    )
