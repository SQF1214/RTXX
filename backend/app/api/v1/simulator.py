from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.simulator import (
    AlarmEvent,
    DataBusinessArea,
    KpiAlarmThreshold,
    KpiDataPoint,
    KpiDefinition,
    KpiDefinitionSource,
)
from app.models.user import User
from app.schemas.simulator import (
    AlarmEvaluationResult,
    DataBusinessAreaCreate,
    DataBusinessAreaOut,
    DataBusinessAreaUpdate,
    EvalConfigOut,
    EvalConfigUpdate,
    KpiAlarmThresholdOut,
    KpiAlarmThresholdRow,
    KpiAlarmThresholdUpdate,
    KpiDataResponse,
    KpiDataPointOut,
    KpiDefinitionCreate,
    KpiDefinitionOut,
    KpiDefinitionUpdate,
    KpiManualThresholdUpdate,
    KpiReplicateResult,
    KpiThresholdInput,
    DerivedKpiCreate,
    DerivedKpiUpdate,
    SubtreeCandidateOut,
    has_integer_value_in_range,
)
from app.services.simulator import (
    backfill_to_now,
    evaluate_alarm,
    generate_history,
    generate_next_point,
    get_last_point,
    task_manager,
)
from app.services.whywhy import get_eval_config
from app.services.kpi_metric import (
    ancestors_up_to,
    compute_series,
    computed_display_name,
    dependent_kpi_ids,
    _instance_owner_id,
)

router = APIRouter()


def _require_kpi(db: Session, kpi_id: int) -> KpiDefinition:
    kpi = db.get(KpiDefinition, kpi_id)
    if kpi is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="KPI definition not found")
    return kpi


def _node_label(db: Session, kind: str, node_id: int) -> str:
    model = {"plant": Plant, "mu": ManufacturingUnit, "hpt": HighPerformanceTeam, "machine": Machine}[kind]
    node = db.get(model, node_id)
    return getattr(node, "name", str(node_id)) if node is not None else str(node_id)


def _require_simulated(kpi: KpiDefinition) -> None:
    if kpi.source_type != "automatic" or not kpi.is_simulated:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Data generation and live streaming are only available for simulated data sources",
        )


def _kpi_out(db: Session, kpi: KpiDefinition) -> KpiDefinitionOut:
    out = KpiDefinitionOut.model_validate(kpi)
    if kpi.computation_kind in ("rollup", "temporal"):
        # Computed instances have no stored points; derive their series on read.
        out.name = computed_display_name(db, kpi)
        out.source_ids = list(
            db.scalars(
                select(KpiDefinitionSource.source_id).where(
                    KpiDefinitionSource.derived_id == kpi.id
                )
            ).all()
        )
        series = compute_series(db, kpi)
        out.data_point_count = len(series)
        if series:
            out.latest_value = series[-1][1]
            out.latest_timestamp = series[-1][0]
            out.latest_is_complete = series[-1][2]
        return out
    count = db.execute(
        select(func.count()).where(KpiDataPoint.kpi_definition_id == kpi.id)
    ).scalar_one()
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


def _apply_threshold_policy(threshold: KpiAlarmThreshold, payload: object) -> None:
    """Copy the handling-workflow policy fields from a threshold payload onto the row."""
    for f in (
        "red_action",
        "yellow_action",
        "red_escalation_action",
        "red_escalation_window",
        "red_escalation_count",
        "yellow_escalation_action",
        "yellow_escalation_window",
        "yellow_escalation_count",
    ):
        if hasattr(payload, f):
            setattr(threshold, f, getattr(payload, f))


