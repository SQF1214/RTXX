from __future__ import annotations

from datetime import date as date_cls
from datetime import datetime, timedelta, timezone

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit, Plant
from app.models.simulator import KpiDataPoint, KpiDefinition, KpiDefinitionSource

# Org hierarchy, deepest first. Index gives depth; a node rolls up to shallower levels.
LEVELS = ["machine", "hpt", "mu", "plant"]

# A computed point: (timestamp, value, is_complete).
Point = tuple[datetime, float, bool]


def level_depth(level: str) -> int:
    return LEVELS.index(level)


def _ancestor(db: Session, kind: str, node_id: int) -> tuple[str, int] | None:
    if kind == "machine":
        m = db.get(Machine, node_id)
        return ("hpt", int(m.hpt_id)) if m else None
    if kind == "hpt":
        h = db.get(HighPerformanceTeam, node_id)
        return ("mu", int(h.manufacturing_unit_id)) if h else None
    if kind == "mu":
        u = db.get(ManufacturingUnit, node_id)
        return ("plant", int(u.plant_id)) if u else None
    return None


def ancestors_up_to(db: Session, kind: str, node_id: int, top_level: str) -> list[tuple[str, int]]:
    out: list[tuple[str, int]] = []
    cur = _ancestor(db, kind, node_id)
    top = level_depth(top_level)
    while cur is not None and level_depth(cur[0]) <= top:
        out.append(cur)
        cur = _ancestor(db, cur[0], cur[1])
    return out


def _instance_owner_id(kpi: KpiDefinition) -> int:
    return {
        "plant": kpi.plant_id,
        "mu": kpi.manufacturing_unit_id,
        "hpt": kpi.hpt_id,
        "machine": kpi.machine_id,
    }[kpi.owner_kind]  # type: ignore[index]


# ---- Value computation (read time) ----


def _agg(method: str, values: list[float]) -> float | None:
    if not values:
        return None
    if method == "sum":
        return float(sum(values))
    if method == "avg":
        return sum(values) / len(values)
    if method == "min":
        return min(values)
    if method == "max":
        return max(values)
    if method == "last":
        return values[-1]
    return None


def _period_dates(freq: str, start: date_cls, end: date_cls) -> list[date_cls]:
    """Base-period anchor dates in [start, end] inclusive for the input frequency."""
    out: list[date_cls] = []
    if end < start:
        return out
    if freq in ("day", "shift"):
        d = start
        while d <= end:
            out.append(d)
            d += timedelta(days=1)
    elif freq == "week":
        d = start - timedelta(days=start.weekday())  # Monday
        while d <= end:
            out.append(d)
            d += timedelta(days=7)
    elif freq == "month":
        d = start.replace(day=1)
        while d <= end:
            out.append(d)
            d = (d.replace(day=28) + timedelta(days=4)).replace(day=1)
    return out


def temporal_from_series(series: list[Point], freq: str, period: str, agg: str) -> list[Point]:
    """Re-aggregate a base series over time. MTD/YTD are a single running value up
    to **yesterday**; monthly/weekly produce one value per calendar bucket. A
    bucket is incomplete if any expected base period (up to the cutoff) is missing
    or itself incomplete."""
    if not series:
        return []
    by_date: dict[date_cls, tuple[float, bool]] = {
        t.astimezone(timezone.utc).date(): (v, c) for (t, v, c) in series
    }
    today = datetime.now(timezone.utc).date()
    yesterday = today - timedelta(days=1)

    def bucket_point(bstart: date_cls, bend_cal: date_cls) -> Point | None:
        cutoff = min(bend_cal, yesterday)
        if cutoff < bstart:
            return None
        expected = _period_dates(freq, bstart, cutoff)
        present = [d for d in expected if d in by_date]
        vals = [by_date[d][0] for d in present]
        if not vals:
            return None
        value = _agg(agg, vals)
        if value is None:
            return None
        complete = len(present) == len(expected) and all(by_date[d][1] for d in present)
        ts = datetime(bstart.year, bstart.month, bstart.day, 12, tzinfo=timezone.utc)
        return (ts, value, complete)

    if period in ("mtd", "ytd"):
        bstart = today.replace(day=1) if period == "mtd" else today.replace(month=1, day=1)
        # Single running bucket up to yesterday, anchored at yesterday.
        cutoff = yesterday
        if cutoff < bstart:
            return []
        expected = _period_dates(freq, bstart, cutoff)
        present = [d for d in expected if d in by_date]
        vals = [by_date[d][0] for d in present]
        if not vals:
            return []
        value = _agg(agg, vals)
        if value is None:
            return []
        complete = len(present) == len(expected) and all(by_date[d][1] for d in present)
        ts = datetime(cutoff.year, cutoff.month, cutoff.day, 12, tzinfo=timezone.utc)
        return [(ts, value, complete)]

    # monthly / weekly bucketed series
    buckets: dict[tuple, tuple[date_cls, date_cls]] = {}
    for d in by_date:
        if period == "monthly":
            key = (d.year, d.month)
            bstart = d.replace(day=1)
            bend = (bstart.replace(day=28) + timedelta(days=4)).replace(day=1) - timedelta(days=1)
        else:  # weekly
            monday = d - timedelta(days=d.weekday())
            key = ("w", monday.toordinal())
            bstart, bend = monday, monday + timedelta(days=6)
        buckets[key] = (bstart, bend)
    out: list[Point] = []
    for (bstart, bend) in buckets.values():
        pt = bucket_point(bstart, bend)
        if pt is not None:
            out.append(pt)
    return sorted(out, key=lambda p: p[0])


