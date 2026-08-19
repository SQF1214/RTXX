from __future__ import annotations

from datetime import date, datetime, timedelta, timezone
import re

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.dashboard import MachineDashboardWidget
from app.models.equipment_sensor import (
    EquipmentAlarmRule,
    EquipmentSensorDataPoint,
)
from app.models.machine_structure import (
    MachineEquipment,
    MachineFunctionLocation,
    MachineStructureAssignment,
)
from app.models.master_data import HighPerformanceTeam, Machine
from app.models.simulator import AlarmEvent, KpiAlarmThreshold, KpiDataPoint, KpiDefinition
from app.models.user import User
from app.schemas.dashboard import (
    MachineDashboardWidgetCreate,
    MachineDashboardWidgetDataOut,
    MachineDashboardWidgetOrderUpdate,
    MachineDashboardWidgetOut,
    MachineDashboardWidgetUpdate,
    MachineAlarmSummaryOut,
    MachineFunctionLocationAlarmSummaryOut,
    MachineFunctionLocationDashboardOut,
    FunctionLocationEquipmentStatusOut,
    FunctionLocationSensorAlarmOut,
    FunctionLocationSensorStatusOut,
    FunctionLocationStatusOut,
    Oee2HptCardsOut,
    Oee2HptSummaryOut,
    Oee2BarPoint,
    Oee2ProductionV2Out,
    Oee2ProductionV2Series,
    WidgetPeriodBarsOut,
    HptMachinePeriodBarsCardOut,
    HptMachinePeriodBarsOut,
    HptKpiHighlightsOut,
    KpiHighlight,
    Oee2MachineCard,
    Oee2Metric,
    Oee2NamedMetric,
    Oee2TrendPoint,
)
from app.services.dashboard import build_widget_data, parse_iso_datetime

router = APIRouter()


def _require_machine(db: Session, machine_id: int) -> Machine:
    machine = db.get(Machine, machine_id)
    if machine is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Machine not found")
    return machine


