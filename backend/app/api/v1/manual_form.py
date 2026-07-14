from __future__ import annotations

import calendar
from datetime import date as date_cls
from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.manual_form import FormCategory
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.simulator import DataBusinessArea, KpiAlarmThreshold, KpiDataPoint, KpiDefinition
from app.models.user import User
from app.schemas.manual_form import (
    FormAreaGridOut,
    FormAreaRow,
    FormCategoryCreate,
    FormCategoryOut,
    FormCategoryUpdate,
    FormEntryResult,
    FormEntrySubmit,
    FormInputGridOut,
    FormInputRow,
    FormWeeklyCol,
    FormWeeklyEntrySubmit,
    FormWeeklyGridOut,
    FormWeeklyRow,
    RowThreshold,
)
from app.services.kpi_metric import _instance_owner_id

router = APIRouter()



def _get_category_or_404(db: Session, category_id: int) -> FormCategory:
    cat = db.get(FormCategory, category_id)
    if cat is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Form category not found")
    return cat


def _category_out(cat: FormCategory) -> FormCategoryOut:
    # The flexible custom-form builder has been removed, so no forms reference
    # categories yet; form_count is reported as 0 until category-based forms exist.
    return FormCategoryOut(
        id=cat.id,
        name=cat.name,
        color=cat.color,
        display_order=cat.display_order,
        form_count=0,
    )


# ---- Categories ----


