from __future__ import annotations

import asyncio
import logging
import random
from datetime import datetime, timedelta, timezone
from typing import Any

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.db.session import SessionLocal
from app.models.equipment_sensor import (
    EquipmentAlarmRule,
    EquipmentAlarmRuleSample,
    EquipmentSensor,
    EquipmentSensorDataPoint,
)
from app.models.simulator import AlarmEvent


logger = logging.getLogger(__name__)
MAX_RULE_SAMPLES = 10_000


def _last_point(db: Session, sensor_id: int) -> EquipmentSensorDataPoint | None:
    return db.scalar(
        select(EquipmentSensorDataPoint)
        .where(EquipmentSensorDataPoint.equipment_sensor_id == sensor_id)
        .order_by(EquipmentSensorDataPoint.timestamp.desc())
        .limit(1)
    )


def _next_value(sensor: EquipmentSensor, last: float | None) -> float:
    if sensor.simulation_pattern == "pure_random" or last is None:
        value = random.uniform(sensor.simulation_min, sensor.simulation_max)
    else:
        step = (sensor.simulation_max - sensor.simulation_min) * 0.02
        value = last + random.uniform(-step, step)
        value = max(sensor.simulation_min, min(sensor.simulation_max, value))
    return round(value, sensor.decimal_places)


def _classify(
    rule: EquipmentAlarmRule, value: float
) -> tuple[str | None, str | None, float | None]:
    if rule.crit_high is not None and value > rule.crit_high:
        return "high", "critical", rule.crit_high
    if rule.crit_low is not None and value < rule.crit_low:
        return "low", "critical", rule.crit_low
    if rule.warn_high is not None and value > rule.warn_high:
        return "high", "warning", rule.warn_high
    if rule.warn_low is not None and value < rule.warn_low:
        return "low", "warning", rule.warn_low
    return None, None, None


def _matches(
    sample: EquipmentAlarmRuleSample, kind: str | None, severity: str | None
) -> bool:
    if kind is None:
        return sample.kind is None
    if sample.kind != kind or sample.severity is None:
        return False
    if severity == "critical":
        return sample.severity == "critical"
    return sample.severity in ("warning", "critical")


def _recent_samples(
    db: Session, rule_id: int, limit: int = MAX_RULE_SAMPLES
) -> list[EquipmentAlarmRuleSample]:
    return list(
        reversed(
            db.scalars(
                select(EquipmentAlarmRuleSample)
                .where(EquipmentAlarmRuleSample.equipment_alarm_rule_id == rule_id)
                .order_by(EquipmentAlarmRuleSample.timestamp.desc())
                .limit(limit)
            ).all()
        )
    )


def _trailing_matches(
    samples: list[EquipmentAlarmRuleSample],
    kind: str | None,
    severity: str | None,
) -> list[EquipmentAlarmRuleSample]:
    result: list[EquipmentAlarmRuleSample] = []
    for sample in reversed(samples):
        if not _matches(sample, kind, severity):
            break
        result.append(sample)
    return list(reversed(result))


def _trigger_ready(
    rule: EquipmentAlarmRule,
    samples: list[EquipmentAlarmRuleSample],
    kind: str,
    severity: str,
    timestamp: datetime,
) -> bool:
    if rule.trigger_mode == "consecutive_points":
        trailing = _trailing_matches(samples, kind, severity)
        return len(trailing) >= (rule.trigger_count or 1)
    if rule.trigger_mode == "continuous_duration":
        trailing = _trailing_matches(samples, kind, severity)
        return bool(
            trailing
            and (timestamp - trailing[0].timestamp).total_seconds()
            >= (rule.trigger_duration_seconds or 1)
        )
    cutoff = timestamp - timedelta(minutes=rule.trigger_window_minutes or 1)
    return (
        sum(
            1
            for sample in samples
            if sample.timestamp >= cutoff and _matches(sample, kind, severity)
        )
        >= (rule.trigger_count or 1)
    )


def _recovery_ready(
    rule: EquipmentAlarmRule,
    samples: list[EquipmentAlarmRuleSample],
    timestamp: datetime,
) -> bool:
    if rule.recovery_mode == "immediate":
        return True
    trailing = _trailing_matches(samples, None, None)
    if rule.recovery_mode == "consecutive_points":
        return len(trailing) >= (rule.recovery_count or 1)
    return bool(
        trailing
        and (timestamp - trailing[0].timestamp).total_seconds()
        >= (rule.recovery_duration_seconds or 1)
    )