def _build_threshold(kpi_id: int, t: KpiThresholdInput) -> KpiAlarmThreshold:
    """Build an alarm threshold row for a freshly created data point."""
    return KpiAlarmThreshold(
        kpi_definition_id=kpi_id,
        warn_low=t.warn_low,
        warn_high=t.warn_high,
        crit_low=t.crit_low,
        crit_high=t.crit_high,
        is_enabled=t.is_enabled,
    )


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

    kpi_payload = payload.model_dump(exclude={"owner_id", "machine_id", "owner_kind", "threshold"})
    if kpi_payload.get("data_business_area_id") is not None:
        if db.get(DataBusinessArea, kpi_payload["data_business_area_id"]) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Data business area not found")
    kpi = KpiDefinition(**kpi_payload, **owner_fields)
    db.add(kpi)
    db.flush()
    if payload.threshold is not None and payload.threshold.has_any():
        db.add(_build_threshold(kpi.id, payload.threshold))
    db.commit()
    db.refresh(kpi)
    return _kpi_out(db, kpi)


@router.get("/kpis/subtree-candidates", response_model=list[SubtreeCandidateOut])
def subtree_candidates(
    owner_kind: str = Query(...),
    owner_id: int = Query(...),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[SubtreeCandidateOut]:
    """Data points located strictly below the given node — candidate rollup sources."""
    out: list[SubtreeCandidateOut] = []
    for k in db.scalars(select(KpiDefinition)).all():
        ancestors = ancestors_up_to(db, k.owner_kind, _instance_owner_id(k), "plant")
        if (owner_kind, owner_id) in ancestors:
            out.append(
                SubtreeCandidateOut(
                    id=k.id,
                    name=computed_display_name(db, k),
                    owner_kind=k.owner_kind,
                    owner_label=_node_label(db, k.owner_kind, _instance_owner_id(k)),
                    computation_kind=k.computation_kind,
                )
            )
    out.sort(key=lambda c: (c.owner_label, c.name))
    return out


def _validate_derived_config(
    db: Session,
    *,
    owner_kind: str,
    owner_id: int,
    computation_kind: str,
    agg_method: str,
    temporal_period: str | None,
    source_ids: list[int],
    exclude_id: int | None = None,
) -> tuple[list[KpiDefinition], str | None]:
    """Validate a derived data point's sources + aggregation. Shared by the
    create and update endpoints. Returns the resolved source rows and the
    effective temporal_period (None for roll-ups)."""
    if not source_ids:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="At least one source is required")
    if exclude_id is not None and exclude_id in source_ids:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="a derived data point cannot reference itself as a source",
        )

    sources = db.scalars(select(KpiDefinition).where(KpiDefinition.id.in_(source_ids))).all()
    found = {s.id for s in sources}
    missing = [sid for sid in source_ids if sid not in found]
    if missing:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Source(s) not found: {missing}")

    if computation_kind == "rollup":
        if agg_method not in ("sum", "avg", "min", "max"):
            raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="rollup agg_method must be sum/avg/min/max")
        for s in sources:
            ancestors = ancestors_up_to(db, s.owner_kind, _instance_owner_id(s), "plant")
            if (owner_kind, owner_id) not in ancestors:
                raise HTTPException(
                    status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                    detail="roll-up sources must be located below the target node",
                )
        return list(sources), None

    # temporal
    if len(sources) != 1:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="temporal derivation needs exactly one source")
    if agg_method not in ("sum", "avg", "last"):
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="temporal agg_method must be sum/avg/last")
    if temporal_period is None:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="temporal_period is required")
    src = sources[0]
    if (src.owner_kind, _instance_owner_id(src)) != (owner_kind, owner_id):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="temporal source must be on the same node",
        )
    return list(sources), temporal_period