@router.get("/categories", response_model=list[FormCategoryOut])
def list_categories(
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[FormCategoryOut]:
    cats = db.execute(
        select(FormCategory).order_by(FormCategory.display_order, FormCategory.name)
    ).scalars().all()
    return [_category_out(c) for c in cats]


@router.post("/categories", response_model=FormCategoryOut, status_code=status.HTTP_201_CREATED)
def create_category(
    payload: FormCategoryCreate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> FormCategoryOut:
    name = payload.name.strip()
    exists = db.scalar(select(FormCategory).where(func.lower(FormCategory.name) == name.lower()))
    if exists is not None:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST, detail="A category with this name already exists"
        )
    cat = FormCategory(name=name, color=payload.color, display_order=payload.display_order)
    db.add(cat)
    db.commit()
    db.refresh(cat)
    return _category_out(cat)


@router.patch("/categories/{category_id}", response_model=FormCategoryOut)
def update_category(
    category_id: int,
    payload: FormCategoryUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> FormCategoryOut:
    cat = _get_category_or_404(db, category_id)
    if payload.name is not None:
        name = payload.name.strip()
        clash = db.scalar(
            select(FormCategory).where(
                func.lower(FormCategory.name) == name.lower(), FormCategory.id != category_id
            )
        )
        if clash is not None:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="A category with this name already exists",
            )
        cat.name = name
    if payload.color is not None:
        cat.color = payload.color
    if payload.display_order is not None:
        cat.display_order = payload.display_order
    db.commit()
    db.refresh(cat)
    return _category_out(cat)


@router.delete("/categories/{category_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_category(
    category_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> Response:
    cat = db.get(FormCategory, category_id)
    if cat is not None:
        db.delete(cat)
        db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


# ---- Built-in form entry grids ----
#
# Grids are scoped to Data Connection **manual input** data points by name
# (case-insensitive). A form (see frontend `manual-forms/builtins.ts`) is
# hard-coded to a data-point name; every manual input data point with that name
# becomes a row. No KPI-metric master data is involved.


def _node_label(db: Session, kind: str, node_id: int) -> str:
    if kind == "plant":
        n = db.get(Plant, node_id)
        return n.name if n else f"plant#{node_id}"
    if kind == "mu":
        n = db.get(ManufacturingUnit, node_id)
        return n.name if n else f"mu#{node_id}"
    if kind == "hpt":
        n = db.get(HighPerformanceTeam, node_id)
        return n.name if n else f"hpt#{node_id}"
    n = db.get(Machine, node_id)
    if n is None:
        return f"machine#{node_id}"
    return n.name or n.machine_id


def _form_input_instances(db: Session, name: str) -> list[KpiDefinition]:
    """Manual input data points with the given name, ordered by node label."""
    insts = list(
        db.scalars(
            select(KpiDefinition).where(
                func.lower(KpiDefinition.name) == name.strip().lower(),
                KpiDefinition.source_type == "manual",
                KpiDefinition.computation_kind == "input",
            )
        ).all()
    )
    insts.sort(key=lambda i: _node_label(db, i.owner_kind, _instance_owner_id(i)))
    return insts


def _grid_meta(insts: list[KpiDefinition]) -> tuple[str, str, str]:
    """(unit, value_type, base_level) inferred from the matched data points."""
    if not insts:
        return "", "decimal", "machine"
    first = insts[0]
    return first.unit, first.value_type, first.owner_kind


def _row_thresholds(db: Session, ids: list[int]) -> dict[int, RowThreshold]:
    """Enabled alarm limits per KPI id, so entry cells can be tinted by band.
    Rows with alarms disabled or no limits set are omitted."""
    if not ids:
        return {}
    rows = db.scalars(
        select(KpiAlarmThreshold).where(
            KpiAlarmThreshold.kpi_definition_id.in_(ids),
            KpiAlarmThreshold.is_enabled.is_(True),
        )
    ).all()
    out: dict[int, RowThreshold] = {}
    for t in rows:
        if t.warn_low is None and t.warn_high is None and t.crit_low is None and t.crit_high is None:
            continue
        out[t.kpi_definition_id] = RowThreshold(
            warn_low=t.warn_low,
            warn_high=t.warn_high,
            crit_low=t.crit_low,
            crit_high=t.crit_high,
        )
    return out


def _entry_timestamp(year: int, month: int, day: int) -> datetime:
    return datetime(year, month, day, 12, tzinfo=timezone.utc)


def _validate_manual_input(kpi: KpiDefinition | None, kpi_id: int) -> KpiDefinition:
    if kpi is None or kpi.source_type != "manual" or kpi.computation_kind != "input":
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"KPI {kpi_id} is not a manual input data point",
        )
    return kpi


@router.get("/input-grid", response_model=FormInputGridOut)
def input_grid(
    name: str = Query(..., min_length=1),
    year: int = Query(..., ge=2000, le=2100),
    month: int = Query(..., ge=1, le=12),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> FormInputGridOut:
    insts = _form_input_instances(db, name)
    ids = [i.id for i in insts]
    unit, value_type, base_level = _grid_meta(insts)

    start = datetime(year, month, 1, tzinfo=timezone.utc)
    days = calendar.monthrange(year, month)[1]
    end = start + timedelta(days=days)
    values: dict[int, dict[int, float]] = {i: {} for i in ids}
    if ids:
        points = db.execute(
            select(KpiDataPoint)
            .where(KpiDataPoint.kpi_definition_id.in_(ids))
            .where(KpiDataPoint.timestamp >= start)
            .where(KpiDataPoint.timestamp < end)
        ).scalars().all()
        for p in points:
            ts = p.timestamp.astimezone(timezone.utc)
            values.setdefault(p.kpi_definition_id, {})[ts.day] = p.value

    thresholds = _row_thresholds(db, ids)
    return FormInputGridOut(
        name=name,
        unit=unit,
        value_type=value_type,
        base_level=base_level,
        year=year,
        month=month,
        days_in_month=days,
        rows=[
            FormInputRow(
                kpi_definition_id=i.id,
                node_kind=i.owner_kind,
                node_label=_node_label(db, i.owner_kind, _instance_owner_id(i)),
                values=values.get(i.id, {}),
                threshold=thresholds.get(i.id),
            )
            for i in insts
        ],
    )


@router.post("/input-entries", response_model=FormEntryResult)
def submit_input_entries(
    payload: FormEntrySubmit,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> FormEntryResult:
    days_in_month = calendar.monthrange(payload.year, payload.month)[1]
    written = 0
    deleted = 0
    for item in payload.items:
        kpi = _validate_manual_input(db.get(KpiDefinition, item.kpi_definition_id), item.kpi_definition_id)
        if item.day > days_in_month:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Day {item.day} is out of range for {payload.year}-{payload.month:02d}",
            )
        ts = _entry_timestamp(payload.year, payload.month, item.day)
        existing = db.scalar(
            select(KpiDataPoint)
            .where(KpiDataPoint.kpi_definition_id == kpi.id)
            .where(KpiDataPoint.timestamp == ts)
        )
        if item.value is None:
            if existing is not None:
                db.delete(existing)
                deleted += 1
            continue
        value = round(item.value) if kpi.value_type == "integer" else item.value
        if existing is not None:
            existing.value = value
        else:
            db.add(KpiDataPoint(kpi_definition_id=kpi.id, timestamp=ts, value=value))
        written += 1

    db.commit()
    return FormEntryResult(written=written, deleted=deleted)


# ---- Weekly grid (current + trailing weeks, one column per ISO week) ----


def _week_monday(d: date_cls) -> date_cls:
    return d - timedelta(days=d.weekday())


def _week_timestamp(monday: date_cls) -> datetime:
    return datetime(monday.year, monday.month, monday.day, 12, tzinfo=timezone.utc)


@router.get("/weekly-grid", response_model=FormWeeklyGridOut)
def weekly_grid(
    name: str = Query(..., min_length=1),
    count: int = Query(13, ge=1, le=53),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> FormWeeklyGridOut:
    insts = _form_input_instances(db, name)
    ids = [i.id for i in insts]
    unit, value_type, base_level = _grid_meta(insts)

    cur_monday = _week_monday(datetime.now(timezone.utc).date())
    starts = [cur_monday - timedelta(weeks=count - 1 - i) for i in range(count)]
    start_set = {s.isoformat() for s in starts}

    values: dict[int, dict[str, float]] = {i: {} for i in ids}
    if ids:
        range_start = _week_timestamp(starts[0]) - timedelta(hours=12)
        range_end = _week_timestamp(starts[-1]) + timedelta(days=1)
        points = db.execute(
            select(KpiDataPoint)
            .where(KpiDataPoint.kpi_definition_id.in_(ids))
            .where(KpiDataPoint.timestamp >= range_start)
            .where(KpiDataPoint.timestamp < range_end)
        ).scalars().all()
        for p in points:
            monday = _week_monday(p.timestamp.astimezone(timezone.utc).date()).isoformat()
            if monday in start_set:
                values.setdefault(p.kpi_definition_id, {})[monday] = p.value

    thresholds = _row_thresholds(db, ids)
    return FormWeeklyGridOut(
        name=name,
        unit=unit,
        value_type=value_type,
        base_level=base_level,
        weeks=[
            FormWeeklyCol(
                week_start=s.isoformat(),
                iso_week=s.isocalendar()[1],
                label=f"CW{s.isocalendar()[1]}",
                month_label=(s + timedelta(days=3)).strftime("%b"),
                is_current=(s == cur_monday),
            )
            for s in starts
        ],
        rows=[
            FormWeeklyRow(
                kpi_definition_id=i.id,
                node_kind=i.owner_kind,
                node_label=_node_label(db, i.owner_kind, _instance_owner_id(i)),
                values=values.get(i.id, {}),
                threshold=thresholds.get(i.id),
            )
            for i in insts
        ],
    )


@router.post("/weekly-entries", response_model=FormEntryResult)
def submit_weekly_entries(
    payload: FormWeeklyEntrySubmit,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> FormEntryResult:
    written = 0
    deleted = 0
    for item in payload.items:
        kpi = _validate_manual_input(db.get(KpiDefinition, item.kpi_definition_id), item.kpi_definition_id)
        monday = _week_monday(date_cls.fromisoformat(item.week_start))
        ts = _week_timestamp(monday)
        existing = db.scalar(
            select(KpiDataPoint)
            .where(KpiDataPoint.kpi_definition_id == kpi.id)
            .where(KpiDataPoint.timestamp == ts)
        )
        if item.value is None:
            if existing is not None:
                db.delete(existing)
                deleted += 1
            continue
        value = round(item.value) if kpi.value_type == "integer" else item.value
        if existing is not None:
            existing.value = value
        else:
            db.add(KpiDataPoint(kpi_definition_id=kpi.id, timestamp=ts, value=value))
        written += 1

    db.commit()
    return FormEntryResult(written=written, deleted=deleted)


# ---- Business-area daily grid (many differently-named KPIs, one row each) ----


@router.get("/area-grid", response_model=FormAreaGridOut)
def area_grid(
    area_id: int = Query(..., ge=1),
    year: int = Query(..., ge=2000, le=2100),
    month: int = Query(..., ge=1, le=12),
    owner_kind: str | None = Query(None, description="Optional filter: only KPIs owned by this level (e.g. 'machine' or 'hpt')."),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> FormAreaGridOut:
    area = db.get(DataBusinessArea, area_id)
    if area is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Data business area not found")
    stmt = select(KpiDefinition).where(
        KpiDefinition.data_business_area_id == area_id,
        KpiDefinition.source_type == "manual",
        KpiDefinition.computation_kind == "input",
    )
    if owner_kind is not None:
        stmt = stmt.where(KpiDefinition.owner_kind == owner_kind)
    insts = list(db.scalars(stmt.order_by(KpiDefinition.id)).all())
    ids = [i.id for i in insts]

    start = datetime(year, month, 1, tzinfo=timezone.utc)
    days = calendar.monthrange(year, month)[1]
    end = start + timedelta(days=days)
    values: dict[int, dict[int, float]] = {i: {} for i in ids}
    if ids:
        points = db.execute(
            select(KpiDataPoint)
            .where(KpiDataPoint.kpi_definition_id.in_(ids))
            .where(KpiDataPoint.timestamp >= start)
            .where(KpiDataPoint.timestamp < end)
        ).scalars().all()
        for p in points:
            ts = p.timestamp.astimezone(timezone.utc)
            values.setdefault(p.kpi_definition_id, {})[ts.day] = p.value

    thresholds = _row_thresholds(db, ids)
    return FormAreaGridOut(
        area_id=area.id,
        area_name=area.name,
        year=year,
        month=month,
        days_in_month=days,
        rows=[
            FormAreaRow(
                kpi_definition_id=i.id,
                name=i.name,
                unit=i.unit,
                node_kind=i.owner_kind,
                node_label=_node_label(db, i.owner_kind, _instance_owner_id(i)),
                values=values.get(i.id, {}),
                threshold=thresholds.get(i.id),
            )
            for i in insts
        ],
    )
