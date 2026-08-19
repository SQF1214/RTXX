from __future__ import annotations

from sqlalchemy import or_, select
from sqlalchemy.orm import Session, selectinload

from app.models.system_setting import AlarmChecklistTemplate


def resolve_alarm_checklist(
    db: Session,
    *,
    sensor_type_id: int | None,
    alert_type_id: int | None,
) -> tuple[list[dict[str, object]], list[str]]:
    if sensor_type_id is None and alert_type_id is None:
        return [], []

    base = (
        select(AlarmChecklistTemplate)
        .where(AlarmChecklistTemplate.is_active.is_(True))
        .options(selectinload(AlarmChecklistTemplate.items))
        .order_by(AlarmChecklistTemplate.name)
    )
    if sensor_type_id is not None and alert_type_id is not None:
        exact = db.scalar(
            base.where(
                AlarmChecklistTemplate.sensor_type_id == sensor_type_id,
                AlarmChecklistTemplate.alert_type_id == alert_type_id,
            )
        )
        if exact is not None:
            return _template_items([exact])

    fallback_conditions = []
    if sensor_type_id is not None:
        fallback_conditions.append(
            (
                AlarmChecklistTemplate.sensor_type_id == sensor_type_id
            )
            & AlarmChecklistTemplate.alert_type_id.is_(None)
        )
    if alert_type_id is not None:
        fallback_conditions.append(
            (
                AlarmChecklistTemplate.alert_type_id == alert_type_id
            )
            & AlarmChecklistTemplate.sensor_type_id.is_(None)
        )
    if not fallback_conditions:
        return [], []
    templates = list(db.scalars(base.where(or_(*fallback_conditions))).all())
    return _template_items(templates)


def _template_items(
    templates: list[AlarmChecklistTemplate],
) -> tuple[list[dict[str, object]], list[str]]:
    items = [
        {
            "key": f"checklist_item_{item.id}",
            "label": item.label,
            "is_required": item.is_required,
        }
        for template in templates
        for item in template.items
    ]
    return items, [template.name for template in templates]