@router.get(
    "/machines/alarm-summaries",
    response_model=list[MachineAlarmSummaryOut],
)
def get_machine_alarm_summaries(
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[MachineAlarmSummaryOut]:
    rows = db.execute(
        select(
            MachineStructureAssignment.machine_id,
            MachineFunctionLocation.id,
            MachineEquipment.id,
            AlarmEvent.severity,
            AlarmEvent.status,
            func.count(AlarmEvent.id),
        )
        .join(
            EquipmentAlarmRule,
            AlarmEvent.equipment_alarm_rule_id == EquipmentAlarmRule.id,
        )
        .join(
            MachineEquipment,
            EquipmentAlarmRule.machine_equipment_id == MachineEquipment.id,
        )
        .join(
            MachineFunctionLocation,
            MachineEquipment.function_location_id == MachineFunctionLocation.id,
        )
        .join(
            MachineStructureAssignment,
            MachineFunctionLocation.assignment_id
            == MachineStructureAssignment.id,
        )
        .where(AlarmEvent.status != "closed")
        .group_by(
            MachineStructureAssignment.machine_id,
            MachineFunctionLocation.id,
            MachineEquipment.id,
            AlarmEvent.severity,
            AlarmEvent.status,
        )
    ).all()
    summaries: dict[int, MachineAlarmSummaryOut] = {}
    location_summaries: dict[
        tuple[int, int], MachineFunctionLocationAlarmSummaryOut
    ] = {}
    live_equipment_severities: dict[tuple[int, int, int], set[str]] = {}
    for (
        machine_id,
        function_location_id,
        equipment_id,
        severity,
        workflow_status,
        count,
    ) in rows:
        summary = summaries.setdefault(
            machine_id,
            MachineAlarmSummaryOut(machine_id=machine_id),
        )
        location_summary = location_summaries.setdefault(
            (machine_id, function_location_id),
            MachineFunctionLocationAlarmSummaryOut(
                function_location_id=function_location_id
            ),
        )
        if workflow_status in {"open", "acknowledged"}:
            live_equipment_severities.setdefault(
                (machine_id, function_location_id, equipment_id), set()
            ).add(severity)
            if severity == "critical":
                summary.critical_count += count
                location_summary.critical_count += count
            elif severity == "warning":
                summary.warning_count += count
                location_summary.warning_count += count
        if workflow_status == "open":
            summary.open_count += count
            location_summary.open_count += count
        elif workflow_status == "acknowledged":
            summary.in_progress_count += count
            location_summary.in_progress_count += count
        elif workflow_status == "to_be_closed":
            summary.to_be_closed_count += count
            location_summary.to_be_closed_count += count
    for (
        machine_id,
        function_location_id,
        _equipment_id,
    ), severities in live_equipment_severities.items():
        location_summary = location_summaries[(machine_id, function_location_id)]
        if "critical" in severities:
            location_summary.red_equipment_count += 1
        elif "warning" in severities:
            location_summary.yellow_equipment_count += 1
    for (machine_id, _function_location_id), location_summary in sorted(
        location_summaries.items()
    ):
        summaries[machine_id].function_locations.append(location_summary)
    return sorted(summaries.values(), key=lambda item: item.machine_id)


@router.get(
    "/machines/{machine_id}/function-locations",
    response_model=MachineFunctionLocationDashboardOut,
)
def get_machine_function_location_dashboard(
    machine_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> MachineFunctionLocationDashboardOut:
    machine = db.scalar(
        select(Machine)
        .where(Machine.id == machine_id)
        .options(
            selectinload(Machine.structure_assignment)
            .selectinload(MachineStructureAssignment.function_locations)
            .selectinload(MachineFunctionLocation.equipments)
            .selectinload(MachineEquipment.sensors)
        )
    )
    if machine is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, detail="Machine not found"
        )
    locations = (
        machine.structure_assignment.function_locations
        if machine.structure_assignment is not None
        else []
    )
    equipments = [
        equipment for location in locations for equipment in location.equipments
    ]
    sensors = [sensor for equipment in equipments for sensor in equipment.sensors]
    equipment_ids = [equipment.id for equipment in equipments]
    sensor_ids = [sensor.id for sensor in sensors]

    latest_points = {}
    if sensor_ids:
        points = db.scalars(
            select(EquipmentSensorDataPoint)
            .where(EquipmentSensorDataPoint.equipment_sensor_id.in_(sensor_ids))
            .order_by(
                EquipmentSensorDataPoint.equipment_sensor_id,
                EquipmentSensorDataPoint.timestamp.desc(),
            )
            .distinct(EquipmentSensorDataPoint.equipment_sensor_id)
        ).all()
        latest_points = {point.equipment_sensor_id: point for point in points}

    rules = (
        db.scalars(
            select(EquipmentAlarmRule).where(
                EquipmentAlarmRule.machine_equipment_id.in_(equipment_ids)
            )
        ).all()
        if equipment_ids
        else []
    )
    rules_by_id = {rule.id: rule for rule in rules}
    active_alarms = (
        db.scalars(
            select(AlarmEvent)
            .where(
                AlarmEvent.equipment_alarm_rule_id.in_(list(rules_by_id)),
                AlarmEvent.status != "closed",
            )
            .order_by(AlarmEvent.triggered_at.desc())
        ).all()
        if rules_by_id
        else []
    )
    alarms_by_equipment: dict[int, list[AlarmEvent]] = {}
    alarms_by_sensor: dict[int, list[AlarmEvent]] = {}
    for alarm in active_alarms:
        rule = rules_by_id.get(alarm.equipment_alarm_rule_id or -1)
        if rule is None:
            continue
        alarms_by_equipment.setdefault(rule.machine_equipment_id, []).append(alarm)
        for sensor_id in {rule.primary_sensor_id, rule.secondary_sensor_id}:
            if sensor_id is not None:
                alarms_by_sensor.setdefault(sensor_id, []).append(alarm)

    location_rows: list[FunctionLocationStatusOut] = []
    for location in locations:
        equipment_rows: list[FunctionLocationEquipmentStatusOut] = []
        for equipment in location.equipments:
            equipment_alarms = alarms_by_equipment.get(equipment.id, [])
            live_equipment_alarms = [
                alarm
                for alarm in equipment_alarms
                if alarm.status in {"open", "acknowledged"}
            ]
            sensor_rows: list[FunctionLocationSensorStatusOut] = []
            alarming_names: list[str] = []
            for sensor in equipment.sensors:
                sensor_alarms = alarms_by_sensor.get(sensor.id, [])
                live_sensor_alarms = [
                    alarm
                    for alarm in sensor_alarms
                    if alarm.status in {"open", "acknowledged"}
                ]
                selected_alarm = max(
                    live_sensor_alarms or sensor_alarms,
                    key=lambda event: (
                        event.severity == "critical",
                        event.triggered_at,
                    ),
                    default=None,
                )
                if live_sensor_alarms:
                    alarming_names.append(sensor.name)
                latest = latest_points.get(sensor.id)
                sensor_rows.append(
                    FunctionLocationSensorStatusOut(
                        id=sensor.id,
                        sensor_id=sensor.sensor_id,
                        name=sensor.name,
                        unit=sensor.unit,
                        latest_value=latest.value if latest is not None else None,
                        latest_timestamp=(
                            latest.timestamp if latest is not None else None
                        ),
                        alarm_count=len(live_sensor_alarms),
                        alarm_severity=(
                            selected_alarm.severity
                            if selected_alarm is not None
                            and selected_alarm.status
                            in {"open", "acknowledged"}
                            else None
                        ),
                        alarm_workflow_status=(
                            selected_alarm.status
                            if selected_alarm is not None
                            else None
                        ),
                        alarms=[
                            FunctionLocationSensorAlarmOut(
                                id=alarm.id,
                                rule_name=rules_by_id[
                                    alarm.equipment_alarm_rule_id
                                ].name,
                                severity=alarm.severity,
                                workflow_status=alarm.status,
                                kind=alarm.kind,
                                value=(
                                    alarm.last_value
                                    if alarm.last_value is not None
                                    else alarm.value
                                ),
                                threshold_value=alarm.threshold_value,
                                triggered_at=alarm.triggered_at,
                            )
                            for alarm in sensor_alarms
                            if alarm.equipment_alarm_rule_id in rules_by_id
                        ],
                    )
                )
            equipment_rows.append(
                FunctionLocationEquipmentStatusOut(
                    id=equipment.id,
                    name=equipment.name,
                    sensor_count=len(equipment.sensors),
                    alarm_count=len(live_equipment_alarms),
                    critical_count=sum(
                        alarm.severity == "critical"
                        for alarm in live_equipment_alarms
                    ),
                    warning_count=sum(
                        alarm.severity == "warning"
                        for alarm in live_equipment_alarms
                    ),
                    open_count=sum(
                        alarm.status == "open" for alarm in equipment_alarms
                    ),
                    in_progress_count=sum(
                        alarm.status == "acknowledged"
                        for alarm in equipment_alarms
                    ),
                    to_be_closed_count=sum(
                        alarm.status == "to_be_closed"
                        for alarm in equipment_alarms
                    ),
                    alarming_sensor_names=alarming_names,
                    sensors=sensor_rows,
                )
            )
        location_rows.append(
            FunctionLocationStatusOut(
                id=location.id,
                name=location.name,
                display_order=location.display_order,
                equipments=equipment_rows,
            )
        )
    return MachineFunctionLocationDashboardOut(
        machine_id=machine.id,
        machine_code=machine.machine_id,
        function_locations=location_rows,
    )


def _require_widget(db: Session, widget_id: int) -> MachineDashboardWidget:
    widget = db.execute(
        select(MachineDashboardWidget)
        .where(MachineDashboardWidget.id == widget_id)
        .options(selectinload(MachineDashboardWidget.kpi_definition))
    ).scalar_one_or_none()
    if widget is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Dashboard widget not found")
    return widget


def _require_machine_kpi(db: Session, machine_id: int, kpi_definition_id: int) -> KpiDefinition:
    kpi = db.execute(
        select(KpiDefinition)
        .where(KpiDefinition.id == kpi_definition_id)
        .where(KpiDefinition.machine_id == machine_id)
    ).scalar_one_or_none()
    if kpi is None:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Selected KPI does not belong to this machine",
        )
    return kpi


