from __future__ import annotations

from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.equipment_sensor import (
    EquipmentAlarmRule,
    EquipmentAlarmRuleSample,
    EquipmentSensorDataPoint,
)
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.simulator import AlarmEvent, AlarmInvestigation, AlarmWhyWhy, KpiAlarmThreshold, KpiDataPoint, KpiDefinition
from app.models.team_shift_arrangement import (
    MachineCurrentTeam,
    MachineCurrentTeamMember,
    ShiftWorker,
)
from app.models.user import User
from app.models.whywhy import (
    WhyWhyCountermeasureLevel,
    WhyWhyFailureMode,
    WhyWhyNode,
    WhyWhyReport,
    WhyWhyReportMachine,
    WhyWhyTask,
    WhyWhyTaskKpi,
)
from app.schemas.simulator import (
    AlarmHandlingPersonOut,
    AlarmEventOut,
    AlarmCloseWithCauseIn,
    AlarmDetailChartOut,
    AlarmHandlingUpdateIn,
    AlarmSeriesOut,
    AlarmSeriesPointOut,
    AlarmInvestigationIn,
    AlarmInvestigationOut,
    AlarmWhyWhyIn,
    AlarmWhyWhyOut,
    AlarmWhyWhyReportStart,
    InvestigationListItemOut,
)
from app.services.alarm_checklist import resolve_alarm_checklist
from app.services.kpi_metric import compute_series, descendant_kpi_ids
from app.services.simulator import escalation_info
from app.services.whywhy import (
    close_alarms_for_report,
    create_report_for_failure_mode,
    md_machine_options,
    report_status_display,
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


def _to_out(db: Session, event: AlarmEvent, kpi: KpiDefinition | None) -> AlarmEventOut:
    handling_person = (
        db.get(ShiftWorker, event.handling_person_id)
        if event.handling_person_id is not None
        else None
    )
    if kpi is None and event.kpi_definition_id is not None:
        kpi = db.get(KpiDefinition, event.kpi_definition_id)
    if kpi is None:
        rule = db.get(EquipmentAlarmRule, event.equipment_alarm_rule_id)
        if rule is None:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Alarm source no longer exists",
            )
        equipment = rule.equipment
        function_location = equipment.function_location
        machine = function_location.assignment.machine
        hpt = machine.hpt
        mu = hpt.manufacturing_unit
        plant = mu.plant
        ref_ts = event.last_triggered_at or event.triggered_at
        yellow_value = (
            rule.warn_high if event.kind == "high" else rule.warn_low
        )
        red_value = rule.crit_high if event.kind == "high" else rule.crit_low
        checklist_items, checklist_template_names = resolve_alarm_checklist(
            db,
            sensor_type_id=rule.primary_sensor.sensor_type_id,
            alert_type_id=rule.alert_type_id,
        )
        return AlarmEventOut(
            id=event.id,
            kpi_definition_id=None,
            equipment_alarm_rule_id=rule.id,
            source_type="equipment_sensor",
            kpi_name=rule.name,
            unit=rule.primary_sensor.unit or "",
            kind=event.kind,
            severity=event.severity,
            threshold_value=event.threshold_value,
            value=event.value,
            status=event.status,
            triggered_at=event.triggered_at,
            kpi_date=ref_ts.date().isoformat(),
            trigger_kind=rule.trigger_mode,
            escalation_count=rule.trigger_count,
            escalation_window=rule.trigger_window_minutes,
            yellow_value=yellow_value,
            red_value=red_value,
            acknowledged_at=event.acknowledged_at,
            closed_at=event.closed_at,
            resolution_type=event.resolution_type,
            closure_cause=event.closure_cause,
            handling_person_id=event.handling_person_id,
            handling_person_name=(
                handling_person.name if handling_person is not None else None
            ),
            handling_person_code=(
                handling_person.worker_code if handling_person is not None else None
            ),
            checklist_data=event.checklist_data or {},
            checklist_items=checklist_items,
            checklist_template_names=checklist_template_names,
            handling_description=event.handling_description,
            root_cause=event.root_cause,
            required_action=event.required_action,
            breach_count=event.breach_count,
            last_value=event.last_value,
            last_triggered_at=event.last_triggered_at,
            recovered_at=event.recovered_at,
            owner_kind="machine",
            plant_name=plant.name,
            mu_name=mu.name,
            hpt_name=hpt.name,
            machine_code=machine.machine_id,
            machine_name=machine.name,
            function_location_name=function_location.name,
            equipment_name=equipment.name,
            primary_sensor_name=rule.primary_sensor.name,
            secondary_sensor_name=(
                rule.secondary_sensor.name if rule.secondary_sensor else None
            ),
            whywhy_report_id=event.whywhy_report_id,
        )
    location = _resolve_location(db, kpi)
    report_status: str | None = None
    report_title: str | None = None
    if event.whywhy_report_id is not None:
        report = db.get(WhyWhyReport, event.whywhy_report_id)
        if report is not None:
            report_status = report_status_display(report)
            report_title = report.title

    # Yellow/red limits for the breached direction, escalation-trigger info, and the
    # date of the KPI data point that triggered the alarm.
    th = db.scalar(select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi.id))
    yellow_value = red_value = None
    trigger_kind = "single"
    escalation_count = escalation_window = None
    if th is not None:
        if event.kind == "high":
            yellow_value, red_value = th.warn_high, th.crit_high
        else:
            yellow_value, red_value = th.warn_low, th.crit_low
        fired, escalation_count, escalation_window = escalation_info(db, th, kpi.id, event.severity)
        if fired:
            trigger_kind = "escalation"

    ref_ts = event.last_triggered_at or event.triggered_at
    trig_point = db.scalar(
        select(KpiDataPoint.timestamp)
        .where(KpiDataPoint.kpi_definition_id == kpi.id, KpiDataPoint.timestamp <= ref_ts)
        .order_by(KpiDataPoint.timestamp.desc())
        .limit(1)
    )
    kpi_date = (trig_point.astimezone(timezone.utc).date().isoformat() if trig_point else ref_ts.date().isoformat())

    return AlarmEventOut(
        id=event.id,
        kpi_definition_id=event.kpi_definition_id,
        equipment_alarm_rule_id=None,
        source_type="kpi",
        kpi_name=kpi.name,
        unit=kpi.unit,
        kind=event.kind,
        severity=event.severity,
        threshold_value=event.threshold_value,
        value=event.value,
        status=event.status,
        triggered_at=event.triggered_at,
        kpi_date=kpi_date,
        trigger_kind=trigger_kind,
        escalation_count=escalation_count,
        escalation_window=escalation_window,
        yellow_value=yellow_value,
        red_value=red_value,
        acknowledged_at=event.acknowledged_at,
        closed_at=event.closed_at,
        resolution_type=event.resolution_type,
        closure_cause=event.closure_cause,
        handling_person_id=event.handling_person_id,
        handling_person_name=(
            handling_person.name if handling_person is not None else None
        ),
        handling_person_code=(
            handling_person.worker_code if handling_person is not None else None
        ),
        checklist_data=event.checklist_data or {},
        handling_description=event.handling_description,
        root_cause=event.root_cause,
        required_action=event.required_action,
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
        whywhy_report_id=event.whywhy_report_id,
        whywhy_report_status=report_status,
        whywhy_report_title=report_title,
    )


