from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.simulator import AlarmEvent, DataBusinessArea, KpiAlarmThreshold, KpiDataPoint, KpiDefinition
from app.models.user import User
from app.schemas.simulator import (
    DataBusinessAreaCreate,
    DataBusinessAreaOut,
    DataBusinessAreaUpdate,
    KpiAlarmThresholdOut,
    KpiAlarmThresholdRow,
    KpiAlarmThresholdUpdate,
    KpiDataResponse,
    KpiDataPointOut,
    KpiDefinitionCreate,
    KpiDefinitionOut,
    KpiDefinitionUpdate,
    has_integer_value_in_range,
)
from app.services.simulator import backfill_to_now, generate_history, generate_next_point, get_last_point, task_manager

router = APIRouter()


def _require_kpi(db: Session, kpi_id: int) -> KpiDefinition:
    kpi = db.get(KpiDefinition, kpi_id)
    if kpi is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI definition not found")
    return kpi


def _require_simulated(kpi: KpiDefinition) -> None:
    if kpi.source_type != "automatic" or not kpi.is_simulated:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Data generation and live streaming are only available for simulated data sources",
        )


def _kpi_out(db: Session, kpi: KpiDefinition) -> KpiDefinitionOut:
    count = db.execute(
        select(func.count()).where(KpiDataPoint.kpi_definition_id == kpi.id)
    ).scalar_one()
    out = KpiDefinitionOut.model_validate(kpi)
    out.data_point_count = count
    last_point = get_last_point(db, kpi.id)
    if last_point is not None:
        out.latest_value = last_point.value
        out.latest_timestamp = last_point.timestamp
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
    if kpi_payload.get("data_business_area_id") is not None:
        if db.get(DataBusinessArea, kpi_payload["data_business_area_id"]) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Data business area not found")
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
    update_fields = payload.model_dump(exclude_none=True)
    if update_fields.get("data_business_area_id") is not None:
        if db.get(DataBusinessArea, update_fields["data_business_area_id"]) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Data business area not found")
    for field, value in update_fields.items():
        setattr(kpi, field, value)
    if kpi.source_type == "automatic" and kpi.is_simulated:
        if kpi.min_value >= kpi.max_value:
            raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="min_value must be less than max_value")
        if kpi.value_type == "integer" and not has_integer_value_in_range(kpi.min_value, kpi.max_value):
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="integer value range must include at least one whole number",
            )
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
    _require_simulated(kpi)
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
    _require_simulated(kpi)
    kpi.is_live = True
    db.commit()
    db.refresh(kpi)
    try:
        # 方案 A: roll history_end forward to now and backfill the gap so the
        # historical segment connects seamlessly to the live (now) segment.
        backfill_to_now(db, kpi)
        generate_next_point(db, kpi)
        kpi.history_end = datetime.now(tz=timezone.utc)
        db.commit()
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
    # 方案 A: freeze history_end at the moment live streaming stops.
    kpi.history_end = datetime.now(tz=timezone.utc)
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
        q = q.where(KpiDataPoint.timestamp >= datetime.fromisoformat(since))
    if until:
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


@router.get("/business-areas", response_model=list[DataBusinessAreaOut])
def list_business_areas(
    include_inactive: bool = Query(default=True),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[DataBusinessAreaOut]:
    q = select(DataBusinessArea).order_by(DataBusinessArea.display_order, DataBusinessArea.name)
    if not include_inactive:
        q = q.where(DataBusinessArea.is_active.is_(True))
    rows = db.execute(q).scalars().all()
    return [DataBusinessAreaOut.model_validate(r) for r in rows]


@router.post("/business-areas", response_model=DataBusinessAreaOut, status_code=status.HTTP_201_CREATED)
def create_business_area(
    payload: DataBusinessAreaCreate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> DataBusinessAreaOut:
    name = payload.name.strip()
    existing = db.execute(
        select(DataBusinessArea).where(func.lower(DataBusinessArea.name) == name.lower())
    ).scalar_one_or_none()
    if existing is not None:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Data business area already exists")
    area = DataBusinessArea(name=name, is_active=payload.is_active, display_order=payload.display_order)
    db.add(area)
    db.commit()
    db.refresh(area)
    return DataBusinessAreaOut.model_validate(area)


@router.put("/business-areas/{area_id}", response_model=DataBusinessAreaOut)
def update_business_area(
    area_id: int,
    payload: DataBusinessAreaUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> DataBusinessAreaOut:
    area = db.get(DataBusinessArea, area_id)
    if area is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Data business area not found")
    update_fields = payload.model_dump(exclude_none=True)
    if "name" in update_fields:
        name = update_fields["name"].strip()
        if len(name) < 1:
            raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="name must not be empty")
        conflict = db.execute(
            select(DataBusinessArea)
            .where(func.lower(DataBusinessArea.name) == name.lower())
            .where(DataBusinessArea.id != area_id)
        ).scalar_one_or_none()
        if conflict is not None:
            raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Data business area already exists")
        area.name = name
    if "is_active" in update_fields:
        area.is_active = update_fields["is_active"]
    if "display_order" in update_fields:
        area.display_order = update_fields["display_order"]
    db.commit()
    db.refresh(area)
    return DataBusinessAreaOut.model_validate(area)


@router.delete("/business-areas/{area_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_business_area(
    area_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Response:
    area = db.get(DataBusinessArea, area_id)
    if area is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Data business area not found")
    db.delete(area)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/alarm-thresholds", response_model=list[KpiAlarmThresholdRow])
def list_alarm_thresholds(
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[KpiAlarmThresholdRow]:
    kpis = db.execute(select(KpiDefinition).order_by(KpiDefinition.name)).scalars().all()
    thresholds = {
        t.kpi_definition_id: t
        for t in db.execute(select(KpiAlarmThreshold)).scalars().all()
    }
    rows: list[KpiAlarmThresholdRow] = []
    for kpi in kpis:
        t = thresholds.get(kpi.id)
        rows.append(
            KpiAlarmThresholdRow(
                kpi_id=kpi.id,
                kpi_name=kpi.name,
                unit=kpi.unit,
                min_value=kpi.min_value,
                max_value=kpi.max_value,
                threshold=KpiAlarmThresholdOut.model_validate(t) if t else None,
            )
        )
    return rows


@router.put("/kpis/{kpi_id}/alarm-threshold", response_model=KpiAlarmThresholdOut)
def upsert_alarm_threshold(
    kpi_id: int,
    payload: KpiAlarmThresholdUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiAlarmThresholdOut:
    _require_kpi(db, kpi_id)
    threshold = db.execute(
        select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi_id)
    ).scalar_one_or_none()
    if threshold is None:
        threshold = KpiAlarmThreshold(kpi_definition_id=kpi_id)
        db.add(threshold)
    threshold.low_value = payload.low_value
    threshold.high_value = payload.high_value
    threshold.is_enabled = payload.is_enabled
    db.commit()
    db.refresh(threshold)
    return KpiAlarmThresholdOut.model_validate(threshold)


@router.delete("/kpis/{kpi_id}/alarm-threshold", status_code=status.HTTP_204_NO_CONTENT)
def delete_alarm_threshold(
    kpi_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Response:
    threshold = db.execute(
        select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi_id)
    ).scalar_one_or_none()
    if threshold is not None:
        db.delete(threshold)
        db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
