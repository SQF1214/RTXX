from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.simulator import AlarmEvent, AlarmInvestigation, AlarmWhyWhy, KpiDefinition
from app.models.user import User
from app.schemas.simulator import (
    AlarmEventOut,
    AlarmInvestigationIn,
    AlarmInvestigationOut,
    AlarmWhyWhyIn,
    AlarmWhyWhyOut,
)

router = APIRouter()


def _resolve_location(db: Session, kpi: KpiDefinition) -> dict[str, str | None]:
    """Resolve the master-data location (plant / MU / HPT / machine) that owns the KPI."""
    location: dict[str, str | None] = {
        "plant_name": None,
        "mu_name": None,
        "hpt_name": None,
        "machine_code": None,
        "machine_name": None,
    }

    machine: Machine | None = None
    hpt: HighPerformanceTeam | None = None
    mu: ManufacturingUnit | None = None
    plant: Plant | None = None

    if kpi.machine_id is not None:
        machine = db.get(Machine, kpi.machine_id)
        if machine is not None:
            hpt = machine.hpt
    elif kpi.hpt_id is not None:
        hpt = db.get(HighPerformanceTeam, kpi.hpt_id)
    elif kpi.manufacturing_unit_id is not None:
        mu = db.get(ManufacturingUnit, kpi.manufacturing_unit_id)
    elif kpi.plant_id is not None:
        plant = db.get(Plant, kpi.plant_id)

    if machine is not None:
        location["machine_code"] = machine.machine_id
        location["machine_name"] = machine.name
    if hpt is not None:
        location["hpt_name"] = hpt.name
        mu = mu or hpt.manufacturing_unit
    if mu is not None:
        location["mu_name"] = mu.name
        plant = plant or mu.plant
    if plant is not None:
        location["plant_name"] = plant.name

    return location


def _to_out(db: Session, event: AlarmEvent, kpi: KpiDefinition) -> AlarmEventOut:
    location = _resolve_location(db, kpi)
    return AlarmEventOut(
        id=event.id,
        kpi_definition_id=event.kpi_definition_id,
        kpi_name=kpi.name,
        unit=kpi.unit,
        kind=event.kind,
        threshold_value=event.threshold_value,
        value=event.value,
        status=event.status,
        triggered_at=event.triggered_at,
        acknowledged_at=event.acknowledged_at,
        closed_at=event.closed_at,
        resolution_type=event.resolution_type,
        breach_count=event.breach_count,
        last_value=event.last_value,
        last_triggered_at=event.last_triggered_at,
        recovered_at=event.recovered_at,
        owner_kind=kpi.owner_kind,
        plant_name=location["plant_name"],
        mu_name=location["mu_name"],
        hpt_name=location["hpt_name"],
        machine_code=location["machine_code"],
        machine_name=location["machine_name"],
    )


