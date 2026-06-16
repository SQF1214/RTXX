from __future__ import annotations

import asyncio
import logging
import random
from datetime import datetime, timedelta, timezone
from math import ceil, floor
from typing import Any

from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from app.db.session import SessionLocal
from app.models.simulator import AlarmEvent, KpiAlarmThreshold, KpiDataPoint, KpiDefinition

logger = logging.getLogger(__name__)

MAX_BATCH_POINTS = 10_000


def _integer_bounds(min_val: float, max_val: float) -> tuple[int, int]:
    return ceil(min_val), floor(max_val)


def _normalize_value(value: float, min_val: float, max_val: float, value_type: str) -> float:
    if value_type == "integer":
        min_int, max_int = _integer_bounds(min_val, max_val)
        return float(max(min_int, min(max_int, round(value))))
    return round(value, 4)


def _random_walk_series(min_val: float, max_val: float, count: int, value_type: str) -> list[float]:
    """Generate a random walk series clamped to [min_val, max_val]. Step = 2% of range."""
    step = max(1.0, (max_val - min_val) * 0.02) if value_type == "integer" else (max_val - min_val) * 0.02
    value = random.uniform(min_val, max_val)
    result: list[float] = []
    for _ in range(count):
        value += random.uniform(-step, step)
        value = max(min_val, min(max_val, value))
        result.append(_normalize_value(value, min_val, max_val, value_type))
    return result


def _pure_random_series(min_val: float, max_val: float, count: int, value_type: str) -> list[float]:
    """Generate independently uniform-random values within [min_val, max_val]."""
    if value_type == "integer":
        min_int, max_int = _integer_bounds(min_val, max_val)
        return [float(random.randint(min_int, max_int)) for _ in range(count)]
    return [round(random.uniform(min_val, max_val), 4) for _ in range(count)]


