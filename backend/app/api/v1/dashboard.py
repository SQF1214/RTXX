from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.dashboard import MachineDashboardWidget
from app.models.master_data import Machine
from app.models.simulator import KpiDefinition
from app.models.user import User
from app.schemas.dashboard import (
    MachineDashboardWidgetCreate,
    MachineDashboardWidgetDataOut,
    MachineDashboardWidgetOrderUpdate,
    MachineDashboardWidgetOut,
    MachineDashboardWidgetUpdate,
)
from app.services.dashboard import build_widget_data, parse_iso_datetime

router = APIRouter()


def _require_machine(db: Session, machine_id: int) -> Machine:
    machine = db.get(Machine, machine_id)
    if machine is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Machine not found")
    return machine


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
