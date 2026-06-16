from __future__ import annotations

from datetime import datetime, timezone
from typing import Any, Type

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import delete as sa_delete
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.kpi import (
    HptKpiDailyValue,
    HptKpiRecord,
    MuHptKpiDailyValue,
    MuHptKpiRecord,
    MuKpiDailyValue,
    MuKpiRecord,
    PlantKpiDailyValue,
    PlantKpiRecord,
)
from app.models.master_data import HighPerformanceTeam, ManufacturingUnit, Plant
from app.models.user import User
from app.schemas.kpi import (
    HptKpiCategory,
    HptKpiRecordCreate,
    HptKpiRecordList,
    HptKpiRecordOut,
    HptKpiRecordUpdate,
    KpiDailyValueBulkUpsert,
    KpiDailyValueList,
    KpiDailyValueOut,
    MuHptKpiCategory,
    MuHptKpiRecordCreate,
    MuHptKpiRecordList,
    MuHptKpiRecordOut,
    MuHptKpiRecordUpdate,
    MuKpiCategory,
    MuKpiRecordCreate,
    MuKpiRecordList,
    MuKpiRecordOut,
    MuKpiRecordUpdate,
    PlantKpiCategory,
    PlantKpiRecordCreate,
    PlantKpiRecordList,
    PlantKpiRecordOut,
    PlantKpiRecordUpdate,
)
from app.services.kpi_templates import MU_DOR_TEMPLATE, template_rows_for_hpt

# Field allow-lists for PATCH operations (parent FK and timestamps excluded).
MONTHS = ("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
_UPDATABLE_FIELDS = {
    "year", "category", "name", "kpi_type", "owner", "unit",
    "prev_y2_actual", "prev_y2_goal", "prev_y1_actual", "prev_y1_goal",
    "ytd_actual", "ytd_goal",
    "comments", "display_order",
} | {f"{m}_actual" for m in MONTHS} | {f"{m}_goal" for m in MONTHS}


def _current_year() -> int:
    return datetime.now(tz=timezone.utc).year


def _commit_or_conflict(db: Session) -> None:
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="A KPI with this year, category and name already exists for this scope",
        ) from None


def _require_parent(db: Session, model: Type[Any], parent_id: int, label: str) -> Any:
    parent = db.get(model, parent_id)
    if parent is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"{label} not found")
    return parent


def _apply_patch(record: Any, updates: dict[str, Any]) -> None:
    for field, value in updates.items():
        if field not in _UPDATABLE_FIELDS:
            continue
        if field == "name" and isinstance(value, str):
            value = value.strip()
        setattr(record, field, value)


def _bulk_upsert_daily(
    db: Session,
    daily_model: Type[Any],
    kpi_id: int,
    payload: KpiDailyValueBulkUpsert,
) -> list[Any]:
    db.execute(
        sa_delete(daily_model).where(
            daily_model.kpi_id == kpi_id,
            daily_model.year == payload.year,
            daily_model.month == payload.month,
        )
    )
    days_seen: set[int] = set()
    new_rows: list[Any] = []
    for v in payload.values:
        if v.day in days_seen:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Duplicate day {v.day} in payload",
            )
        days_seen.add(v.day)
        if v.actual is None and v.goal is None:
            continue
        new_rows.append(
            daily_model(
                kpi_id=kpi_id,
                year=payload.year,
                month=payload.month,
                day=v.day,
                actual=v.actual,
                goal=v.goal,
            )
        )
    db.add_all(new_rows)
    db.commit()
    items = db.scalars(
        select(daily_model).where(
            daily_model.kpi_id == kpi_id,
            daily_model.year == payload.year,
        ).order_by(daily_model.month.asc(), daily_model.day.asc())
    ).all()
    return list(items)


# ====================================================================
# Plant KPI
# ====================================================================

plant_router = APIRouter()