def generate_history(db: Session, kpi_def: KpiDefinition) -> int:
    """Delete existing data points and generate a fresh historical batch. Returns count inserted."""
    db.execute(delete(KpiDataPoint).where(KpiDataPoint.kpi_definition_id == kpi_def.id))

    start = kpi_def.history_start
    end = kpi_def.history_end
    freq = kpi_def.frequency_seconds

    if start.tzinfo is None:
        start = start.replace(tzinfo=timezone.utc)
    if end.tzinfo is None:
        end = end.replace(tzinfo=timezone.utc)

    total_seconds = int((end - start).total_seconds())
    count = min(total_seconds // freq + 1, MAX_BATCH_POINTS)

    if count <= 0:
        db.commit()
        return 0

    value_type = getattr(kpi_def, "value_type", "decimal")
    values = (
        _pure_random_series(kpi_def.min_value, kpi_def.max_value, count, value_type)
        if getattr(kpi_def, "pattern", "random_walk") == "pure_random"
        else _random_walk_series(kpi_def.min_value, kpi_def.max_value, count, value_type)
    )
    points: list[KpiDataPoint] = []
    for i, val in enumerate(values):
        ts = start + timedelta(seconds=i * freq)
        if ts > end:
            break
        points.append(
            KpiDataPoint(kpi_definition_id=kpi_def.id, timestamp=ts, value=val)
        )

    db.add_all(points)
    db.commit()
    return len(points)


def get_last_value(db: Session, kpi_def_id: int) -> float | None:
    row = db.execute(
        select(KpiDataPoint.value)
        .where(KpiDataPoint.kpi_definition_id == kpi_def_id)
        .order_by(KpiDataPoint.timestamp.desc())
        .limit(1)
    ).first()
    return row[0] if row else None


def generate_next_point(db: Session, kpi_def: KpiDefinition) -> KpiDataPoint:
    """Generate and persist one live KPI data point immediately."""
    step = (kpi_def.max_value - kpi_def.min_value) * 0.02
    value_type = getattr(kpi_def, "value_type", "decimal")
    if value_type == "integer":
        step = max(1.0, step)
    last = get_last_value(db, kpi_def.id)
    if getattr(kpi_def, "pattern", "random_walk") == "pure_random":
        if value_type == "integer":
            min_int, max_int = _integer_bounds(kpi_def.min_value, kpi_def.max_value)
            value = float(random.randint(min_int, max_int))
        else:
            value = random.uniform(kpi_def.min_value, kpi_def.max_value)
    elif last is None:
        value = random.uniform(kpi_def.min_value, kpi_def.max_value)
    else:
        value = last + random.uniform(-step, step)
        value = max(kpi_def.min_value, min(kpi_def.max_value, value))

    point = KpiDataPoint(
        kpi_definition_id=kpi_def.id,
        timestamp=datetime.now(tz=timezone.utc),
        value=_normalize_value(value, kpi_def.min_value, kpi_def.max_value, value_type),
    )
    db.add(point)
    db.commit()
    db.refresh(point)
    evaluate_alarm(db, kpi_def.id, point.value, point.timestamp)
    return point


def evaluate_alarm(db: Session, kpi_id: int, value: float, timestamp: datetime) -> AlarmEvent | None:
    """Check the KPI value against its alarm threshold and create an event if breached."""
    threshold = db.execute(
        select(KpiAlarmThreshold).where(KpiAlarmThreshold.kpi_definition_id == kpi_id)
    ).scalar_one_or_none()
    if threshold is None or not threshold.is_enabled:
        return None

    kind: str | None = None
    threshold_value: float | None = None
    if threshold.high_value is not None and value > threshold.high_value:
        kind, threshold_value = "high", threshold.high_value
    elif threshold.low_value is not None and value < threshold.low_value:
        kind, threshold_value = "low", threshold.low_value

    if kind is None or threshold_value is None:
        return None

    event = AlarmEvent(
        kpi_definition_id=kpi_id,
        kind=kind,
        threshold_value=threshold_value,
        value=value,
        status="open",
        triggered_at=timestamp,
    )
    db.add(event)
    db.commit()
    db.refresh(event)
    logger.info("Alarm triggered for KPI %d: %s breach (value=%s, threshold=%s)", kpi_id, kind, value, threshold_value)
    return event


# ── Live task manager ────────────────────────────────────────────────────────


class SimulatorTaskManager:
    def __init__(self) -> None:
        self._tasks: dict[int, asyncio.Task[Any]] = {}
        self._loop: asyncio.AbstractEventLoop | None = None

    async def _run_kpi(self, kpi_id: int, frequency_seconds: int) -> None:
        logger.info("Live simulation started for KPI %d", kpi_id)
        while True:
            await asyncio.sleep(frequency_seconds)
            try:
                with SessionLocal() as db:
                    kpi_def = db.get(KpiDefinition, kpi_id)
                    if kpi_def is None or not kpi_def.is_live:
                        logger.info("Live simulation stopping for KPI %d (is_live=False or deleted)", kpi_id)
                        break
                    generate_next_point(db, kpi_def)
            except asyncio.CancelledError:
                raise
            except Exception:
                logger.exception("Error in live simulation for KPI %d", kpi_id)

    def start(self, kpi_id: int, frequency_seconds: int) -> None:
        def create_task() -> None:
            existing = self._tasks.get(kpi_id)
            if existing and not existing.done():
                return
            self._tasks[kpi_id] = asyncio.create_task(self._run_kpi(kpi_id, frequency_seconds))

        try:
            asyncio.get_running_loop()
        except RuntimeError:
            if self._loop is None or not self._loop.is_running():
                raise RuntimeError("Simulator event loop is not available") from None
            self._loop.call_soon_threadsafe(create_task)
        else:
            create_task()

    def stop(self, kpi_id: int) -> None:
        def cancel_task() -> None:
            task = self._tasks.pop(kpi_id, None)
            if task and not task.done():
                task.cancel()

        try:
            cancel_task()
        except RuntimeError:
            if self._loop and self._loop.is_running():
                self._loop.call_soon_threadsafe(cancel_task)

    async def resume_all(self) -> None:
        """Called at app startup to resume all KPIs that were live before restart."""
        self._loop = asyncio.get_running_loop()
        with SessionLocal() as db:
            live_kpis = db.execute(
                select(KpiDefinition).where(KpiDefinition.is_live.is_(True))
            ).scalars().all()
        for kpi in live_kpis:
            self.start(kpi.id, kpi.frequency_seconds)
        if live_kpis:
            logger.info("Resumed %d live KPI simulation(s) on startup", len(live_kpis))

    async def stop_all(self) -> None:
        for kpi_id in list(self._tasks.keys()):
            self.stop(kpi_id)


task_manager = SimulatorTaskManager()