@router.get("/alarms", response_model=list[AlarmEventOut])
def list_alarms(
    status_filter: str | None = Query(
        default=None,
        alias="status",
        pattern="^(open|acknowledged|to_be_closed|closed)$",
    ),
    limit: int = Query(default=100, ge=1, le=100),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[AlarmEventOut]:
    q = select(AlarmEvent)
    if status_filter is not None:
        q = q.where(AlarmEvent.status == status_filter)
    q = q.order_by(AlarmEvent.triggered_at.desc()).limit(limit)
    events = db.scalars(q).all()
    return [
        _to_out(
            db,
            event,
            db.get(KpiDefinition, event.kpi_definition_id)
            if event.kpi_definition_id is not None
            else None,
        )
        for event in events
    ]


@router.post("/alarms/{alarm_id}/acknowledge", response_model=AlarmEventOut)
def acknowledge_alarm(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    event = db.get(AlarmEvent, alarm_id)
    if event is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Alarm event not found")
    if event.status == "open":
        event.status = "acknowledged"
        event.acknowledged_at = datetime.now(tz=timezone.utc)
        db.commit()
        db.refresh(event)
    kpi = (
        db.get(KpiDefinition, event.kpi_definition_id)
        if event.kpi_definition_id is not None
        else None
    )
    return _to_out(db, event, kpi)


def _alarm_machine_id(db: Session, event: AlarmEvent) -> int | None:
    if event.equipment_alarm_rule_id is not None:
        rule = db.get(EquipmentAlarmRule, event.equipment_alarm_rule_id)
        if rule is not None:
            return rule.equipment.function_location.assignment.machine_id
    if event.kpi_definition_id is not None:
        kpi = db.get(KpiDefinition, event.kpi_definition_id)
        if kpi is not None:
            return kpi.machine_id
    return None


@router.get(
    "/alarms/{alarm_id}/handling-people",
    response_model=list[AlarmHandlingPersonOut],
)
def list_alarm_handling_people(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[AlarmHandlingPersonOut]:
    event = _get_event_or_404(db, alarm_id)
    machine_id = _alarm_machine_id(db, event)
    if machine_id is None:
        return []
    rows = db.execute(
        select(ShiftWorker, MachineCurrentTeam.team_code)
        .join(
            MachineCurrentTeamMember,
            MachineCurrentTeamMember.worker_id == ShiftWorker.id,
        )
        .join(
            MachineCurrentTeam,
            MachineCurrentTeam.machine_id
            == MachineCurrentTeamMember.machine_id,
        )
        .where(MachineCurrentTeam.machine_id == machine_id)
        .order_by(ShiftWorker.worker_code)
    ).all()
    return [
        AlarmHandlingPersonOut(
            id=worker.id,
            worker_code=worker.worker_code,
            name=worker.name,
            team_code=team_code,
        )
        for worker, team_code in rows
    ]


def _is_current_team_member(
    db: Session, machine_id: int, worker_id: int
) -> bool:
    return (
        db.scalar(
            select(MachineCurrentTeamMember.worker_id).where(
                MachineCurrentTeamMember.machine_id == machine_id,
                MachineCurrentTeamMember.worker_id == worker_id,
            )
        )
        is not None
    )


@router.put("/alarms/{alarm_id}/handling", response_model=AlarmEventOut)
def update_alarm_handling(
    alarm_id: int,
    payload: AlarmHandlingUpdateIn,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    event = _get_event_or_404(db, alarm_id)
    if event.status == "closed":
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="A closed alarm cannot be updated",
        )
    machine_id = _alarm_machine_id(db, event)
    if payload.handling_person_id is not None:
        if machine_id is None or not _is_current_team_member(
            db, machine_id, payload.handling_person_id
        ):
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="Select a confirmed member of this Machine's current Team",
            )
    event.handling_person_id = payload.handling_person_id
    event.checklist_data = payload.checklist_data
    event.handling_description = (payload.description or "").strip() or None
    event.root_cause = (payload.root_cause or "").strip() or None
    db.commit()
    db.refresh(event)
    kpi = (
        db.get(KpiDefinition, event.kpi_definition_id)
        if event.kpi_definition_id is not None
        else None
    )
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
    kpi = (
        db.get(KpiDefinition, event.kpi_definition_id)
        if event.kpi_definition_id is not None
        else None
    )
    return _to_out(db, event, kpi)


@router.get("/alarms/{alarm_id}/chart", response_model=AlarmDetailChartOut)
def get_alarm_chart(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmDetailChartOut:
    event = _get_event_or_404(db, alarm_id)
    start = event.triggered_at - timedelta(minutes=5)
    end = (
        event.recovered_at + timedelta(minutes=5)
        if event.recovered_at is not None
        else datetime.now(tz=timezone.utc)
    )
    if event.kpi_definition_id is not None:
        kpi = db.get(KpiDefinition, event.kpi_definition_id)
        if kpi is None:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND, detail="Alarm KPI not found"
            )
        points = db.scalars(
            select(KpiDataPoint)
            .where(
                KpiDataPoint.kpi_definition_id == kpi.id,
                KpiDataPoint.timestamp >= start,
                KpiDataPoint.timestamp <= end,
            )
            .order_by(KpiDataPoint.timestamp)
        ).all()
        threshold = db.scalar(
            select(KpiAlarmThreshold).where(
                KpiAlarmThreshold.kpi_definition_id == kpi.id
            )
        )
        return AlarmDetailChartOut(
            start=start,
            end=end,
            source_type="kpi",
            series=[
                AlarmSeriesOut(
                    name=kpi.name,
                    unit=kpi.unit,
                    expected_interval_seconds=kpi.frequency_seconds,
                    points=[
                        AlarmSeriesPointOut(timestamp=point.timestamp, value=point.value)
                        for point in points
                    ],
                )
            ],
            warn_low=threshold.warn_low if threshold else None,
            warn_high=threshold.warn_high if threshold else None,
            crit_low=threshold.crit_low if threshold else None,
            crit_high=threshold.crit_high if threshold else None,
        )

    rule = db.get(EquipmentAlarmRule, event.equipment_alarm_rule_id)
    if rule is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Equipment alarm rule not found",
        )

    def sensor_series(sensor_id: int, name: str, unit: str, frequency: int):
        points = db.scalars(
            select(EquipmentSensorDataPoint)
            .where(
                EquipmentSensorDataPoint.equipment_sensor_id == sensor_id,
                EquipmentSensorDataPoint.timestamp >= start,
                EquipmentSensorDataPoint.timestamp <= end,
            )
            .order_by(EquipmentSensorDataPoint.timestamp)
        ).all()
        return AlarmSeriesOut(
            name=name,
            unit=unit,
            expected_interval_seconds=frequency,
            points=[
                AlarmSeriesPointOut(timestamp=point.timestamp, value=point.value)
                for point in points
            ],
        )

    primary = rule.primary_sensor
    series = [
        sensor_series(
            primary.id,
            primary.name,
            primary.unit or "",
            primary.frequency_seconds,
        )
    ]
    if rule.secondary_sensor is not None:
        secondary = rule.secondary_sensor
        series.append(
            sensor_series(
                secondary.id,
                secondary.name,
                secondary.unit or "",
                secondary.frequency_seconds,
            )
        )
        samples = db.scalars(
            select(EquipmentAlarmRuleSample)
            .where(
                EquipmentAlarmRuleSample.equipment_alarm_rule_id == rule.id,
                EquipmentAlarmRuleSample.timestamp >= start,
                EquipmentAlarmRuleSample.timestamp <= end,
            )
            .order_by(EquipmentAlarmRuleSample.timestamp)
        ).all()
        series.append(
            AlarmSeriesOut(
                name=f"|{primary.name} - {secondary.name}|",
                unit=primary.unit or "",
                expected_interval_seconds=primary.frequency_seconds,
                points=[
                    AlarmSeriesPointOut(timestamp=sample.timestamp, value=sample.value)
                    for sample in samples
                ],
            )
        )
    return AlarmDetailChartOut(
        start=start,
        end=end,
        source_type="equipment_sensor",
        series=series,
        warn_low=rule.warn_low,
        warn_high=rule.warn_high,
        crit_low=rule.crit_low,
        crit_high=rule.crit_high,
    )


@router.post("/alarms/{alarm_id}/close", response_model=AlarmEventOut)
def quick_close_alarm(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    """Acknowledge & close: a quick resolution without a written analysis."""
    event = _get_event_or_404(db, alarm_id)
    if event.whywhy_report_id is not None and event.status != "closed":
        report = db.get(WhyWhyReport, event.whywhy_report_id)
        if report is not None and report_status_display(report) != "completed":
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="The linked Why-Why report must be completed before this alarm can be closed.",
            )
    now = datetime.now(tz=timezone.utc)
    if event.status != "closed":
        if event.acknowledged_at is None:
            event.acknowledged_at = now
        event.status = "closed"
        event.resolution_type = "quick_close"
        event.closed_at = now
        db.commit()
        db.refresh(event)
    kpi = (
        db.get(KpiDefinition, event.kpi_definition_id)
        if event.kpi_definition_id is not None
        else None
    )
    return _to_out(db, event, kpi)


@router.post("/alarms/{alarm_id}/close-with-cause", response_model=AlarmEventOut)
def close_alarm_with_cause(
    alarm_id: int,
    payload: AlarmCloseWithCauseIn,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    event = _get_event_or_404(db, alarm_id)
    if event.recovered_at is None or event.status != "to_be_closed":
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="The alarm cannot close before its recovery condition is satisfied",
        )
    root_cause = (event.root_cause or "").strip()
    if not root_cause:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Save Root Cause before closing the alarm",
        )
    now = datetime.now(tz=timezone.utc)
    event.status = "closed"
    event.closure_cause = root_cause
    event.resolution_type = "quick_close"
    event.acknowledged_at = event.acknowledged_at or now
    event.closed_at = now
    db.commit()
    db.refresh(event)
    kpi = (
        db.get(KpiDefinition, event.kpi_definition_id)
        if event.kpi_definition_id is not None
        else None
    )
    return _to_out(db, event, kpi)