def _widget_out(widget: MachineDashboardWidget) -> MachineDashboardWidgetOut:
    return MachineDashboardWidgetOut(
        id=widget.id,
        machine_id=widget.machine_id,
        kpi_definition_id=widget.kpi_definition_id,
        title=widget.title,
        display_mode=widget.display_mode,
        chart_type=widget.chart_type,
        time_window_days=widget.time_window_days,
        date_offset=widget.date_offset,
        y_axis_mode=widget.y_axis_mode,
        grid_row=widget.grid_row,
        grid_column=widget.grid_column,
        grid_row_span=widget.grid_row_span,
        grid_column_span=widget.grid_column_span,
        order_index=widget.order_index,
        created_at=widget.created_at,
        updated_at=widget.updated_at,
        kpi=widget.kpi_definition,
    )


def _widget_grid_rect(widget: MachineDashboardWidget) -> tuple[int, int, int, int]:
    return widget.grid_row, widget.grid_column, widget.grid_row_span, widget.grid_column_span


def _rectangles_overlap(a: tuple[int, int, int, int], b: tuple[int, int, int, int]) -> bool:
    a_row, a_column, a_row_span, a_column_span = a
    b_row, b_column, b_row_span, b_column_span = b
    a_row_end = a_row + a_row_span - 1
    a_column_end = a_column + a_column_span - 1
    b_row_end = b_row + b_row_span - 1
    b_column_end = b_column + b_column_span - 1
    return not (a_row_end < b_row or b_row_end < a_row or a_column_end < b_column or b_column_end < a_column)


def _validate_widget_grid(
    db: Session,
    machine_id: int,
    candidate: MachineDashboardWidgetCreate,
    widget_id: int | None = None,
) -> None:
    candidate_rect = (candidate.grid_row, candidate.grid_column, candidate.grid_row_span, candidate.grid_column_span)
    for widget in _list_machine_widgets(db, machine_id):
        if widget_id is not None and widget.id == widget_id:
            continue
        if _rectangles_overlap(candidate_rect, _widget_grid_rect(widget)):
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail="Widget grid overlaps an existing widget",
            )


def _list_machine_widgets(db: Session, machine_id: int) -> list[MachineDashboardWidget]:
    return (
        db.execute(
            select(MachineDashboardWidget)
            .where(MachineDashboardWidget.machine_id == machine_id)
            .options(selectinload(MachineDashboardWidget.kpi_definition))
            .order_by(MachineDashboardWidget.order_index.asc(), MachineDashboardWidget.id.asc())
        )
        .scalars()
        .all()
    )