def _ensure_plant_dor_defaults(db: Session, plant_id: int, year: int) -> None:
    existing = set(
        db.execute(
            select(PlantKpiRecord.category, PlantKpiRecord.name).where(
                PlantKpiRecord.plant_id == plant_id,
                PlantKpiRecord.year == year,
            )
        ).all()
    )
    inserted = False
    for order, tmpl in enumerate(MU_DOR_TEMPLATE):
        if (tmpl.category, tmpl.name) in existing:
            continue
        db.add(
            PlantKpiRecord(
                plant_id=plant_id,
                year=year,
                category=tmpl.category,
                name=tmpl.name,
                kpi_type=tmpl.kpi_type,
                owner=tmpl.owner,
                unit=tmpl.unit,
                display_order=order,
            )
        )
        inserted = True
    if not inserted:
        return
    try:
        db.commit()
    except IntegrityError:
        db.rollback()


@plant_router.get("", response_model=PlantKpiRecordList)
def list_plant_kpi(
    plant_id: int = Query(..., ge=1),
    year: int | None = Query(default=None, ge=2000, le=2100),
    category: PlantKpiCategory | None = Query(default=None),
    limit: int = Query(default=100, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> PlantKpiRecordList:
    del current_user
    _require_parent(db, Plant, plant_id, "Plant")
    effective_year = year if year is not None else _current_year()
    _ensure_plant_dor_defaults(db, plant_id, effective_year)

    stmt = select(PlantKpiRecord).where(
        PlantKpiRecord.plant_id == plant_id,
        PlantKpiRecord.year == effective_year,
    )
    count_stmt = (
        select(func.count())
        .select_from(PlantKpiRecord)
        .where(
            PlantKpiRecord.plant_id == plant_id,
            PlantKpiRecord.year == effective_year,
        )
    )
    if category is not None:
        stmt = stmt.where(PlantKpiRecord.category == category)
        count_stmt = count_stmt.where(PlantKpiRecord.category == category)

    stmt = (
        stmt.order_by(
            PlantKpiRecord.category.asc(),
            PlantKpiRecord.display_order.asc(),
            PlantKpiRecord.id.asc(),
        )
        .offset(offset)
        .limit(limit)
    )

    items = db.scalars(stmt).all()
    total = db.scalar(count_stmt) or 0
    return PlantKpiRecordList(items=list(items), total=total, year=effective_year, plant_id=plant_id)


@plant_router.post("", response_model=PlantKpiRecordOut, status_code=status.HTTP_201_CREATED)
def create_plant_kpi(
    payload: PlantKpiRecordCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> PlantKpiRecord:
    _require_parent(db, Plant, payload.plant_id, "Plant")
    record = PlantKpiRecord(
        **payload.model_dump(),
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    record.name = record.name.strip()
    db.add(record)
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@plant_router.patch("/{record_id}", response_model=PlantKpiRecordOut)
def update_plant_kpi(
    record_id: int,
    payload: PlantKpiRecordUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> PlantKpiRecord:
    record = db.get(PlantKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    _apply_patch(record, payload.model_dump(exclude_unset=True))
    record.updated_by_id = current_user.id
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@plant_router.delete("/{record_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_plant_kpi(
    record_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    record = db.get(PlantKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    db.delete(record)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@plant_router.get("/{record_id}/daily", response_model=KpiDailyValueList)
def list_plant_kpi_daily(
    record_id: int,
    year: int | None = Query(default=None, ge=2000, le=2100),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(PlantKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    effective_year = year if year is not None else record.year
    items = db.scalars(
        select(PlantKpiDailyValue)
        .where(
            PlantKpiDailyValue.kpi_id == record_id,
            PlantKpiDailyValue.year == effective_year,
        )
        .order_by(PlantKpiDailyValue.month.asc(), PlantKpiDailyValue.day.asc())
    ).all()
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=effective_year, kpi_id=record_id)


@plant_router.put("/{record_id}/daily", response_model=KpiDailyValueList)
def upsert_plant_kpi_daily(
    record_id: int,
    payload: KpiDailyValueBulkUpsert,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(PlantKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    items = _bulk_upsert_daily(db, PlantKpiDailyValue, record_id, payload)
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=payload.year, kpi_id=record_id)


# ====================================================================
# MU & HPT KPI
# ====================================================================

mu_router = APIRouter()


def _ensure_mu_dor_defaults(db: Session, mu_id: int, year: int) -> None:
    existing = set(
        db.execute(
            select(MuKpiRecord.category, MuKpiRecord.name).where(
                MuKpiRecord.mu_id == mu_id,
                MuKpiRecord.year == year,
            )
        ).all()
    )
    inserted = False
    for order, tmpl in enumerate(MU_DOR_TEMPLATE):
        if (tmpl.category, tmpl.name) in existing:
            continue
        db.add(
            MuKpiRecord(
                mu_id=mu_id,
                year=year,
                category=tmpl.category,
                name=tmpl.name,
                kpi_type=tmpl.kpi_type,
                owner=tmpl.owner,
                unit=tmpl.unit,
                display_order=order,
            )
        )
        inserted = True
    if not inserted:
        return
    try:
        db.commit()
    except IntegrityError:
        db.rollback()


@mu_router.get("", response_model=MuKpiRecordList)
def list_mu_kpi(
    mu_id: int = Query(..., ge=1),
    year: int | None = Query(default=None, ge=2000, le=2100),
    category: MuKpiCategory | None = Query(default=None),
    limit: int = Query(default=100, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MuKpiRecordList:
    del current_user
    _require_parent(db, ManufacturingUnit, mu_id, "Manufacturing unit")
    effective_year = year if year is not None else _current_year()
    _ensure_mu_dor_defaults(db, mu_id, effective_year)

    stmt = select(MuKpiRecord).where(
        MuKpiRecord.mu_id == mu_id,
        MuKpiRecord.year == effective_year,
    )
    count_stmt = (
        select(func.count())
        .select_from(MuKpiRecord)
        .where(
            MuKpiRecord.mu_id == mu_id,
            MuKpiRecord.year == effective_year,
        )
    )
    if category is not None:
        stmt = stmt.where(MuKpiRecord.category == category)
        count_stmt = count_stmt.where(MuKpiRecord.category == category)

    stmt = (
        stmt.order_by(
            MuKpiRecord.category.asc(),
            MuKpiRecord.display_order.asc(),
            MuKpiRecord.id.asc(),
        )
        .offset(offset)
        .limit(limit)
    )

    items = db.scalars(stmt).all()
    total = db.scalar(count_stmt) or 0
    return MuKpiRecordList(items=list(items), total=total, year=effective_year, mu_id=mu_id)


@mu_router.post("", response_model=MuKpiRecordOut, status_code=status.HTTP_201_CREATED)
def create_mu_kpi(
    payload: MuKpiRecordCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MuKpiRecord:
    _require_parent(db, ManufacturingUnit, payload.mu_id, "Manufacturing unit")
    record = MuKpiRecord(
        **payload.model_dump(),
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    record.name = record.name.strip()
    db.add(record)
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@mu_router.patch("/{record_id}", response_model=MuKpiRecordOut)
def update_mu_kpi(
    record_id: int,
    payload: MuKpiRecordUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MuKpiRecord:
    record = db.get(MuKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    _apply_patch(record, payload.model_dump(exclude_unset=True))
    record.updated_by_id = current_user.id
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@mu_router.delete("/{record_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_mu_kpi(
    record_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    record = db.get(MuKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    db.delete(record)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@mu_router.get("/{record_id}/daily", response_model=KpiDailyValueList)
def list_mu_kpi_daily(
    record_id: int,
    year: int | None = Query(default=None, ge=2000, le=2100),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(MuKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    effective_year = year if year is not None else record.year
    items = db.scalars(
        select(MuKpiDailyValue)
        .where(
            MuKpiDailyValue.kpi_id == record_id,
            MuKpiDailyValue.year == effective_year,
        )
        .order_by(MuKpiDailyValue.month.asc(), MuKpiDailyValue.day.asc())
    ).all()
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=effective_year, kpi_id=record_id)


@mu_router.put("/{record_id}/daily", response_model=KpiDailyValueList)
def upsert_mu_kpi_daily(
    record_id: int,
    payload: KpiDailyValueBulkUpsert,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(MuKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    items = _bulk_upsert_daily(db, MuKpiDailyValue, record_id, payload)
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=payload.year, kpi_id=record_id)


# ====================================================================
# HPT KPI
# ====================================================================

hpt_router = APIRouter()


@hpt_router.get("", response_model=HptKpiRecordList)
def list_hpt_kpi(
    hpt_id: int = Query(..., ge=1),
    year: int | None = Query(default=None, ge=2000, le=2100),
    category: HptKpiCategory | None = Query(default=None),
    limit: int = Query(default=100, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> HptKpiRecordList:
    del current_user
    _require_parent(db, HighPerformanceTeam, hpt_id, "HPT")
    effective_year = year if year is not None else _current_year()

    stmt = select(HptKpiRecord).where(
        HptKpiRecord.hpt_id == hpt_id,
        HptKpiRecord.year == effective_year,
    )
    count_stmt = (
        select(func.count())
        .select_from(HptKpiRecord)
        .where(
            HptKpiRecord.hpt_id == hpt_id,
            HptKpiRecord.year == effective_year,
        )
    )
    if category is not None:
        stmt = stmt.where(HptKpiRecord.category == category)
        count_stmt = count_stmt.where(HptKpiRecord.category == category)

    stmt = (
        stmt.order_by(
            HptKpiRecord.category.asc(),
            HptKpiRecord.display_order.asc(),
            HptKpiRecord.id.asc(),
        )
        .offset(offset)
        .limit(limit)
    )

    items = db.scalars(stmt).all()
    total = db.scalar(count_stmt) or 0
    return HptKpiRecordList(items=list(items), total=total, year=effective_year, hpt_id=hpt_id)


@hpt_router.post("", response_model=HptKpiRecordOut, status_code=status.HTTP_201_CREATED)
def create_hpt_kpi(
    payload: HptKpiRecordCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> HptKpiRecord:
    _require_parent(db, HighPerformanceTeam, payload.hpt_id, "HPT")
    record = HptKpiRecord(
        **payload.model_dump(),
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    record.name = record.name.strip()
    db.add(record)
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@hpt_router.patch("/{record_id}", response_model=HptKpiRecordOut)
def update_hpt_kpi(
    record_id: int,
    payload: HptKpiRecordUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> HptKpiRecord:
    record = db.get(HptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    _apply_patch(record, payload.model_dump(exclude_unset=True))
    record.updated_by_id = current_user.id
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@hpt_router.delete("/{record_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_hpt_kpi(
    record_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    record = db.get(HptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    db.delete(record)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@hpt_router.get("/{record_id}/daily", response_model=KpiDailyValueList)
def list_hpt_kpi_daily(
    record_id: int,
    year: int | None = Query(default=None, ge=2000, le=2100),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(HptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    effective_year = year if year is not None else record.year
    items = db.scalars(
        select(HptKpiDailyValue)
        .where(
            HptKpiDailyValue.kpi_id == record_id,
            HptKpiDailyValue.year == effective_year,
        )
        .order_by(HptKpiDailyValue.month.asc(), HptKpiDailyValue.day.asc())
    ).all()
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=effective_year, kpi_id=record_id)


@hpt_router.put("/{record_id}/daily", response_model=KpiDailyValueList)
def upsert_hpt_kpi_daily(
    record_id: int,
    payload: KpiDailyValueBulkUpsert,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(HptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    items = _bulk_upsert_daily(db, HptKpiDailyValue, record_id, payload)
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=payload.year, kpi_id=record_id)


# ====================================================================
# MU-HPT KPI (HPT-scoped rows accessed from the MU page; auto-seeded
# from the Excel template on first view)
# ====================================================================

mu_hpt_router = APIRouter()


def _seed_mu_hpt_defaults(db: Session, hpt: HighPerformanceTeam, year: int) -> None:
    """Insert template rows for (hpt, year). Caller must have verified the
    target is empty. Commit handled here so subsequent SELECT sees the rows."""
    template = template_rows_for_hpt(hpt.name)
    for order, tmpl in enumerate(template):
        db.add(
            MuHptKpiRecord(
                hpt_id=hpt.id,
                year=year,
                category=tmpl.category,
                name=tmpl.name,
                kpi_type=tmpl.kpi_type,
                owner=tmpl.owner,
                unit=tmpl.unit,
                display_order=order,
            )
        )
    try:
        db.commit()
    except IntegrityError:
        # Another concurrent request seeded first; safe to ignore.
        db.rollback()


@mu_hpt_router.get("", response_model=MuHptKpiRecordList)
def list_mu_hpt_kpi(
    hpt_id: int = Query(..., ge=1),
    year: int | None = Query(default=None, ge=2000, le=2100),
    category: MuHptKpiCategory | None = Query(default=None),
    limit: int = Query(default=100, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MuHptKpiRecordList:
    del current_user
    hpt = _require_parent(db, HighPerformanceTeam, hpt_id, "HPT")
    effective_year = year if year is not None else _current_year()

    # Auto-seed if the (hpt, year) combo has no rows yet.
    existing = db.scalar(
        select(func.count()).select_from(MuHptKpiRecord).where(
            MuHptKpiRecord.hpt_id == hpt_id,
            MuHptKpiRecord.year == effective_year,
        )
    )
    if not existing:
        _seed_mu_hpt_defaults(db, hpt, effective_year)

    stmt = select(MuHptKpiRecord).where(
        MuHptKpiRecord.hpt_id == hpt_id,
        MuHptKpiRecord.year == effective_year,
    )
    count_stmt = (
        select(func.count())
        .select_from(MuHptKpiRecord)
        .where(
            MuHptKpiRecord.hpt_id == hpt_id,
            MuHptKpiRecord.year == effective_year,
        )
    )
    if category is not None:
        stmt = stmt.where(MuHptKpiRecord.category == category)
        count_stmt = count_stmt.where(MuHptKpiRecord.category == category)

    stmt = (
        stmt.order_by(
            MuHptKpiRecord.display_order.asc(),
            MuHptKpiRecord.category.asc(),
            MuHptKpiRecord.id.asc(),
        )
        .offset(offset)
        .limit(limit)
    )
    items = db.scalars(stmt).all()
    total = db.scalar(count_stmt) or 0
    return MuHptKpiRecordList(items=list(items), total=total, year=effective_year, hpt_id=hpt_id)


@mu_hpt_router.post("", response_model=MuHptKpiRecordOut, status_code=status.HTTP_201_CREATED)
def create_mu_hpt_kpi(
    payload: MuHptKpiRecordCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MuHptKpiRecord:
    _require_parent(db, HighPerformanceTeam, payload.hpt_id, "HPT")
    record = MuHptKpiRecord(
        **payload.model_dump(),
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    record.name = record.name.strip()
    db.add(record)
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@mu_hpt_router.patch("/{record_id}", response_model=MuHptKpiRecordOut)
def update_mu_hpt_kpi(
    record_id: int,
    payload: MuHptKpiRecordUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MuHptKpiRecord:
    record = db.get(MuHptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    _apply_patch(record, payload.model_dump(exclude_unset=True))
    record.updated_by_id = current_user.id
    _commit_or_conflict(db)
    db.refresh(record)
    return record


@mu_hpt_router.delete("/{record_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_mu_hpt_kpi(
    record_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    record = db.get(MuHptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    db.delete(record)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@mu_hpt_router.get("/{record_id}/daily", response_model=KpiDailyValueList)
def list_mu_hpt_kpi_daily(
    record_id: int,
    year: int | None = Query(default=None, ge=2000, le=2100),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(MuHptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    effective_year = year if year is not None else record.year
    items = db.scalars(
        select(MuHptKpiDailyValue)
        .where(
            MuHptKpiDailyValue.kpi_id == record_id,
            MuHptKpiDailyValue.year == effective_year,
        )
        .order_by(MuHptKpiDailyValue.month.asc(), MuHptKpiDailyValue.day.asc())
    ).all()
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=effective_year, kpi_id=record_id)


@mu_hpt_router.put("/{record_id}/daily", response_model=KpiDailyValueList)
def upsert_mu_hpt_kpi_daily(
    record_id: int,
    payload: KpiDailyValueBulkUpsert,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> KpiDailyValueList:
    del current_user
    record = db.get(MuHptKpiRecord, record_id)
    if record is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI record not found")
    items = _bulk_upsert_daily(db, MuHptKpiDailyValue, record_id, payload)
    return KpiDailyValueList(items=[KpiDailyValueOut.model_validate(i) for i in items], year=payload.year, kpi_id=record_id)