@router.get("/alarms", response_model=list[AlarmEventOut])
def list_alarms(
    status_filter: str | None = Query(default=None, alias="status", pattern="^(open|acknowledged|closed)$"),
    limit: int = Query(default=100, ge=1, le=100),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[AlarmEventOut]:
    q = select(AlarmEvent, KpiDefinition).join(
        KpiDefinition, AlarmEvent.kpi_definition_id == KpiDefinition.id
    )
    if status_filter is not None:
        q = q.where(AlarmEvent.status == status_filter)
    q = q.order_by(AlarmEvent.triggered_at.desc()).limit(limit)
    rows = db.execute(q).all()
    return [_to_out(db, event, kpi) for event, kpi in rows]


@router.post("/alarms/{alarm_id}/acknowledge", response_model=AlarmEventOut)
def acknowledge_alarm(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    event = db.get(AlarmEvent, alarm_id)
    if event is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Alarm event not found")
    if event.status != "acknowledged":
        event.status = "acknowledged"
        event.acknowledged_at = datetime.now(tz=timezone.utc)
        db.commit()
        db.refresh(event)
    kpi = db.get(KpiDefinition, event.kpi_definition_id)
    return _to_out(db, event, kpi)


def _get_event_or_404(db: Session, alarm_id: int) -> AlarmEvent:
    event = db.get(AlarmEvent, alarm_id)
    if event is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Alarm event not found")
    return event


@router.get("/alarms/{alarm_id}", response_model=AlarmEventOut)
def get_alarm(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    event = _get_event_or_404(db, alarm_id)
    kpi = db.get(KpiDefinition, event.kpi_definition_id)
    return _to_out(db, event, kpi)


@router.post("/alarms/{alarm_id}/close", response_model=AlarmEventOut)
def quick_close_alarm(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    """Acknowledge & close: a quick resolution without a written analysis."""
    event = _get_event_or_404(db, alarm_id)
    now = datetime.now(tz=timezone.utc)
    if event.status != "closed":
        if event.acknowledged_at is None:
            event.acknowledged_at = now
        event.status = "closed"
        event.resolution_type = "quick_close"
        event.closed_at = now
        db.commit()
        db.refresh(event)
    kpi = db.get(KpiDefinition, event.kpi_definition_id)
    return _to_out(db, event, kpi)


@router.get("/alarms/{alarm_id}/investigation", response_model=AlarmInvestigationOut | None)
def get_investigation(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmInvestigation | None:
    _get_event_or_404(db, alarm_id)
    return db.scalar(select(AlarmInvestigation).where(AlarmInvestigation.alarm_event_id == alarm_id))


@router.put("/alarms/{alarm_id}/investigation", response_model=AlarmInvestigationOut)
def save_investigation(
    alarm_id: int,
    payload: AlarmInvestigationIn,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmInvestigation:
    event = _get_event_or_404(db, alarm_id)
    report = db.scalar(select(AlarmInvestigation).where(AlarmInvestigation.alarm_event_id == alarm_id))
    if report is None:
        report = AlarmInvestigation(alarm_event_id=alarm_id)
        db.add(report)

    report.problem_description = payload.problem_description
    report.immediate_action = payload.immediate_action
    report.suspected_cause = payload.suspected_cause
    report.corrective_action = payload.corrective_action
    report.responsible_person = payload.responsible_person
    report.target_date = payload.target_date

    now = datetime.now(tz=timezone.utc)
    if payload.submit:
        if not payload.problem_description.strip():
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="Problem description is required to submit the report.",
            )
        report.status = "submitted"
        report.submitted_at = now
        if event.acknowledged_at is None:
            event.acknowledged_at = now
        event.status = "closed"
        event.resolution_type = "investigation"
        event.closed_at = now
    else:
        report.status = "draft"

    db.commit()
    db.refresh(report)
    return report


@router.get("/alarms/{alarm_id}/why-why", response_model=AlarmWhyWhyOut | None)
def get_why_why(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmWhyWhy | None:
    _get_event_or_404(db, alarm_id)
    return db.scalar(select(AlarmWhyWhy).where(AlarmWhyWhy.alarm_event_id == alarm_id))


@router.put("/alarms/{alarm_id}/why-why", response_model=AlarmWhyWhyOut)
def save_why_why(
    alarm_id: int,
    payload: AlarmWhyWhyIn,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmWhyWhy:
    event = _get_event_or_404(db, alarm_id)
    analysis = db.scalar(select(AlarmWhyWhy).where(AlarmWhyWhy.alarm_event_id == alarm_id))
    if analysis is None:
        analysis = AlarmWhyWhy(alarm_event_id=alarm_id)
        db.add(analysis)

    analysis.problem_statement = payload.problem_statement
    analysis.whys = [w for w in payload.whys]
    analysis.root_cause = payload.root_cause
    analysis.corrective_action = payload.corrective_action
    analysis.preventive_action = payload.preventive_action
    analysis.responsible_person = payload.responsible_person
    analysis.target_date = payload.target_date

    now = datetime.now(tz=timezone.utc)
    if payload.submit:
        if not payload.problem_statement.strip():
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="Problem statement is required to submit the analysis.",
            )
        if not payload.root_cause.strip():
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="Root cause is required to submit the analysis.",
            )
        analysis.status = "submitted"
        analysis.submitted_at = now
        if event.acknowledged_at is None:
            event.acknowledged_at = now
        event.status = "closed"
        event.resolution_type = "why_why"
        event.closed_at = now
    else:
        analysis.status = "draft"

    db.commit()
    db.refresh(analysis)
    return analysis