@router.post("/kpis/derived", response_model=KpiDefinitionOut, status_code=status.HTTP_201_CREATED)
def create_derived_kpi(
    payload: DerivedKpiCreate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    owner_model = {"plant": Plant, "mu": ManufacturingUnit, "hpt": HighPerformanceTeam, "machine": Machine}[payload.owner_kind]
    if db.get(owner_model, payload.owner_id) is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Owner node not found")

    sources, temporal_period = _validate_derived_config(
        db,
        owner_kind=payload.owner_kind,
        owner_id=payload.owner_id,
        computation_kind=payload.computation_kind,
        agg_method=payload.agg_method,
        temporal_period=payload.temporal_period,
        source_ids=payload.source_ids,
    )

    name = payload.name.strip()
    if not name:
        if payload.computation_kind == "rollup":
            name = f"{sources[0].name} (roll-up)"
        else:
            name = f"{sources[0].name} ({payload.temporal_period})"

    owner_fields: dict[str, int | str | None] = {
        "owner_kind": payload.owner_kind,
        "plant_id": payload.owner_id if payload.owner_kind == "plant" else None,
        "manufacturing_unit_id": payload.owner_id if payload.owner_kind == "mu" else None,
        "hpt_id": payload.owner_id if payload.owner_kind == "hpt" else None,
        "machine_id": payload.owner_id if payload.owner_kind == "machine" else None,
    }
    kpi = KpiDefinition(
        name=name,
        unit=payload.unit,
        value_type=payload.value_type,
        zero_handling=payload.zero_handling,
        higher_better=payload.higher_better,
        source_type="computed",
        computation_kind=payload.computation_kind,
        agg_method=payload.agg_method,
        temporal_period=temporal_period,
        min_value=0.0,
        max_value=0.0,
        history_start=datetime.now(timezone.utc),
        history_end=datetime.now(timezone.utc),
        is_simulated=False,
        is_live=False,
        **owner_fields,
    )
    db.add(kpi)
    db.flush()
    for sid in payload.source_ids:
        db.add(KpiDefinitionSource(derived_id=kpi.id, source_id=sid))
    db.commit()
    db.refresh(kpi)
    return _kpi_out(db, kpi)


@router.put("/kpis/{kpi_id}/derived", response_model=KpiDefinitionOut)
def update_derived_kpi(
    kpi_id: int,
    payload: DerivedKpiUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiDefinitionOut:
    kpi = _require_kpi(db, kpi_id)
    if kpi.computation_kind not in ("rollup", "temporal"):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Only derived (roll-up / aggregation) data points can be edited here",
        )
    owner_kind = kpi.owner_kind
    owner_id = _instance_owner_id(kpi)

    sources, temporal_period = _validate_derived_config(
        db,
        owner_kind=owner_kind,
        owner_id=owner_id,
        computation_kind=kpi.computation_kind,
        agg_method=payload.agg_method,
        temporal_period=payload.temporal_period,
        source_ids=payload.source_ids,
        exclude_id=kpi.id,
    )

    name = payload.name.strip()
    if not name:
        if kpi.computation_kind == "rollup":
            name = f"{sources[0].name} (roll-up)"
        else:
            name = f"{sources[0].name} ({payload.temporal_period})"

    kpi.name = name
    kpi.unit = payload.unit
    kpi.value_type = payload.value_type
    kpi.zero_handling = payload.zero_handling
    kpi.higher_better = payload.higher_better
    kpi.agg_method = payload.agg_method
    kpi.temporal_period = temporal_period

    db.query(KpiDefinitionSource).filter(KpiDefinitionSource.derived_id == kpi.id).delete()
    db.flush()
    for sid in payload.source_ids:
        db.add(KpiDefinitionSource(derived_id=kpi.id, source_id=sid))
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


# Copyable data-point definition fields (owner + live state are set per target).
def _children_for_owner(
    db: Session, owner_kind: str, owner_id: int
) -> tuple[str, list[dict[str, int | str]]]:
    """Resolve the owner fields for every immediate child node one level below the
    given owner. Returns the child ``owner_kind`` and a list of owner-field dicts.
    """
    if owner_kind == "plant":
        rows = db.execute(
            select(ManufacturingUnit.id).where(ManufacturingUnit.plant_id == owner_id)
        ).scalars().all()
        return "mu", [{"owner_kind": "mu", "manufacturing_unit_id": cid} for cid in rows]
    if owner_kind == "mu":
        rows = db.execute(
            select(HighPerformanceTeam.id).where(
                HighPerformanceTeam.manufacturing_unit_id == owner_id
            )
        ).scalars().all()
        return "hpt", [{"owner_kind": "hpt", "hpt_id": cid} for cid in rows]
    if owner_kind == "hpt":
        rows = db.execute(
            select(Machine.id).where(Machine.hpt_id == owner_id)
        ).scalars().all()
        return "machine", [{"owner_kind": "machine", "machine_id": cid} for cid in rows]
    raise HTTPException(
        status_code=status.HTTP_400_BAD_REQUEST,
        detail="Machine-level nodes have no sub-level to create on",
    )


def _child_owner_column(child: dict[str, int | str]) -> tuple[str, int]:
    kind = str(child["owner_kind"])
    if kind == "mu":
        return "manufacturing_unit_id", int(child["manufacturing_unit_id"])
    if kind == "hpt":
        return "hpt_id", int(child["hpt_id"])
    return "machine_id", int(child["machine_id"])


@router.post("/kpis/mass-create-to-children", response_model=KpiReplicateResult)
def mass_create_to_children(
    payload: KpiDefinitionCreate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiReplicateResult:
    """Create the same data point on every immediate child node one level below the
    selected (mother) node, WITHOUT creating it on the mother node itself.

    ``owner_kind`` / ``owner_id`` in the payload identify the mother node. Aborts
    atomically with 409 if any child already has a same-named data point.
    """
    owner_id = payload.owner_id if payload.owner_id is not None else payload.machine_id
    if owner_id is None:
        raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail="owner_id is required")

    # Verify the mother node exists.
    if payload.owner_kind == "plant":
        mother = db.get(Plant, owner_id)
    elif payload.owner_kind == "mu":
        mother = db.get(ManufacturingUnit, owner_id)
    elif payload.owner_kind == "hpt":
        mother = db.get(HighPerformanceTeam, owner_id)
    else:
        mother = db.get(Machine, owner_id)
    if mother is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Selected node not found")

    child_kind, children = _children_for_owner(db, payload.owner_kind, owner_id)
    if not children:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="The selected node has no sub-level nodes to create on",
        )

    base_fields = payload.model_dump(exclude={"owner_id", "machine_id", "owner_kind", "threshold"})
    if base_fields.get("data_business_area_id") is not None:
        if db.get(DataBusinessArea, base_fields["data_business_area_id"]) is None:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Data business area not found")

    # Pre-flight duplicate check across all targets; abort entirely on any conflict.
    conflicts = 0
    for child in children:
        column, owner_value = _child_owner_column(child)
        existing = db.execute(
            select(KpiDefinition.id)
            .where(KpiDefinition.owner_kind == child["owner_kind"])
            .where(getattr(KpiDefinition, column) == owner_value)
            .where(KpiDefinition.name == base_fields["name"])
        ).first()
        if existing is not None:
            conflicts += 1
    if conflicts:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=(
                f'{conflicts} sub-level node(s) already have a data point named '
                f'"{base_fields["name"]}". No data points were created.'
            ),
        )

    created_kpis: list[KpiDefinition] = []
    for child in children:
        new_kpi = KpiDefinition(**base_fields, is_live=False, **child)
        db.add(new_kpi)
        created_kpis.append(new_kpi)

    db.flush()
    if payload.threshold is not None and payload.threshold.has_any():
        for kpi in created_kpis:
            db.add(_build_threshold(kpi.id, payload.threshold))

    db.commit()
    return KpiReplicateResult(
        child_kind=child_kind,
        created=len(created_kpis),
        created_kpi_ids=[k.id for k in created_kpis],
    )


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
    kpi = _require_kpi(db, kpi_id)
    if kpi.computation_kind in ("rollup", "temporal"):
        # Derived series. Newest first, limited.
        series = compute_series(db, kpi)
        if since:
            since_dt = datetime.fromisoformat(since)
            series = [(t, v, c) for (t, v, c) in series if t >= since_dt]
        if until:
            until_dt = datetime.fromisoformat(until)
            series = [(t, v, c) for (t, v, c) in series if t <= until_dt]
        total = len(series)
        items = [
            KpiDataPointOut(id=i, kpi_definition_id=kpi_id, timestamp=t, value=v, is_complete=c)
            for i, (t, v, c) in enumerate(reversed(series[-limit:]))
        ]
        return KpiDataResponse(kpi_id=kpi_id, total=total, items=items)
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