@router.delete("/alarms/{alarm_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_alarm(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Response:
    """Delete an alarm event outright (testing/cleanup). Cascades to its investigation
    and embedded why-why analysis; any linked standalone Why-Why report is kept."""
    event = _get_event_or_404(db, alarm_id)
    db.delete(event)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/investigations", response_model=list[InvestigationListItemOut])
def list_investigations(
    status_filter: str | None = Query(default=None, alias="status", pattern="^(draft|submitted)$"),
    limit: int = Query(default=100, ge=1, le=100),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[InvestigationListItemOut]:
    """Query the investigation reports generated from triggered alarms, newest first,
    each with its source alarm + KPI + location context."""
    q = (
        select(AlarmInvestigation, AlarmEvent, KpiDefinition)
        .join(AlarmEvent, AlarmInvestigation.alarm_event_id == AlarmEvent.id)
        .join(KpiDefinition, AlarmEvent.kpi_definition_id == KpiDefinition.id)
    )
    if status_filter is not None:
        q = q.where(AlarmInvestigation.status == status_filter)
    q = q.order_by(AlarmInvestigation.updated_at.desc()).limit(limit)
    rows = db.execute(q).all()

    items: list[InvestigationListItemOut] = []
    for inv, event, kpi in rows:
        loc = _resolve_location(db, kpi)
        items.append(
            InvestigationListItemOut(
                id=inv.id,
                alarm_event_id=inv.alarm_event_id,
                kpi_name=kpi.name,
                unit=kpi.unit,
                severity=event.severity,
                kind=event.kind,
                value=event.value,
                threshold_value=event.threshold_value,
                triggered_at=event.triggered_at,
                alarm_status=event.status,
                status=inv.status,
                submitted_at=inv.submitted_at,
                updated_at=inv.updated_at,
                responsible_person=inv.responsible_person,
                target_date=inv.target_date,
                problem_description=inv.problem_description,
                corrective_action=inv.corrective_action,
                plant_name=loc["plant_name"],
                mu_name=loc["mu_name"],
                hpt_name=loc["hpt_name"],
                machine_code=loc["machine_code"],
                machine_name=loc["machine_name"],
            )
        )
    return items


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


@router.post("/alarms/{alarm_id}/why-why-report", response_model=AlarmEventOut)
def start_why_why_report(
    alarm_id: int,
    payload: AlarmWhyWhyReportStart,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> AlarmEventOut:
    """Link a standalone Why-Why report to an alarm — either an existing report
    (`report_id`) or a fresh one created under a failure mode (`failure_mode_id`).

    The alarm moves to `acknowledged` (in progress) and is resolved as
    `whywhy_report`; it is **not** closed here. It auto-closes once the linked
    report is completed (approved with every countermeasure task verified). If the
    chosen report is already completed the alarm is closed immediately.
    """
    event = _get_event_or_404(db, alarm_id)
    if event.status == "closed":
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT, detail="This alarm is already closed."
        )
    if (payload.report_id is None) == (payload.failure_mode_id is None):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Provide exactly one of report_id or failure_mode_id.",
        )

    if payload.report_id is not None:
        report = db.get(WhyWhyReport, payload.report_id)
        if report is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Why-Why report not found")
    else:
        if db.get(WhyWhyFailureMode, payload.failure_mode_id) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Failure mode not found")
        report = create_report_for_failure_mode(
            db, payload.failure_mode_id, payload.title, current_user.id
        )
        # Pre-select the report's analysis machines from the alarm's owner (editable
        # later): a machine-level alarm → that machine; an HPT-level alarm → all
        # machines under that HPT. Also record the triggering alarm as free text.
        kpi = (
            db.get(KpiDefinition, event.kpi_definition_id)
            if event.kpi_definition_id is not None
            else None
        )
        if kpi is not None:
            allowed = {o["id"] for o in md_machine_options(db, report.failure_mode_id)}
            target_machine_ids: list[int] = []
            if kpi.owner_kind == "machine" and kpi.machine_id is not None:
                if kpi.machine_id in allowed:
                    target_machine_ids = [int(kpi.machine_id)]
            elif kpi.owner_kind == "hpt" and kpi.hpt_id is not None:
                target_machine_ids = [
                    int(m.id)
                    for m in db.scalars(
                        select(Machine).where(Machine.hpt_id == kpi.hpt_id, Machine.is_active.is_(True))
                    ).all()
                    if int(m.id) in allowed
                ]
            for mid in target_machine_ids:
                db.add(WhyWhyReportMachine(report_id=report.id, machine_id=mid))
            report.trigger_note = _alarm_trigger_note(db, event, kpi)

    now = datetime.now(tz=timezone.utc)
    event.whywhy_report_id = report.id
    event.resolution_type = "whywhy_report"
    if event.acknowledged_at is None:
        event.acknowledged_at = now
    if event.status == "open":
        event.status = "acknowledged"

    # Close right away if the (existing) report is already completed.
    close_alarms_for_report(db, report)

    db.commit()
    db.refresh(event)
    kpi = (
        db.get(KpiDefinition, event.kpi_definition_id)
        if event.kpi_definition_id is not None
        else None
    )
    return _to_out(db, event, kpi)


@router.delete("/alarms/{alarm_id}/why-why-report", response_model=AlarmEventOut)
def unlink_why_why_report(
    alarm_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEventOut:
    """Detach the standalone Why-Why report from an open/acknowledged alarm so a
    different report can be started. The report itself is kept."""
    event = _get_event_or_404(db, alarm_id)
    if event.status == "closed":
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT, detail="Cannot unlink a report from a closed alarm."
        )
    event.whywhy_report_id = None
    if event.resolution_type == "whywhy_report":
        event.resolution_type = None
    db.commit()
    db.refresh(event)
    kpi = (
        db.get(KpiDefinition, event.kpi_definition_id)
        if event.kpi_definition_id is not None
        else None
    )
    return _to_out(db, event, kpi)


def _parse_day(value: str | None) -> datetime | None:
    """Parse a stored 'YYYY-MM-DD' date string to a UTC datetime at noon."""
    if not value:
        return None
    try:
        d = datetime.strptime(value.strip()[:10], "%Y-%m-%d")
    except (TypeError, ValueError):
        return None
    return d.replace(hour=12, tzinfo=timezone.utc)


def _alarm_trigger_note(db: Session, event: AlarmEvent, kpi: KpiDefinition | None) -> str:
    """Human-readable note describing the alarm that triggered a Why-Why report."""
    parts = [f"Alarm #{event.id}"]
    if kpi is not None and kpi.name:
        parts.append(kpi.name)
    if event.severity:
        parts.append(str(event.severity))
    if event.last_value is not None:
        unit = f" {kpi.unit}" if kpi and kpi.unit else ""
        parts.append(f"value {event.last_value}{unit}")
    trig = event.triggered_at
    if trig is not None:
        t = trig if trig.tzinfo else trig.replace(tzinfo=timezone.utc)
        parts.append(t.strftime("%Y-%m-%d %H:%M UTC"))
    return " · ".join(parts)


def _kpi_hpt_id(db: Session, kpi: KpiDefinition) -> int | None:
    """The HPT a KPI belongs to: a machine KPI → its machine's HPT; an HPT KPI →
    itself; otherwise the KPI's own hpt_id when present."""
    if kpi.owner_kind == "machine" and kpi.machine_id is not None:
        machine = db.get(Machine, int(kpi.machine_id))
        return int(machine.hpt_id) if machine and machine.hpt_id else None
    if kpi.hpt_id is not None:
        return int(kpi.hpt_id)
    return None


@router.get("/analysis/kpi-countermeasures")
def kpi_countermeasure_analysis(
    kpi_id: int = Query(...),
    days: int = Query(default=30, ge=1, le=1825),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> dict:
    """KPI vs countermeasure effectiveness analysis.

    Returns the KPI's value series over the trailing ``days`` window plus every
    countermeasure whose Why-Why task is **explicitly associated** with this KPI
    (via `whywhy_task_kpis`), positioned on the timeline at the point the
    countermeasure was implemented (completion date → due date → the report's
    creation time). For a roll-up KPI, links on any descendant KPI are included.
    """
    kpi = db.get(KpiDefinition, kpi_id)
    if kpi is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI not found")

    now = datetime.now(tz=timezone.utc)
    start = now - timedelta(days=days)

    # KPI value series (stored points for inputs/automatic; computed for derived).
    # A value of 0 means "no production that day" and is excluded so it never
    # distorts the chart or the before/after countermeasure effectiveness.
    series: list[dict] = []
    if kpi.source_type == "computed":
        for (ts, value, _complete) in compute_series(db, kpi):
            t = ts if ts.tzinfo else ts.replace(tzinfo=timezone.utc)
            if t >= start and value != 0:
                series.append({"t": t.isoformat(), "v": value})
    else:
        pts = db.scalars(
            select(KpiDataPoint)
            .where(KpiDataPoint.kpi_definition_id == kpi_id, KpiDataPoint.timestamp >= start)
            .order_by(KpiDataPoint.timestamp)
        ).all()
        for p in pts:
            if p.value == 0:
                continue
            t = p.timestamp if p.timestamp.tzinfo else p.timestamp.replace(tzinfo=timezone.utc)
            series.append({"t": t.isoformat(), "v": p.value})

    def _value_near(ts: datetime) -> float | None:
        """Nearest series value to a timestamp, for placing a marker on the line."""
        best = None
        best_gap = None
        for s in series:
            st = datetime.fromisoformat(s["t"])
            gap = abs((st - ts).total_seconds())
            if best_gap is None or gap < best_gap:
                best_gap, best = gap, s["v"]
        return best

    cm_level_no = {
        int(x.id): int(x.level_no) for x in db.scalars(select(WhyWhyCountermeasureLevel)).all()
    }

    # For a roll-up / aggregation KPI, gather countermeasures across its whole
    # source subtree (all descendant KPIs), not just the roll-up instance itself.
    if kpi.source_type == "computed":
        target_kpi_ids = descendant_kpi_ids(db, kpi)
    else:
        target_kpi_ids = {kpi_id}

    # Countermeasures are surfaced purely by their explicit task ↔ KPI links
    # (whywhy_task_kpis): a task appears on a KPI's analysis when the user
    # associated that KPI with the countermeasure. No alarm / HPT auto-spread.
    task_ids = {
        int(r[0])
        for r in db.execute(
            select(WhyWhyTaskKpi.task_id).where(
                WhyWhyTaskKpi.kpi_definition_id.in_(tuple(target_kpi_ids))
            )
        ).all()
    }
    countermeasures: list[dict] = []
    seen_tasks: set[int] = set()
    for task_id in task_ids:
        task = db.get(WhyWhyTask, task_id)
        if task is None or task.id in seen_tasks:
            continue
        report = db.get(WhyWhyReport, task.report_id)
        if report is None:
            continue
        report_created = (
            report.created_at if report.created_at.tzinfo else report.created_at.replace(tzinfo=timezone.utc)
        )
        marker = _parse_day(task.completion_date) or _parse_day(task.due_date) or report_created
        if marker < start or marker > now:
            continue
        seen_tasks.add(task.id)
        node = db.get(WhyWhyNode, task.why_node_id) if task.why_node_id else None
        machine_ids = [int(m.machine_id) for m in task.machine_links]
        machine_labels: list[str] = []
        if machine_ids:
            for m in db.scalars(select(Machine).where(Machine.id.in_(tuple(machine_ids)))).all():
                machine_labels.append(m.name or m.machine_id)
        countermeasures.append(
            {
                "task_id": task.id,
                "report_id": report.id,
                "report_title": report.title,
                "trigger_note": report.trigger_note,
                "corrective_action": task.corrective_action,
                "root_cause": node.title if node else None,
                "countermeasure_type": task.countermeasure_type,
                "countermeasure_level_no": cm_level_no.get(int(task.countermeasure_level_id))
                if task.countermeasure_level_id
                else None,
                "responsible": task.responsible,
                "verifier": task.verifier,
                "due_date": task.due_date,
                "completion_date": task.completion_date,
                "verification_status": task.verification_status,
                "is_completed": task.is_completed,
                "marker_at": marker.isoformat(),
                "marker_value": _value_near(marker),
                "machine_labels": machine_labels,
            }
        )

    countermeasures.sort(key=lambda c: c["marker_at"])

    # Alarm threshold (yellow/red bands) to overlay on the chart.
    th = db.scalar(select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi_id))
    thresholds = None
    if th is not None and th.is_enabled:
        thresholds = {
            "warn_low": th.warn_low,
            "warn_high": th.warn_high,
            "crit_low": th.crit_low,
            "crit_high": th.crit_high,
        }

    return {
        "kpi": {
            "id": kpi.id,
            "name": kpi.name,
            "unit": kpi.unit,
            "value_type": kpi.value_type,
        },
        "days": days,
        "start": start.isoformat(),
        "end": now.isoformat(),
        "series": series,
        "countermeasures": countermeasures,
        "thresholds": thresholds,
    }