def computed_display_name(db: Session, kpi: KpiDefinition) -> str:
    """A descriptive name for a computed instance. Node-centric derived data points
    already store a descriptive name at creation (e.g. 'Mixing_OEE (roll-up)')."""
    return kpi.name


def _explicit_sources(db: Session, kpi: KpiDefinition) -> list[KpiDefinition]:
    ids = list(
        db.scalars(
            select(KpiDefinitionSource.source_id).where(KpiDefinitionSource.derived_id == kpi.id)
        ).all()
    )
    if not ids:
        return []
    rows = db.scalars(select(KpiDefinition).where(KpiDefinition.id.in_(ids))).all()
    return list(rows)


def _source_frequency(db: Session, kpi: KpiDefinition) -> str:
    """Base cadence of a source series, for temporal completeness. Inputs use their
    manual_frequency; derived sources default to daily."""
    inv = {"shift": "shift", "daily": "day", "weekly": "week", "monthly": "month"}
    if kpi.computation_kind == "input" and kpi.manual_frequency:
        return inv.get(kpi.manual_frequency, "day")
    return "day"


def compute_explicit_rollup(db: Session, kpi: KpiDefinition) -> list[Point]:
    method = kpi.agg_method
    sources = _explicit_sources(db, kpi)
    if not method or not sources:
        return []
    maps = [{t: (v, c) for (t, v, c) in compute_series(db, s)} for s in sources]
    timestamps: set[datetime] = set()
    for m in maps:
        timestamps |= set(m.keys())
    total = len(sources)
    out: list[Point] = []
    for ts in sorted(timestamps):
        present = [m[ts] for m in maps if ts in m]
        agg = _agg(method, [v for (v, _c) in present])
        if agg is None:
            continue
        complete = len(present) == total and all(c for (_v, c) in present)
        out.append((ts, agg, complete))
    return out


def compute_explicit_temporal(db: Session, kpi: KpiDefinition) -> list[Point]:
    sources = _explicit_sources(db, kpi)
    if not sources or not kpi.temporal_period or not kpi.agg_method:
        return []
    src = sources[0]
    series = compute_series(db, src)
    return temporal_from_series(series, _source_frequency(db, src), kpi.temporal_period, kpi.agg_method)


def compute_series(db: Session, kpi: KpiDefinition) -> list[Point]:
    """Series for any instance: stored points for inputs, computed for tree-created
    derived (rollup/temporal) instances via their explicit source links."""
    if kpi.computation_kind == "rollup":
        return compute_explicit_rollup(db, kpi)
    if kpi.computation_kind == "temporal":
        return compute_explicit_temporal(db, kpi)
    pts = db.scalars(
        select(KpiDataPoint).where(KpiDataPoint.kpi_definition_id == kpi.id).order_by(KpiDataPoint.timestamp)
    ).all()
    return [(p.timestamp, p.value, True) for p in pts]


def direct_source_kpis(db: Session, kpi: KpiDefinition) -> list[KpiDefinition]:
    """The KPI instances that directly feed a derived (rollup/temporal) instance
    via its explicit tree-source links."""
    if kpi.computation_kind == "input":
        return []
    return _explicit_sources(db, kpi)


def descendant_kpi_ids(db: Session, kpi: KpiDefinition) -> set[int]:
    """The selected KPI plus every KPI instance that (transitively) feeds it — used
    to gather alarms/countermeasures across a roll-up's whole subtree."""
    result: set[int] = set()
    stack: list[KpiDefinition] = [kpi]
    while stack:
        cur = stack.pop()
        if cur.id in result:
            continue
        result.add(cur.id)
        for src in direct_source_kpis(db, cur):
            if src.id not in result:
                stack.append(src)
    return result


def dependent_kpi_ids(db: Session, base_ids: set[int] | list[int]) -> set[int]:
    """The given KPI ids plus every derived KPI that (transitively) consumes them
    via ``kpi_definition_sources`` — used to scope a form's Trigger Alerts to its
    own input data points and any roll-up / aggregation built on them."""
    result: set[int] = set(base_ids)
    frontier: set[int] = set(base_ids)
    while frontier:
        rows = db.scalars(
            select(KpiDefinitionSource.derived_id).where(KpiDefinitionSource.source_id.in_(frontier))
        ).all()
        new = set(rows) - result
        result |= new
        frontier = new
    return result