@router.get("/eval-config", response_model=EvalConfigOut)
def get_cm_eval_config(
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> EvalConfigOut:
    """The global countermeasure-effectiveness evaluation config."""
    cfg = get_eval_config(db)
    db.commit()
    return EvalConfigOut.model_validate(cfg)


@router.put("/eval-config", response_model=EvalConfigOut)
def update_cm_eval_config(
    payload: EvalConfigUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> EvalConfigOut:
    cfg = get_eval_config(db)
    fields = payload.model_dump(exclude_none=True)
    if "window_days" in fields:
        cfg.window_days = int(fields["window_days"])
    if "deadband_pct" in fields:
        cfg.deadband_pct = float(fields["deadband_pct"])
    db.commit()
    db.refresh(cfg)
    return EvalConfigOut.model_validate(cfg)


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
    threshold.warn_low = payload.warn_low
    threshold.warn_high = payload.warn_high
    threshold.crit_low = payload.crit_low
    threshold.crit_high = payload.crit_high
    threshold.is_enabled = payload.is_enabled
    _apply_threshold_policy(threshold, payload)
    db.commit()
    db.refresh(threshold)
    return KpiAlarmThresholdOut.model_validate(threshold)


@router.put("/kpis/{kpi_id}/manual-threshold", response_model=KpiAlarmThresholdOut)
def upsert_manual_threshold(
    kpi_id: int,
    payload: KpiManualThresholdUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> KpiAlarmThresholdOut:
    kpi = _require_kpi(db, kpi_id)
    if kpi.source_type not in ("manual", "computed"):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Multi-level thresholds are only available for manual-input and computed data points",
        )
    threshold = db.execute(
        select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi_id)
    ).scalar_one_or_none()
    if threshold is None:
        threshold = KpiAlarmThreshold(kpi_definition_id=kpi_id)
        db.add(threshold)
    threshold.warn_low = payload.warn_low
    threshold.warn_high = payload.warn_high
    threshold.crit_low = payload.crit_low
    threshold.crit_high = payload.crit_high
    threshold.is_enabled = payload.is_enabled
    _apply_threshold_policy(threshold, payload)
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


@router.post("/alarms/evaluate", response_model=AlarmEvaluationResult)
def evaluate_alarms(
    kpi_id: list[int] | None = Query(default=None),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> AlarmEvaluationResult:
    """Evaluate enabled alarm thresholds against their KPI's latest value.

    When ``kpi_id`` values are given, only those data points **plus any roll-up /
    aggregation instances built on them** (via ``kpi_definition_sources``) are
    evaluated — used by a form's Trigger Alerts button so it only affects that
    form's data. Without it, every enabled threshold is evaluated.

    Manual/automatic inputs use their most recent stored data point; computed
    roll-up and aggregation instances use their latest read-time computed value.
    Triggers (or updates/recovers) the corresponding alarm events.
    """
    q = select(KpiAlarmThreshold).where(KpiAlarmThreshold.is_enabled.is_(True))
    if kpi_id:
        scoped = dependent_kpi_ids(db, kpi_id)
        q = q.where(KpiAlarmThreshold.kpi_definition_id.in_(scoped))
    thresholds = db.execute(q).scalars().all()
    evaluated = triggered = warning = critical = 0
    for threshold in thresholds:
        kpi = db.get(KpiDefinition, threshold.kpi_definition_id)
        if kpi is None:
            continue

        if kpi.source_type == "computed":
            series = compute_series(db, kpi)
            if not series:
                continue
            ts, value, _complete = series[-1]
        else:
            point = get_last_point(db, kpi.id)
            if point is None:
                continue
            ts, value = point.timestamp, point.value

        evaluated += 1
        event = evaluate_alarm(db, kpi.id, value, ts)
        if event is not None and event.recovered_at is None:
            triggered += 1
            if event.severity == "critical":
                critical += 1
            elif event.severity == "warning":
                warning += 1

    return AlarmEvaluationResult(
        evaluated=evaluated, triggered=triggered, warning=warning, critical=critical
    )
