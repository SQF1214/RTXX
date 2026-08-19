from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Response, status
from sqlalchemy import select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.machine_structure import (
    MachineEquipment,
    MachineFunctionLocation,
    MachineStructureAssignment,
    MachineStructureTemplate,
    MachineStructureTemplateEquipment,
    MachineStructureTemplateFunctionLocation,
)
from app.models.master_data import HighPerformanceTeam, Machine
from app.models.user import User
from app.schemas.machine_structure import (
    AssignMachineStructureInput,
    FunctionLocationInput,
    MachineStructureOut,
    MachineStructureTemplateInput,
    MachineStructureTemplateOut,
    MachineStructureUpdate,
)


router = APIRouter()


def template_options():
    return selectinload(MachineStructureTemplate.function_locations).selectinload(
        MachineStructureTemplateFunctionLocation.equipments
    )


def assignment_options():
    return selectinload(MachineStructureAssignment.function_locations).selectinload(
        MachineFunctionLocation.equipments
    ).selectinload(MachineEquipment.sensors)


def require_hpt(db: Session, hpt_id: int) -> HighPerformanceTeam:
    hpt = db.get(HighPerformanceTeam, hpt_id)
    if hpt is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="HPT not found")
    return hpt


def require_machine(db: Session, machine_id: int) -> Machine:
    machine = db.get(Machine, machine_id)
    if machine is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Machine not found")
    return machine


def require_template(db: Session, template_id: int) -> MachineStructureTemplate:
    template = db.scalar(
        select(MachineStructureTemplate)
        .where(MachineStructureTemplate.id == template_id)
        .options(template_options())
    )
    if template is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Machine structure template not found",
        )
    return template


def commit_or_conflict(db: Session) -> None:
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Function Location and Equipment names must be unique within their parent",
        ) from None


def template_location(payload: FunctionLocationInput) -> MachineStructureTemplateFunctionLocation:
    return MachineStructureTemplateFunctionLocation(
        name=payload.name.strip(),
        display_order=payload.display_order,
        equipments=[
            MachineStructureTemplateEquipment(
                name=equipment.name.strip(),
                display_order=equipment.display_order,
            )
            for equipment in payload.equipments
        ],
    )


def machine_location(payload: FunctionLocationInput) -> MachineFunctionLocation:
    return MachineFunctionLocation(
        name=payload.name.strip(),
        display_order=payload.display_order,
        equipments=[
            MachineEquipment(
                name=equipment.name.strip(),
                display_order=equipment.display_order,
            )
            for equipment in payload.equipments
        ],
    )


def reconcile_machine_locations(
    db: Session,
    assignment: MachineStructureAssignment,
    payloads: list[FunctionLocationInput],
) -> None:
    existing_locations = {location.id: location for location in assignment.function_locations}
    retained_location_ids = {item.id for item in payloads if item.id is not None}
    if len(retained_location_ids) != sum(item.id is not None for item in payloads):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Function Location is duplicated in the submitted structure",
        )
    if not retained_location_ids.issubset(existing_locations):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Function Location does not belong to this Machine",
        )

    for location_id, location in existing_locations.items():
        if location_id not in retained_location_ids:
            db.delete(location)
    db.flush()

    retained_payloads: list[
        tuple[MachineFunctionLocation, FunctionLocationInput, dict[int, MachineEquipment]]
    ] = []
    for item in payloads:
        if item.id is None:
            continue
        location = existing_locations[item.id]
        existing_equipments = {equipment.id: equipment for equipment in location.equipments}
        retained_equipment_ids = {
            equipment.id for equipment in item.equipments if equipment.id is not None
        }
        if len(retained_equipment_ids) != sum(
            equipment.id is not None for equipment in item.equipments
        ):
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Equipment is duplicated in the submitted structure",
            )
        if not retained_equipment_ids.issubset(existing_equipments):
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Equipment does not belong to this Function Location",
            )
        for equipment_id, equipment in existing_equipments.items():
            if equipment_id not in retained_equipment_ids:
                db.delete(equipment)
        retained_payloads.append((location, item, existing_equipments))
    db.flush()

    for item in payloads:
        if item.id is None:
            assignment.function_locations.append(machine_location(item))
            continue
        location, _, existing_equipments = next(
            entry for entry in retained_payloads if entry[0].id == item.id
        )
        location.name = item.name.strip()
        location.display_order = item.display_order
        for equipment_item in item.equipments:
            if equipment_item.id is None:
                location.equipments.append(
                    MachineEquipment(
                        name=equipment_item.name.strip(),
                        display_order=equipment_item.display_order,
                    )
                )
                continue
            equipment = existing_equipments[equipment_item.id]
            equipment.name = equipment_item.name.strip()
            equipment.display_order = equipment_item.display_order


