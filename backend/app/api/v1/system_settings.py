from __future__ import annotations

from typing import TypeVar

from fastapi import APIRouter, Depends, HTTPException, Response, status
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.equipment_sensor import EquipmentAlarmRule, EquipmentSensor
from app.models.system_setting import (
    AlarmChecklistTemplate,
    AlarmChecklistTemplateItem,
    AlertType,
    SensorType,
)
from app.models.user import User
from app.schemas.system_setting import (
    ChecklistTemplateInput,
    ChecklistTemplateOut,
    SettingTypeCreate,
    SettingTypeOut,
    SettingTypeUpdate,
)

router = APIRouter()
SettingType = TypeVar(
    "SettingType", SensorType, AlertType, AlarmChecklistTemplate
)


def _get_or_404(db: Session, model: type[SettingType], item_id: int) -> SettingType:
    item = db.get(model, item_id)
    if item is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, detail="Setting type not found"
        )
    return item


def _commit_or_conflict(db: Session) -> None:
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="A type with this name already exists",
        ) from None


def _create_type(
    db: Session, model: type[SettingType], payload: SettingTypeCreate
) -> SettingType:
    item = model(name=payload.name.strip())
    db.add(item)
    _commit_or_conflict(db)
    db.refresh(item)
    return item


def _update_type(
    db: Session,
    model: type[SettingType],
    item_id: int,
    payload: SettingTypeUpdate,
) -> SettingType:
    item = _get_or_404(db, model, item_id)
    changes = payload.model_dump(exclude_unset=True)
    if "name" in changes and changes["name"] is not None:
        changes["name"] = changes["name"].strip()
    for field, value in changes.items():
        setattr(item, field, value)
    _commit_or_conflict(db)
    db.refresh(item)
    return item