@router.get("/machines/{machine_id}/widgets", response_model=list[MachineDashboardWidgetOut])
def list_machine_widgets(
    machine_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[MachineDashboardWidgetOut]:
    _require_machine(db, machine_id)
    return [_widget_out(widget) for widget in _list_machine_widgets(db, machine_id)]


@router.post("/machines/{machine_id}/widgets", response_model=MachineDashboardWidgetOut, status_code=status.HTTP_201_CREATED)
def create_machine_widget(
    machine_id: int,
    payload: MachineDashboardWidgetCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineDashboardWidgetOut:
    _require_machine(db, machine_id)
    _require_machine_kpi(db, machine_id, payload.kpi_definition_id)
    next_order_index = (
        db.execute(
            select(func.coalesce(func.max(MachineDashboardWidget.order_index) + 1, 0)).where(
                MachineDashboardWidget.machine_id == machine_id
            )
        ).scalar_one()
    )
    widget = MachineDashboardWidget(
        machine_id=machine_id,
        kpi_definition_id=payload.kpi_definition_id,
        title=payload.title,
        display_mode=payload.display_mode,
        chart_type=payload.chart_type,
        time_window_days=payload.time_window_days,
        date_offset=payload.date_offset,
        y_axis_mode=payload.y_axis_mode,
        grid_row=payload.grid_row,
        grid_column=payload.grid_column,
        grid_row_span=payload.grid_row_span,
        grid_column_span=payload.grid_column_span,
        order_index=next_order_index,
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    _validate_widget_grid(db, machine_id, payload)
    db.add(widget)
    db.commit()
    return _widget_out(_require_widget(db, widget.id))


@router.put("/widgets/{widget_id}", response_model=MachineDashboardWidgetOut)
def update_machine_widget(
    widget_id: int,
    payload: MachineDashboardWidgetUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineDashboardWidgetOut:
    widget = _require_widget(db, widget_id)
    candidate = {
        "kpi_definition_id": payload.kpi_definition_id or widget.kpi_definition_id,
        "title": widget.title if payload.title is None else payload.title,
        "display_mode": payload.display_mode or widget.display_mode,
        "chart_type": payload.chart_type or widget.chart_type,
        "time_window_days": payload.time_window_days or widget.time_window_days,
        "date_offset": payload.date_offset if payload.date_offset is not None else widget.date_offset,
        "y_axis_mode": payload.y_axis_mode or widget.y_axis_mode,
        "grid_row": payload.grid_row or widget.grid_row,
        "grid_column": payload.grid_column or widget.grid_column,
        "grid_row_span": payload.grid_row_span or widget.grid_row_span,
        "grid_column_span": payload.grid_column_span or widget.grid_column_span,
    }
    validated = MachineDashboardWidgetCreate(**candidate)
    _require_machine_kpi(db, widget.machine_id, validated.kpi_definition_id)
    _validate_widget_grid(db, widget.machine_id, validated, widget_id=widget.id)

    widget.kpi_definition_id = validated.kpi_definition_id
    widget.title = validated.title
    widget.display_mode = validated.display_mode
    widget.chart_type = validated.chart_type
    widget.time_window_days = validated.time_window_days
    widget.date_offset = validated.date_offset
    widget.y_axis_mode = validated.y_axis_mode
    widget.grid_row = validated.grid_row
    widget.grid_column = validated.grid_column
    widget.grid_row_span = validated.grid_row_span
    widget.grid_column_span = validated.grid_column_span
    widget.updated_by_id = current_user.id
    db.commit()
    return _widget_out(_require_widget(db, widget_id))


@router.delete("/widgets/{widget_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_machine_widget(
    widget_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Response:
    widget = _require_widget(db, widget_id)
    db.delete(widget)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.put("/machines/{machine_id}/widgets/order", response_model=list[MachineDashboardWidgetOut])
def reorder_machine_widgets(
    machine_id: int,
    payload: MachineDashboardWidgetOrderUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[MachineDashboardWidgetOut]:
    _require_machine(db, machine_id)
    widgets = _list_machine_widgets(db, machine_id)
    existing_ids = [widget.id for widget in widgets]
    if set(existing_ids) != set(payload.widget_ids) or len(existing_ids) != len(payload.widget_ids):
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="widget_ids must match machine widgets")

    widget_map = {widget.id: widget for widget in widgets}
    for index, widget_id in enumerate(payload.widget_ids):
        widget = widget_map[widget_id]
        widget.order_index = index
        widget.updated_by_id = current_user.id

    db.commit()
    return [_widget_out(widget) for widget in _list_machine_widgets(db, machine_id)]


@router.get("/widgets/{widget_id}/data", response_model=MachineDashboardWidgetDataOut)
def get_machine_widget_data(
    widget_id: int,
    since: str = Query(..., description="ISO datetime filter (>=)"),
    until: str = Query(..., description="ISO datetime filter (<=)"),
    max_points: int = Query(default=48, ge=8, le=240),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> MachineDashboardWidgetDataOut:
    widget = _require_widget(db, widget_id)
    range_start = parse_iso_datetime(since)
    range_end = parse_iso_datetime(until)
    if range_start >= range_end:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="since must be before until")
    return build_widget_data(db, widget, range_start=range_start, range_end=range_end, max_points=max_points)


@router.get("/widgets/{widget_id}/period-bars", response_model=WidgetPeriodBarsOut)
def get_widget_period_bars(
    widget_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> WidgetPeriodBarsOut:
    """Single-KPI year / month / week / day bars (Plant OEE2 v2 style) for a widget."""
    widget = _require_widget(db, widget_id)
    kpi = widget.kpi_definition
    if kpi is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Widget KPI not found")

    built = _build_period_bar_series(db, kpi, kind_hint=_classify_oee2_kind(kpi.name) or "kpi")

    return WidgetPeriodBarsOut(
        widget_id=widget.id,
        kpi_definition_id=kpi.id,
        kpi_name=kpi.name,
        year=built["year"],
        unit=kpi.unit or "",
        ytd_avg=built["series"].ytd_avg,
        months=built["series"].months,
        weeks=built["series"].weeks,
        last5=built["series"].last5,
    )


def _build_period_bar_series(db: Session, kpi: KpiDefinition, kind_hint: str, label_hint: str | None = None) -> dict:
    now = datetime.now(timezone.utc)
    year = now.year
    today = now.date()
    jan1 = datetime(year, 1, 1, tzinfo=timezone.utc)
    first_of_month = date(today.year, today.month, 1)
    first_monday = first_of_month + timedelta(days=(7 - first_of_month.weekday()) % 7)
    month_abbr = ("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    rows = db.execute(
        select(KpiDataPoint.timestamp, KpiDataPoint.value)
        .where(KpiDataPoint.kpi_definition_id == kpi.id, KpiDataPoint.timestamp >= jan1)
        .order_by(KpiDataPoint.timestamp.asc())
    ).all()
    by_date: dict[date, float] = {}
    for ts, val in rows:
        if kpi.zero_handling == "exclude_zero" and val == 0:
            continue
        by_date[ts.astimezone(timezone.utc).date()] = float(val)

    th = db.scalar(select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi.id))

    def _avg(vals: list[float]) -> float | None:
        return round(sum(vals) / len(vals), 2) if vals else None

    months = [
        Oee2BarPoint(label=month_abbr[m - 1], value=_avg([v for d, v in by_date.items() if d.month == m]))
        for m in range(1, today.month + 1)
    ]
    weeks: list[Oee2BarPoint] = []
    ws = first_monday
    widx = 1
    while ws <= today:
        we = ws + timedelta(days=6)
        weeks.append(
            Oee2BarPoint(label=f"W{widx}", value=_avg([v for d, v in by_date.items() if ws <= d <= min(we, today)]))
        )
        ws = we + timedelta(days=1)
        widx += 1
    last5_dates = sorted(by_date.keys())[-5:]
    last5 = [
        Oee2BarPoint(label=f"{d.month}/{d.day}", value=by_date[d], status=_oee2_status(th, by_date[d]))
        for d in last5_dates
    ]
    latest_date = last5_dates[-1].isoformat() if last5_dates else None
    return {
        "year": year,
        "latest_date": latest_date,
        "series": Oee2ProductionV2Series(
            kind=kind_hint,
            label=label_hint or (kind_hint.upper() if kind_hint != "minor_stop" else "Minor Stop"),
            unit=kpi.unit or "",
            ytd_avg=_avg(list(by_date.values())),
            months=months,
            weeks=weeks,
            last5=last5,
        ),
    }


@router.get("/hpt/{hpt_id}/machine-period-bars", response_model=HptMachinePeriodBarsOut)
def get_hpt_machine_period_bars(
    hpt_id: int,
    kpi_kind: str = Query("oee2", pattern="^(oee2|ar|pr|qr|output|bd|minor_stop)$"),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> HptMachinePeriodBarsOut:
    hpt = db.get(HighPerformanceTeam, hpt_id)
    if hpt is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="HPT not found")

    machines = db.scalars(
        select(Machine).where(Machine.hpt_id == hpt_id).order_by(Machine.display_order, Machine.machine_id)
    ).all()
    machine_ids = [m.id for m in machines]
    if not machine_ids:
        return HptMachinePeriodBarsOut(hpt_id=hpt_id, year=datetime.now(timezone.utc).year, kpi_kind=kpi_kind, machines=[])

    kpis = db.scalars(
        select(KpiDefinition).where(
            KpiDefinition.machine_id.in_(machine_ids),
            KpiDefinition.owner_kind == "machine",
            KpiDefinition.source_type == "manual",
            KpiDefinition.computation_kind == "input",
        )
    ).all()
    by_machine: dict[int, dict[str, KpiDefinition]] = {mid: {} for mid in machine_ids}
    all_kpi_ids: list[int] = []
    for k in kpis:
        kind = _classify_oee2_kind(k.name)
        if kind is None or k.machine_id is None:
            continue
        by_machine[k.machine_id].setdefault(kind, k)
        all_kpi_ids.append(k.id)

    alarm_counts = _open_alarm_counts(db, all_kpi_ids)
    labels = {
        "oee2": "OEE2",
        "ar": "AR",
        "pr": "PR",
        "qr": "QR",
        "output": "Output",
        "bd": "B/D",
        "minor_stop": "Minor Stop",
    }
    year = datetime.now(timezone.utc).year
    cards: list[HptMachinePeriodBarsCardOut] = []
    for m in machines:
        km = by_machine.get(m.id, {})
        target = km.get(kpi_kind)
        built = _build_period_bar_series(db, target, kind_hint=kpi_kind, label_hint=labels[kpi_kind]) if target else None
        cards.append(
            HptMachinePeriodBarsCardOut(
                machine_id=m.id,
                machine_code=m.machine_id,
                name=m.name,
                latest_date=built["latest_date"] if built else None,
                open_alarms=sum(alarm_counts.get(k.id, 0) for k in km.values()),
                series=built["series"] if built else None,
            )
        )
        if built is not None:
            year = built["year"]
    return HptMachinePeriodBarsOut(hpt_id=hpt_id, year=year, kpi_kind=kpi_kind, machines=cards)


# ---- MIXING HPT OEE2 machine cards (real OEE2 Database data) ----

def _classify_oee2_kind(name: str) -> str | None:
    """Classify machine OEE2-family KPI names into canonical kinds.

    Historically this relied on a narrow startswith() list (e.g. "Output Mixer").
    Real projects often use variants like "Mixing Output", "Output", "B/D", etc.
    We therefore classify by normalized keywords/aliases to avoid missing metrics.
    """
    raw = name.strip()
    if not raw:
        return None

    lower = raw.lower()
    compact = re.sub(r"[^a-z0-9\u4e00-\u9fff]+", "", lower)

    # More specific kinds first.
    if "minorstop" in compact or "小停" in raw:
        return "minor_stop"
    if "breakdown" in compact or "bd" in compact or "停机" in raw:
        return "bd"
    if "output" in compact or "产量" in raw:
        return "output"
    if "oee2" in compact:
        return "oee2"

    if re.search(r"(^|[^a-z])ar([^a-z]|$)", lower) or "availabilityrate" in compact or "可利用率" in raw:
        return "ar"
    if re.search(r"(^|[^a-z])pr([^a-z]|$)", lower) or "performancerate" in compact or "表现率" in raw:
        return "pr"
    if re.search(r"(^|[^a-z])qr([^a-z]|$)", lower) or "qualityrate" in compact or "质量率" in raw:
        return "qr"

    return None


def _oee2_status(th: KpiAlarmThreshold | None, value: float | None) -> str:
    # A value of 0 means "no production"; it never triggers a status.
    if th is None or not th.is_enabled or value is None or value == 0:
        return "none"
    if (th.crit_low is not None and value < th.crit_low) or (th.crit_high is not None and value > th.crit_high):
        return "crit"
    if (th.warn_low is not None and value < th.warn_low) or (th.warn_high is not None and value > th.warn_high):
        return "warn"
    return "ok"


def _oee2_higher_better(th: KpiAlarmThreshold | None) -> bool | None:
    if th is None:
        return None
    if th.warn_low is not None or th.crit_low is not None:
        return True
    if th.warn_high is not None or th.crit_high is not None:
        return False
    return None


def _build_oee2_metric(
    kpi: KpiDefinition | None,
    series: dict[int, list[tuple[str, float]]],
    thresholds: dict[int, KpiAlarmThreshold],
) -> Oee2Metric | None:
    """Build an Oee2Metric from a KPI's daily series + alarm threshold: latest
    non-zero value, red/yellow/green status, the trend vs the window's non-zero
    average, and the daily series. Shared by the machine-card and HPT-summary
    endpoints."""
    if kpi is None:
        return None
    pts = series.get(kpi.id, [])
    nonzero = [v for (_d, v) in pts if v != 0]
    latest = nonzero[-1] if nonzero else None
    # Baseline for the trend = the average of the last 7 valid (non-zero) data points.
    last7 = nonzero[-7:]
    avg = round(sum(last7) / len(last7), 4) if last7 else None
    th = thresholds.get(kpi.id)
    hb = _oee2_higher_better(th)
    warn_limit = crit_limit = None
    if th is not None:
        if hb:
            warn_limit, crit_limit = th.warn_low, th.crit_low
        else:
            warn_limit, crit_limit = th.warn_high, th.crit_high

    trend_delta: float | None = None
    trend_dir = "flat"
    improving: bool | None = None
    if latest is not None and avg is not None:
        trend_delta = round(latest - avg, 4)
        eps = 0.05
        if trend_delta > eps:
            trend_dir = "up"
        elif trend_delta < -eps:
            trend_dir = "down"
        if hb is not None and trend_dir != "flat":
            improving = (trend_dir == "up") if hb else (trend_dir == "down")

    return Oee2Metric(
        value=latest,
        unit=kpi.unit,
        status=_oee2_status(th, latest),
        warn_limit=warn_limit,
        crit_limit=crit_limit,
        higher_better=hb,
        trend_delta=trend_delta,
        trend_dir=trend_dir,
        improving=improving,
        trend_from=avg,
        trend=[Oee2TrendPoint(date=d, value=v) for (d, v) in pts],
    )


def _load_oee2_series(
    db: Session, kpi_ids: list[int], days: int
) -> tuple[dict[int, list[tuple[str, float]]], dict[int, KpiAlarmThreshold]]:
    """Load the per-KPI daily (date, value) series over the window plus the alarm
    thresholds, for the given KPI definition ids."""
    since = datetime.now(timezone.utc) - timedelta(days=days)
    series: dict[int, list[tuple[str, float]]] = {kid: [] for kid in kpi_ids}
    thresholds: dict[int, KpiAlarmThreshold] = {}
    if kpi_ids:
        rows = db.execute(
            select(KpiDataPoint.kpi_definition_id, KpiDataPoint.timestamp, KpiDataPoint.value)
            .where(KpiDataPoint.kpi_definition_id.in_(kpi_ids))
            .where(KpiDataPoint.timestamp >= since)
            .order_by(KpiDataPoint.timestamp.asc())
        ).all()
        for kid, ts, val in rows:
            series[kid].append((ts.astimezone(timezone.utc).date().isoformat(), val))
        for th in db.scalars(
            select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id.in_(kpi_ids))
        ).all():
            thresholds[th.kpi_definition_id] = th
    return series, thresholds


def _latest_nonzero_date(
    kpis: list[KpiDefinition], series: dict[int, list[tuple[str, float]]]
) -> str | None:
    latest_date: str | None = None
    for kpi in kpis:
        for d, v in series.get(kpi.id, []):
            if v != 0 and (latest_date is None or d > latest_date):
                latest_date = d
    return latest_date


def _open_alarm_counts(db: Session, kpi_ids: list[int]) -> dict[int, int]:
    """Per-KPI count of unclosed close-loop alarms (status != 'closed') — i.e. the
    alarms whose close-loop process has not been completed yet."""
    if not kpi_ids:
        return {}
    rows = db.execute(
        select(AlarmEvent.kpi_definition_id, func.count())
        .where(AlarmEvent.kpi_definition_id.in_(kpi_ids))
        .where(AlarmEvent.status != "closed")
        .group_by(AlarmEvent.kpi_definition_id)
    ).all()
    return {kid: count for kid, count in rows}


@router.get("/hpt/{hpt_id}/oee2-machines", response_model=Oee2HptCardsOut)
def get_hpt_oee2_machine_cards(
    hpt_id: int,
    days: int = Query(default=7, ge=3, le=180),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Oee2HptCardsOut:
    """Per-machine OEE2 cards for an HPT, sourced from the manual OEE2 data points
    (AR / PR / QR / OEE2 / Output) on each machine. Per metric: latest single
    value, a red/yellow/green status vs its alarm threshold, a trend over the
    window, and the daily series."""
    hpt = db.get(HighPerformanceTeam, hpt_id)
    if hpt is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="HPT not found")

    machines = db.scalars(
        select(Machine).where(Machine.hpt_id == hpt_id).order_by(Machine.display_order, Machine.machine_id)
    ).all()
    machine_ids = [m.id for m in machines]
    if not machine_ids:
        return Oee2HptCardsOut(hpt_id=hpt_id, days=days, machines=[])

    kpis = db.scalars(
        select(KpiDefinition).where(
            KpiDefinition.machine_id.in_(machine_ids),
            KpiDefinition.owner_kind == "machine",
            KpiDefinition.source_type == "manual",
            KpiDefinition.computation_kind == "input",
        )
    ).all()
    # machine_id -> {kind: KpiDefinition}
    by_machine: dict[int, dict[str, KpiDefinition]] = {mid: {} for mid in machine_ids}
    kpi_ids: list[int] = []
    for k in kpis:
        kind = _classify_oee2_kind(k.name)
        if kind is None or k.machine_id is None:
            continue
        by_machine[k.machine_id].setdefault(kind, k)
        kpi_ids.append(k.id)

    since = datetime.now(timezone.utc) - timedelta(days=days)
    # kpi_id -> sorted [(date, value)]
    series: dict[int, list[tuple[str, float]]] = {kid: [] for kid in kpi_ids}
    if kpi_ids:
        rows = db.execute(
            select(KpiDataPoint.kpi_definition_id, KpiDataPoint.timestamp, KpiDataPoint.value)
            .where(KpiDataPoint.kpi_definition_id.in_(kpi_ids))
            .where(KpiDataPoint.timestamp >= since)
            .order_by(KpiDataPoint.timestamp.asc())
        ).all()
        for kid, ts, val in rows:
            series[kid].append((ts.astimezone(timezone.utc).date().isoformat(), val))

    thresholds: dict[int, KpiAlarmThreshold] = {}
    if kpi_ids:
        for th in db.scalars(
            select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id.in_(kpi_ids))
        ).all():
            thresholds[th.kpi_definition_id] = th

    def _metric(kpi: KpiDefinition | None) -> Oee2Metric | None:
        return _build_oee2_metric(kpi, series, thresholds)

    alarm_counts = _open_alarm_counts(db, kpi_ids)

    cards: list[Oee2MachineCard] = []
    for m in machines:
        km = by_machine.get(m.id, {})
        oee2_metric = _metric(km.get("oee2"))
        # Most recent non-zero data date across this machine's metrics.
        latest_date = _latest_nonzero_date(list(km.values()), series)
        open_alarms = sum(alarm_counts.get(k.id, 0) for k in km.values())
        cards.append(
            Oee2MachineCard(
                machine_id=m.id,
                machine_code=m.machine_id,
                name=m.name,
                latest_date=latest_date,
                open_alarms=open_alarms,
                ar=_metric(km.get("ar")),
                pr=_metric(km.get("pr")),
                qr=_metric(km.get("qr")),
                oee2=oee2_metric,
                output=_metric(km.get("output")),
                bd=_metric(km.get("bd")),
                minor_stop=_metric(km.get("minor_stop")),
                oee2_status=oee2_metric.status if oee2_metric else "none",
            )
        )

    return Oee2HptCardsOut(hpt_id=hpt_id, days=days, machines=cards)


_HPT_OEE2_KINDS: tuple[tuple[str, tuple[str, ...]], ...] = (
    ("ar", ("Availability Rate", "可利用率")),
    ("pr", ("Performance Rate", "表现率")),
    ("qr", ("Quality Rate", "质量率")),
)


def _classify_hpt_oee2_kind(name: str) -> str | None:
    n = name.strip()
    if n.upper().startswith("OEE2"):
        return "oee2"
    for kind, needles in _HPT_OEE2_KINDS:
        if any(needle in n for needle in needles):
            return kind
    return None


# "Lower is better" KPIs that carry no alarm threshold (so their direction can't
# be inferred from thresholds): losses, high temperature, back-pressure, etc.
_LOWER_BETTER_NAME_HINTS: tuple[str, ...] = ("损失", "高温", "回头胶", "loss", "temp", "remill")


def _looks_lower_better(name: str) -> bool:
    n = name.lower()
    return any(hint in n for hint in _LOWER_BETTER_NAME_HINTS)


@router.get("/hpt/{hpt_id}/oee2-summary", response_model=Oee2HptSummaryOut)
def get_hpt_oee2_summary(
    hpt_id: int,
    days: int = Query(default=7, ge=3, le=180),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Oee2HptSummaryOut:
    """HPT-level OEE2 / AR / PR / QR summary, sourced directly from the HPT's own
    manual KPIs (owner_kind='hpt') — not rolled up from the machines. Per metric:
    latest value, status vs its alarm threshold, the 7-day trend, and the daily
    series (for the OEE2 / AR / PR / QR trend chart)."""
    hpt = db.get(HighPerformanceTeam, hpt_id)
    if hpt is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="HPT not found")

    kpis = db.scalars(
        select(KpiDefinition).where(
            KpiDefinition.hpt_id == hpt_id,
            KpiDefinition.owner_kind == "hpt",
            KpiDefinition.source_type == "manual",
            KpiDefinition.computation_kind == "input",
        ).order_by(KpiDefinition.id)
    ).all()
    by_kind: dict[str, KpiDefinition] = {}
    other_kpis: list[KpiDefinition] = []
    kpi_ids: list[int] = []
    for k in kpis:
        kpi_ids.append(k.id)
        kind = _classify_hpt_oee2_kind(k.name)
        if kind is not None and kind not in by_kind:
            by_kind[kind] = k
        else:
            other_kpis.append(k)

    series, thresholds = _load_oee2_series(db, kpi_ids, days)
    oee2_metric = _build_oee2_metric(by_kind.get("oee2"), series, thresholds)

    others: list[Oee2NamedMetric] = []
    for k in other_kpis:
        metric = _build_oee2_metric(k, series, thresholds)
        if metric is None:
            continue
        # For lower-is-better KPIs without an alarm threshold, infer the direction
        # by name so the trend is colored correctly (falling = good = green).
        if metric.higher_better is None and _looks_lower_better(k.name):
            metric.higher_better = False
            if metric.trend_dir in ("up", "down"):
                metric.improving = metric.trend_dir == "down"
        others.append(Oee2NamedMetric(name=k.name.strip(), metric=metric))

    # Unclosed alarms across the HPT's machines' KPIs (for the MU box's 2nd badge).
    machine_ids = list(db.scalars(select(Machine.id).where(Machine.hpt_id == hpt_id)).all())
    machine_open = 0
    if machine_ids:
        machine_kpi_ids = list(
            db.scalars(
                select(KpiDefinition.id).where(
                    KpiDefinition.machine_id.in_(machine_ids),
                    KpiDefinition.owner_kind == "machine",
                    KpiDefinition.source_type == "manual",
                    KpiDefinition.computation_kind == "input",
                )
            ).all()
        )
        machine_open = sum(_open_alarm_counts(db, machine_kpi_ids).values())

    return Oee2HptSummaryOut(
        hpt_id=hpt_id,
        days=days,
        latest_date=_latest_nonzero_date(list(by_kind.values()), series),
        open_alarms=sum(_open_alarm_counts(db, kpi_ids).values()),
        machine_open_alarms=machine_open,
        oee2=oee2_metric,
        ar=_build_oee2_metric(by_kind.get("ar"), series, thresholds),
        pr=_build_oee2_metric(by_kind.get("pr"), series, thresholds),
        qr=_build_oee2_metric(by_kind.get("qr"), series, thresholds),
        oee2_status=oee2_metric.status if oee2_metric else "none",
        others=others,
    )


@router.get("/hpt/{hpt_id}/oee2-production-v2", response_model=Oee2ProductionV2Out)
def get_hpt_oee2_production_v2(
    hpt_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Oee2ProductionV2Out:
    """OEE2 / AR / PR / QR bar-chart data for the Production View v2 MIXING box.

    Per metric, bars left → right: YTD avg · each month's avg (Jan … current
    month) · this month's weekly avgs (W1 = the week of the month's first Monday,
    then W2 … up to today, Monday-based) · the last 5 days' daily values. Averages
    exclude zero-value days (0 = no production)."""
    hpt = db.get(HighPerformanceTeam, hpt_id)
    if hpt is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="HPT not found")

    kpis = db.scalars(
        select(KpiDefinition).where(
            KpiDefinition.hpt_id == hpt_id,
            KpiDefinition.owner_kind == "hpt",
            KpiDefinition.source_type == "manual",
            KpiDefinition.computation_kind == "input",
        ).order_by(KpiDefinition.id)
    ).all()
    by_kind: dict[str, KpiDefinition] = {}
    for k in kpis:
        kind = _classify_hpt_oee2_kind(k.name)
        if kind in ("oee2", "ar", "pr", "qr") and kind not in by_kind:
            by_kind[kind] = k

    now = datetime.now(timezone.utc)
    year = now.year
    today = now.date()
    month_abbr = ("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    jan1 = datetime(year, 1, 1, tzinfo=timezone.utc)
    first_of_month = date(today.year, today.month, 1)
    first_monday = first_of_month + timedelta(days=(7 - first_of_month.weekday()) % 7)

    def _avg(vals: list[float]) -> float | None:
        return round(sum(vals) / len(vals), 2) if vals else None

    def _series_for(kpi: KpiDefinition) -> Oee2ProductionV2Series:
        by_date: dict[date, float] = {}
        rows = db.execute(
            select(KpiDataPoint.timestamp, KpiDataPoint.value)
            .where(KpiDataPoint.kpi_definition_id == kpi.id, KpiDataPoint.timestamp >= jan1)
            .order_by(KpiDataPoint.timestamp.asc())
        ).all()
        for ts, val in rows:
            if val == 0:
                continue
            by_date[ts.astimezone(timezone.utc).date()] = val

        th = db.scalar(select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi.id))

        months = [
            Oee2BarPoint(label=month_abbr[m - 1], value=_avg([v for d, v in by_date.items() if d.month == m]))
            for m in range(1, today.month + 1)
        ]
        weeks: list[Oee2BarPoint] = []
        ws = first_monday
        widx = 1
        while ws <= today:
            we = ws + timedelta(days=6)
            weeks.append(
                Oee2BarPoint(label=f"W{widx}", value=_avg([v for d, v in by_date.items() if ws <= d <= min(we, today)]))
            )
            ws = we + timedelta(days=1)
            widx += 1
        last5_dates = sorted(by_date.keys())[-5:]
        last5 = [
            Oee2BarPoint(
                label=f"{d.month}/{d.day}",
                value=by_date[d],
                status=_oee2_status(th, by_date[d]),
            )
            for d in last5_dates
        ]
        return Oee2ProductionV2Series(
            kind="",  # set by caller
            label="",
            unit=kpi.unit or "%",
            ytd_avg=_avg(list(by_date.values())),
            months=months,
            weeks=weeks,
            last5=last5,
        )

    labels = {"oee2": "OEE2", "ar": "AR", "pr": "PR", "qr": "QR"}
    metrics: list[Oee2ProductionV2Series] = []
    for kind in ("oee2", "ar", "pr", "qr"):
        kpi = by_kind.get(kind)
        if kpi is None:
            continue
        s = _series_for(kpi)
        s.kind = kind
        s.label = labels[kind]
        metrics.append(s)

    return Oee2ProductionV2Out(hpt_id=hpt_id, year=year, metrics=metrics)


# --- Plant-level MEC box KPI highlights (7-day avg + 30-day slope) -------------

# The four KPIs shown in the MEC box, in display order, with their direction.
_HIGHLIGHT_ORDER: tuple[str, ...] = ("oee2", "schedule", "bd", "minor_stop")
_HIGHLIGHT_HIGHER_BETTER: dict[str, bool] = {
    "oee2": True,
    "schedule": True,
    "bd": False,
    "minor_stop": False,
}
# |relative slope| (fraction of the 30-day mean per day) below this is "flat".
_HIGHLIGHT_FLAT_EPS = 0.002  # 0.2% of the mean per day


def _classify_highlight_kind(name: str) -> str | None:
    n = name.strip().lower()
    if n.startswith("oee2"):
        return "oee2"
    if "schedule rate" in n or "计划率" in n:
        return "schedule"
    if n.startswith("b/d"):
        return "bd"
    if "minor stop" in n:
        return "minor_stop"
    return None


def _linreg_slope(points: list[tuple[str, float]]) -> float | None:
    """Least-squares slope (value per day) over (ISO-date, value) points."""
    if len(points) < 2:
        return None
    xs = [datetime.fromisoformat(d).toordinal() for d, _ in points]
    ys = [v for _, v in points]
    n = len(xs)
    mx = sum(xs) / n
    my = sum(ys) / n
    den = sum((x - mx) ** 2 for x in xs)
    if den == 0:
        return None
    num = sum((x - mx) * (y - my) for x, y in zip(xs, ys))
    return num / den


def _trend_direction(
    points: list[tuple[str, float]], higher_better: bool
) -> tuple[str, float | None]:
    """Classify the trend over `points` (non-zero) as improving / worsening / flat,
    plus the raw slope. Flat when |slope / mean| < _HIGHLIGHT_FLAT_EPS per day."""
    slope = _linreg_slope(points)
    mean = (sum(v for _, v in points) / len(points)) if points else None
    if slope is None or not mean:
        return "flat", slope
    rel = slope / mean
    if abs(rel) < _HIGHLIGHT_FLAT_EPS:
        return "flat", slope
    if (higher_better and slope > 0) or (not higher_better and slope < 0):
        return "improving", slope
    return "worsening", slope


@router.get("/hpt/{hpt_id}/kpi-highlights", response_model=HptKpiHighlightsOut)
def get_hpt_kpi_highlights(
    hpt_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> HptKpiHighlightsOut:
    """Highlight stats for the Plant-level MEC box: for OEE2 / Schedule Rate / B/D /
    Minor Stop on the HPT, today's HPT value (+ alarm status), the 7-day daily
    average, and the 7-day + 30-day linear-regression trend directions. Zero values
    ("no production") are excluded from every average / slope."""
    hpt = db.get(HighPerformanceTeam, hpt_id)
    if hpt is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="HPT not found")

    kpis = db.scalars(
        select(KpiDefinition).where(
            KpiDefinition.hpt_id == hpt_id,
            KpiDefinition.owner_kind == "hpt",
            KpiDefinition.source_type == "manual",
            KpiDefinition.computation_kind == "input",
        )
    ).all()
    by_kind: dict[str, KpiDefinition] = {}
    for k in kpis:
        kind = _classify_highlight_kind(k.name)
        if kind is not None and kind not in by_kind:
            by_kind[kind] = k

    kpi_ids = [k.id for k in by_kind.values()]
    series, thresholds = _load_oee2_series(db, kpi_ids, 30)

    # Latest OEE2 (non-zero) data date — used as the "as of" date on the box.
    oee2_kpi = by_kind.get("oee2")
    latest_date: str | None = None
    if oee2_kpi is not None:
        nz = [d for (d, v) in series.get(oee2_kpi.id, []) if v != 0]
        latest_date = max(nz) if nz else None
    if latest_date is None:
        all_nz = [d for kid in kpi_ids for (d, v) in series.get(kid, []) if v != 0]
        latest_date = max(all_nz) if all_nz else None

    highlights: list[KpiHighlight] = []
    for kind in _HIGHLIGHT_ORDER:
        k = by_kind.get(kind)
        if k is None:
            continue
        hb = _HIGHLIGHT_HIGHER_BETTER[kind]
        # Zeros ("no production") never participate in the value/average/slope.
        pts30 = [(d, v) for (d, v) in series.get(k.id, []) if v != 0]
        # "Last 7 valid data" = the 7 most recent non-zero points (not a 7-day window).
        last7 = pts30[-7:]
        today = pts30[-1][1] if pts30 else None
        avg7_vals = [v for (_d, v) in last7]
        avg7 = round(sum(avg7_vals) / len(avg7_vals), 4) if avg7_vals else None
        trend_7d, slope_7d = _trend_direction(last7, hb)
        trend_30d, slope_30d = _trend_direction(pts30, hb)
        highlights.append(
            KpiHighlight(
                key=kind,
                name=k.name.strip(),
                unit=k.unit,
                today=today,
                today_status=_oee2_status(thresholds.get(k.id), today),
                avg_7d=avg7,
                trend_7d=trend_7d,
                trend_7d_slope=round(slope_7d, 6) if slope_7d is not None else None,
                trend_30d=trend_30d,
                trend_30d_slope=round(slope_30d, 6) if slope_30d is not None else None,
                higher_better=hb,
            )
        )

    return HptKpiHighlightsOut(
        hpt_id=hpt_id,
        days_avg=7,
        days_trend_short=7,
        days_trend_long=30,
        flat_eps=_HIGHLIGHT_FLAT_EPS,
        latest_date=latest_date,
        open_alarms=sum(_open_alarm_counts(db, [k.id for k in kpis]).values()),
        highlights=highlights,
    )