@router.get(
    "/hpts/{hpt_id}/templates",
    response_model=list[MachineStructureTemplateOut],
)
def list_templates(
    hpt_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[MachineStructureTemplate]:
    del current_user
    require_hpt(db, hpt_id)
    return list(
        db.scalars(
            select(MachineStructureTemplate)
            .where(MachineStructureTemplate.hpt_id == hpt_id)
            .options(template_options())
            .order_by(MachineStructureTemplate.name)
        )
        .unique()
        .all()
    )


@router.post(
    "/hpts/{hpt_id}/templates",
    response_model=MachineStructureTemplateOut,
    status_code=status.HTTP_201_CREATED,
)
def create_template(
    hpt_id: int,
    payload: MachineStructureTemplateInput,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineStructureTemplate:
    require_hpt(db, hpt_id)
    template = MachineStructureTemplate(
        hpt_id=hpt_id,
        name=payload.name.strip(),
        description=payload.description.strip() if payload.description else None,
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
        function_locations=[template_location(item) for item in payload.function_locations],
    )
    db.add(template)
    commit_or_conflict(db)
    return require_template(db, template.id)


@router.put(
    "/templates/{template_id}",
    response_model=MachineStructureTemplateOut,
)
def update_template(
    template_id: int,
    payload: MachineStructureTemplateInput,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineStructureTemplate:
    template = require_template(db, template_id)
    template.name = payload.name.strip()
    template.description = payload.description.strip() if payload.description else None
    template.updated_by_id = current_user.id
    for location in list(template.function_locations):
        db.delete(location)
    db.flush()
    template.function_locations = [
        template_location(item) for item in payload.function_locations
    ]
    commit_or_conflict(db)
    return require_template(db, template.id)


@router.delete("/templates/{template_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_template(
    template_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    template = require_template(db, template_id)
    db.delete(template)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.get(
    "/machines/{machine_id}",
    response_model=MachineStructureOut | None,
)
def get_machine_structure(
    machine_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineStructureAssignment | None:
    del current_user
    require_machine(db, machine_id)
    return db.scalar(
        select(MachineStructureAssignment)
        .where(MachineStructureAssignment.machine_id == machine_id)
        .options(assignment_options())
    )


@router.post(
    "/machines/{machine_id}/assign",
    response_model=MachineStructureOut,
)
def assign_template(
    machine_id: int,
    payload: AssignMachineStructureInput,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineStructureAssignment:
    machine = require_machine(db, machine_id)
    template = require_template(db, payload.template_id)
    if template.hpt_id != machine.hpt_id:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="A Machine can only use a structure template from its own HPT",
        )
    existing = db.scalar(
        select(MachineStructureAssignment).where(
            MachineStructureAssignment.machine_id == machine_id
        )
    )
    if existing is not None:
        db.delete(existing)
        db.flush()
    assignment = MachineStructureAssignment(
        machine_id=machine_id,
        source_template_id=template.id,
        source_template_name=template.name,
        assigned_by_id=current_user.id,
        function_locations=[
            machine_location(
                FunctionLocationInput(
                    name=location.name,
                    display_order=location.display_order,
                    equipments=[
                        {
                            "name": equipment.name,
                            "display_order": equipment.display_order,
                        }
                        for equipment in location.equipments
                    ],
                )
            )
            for location in template.function_locations
        ],
    )
    db.add(assignment)
    commit_or_conflict(db)
    return db.scalar(
        select(MachineStructureAssignment)
        .where(MachineStructureAssignment.id == assignment.id)
        .options(assignment_options())
    )


@router.put(
    "/machines/{machine_id}",
    response_model=MachineStructureOut,
)
def update_machine_structure(
    machine_id: int,
    payload: MachineStructureUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineStructureAssignment:
    del current_user
    require_machine(db, machine_id)
    assignment = db.scalar(
        select(MachineStructureAssignment)
        .where(MachineStructureAssignment.machine_id == machine_id)
        .options(assignment_options())
    )
    if assignment is None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Assign a structure template before customizing this Machine",
        )
    reconcile_machine_locations(db, assignment, payload.function_locations)
    commit_or_conflict(db)
    return db.scalar(
        select(MachineStructureAssignment)
        .where(MachineStructureAssignment.id == assignment.id)
        .options(assignment_options())
    )


@router.delete("/machines/{machine_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_machine_structure(
    machine_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    require_machine(db, machine_id)
    assignment = db.scalar(
        select(MachineStructureAssignment).where(
            MachineStructureAssignment.machine_id == machine_id
        )
    )
    if assignment is not None:
        db.delete(assignment)
        db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