def _evaluate_rule(
    db: Session,
    rule: EquipmentAlarmRule,
    value: float,
    timestamp: datetime,
) -> None:
    kind, severity, threshold = _classify(rule, value)
    db.add(
        EquipmentAlarmRuleSample(
            equipment_alarm_rule_id=rule.id,
            timestamp=timestamp,
            value=value,
            kind=kind,
            severity=severity,
        )
    )
    db.flush()
    samples = _recent_samples(db, rule.id)
    active = db.scalar(
        select(AlarmEvent)
        .where(
            AlarmEvent.equipment_alarm_rule_id == rule.id,
            AlarmEvent.status != "closed",
        )
        .order_by(AlarmEvent.triggered_at.desc())
        .limit(1)
    )

    if kind is None or severity is None or threshold is None:
        if (
            active is not None
            and active.recovered_at is None
            and _recovery_ready(rule, samples, timestamp)
        ):
            active.recovered_at = timestamp
            active.last_value = value
            active.status = "to_be_closed"
        db.commit()
        return

    ready = _trigger_ready(rule, samples, kind, severity, timestamp)
    if active is not None and active.kind == kind and active.recovered_at is None:
        active.last_value = value
        active.last_triggered_at = timestamp
        active.breach_count += 1
        if ready and severity == "critical":
            active.severity = "critical"
            active.threshold_value = threshold
        if (kind == "high" and value > active.value) or (
            kind == "low" and value < active.value
        ):
            active.value = value
        db.commit()
        return
    if not ready:
        db.commit()
        return
    if active is not None:
        active.recovered_at = timestamp
    event = AlarmEvent(
        kpi_definition_id=None,
        equipment_alarm_rule_id=rule.id,
        kind=kind,
        severity=severity,
        threshold_value=threshold,
        value=value,
        status="open",
        required_action="ack_close",
        triggered_at=timestamp,
        last_value=value,
        last_triggered_at=timestamp,
        breach_count=1,
    )
    db.add(event)
    db.commit()
    logger.info("Equipment alarm rule %d triggered", rule.id)


def evaluate_sensor_rules(
    db: Session,
    sensor: EquipmentSensor,
    point: EquipmentSensorDataPoint,
) -> None:
    rules = db.scalars(
        select(EquipmentAlarmRule).where(
            EquipmentAlarmRule.primary_sensor_id == sensor.id,
            EquipmentAlarmRule.is_enabled.is_(True),
        )
    ).all()
    for rule in rules:
        value = point.value
        if rule.rule_type == "difference":
            secondary = db.scalar(
                select(EquipmentSensorDataPoint)
                .where(
                    EquipmentSensorDataPoint.equipment_sensor_id
                    == rule.secondary_sensor_id,
                    EquipmentSensorDataPoint.timestamp <= point.timestamp,
                )
                .order_by(EquipmentSensorDataPoint.timestamp.desc())
                .limit(1)
            )
            if secondary is None:
                continue
            max_age = max(
                sensor.frequency_seconds,
                rule.secondary_sensor.frequency_seconds,
            ) * 2
            if (point.timestamp - secondary.timestamp).total_seconds() > max_age:
                continue
            value = abs(point.value - secondary.value)
        _evaluate_rule(db, rule, value, point.timestamp)


def generate_next_point(
    db: Session, sensor: EquipmentSensor
) -> EquipmentSensorDataPoint:
    last = _last_point(db, sensor.id)
    point = EquipmentSensorDataPoint(
        equipment_sensor_id=sensor.id,
        timestamp=datetime.now(tz=timezone.utc),
        value=_next_value(sensor, last.value if last else None),
    )
    db.add(point)
    db.commit()
    db.refresh(point)
    evaluate_sensor_rules(db, sensor, point)
    return point


class EquipmentSensorTaskManager:
    def __init__(self) -> None:
        self._tasks: dict[int, asyncio.Task[Any]] = {}
        self._loop: asyncio.AbstractEventLoop | None = None

    async def _run(self, sensor_id: int) -> None:
        while True:
            try:
                with SessionLocal() as db:
                    sensor = db.get(EquipmentSensor, sensor_id)
                    if sensor is None or not sensor.is_live or not sensor.is_active:
                        break
                    frequency = sensor.frequency_seconds
                await asyncio.sleep(frequency)
                with SessionLocal() as db:
                    sensor = db.get(EquipmentSensor, sensor_id)
                    if sensor is None or not sensor.is_live or not sensor.is_active:
                        break
                    generate_next_point(db, sensor)
            except asyncio.CancelledError:
                raise
            except Exception:
                logger.exception("Equipment Sensor simulation failed for %d", sensor_id)

    def start(self, sensor_id: int) -> None:
        def create_task() -> None:
            existing = self._tasks.get(sensor_id)
            if existing and not existing.done():
                return
            self._tasks[sensor_id] = asyncio.create_task(self._run(sensor_id))

        try:
            asyncio.get_running_loop()
        except RuntimeError:
            if self._loop is None or not self._loop.is_running():
                raise RuntimeError("Sensor simulator event loop is unavailable") from None
            self._loop.call_soon_threadsafe(create_task)
        else:
            create_task()

    def stop(self, sensor_id: int) -> None:
        task = self._tasks.pop(sensor_id, None)
        if task and not task.done():
            task.cancel()

    async def resume_all(self) -> None:
        self._loop = asyncio.get_running_loop()
        with SessionLocal() as db:
            ids = db.scalars(
                select(EquipmentSensor.id).where(EquipmentSensor.is_live.is_(True))
            ).all()
        for sensor_id in ids:
            self.start(sensor_id)

    async def stop_all(self) -> None:
        for sensor_id in list(self._tasks):
            self.stop(sensor_id)


equipment_sensor_task_manager = EquipmentSensorTaskManager()
