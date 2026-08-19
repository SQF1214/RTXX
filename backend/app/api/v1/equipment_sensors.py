from __future__ import annotations

from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.equipment_sensor import (
    EquipmentAlarmRule,
    EquipmentSensor,
    EquipmentSensorDataPoint,
)
from app.models.machine_structure import MachineEquipment
from app.models.system_setting import AlertType, SensorType
from app.models.user import User
from app.schemas.equipment_sensor import (
    EquipmentSensorCreate,
    EquipmentAlarmRuleInput,
    EquipmentAlarmRuleOut,
    EquipmentSensorDataPointOut,
    EquipmentSensorOut,
    EquipmentSensorUpdate,
)
from app.services.equipment_sensor import (
    equipment_sensor_task_manager,
    generate_next_point,
)


router = APIRouter()


def require_equipment(db: Session, equipment_id: int) -> MachineEquipment:
    equipment = db.get(MachineEquipment, equipment_id)
    if equipment is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Machine Equipment not found",
        )
    return equipment


def require_sensor(
    db: Session, equipment_id: int, sensor_id: int
) -> EquipmentSensor:
    sensor = db.scalar(
        select(EquipmentSensor).where(
            EquipmentSensor.id == sensor_id,
            EquipmentSensor.machine_equipment_id == equipment_id,
        )
    )
    if sensor is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Equipment sensor not found",
        )
    return sensor


def commit_or_conflict(db: Session) -> None:
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Sensor ID or alarm rule name already exists",
        ) from None


def require_active_type(
    db: Session,
    model: type[SensorType] | type[AlertType],
    item_id: int,
) -> SensorType | AlertType:
    item = db.get(model, item_id)
    if item is None or not item.is_active:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Selected type does not exist or is inactive",
        )
    return item