@router.get("/sensor-types", response_model=list[SettingTypeOut])
def list_sensor_types(
    db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> list[SensorType]:
    del current_user
    return list(db.scalars(select(SensorType).order_by(SensorType.name)).all())


@router.post(
    "/sensor-types",
    response_model=SettingTypeOut,
    status_code=status.HTTP_201_CREATED,
)
def create_sensor_type(
    payload: SettingTypeCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> SensorType:
    del current_user
    return _create_type(db, SensorType, payload)


@router.patch("/sensor-types/{item_id}", response_model=SettingTypeOut)
def update_sensor_type(
    item_id: int,
    payload: SettingTypeUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> SensorType:
    del current_user
    return _update_type(db, SensorType, item_id, payload)


@router.delete("/sensor-types/{item_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_sensor_type(
    item_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    item = _get_or_404(db, SensorType, item_id)
    in_use = db.scalar(
        select(func.count())
        .select_from(EquipmentSensor)
        .where(EquipmentSensor.sensor_type_id == item_id)
    )
    template_use = db.scalar(
        select(func.count())
        .select_from(AlarmChecklistTemplate)
        .where(AlarmChecklistTemplate.sensor_type_id == item_id)
    )
    if in_use or template_use:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Cannot delete a Sensor Type assigned to Sensors",
        )
    db.delete(item)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get("/alert-types", response_model=list[SettingTypeOut])
def list_alert_types(
    db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> list[AlertType]:
    del current_user
    return list(db.scalars(select(AlertType).order_by(AlertType.name)).all())


@router.post(
    "/alert-types",
    response_model=SettingTypeOut,
    status_code=status.HTTP_201_CREATED,
)
def create_alert_type(
    payload: SettingTypeCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> AlertType:
    del current_user
    return _create_type(db, AlertType, payload)


@router.patch("/alert-types/{item_id}", response_model=SettingTypeOut)
def update_alert_type(
    item_id: int,
    payload: SettingTypeUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> AlertType:
    del current_user
    return _update_type(db, AlertType, item_id, payload)


@router.delete("/alert-types/{item_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_alert_type(
    item_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    item = _get_or_404(db, AlertType, item_id)
    in_use = db.scalar(
        select(func.count())
        .select_from(EquipmentAlarmRule)
        .where(EquipmentAlarmRule.alert_type_id == item_id)
    )
    template_use = db.scalar(
        select(func.count())
        .select_from(AlarmChecklistTemplate)
        .where(AlarmChecklistTemplate.alert_type_id == item_id)
    )
    if in_use or template_use:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Cannot delete an Alert Type assigned to Alarm Rules",
        )
    db.delete(item)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


def _validate_template_scope(
    db: Session,
    payload: ChecklistTemplateInput,
    exclude_id: int | None = None,
) -> None:
    if payload.sensor_type_id is not None and db.get(
        SensorType, payload.sensor_type_id
    ) is None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT, detail="Sensor Type not found"
        )
    if payload.alert_type_id is not None and db.get(
        AlertType, payload.alert_type_id
    ) is None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT, detail="Alert Type not found"
        )
    scope_query = select(AlarmChecklistTemplate.id).where(
        AlarmChecklistTemplate.sensor_type_id.is_(payload.sensor_type_id)
        if payload.sensor_type_id is None
        else AlarmChecklistTemplate.sensor_type_id == payload.sensor_type_id,
        AlarmChecklistTemplate.alert_type_id.is_(payload.alert_type_id)
        if payload.alert_type_id is None
        else AlarmChecklistTemplate.alert_type_id == payload.alert_type_id,
    )
    if exclude_id is not None:
        scope_query = scope_query.where(AlarmChecklistTemplate.id != exclude_id)
    if db.scalar(scope_query) is not None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="A Checklist Template already exists for this type scope",
        )


def _apply_template(
    db: Session,
    template: AlarmChecklistTemplate,
    payload: ChecklistTemplateInput,
) -> None:
    template.name = payload.name.strip()
    template.sensor_type_id = payload.sensor_type_id
    template.alert_type_id = payload.alert_type_id
    template.description = (
        payload.description.strip() if payload.description else None
    )
    template.is_active = payload.is_active
    template.items.clear()
    db.flush()
    template.items.extend(
        AlarmChecklistTemplateItem(
            label=item.label.strip(),
            display_order=index,
            is_required=item.is_required,
        )
        for index, item in enumerate(payload.items)
    )


@router.get("/checklist-templates", response_model=list[ChecklistTemplateOut])
def list_checklist_templates(
    db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> list[AlarmChecklistTemplate]:
    del current_user
    return list(
        db.scalars(
            select(AlarmChecklistTemplate)
            .options(
                selectinload(AlarmChecklistTemplate.sensor_type),
                selectinload(AlarmChecklistTemplate.alert_type),
                selectinload(AlarmChecklistTemplate.items),
            )
            .order_by(AlarmChecklistTemplate.name)
        ).all()
    )


@router.post(
    "/checklist-templates",
    response_model=ChecklistTemplateOut,
    status_code=status.HTTP_201_CREATED,
)
def create_checklist_template(
    payload: ChecklistTemplateInput,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> AlarmChecklistTemplate:
    del current_user
    _validate_template_scope(db, payload)
    template = AlarmChecklistTemplate()
    db.add(template)
    _apply_template(db, template, payload)
    _commit_or_conflict(db)
    return db.scalar(
        select(AlarmChecklistTemplate)
        .where(AlarmChecklistTemplate.id == template.id)
        .options(
            selectinload(AlarmChecklistTemplate.sensor_type),
            selectinload(AlarmChecklistTemplate.alert_type),
            selectinload(AlarmChecklistTemplate.items),
        )
    )


@router.put(
    "/checklist-templates/{template_id}",
    response_model=ChecklistTemplateOut,
)
def update_checklist_template(
    template_id: int,
    payload: ChecklistTemplateInput,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> AlarmChecklistTemplate:
    del current_user
    template = _get_or_404(db, AlarmChecklistTemplate, template_id)
    _validate_template_scope(db, payload, exclude_id=template_id)
    _apply_template(db, template, payload)
    _commit_or_conflict(db)
    return db.scalar(
        select(AlarmChecklistTemplate)
        .where(AlarmChecklistTemplate.id == template.id)
        .options(
            selectinload(AlarmChecklistTemplate.sensor_type),
            selectinload(AlarmChecklistTemplate.alert_type),
            selectinload(AlarmChecklistTemplate.items),
        )
    )


@router.delete(
    "/checklist-templates/{template_id}", status_code=status.HTTP_204_NO_CONTENT
)
def delete_checklist_template(
    template_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    template = _get_or_404(db, AlarmChecklistTemplate, template_id)
    db.delete(template)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