@router.get(
    "/machine-equipments/{equipment_id}/sensors",
    response_model=list[EquipmentSensorOut],
)
def list_equipment_sensors(
    equipment_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[EquipmentSensor]:
    del current_user
    require_equipment(db, equipment_id)
    return list(
        db.scalars(
            select(EquipmentSensor)
            .where(EquipmentSensor.machine_equipment_id == equipment_id)
            .options(selectinload(EquipmentSensor.sensor_type_definition))
            .order_by(EquipmentSensor.sensor_id)
        ).all()
    )


@router.post(
    "/machine-equipments/{equipment_id}/sensors",
    response_model=EquipmentSensorOut,
    status_code=status.HTTP_201_CREATED,
)
def create_equipment_sensor(
    equipment_id: int,
    payload: EquipmentSensorCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> EquipmentSensor:
    require_equipment(db, equipment_id)
    require_active_type(db, SensorType, payload.sensor_type_id)
    sensor = EquipmentSensor(
        machine_equipment_id=equipment_id,
        sensor_id=payload.sensor_id.strip().upper(),
        name=payload.name.strip(),
        sensor_type_id=payload.sensor_type_id,
        unit=payload.unit.strip() if payload.unit else None,
        simulation_min=payload.simulation_min,
        simulation_max=payload.simulation_max,
        simulation_pattern=payload.simulation_pattern,
        decimal_places=payload.decimal_places,
        frequency_seconds=payload.frequency_seconds,
        notes=payload.notes.strip() if payload.notes else None,
        is_active=payload.is_active,
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    db.add(sensor)
    commit_or_conflict(db)
    db.refresh(sensor)
    return sensor


@router.patch(
    "/machine-equipments/{equipment_id}/sensors/{sensor_id}",
    response_model=EquipmentSensorOut,
)
def update_equipment_sensor(
    equipment_id: int,
    sensor_id: int,
    payload: EquipmentSensorUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> EquipmentSensor:
    require_equipment(db, equipment_id)
    sensor = require_sensor(db, equipment_id, sensor_id)
    changes = payload.model_dump(exclude_unset=True)
    if "sensor_type_id" in changes and changes["sensor_type_id"] is not None:
        require_active_type(db, SensorType, changes["sensor_type_id"])
    for field in ("sensor_id", "name", "unit"):
        if field in changes:
            value = changes[field]
            if value is not None:
                value = value.strip()
            changes[field] = value.upper() if field == "sensor_id" and value else value
    if "notes" in changes:
        changes["notes"] = changes["notes"].strip() if changes["notes"] else None
    next_min = changes.get("simulation_min", sensor.simulation_min)
    next_max = changes.get("simulation_max", sensor.simulation_max)
    if next_min >= next_max:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Simulation minimum must be below maximum",
        )
    for field, value in changes.items():
        setattr(sensor, field, value)
    sensor.updated_by_id = current_user.id
    commit_or_conflict(db)
    db.refresh(sensor)
    return sensor


@router.delete(
    "/machine-equipments/{equipment_id}/sensors/{sensor_id}",
    status_code=status.HTTP_204_NO_CONTENT,
)
def delete_equipment_sensor(
    equipment_id: int,
    sensor_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    require_equipment(db, equipment_id)
    sensor = require_sensor(db, equipment_id, sensor_id)
    equipment_sensor_task_manager.stop(sensor.id)
    db.delete(sensor)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get(
    "/machine-equipments/{equipment_id}/sensors/{sensor_id}/data",
    response_model=list[EquipmentSensorDataPointOut],
)
def list_sensor_data(
    equipment_id: int,
    sensor_id: int,
    limit: int = Query(default=10_000, ge=1, le=10_000),
    minutes: int = Query(default=5, ge=1, le=1440),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[EquipmentSensorDataPoint]:
    del current_user
    sensor = require_sensor(db, equipment_id, sensor_id)
    cutoff = datetime.now(tz=timezone.utc) - timedelta(minutes=minutes)
    return list(
        reversed(
            db.scalars(
                select(EquipmentSensorDataPoint)
                .where(
                    EquipmentSensorDataPoint.equipment_sensor_id == sensor.id,
                    EquipmentSensorDataPoint.timestamp >= cutoff,
                )
                .order_by(EquipmentSensorDataPoint.timestamp.desc())
                .limit(limit)
            ).all()
        )
    )


@router.post(
    "/machine-equipments/{equipment_id}/sensors/{sensor_id}/live/start",
    response_model=EquipmentSensorOut,
)
def start_sensor_live(
    equipment_id: int,
    sensor_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> EquipmentSensor:
    del current_user
    sensor = require_sensor(db, equipment_id, sensor_id)
    if not sensor.is_active:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Activate the Sensor before starting simulation",
        )
    sensor.is_live = True
    db.commit()
    generate_next_point(db, sensor)
    equipment_sensor_task_manager.start(sensor.id)
    db.refresh(sensor)
    return sensor


@router.post(
    "/machine-equipments/{equipment_id}/sensors/{sensor_id}/live/stop",
    response_model=EquipmentSensorOut,
)
def stop_sensor_live(
    equipment_id: int,
    sensor_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> EquipmentSensor:
    del current_user
    sensor = require_sensor(db, equipment_id, sensor_id)
    sensor.is_live = False
    db.commit()
    equipment_sensor_task_manager.stop(sensor.id)
    db.refresh(sensor)
    return sensor


def require_rule(
    db: Session, equipment_id: int, rule_id: int
) -> EquipmentAlarmRule:
    rule = db.scalar(
        select(EquipmentAlarmRule).where(
            EquipmentAlarmRule.id == rule_id,
            EquipmentAlarmRule.machine_equipment_id == equipment_id,
        )
    )
    if rule is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Equipment alarm rule not found",
        )
    return rule


def validate_rule_sensors(
    db: Session, equipment_id: int, payload: EquipmentAlarmRuleInput
) -> None:
    sensor_ids = [payload.primary_sensor_id]
    if payload.secondary_sensor_id is not None:
        sensor_ids.append(payload.secondary_sensor_id)
    count = len(
        db.scalars(
            select(EquipmentSensor.id).where(
                EquipmentSensor.machine_equipment_id == equipment_id,
                EquipmentSensor.id.in_(sensor_ids),
            )
        ).all()
    )
    if count != len(set(sensor_ids)):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Alarm rule Sensors must belong to the selected Equipment",
        )


def validate_alert_type(db: Session, payload: EquipmentAlarmRuleInput) -> None:
    if payload.alert_type_id is None:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Select an Alert Type",
        )
    require_active_type(db, AlertType, payload.alert_type_id)


def apply_rule(
    rule: EquipmentAlarmRule,
    payload: EquipmentAlarmRuleInput,
    user_id: int,
) -> None:
    for field, value in payload.model_dump().items():
        if field == "name":
            value = value.strip()
        setattr(rule, field, value)
    rule.updated_by_id = user_id


@router.get(
    "/machine-equipments/{equipment_id}/alarm-rules",
    response_model=list[EquipmentAlarmRuleOut],
)
def list_alarm_rules(
    equipment_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[EquipmentAlarmRule]:
    del current_user
    require_equipment(db, equipment_id)
    return list(
        db.scalars(
            select(EquipmentAlarmRule)
            .where(EquipmentAlarmRule.machine_equipment_id == equipment_id)
            .options(selectinload(EquipmentAlarmRule.alert_type_definition))
            .order_by(EquipmentAlarmRule.name)
        ).all()
    )


@router.post(
    "/machine-equipments/{equipment_id}/alarm-rules",
    response_model=EquipmentAlarmRuleOut,
    status_code=status.HTTP_201_CREATED,
)
def create_alarm_rule(
    equipment_id: int,
    payload: EquipmentAlarmRuleInput,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> EquipmentAlarmRule:
    require_equipment(db, equipment_id)
    validate_alert_type(db, payload)
    validate_rule_sensors(db, equipment_id, payload)
    rule = EquipmentAlarmRule(
        machine_equipment_id=equipment_id,
        created_by_id=current_user.id,
    )
    apply_rule(rule, payload, current_user.id)
    db.add(rule)
    commit_or_conflict(db)
    db.refresh(rule)
    return rule


@router.put(
    "/machine-equipments/{equipment_id}/alarm-rules/{rule_id}",
    response_model=EquipmentAlarmRuleOut,
)
def update_alarm_rule(
    equipment_id: int,
    rule_id: int,
    payload: EquipmentAlarmRuleInput,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> EquipmentAlarmRule:
    require_equipment(db, equipment_id)
    validate_alert_type(db, payload)
    validate_rule_sensors(db, equipment_id, payload)
    rule = require_rule(db, equipment_id, rule_id)
    apply_rule(rule, payload, current_user.id)
    commit_or_conflict(db)
    db.refresh(rule)
    return rule


@router.delete(
    "/machine-equipments/{equipment_id}/alarm-rules/{rule_id}",
    status_code=status.HTTP_204_NO_CONTENT,
)
def delete_alarm_rule(
    equipment_id: int,
    rule_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    require_equipment(db, equipment_id)
    rule = require_rule(db, equipment_id, rule_id)
    db.delete(rule)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
