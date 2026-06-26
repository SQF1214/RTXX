from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import Integer, case, func, select
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.user import User
from app.models.whywhy import (
    WhyWhyComponent,
    WhyWhyEquipment,
    WhyWhyFailureMode,
    WhyWhyMachine,
    WhyWhyMachineType,
    WhyWhyNode,
    WhyWhyReport,
    WhyWhyTask,
)
from app.schemas.whywhy import (
    CodedNodeCreate,
    CodedNodeUpdate,
    ComponentNode,
    EquipmentNode,
    FailureModeCreate,
    FailureModeNode,
    FailureModeUpdate,
    MachineNode,
    MachineTypeNode,
    NamedNodeCreate,
    NamedNodeUpdate,
    OkResponse,
    ReportCreate,
    ReportDetail,
    ReportListItem,
    ReportUpdate,
    TaskCreate,
    TaskOut,
    TaskSummary,
    WhyNodeCreate,
    WhyNodeOut,
    WhyNodeUpdate,
    WhyWhyTree,
)
from app.services.whywhy import (
    clone_report_content,
    failure_mode_location,
    next_report_version,
    recompute_root_causes,
    report_task_summary,
    task_is_completed,
    utcnow,
)

router = APIRouter()


# --------------------------------------------------------------------------- #
# Helpers
# --------------------------------------------------------------------------- #
def _require(db: Session, model, entity_id: int, label: str):
    entity = db.get(model, entity_id)
    if entity is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"{label} not found")
    return entity


def _report_counts(db: Session) -> dict[int, dict[str, int]]:
    """Per failure-mode report counts: total and open (status != submitted)."""
    rows = db.execute(
        select(
            WhyWhyReport.failure_mode_id,
            func.count(WhyWhyReport.id),
            func.sum(case((WhyWhyReport.status != "submitted", 1), else_=0)).cast(Integer),
        ).group_by(WhyWhyReport.failure_mode_id)
    ).all()
    out: dict[int, dict[str, int]] = {}
    for fm_id, total, open_count in rows:
        out[fm_id] = {"total": int(total or 0), "open": int(open_count or 0)}
    return out


# --------------------------------------------------------------------------- #
# Master-data tree
# --------------------------------------------------------------------------- #
@router.get("/tree", response_model=WhyWhyTree)
def get_tree(db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> WhyWhyTree:
    machine_types = (
        db.scalars(
            select(WhyWhyMachineType).options(
                selectinload(WhyWhyMachineType.machines)
                .selectinload(WhyWhyMachine.components)
                .selectinload(WhyWhyComponent.equipments)
                .selectinload(WhyWhyEquipment.failure_modes)
            )
        )
        .unique()
        .all()
    )
    counts = _report_counts(db)

    def fm_node(fm: WhyWhyFailureMode) -> FailureModeNode:
        c = counts.get(fm.id, {"total": 0, "open": 0})
        return FailureModeNode(
            id=fm.id,
            code=fm.code,
            failure_mode=fm.failure_mode,
            description=fm.description,
            sort_order=fm.sort_order,
            report_count=c["total"],
            open_report_count=c["open"],
        )

    def sort(items, key="sort_order"):
        return sorted(items, key=lambda x: (getattr(x, key), x.id))

    items = [
        MachineTypeNode(
            id=mt.id,
            code=mt.code,
            name=mt.name,
            sort_order=mt.sort_order,
            is_active=mt.is_active,
            machines=[
                MachineNode(
                    id=m.id,
                    code=m.code,
                    name=m.name,
                    sort_order=m.sort_order,
                    is_active=m.is_active,
                    components=[
                        ComponentNode(
                            id=cp.id,
                            code=cp.code,
                            name=cp.name,
                            sort_order=cp.sort_order,
                            is_active=cp.is_active,
                            equipments=[
                                EquipmentNode(
                                    id=eq.id,
                                    code=eq.code,
                                    name=eq.name,
                                    sort_order=eq.sort_order,
                                    is_active=eq.is_active,
                                    failure_modes=[fm_node(fm) for fm in sort(eq.failure_modes)],
                                )
                                for eq in sort(cp.equipments)
                            ],
                        )
                        for cp in sort(m.components)
                    ],
                )
                for m in sort(mt.machines)
            ],
        )
        for mt in sort(machine_types)
    ]
    return WhyWhyTree(items=items)


# ---- Machine types -------------------------------------------------------- #
@router.post("/machine-types", response_model=dict, status_code=201)
def create_machine_type(
    payload: NamedNodeCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    row = WhyWhyMachineType(
        code=(payload.code or "").strip() or None,
        name=payload.name.strip(),
        sort_order=payload.sort_order,
    )
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/machine-types/{type_id}", response_model=OkResponse)
def update_machine_type(
    type_id: int, payload: NamedNodeUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyMachineType, type_id, "Machine type")
    if payload.code is not None:
        row.code = payload.code.strip() or None
    if payload.name is not None:
        row.name = payload.name.strip()
    if payload.sort_order is not None:
        row.sort_order = payload.sort_order
    if payload.is_active is not None:
        row.is_active = payload.is_active
    db.commit()
    return OkResponse()


@router.delete("/machine-types/{type_id}", response_model=OkResponse)
def delete_machine_type(
    type_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyMachineType, type_id, "Machine type")
    db.delete(row)
    db.commit()
    return OkResponse()


# ---- Machines ------------------------------------------------------------- #
@router.post("/machine-types/{type_id}/machines", response_model=dict, status_code=201)
def create_machine(
    type_id: int, payload: CodedNodeCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    _require(db, WhyWhyMachineType, type_id, "Machine type")
    row = WhyWhyMachine(
        machine_type_id=type_id,
        code=payload.code.strip(),
        name=(payload.name or "").strip() or None,
        sort_order=payload.sort_order,
    )
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/machines/{machine_id}", response_model=OkResponse)
def update_machine(
    machine_id: int, payload: CodedNodeUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyMachine, machine_id, "Machine")
    if payload.code is not None:
        row.code = payload.code.strip()
    if payload.name is not None:
        row.name = payload.name.strip() or None
    if payload.sort_order is not None:
        row.sort_order = payload.sort_order
    if payload.is_active is not None:
        row.is_active = payload.is_active
    db.commit()
    return OkResponse()


@router.delete("/machines/{machine_id}", response_model=OkResponse)
def delete_machine(
    machine_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyMachine, machine_id, "Machine")
    db.delete(row)
    db.commit()
    return OkResponse()


# ---- Components ----------------------------------------------------------- #
@router.post("/machines/{machine_id}/components", response_model=dict, status_code=201)
def create_component(
    machine_id: int, payload: NamedNodeCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    _require(db, WhyWhyMachine, machine_id, "Machine")
    row = WhyWhyComponent(
        machine_id=machine_id,
        code=(payload.code or "").strip() or None,
        name=payload.name.strip(),
        sort_order=payload.sort_order,
    )
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/components/{component_id}", response_model=OkResponse)
def update_component(
    component_id: int, payload: NamedNodeUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyComponent, component_id, "Component")
    if payload.code is not None:
        row.code = payload.code.strip() or None
    if payload.name is not None:
        row.name = payload.name.strip()
    if payload.sort_order is not None:
        row.sort_order = payload.sort_order
    if payload.is_active is not None:
        row.is_active = payload.is_active
    db.commit()
    return OkResponse()


@router.delete("/components/{component_id}", response_model=OkResponse)
def delete_component(
    component_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyComponent, component_id, "Component")
    db.delete(row)
    db.commit()
    return OkResponse()


# ---- Equipments ----------------------------------------------------------- #
@router.post("/components/{component_id}/equipments", response_model=dict, status_code=201)
def create_equipment(
    component_id: int, payload: CodedNodeCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    _require(db, WhyWhyComponent, component_id, "Component")
    row = WhyWhyEquipment(
        component_id=component_id,
        code=payload.code.strip(),
        name=(payload.name or "").strip() or None,
        sort_order=payload.sort_order,
    )
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/equipments/{equipment_id}", response_model=OkResponse)
def update_equipment(
    equipment_id: int, payload: CodedNodeUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyEquipment, equipment_id, "Equipment")
    if payload.code is not None:
        row.code = payload.code.strip()
    if payload.name is not None:
        row.name = payload.name.strip() or None
    if payload.sort_order is not None:
        row.sort_order = payload.sort_order
    if payload.is_active is not None:
        row.is_active = payload.is_active
    db.commit()
    return OkResponse()


@router.delete("/equipments/{equipment_id}", response_model=OkResponse)
def delete_equipment(
    equipment_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyEquipment, equipment_id, "Equipment")
    db.delete(row)
    db.commit()
    return OkResponse()


# ---- Failure modes -------------------------------------------------------- #
@router.post("/equipments/{equipment_id}/failure-modes", response_model=dict, status_code=201)
def create_failure_mode(
    equipment_id: int, payload: FailureModeCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    _require(db, WhyWhyEquipment, equipment_id, "Equipment")
    row = WhyWhyFailureMode(
        equipment_id=equipment_id,
        code=(payload.code or "").strip() or None,
        failure_mode=payload.failure_mode.strip(),
        description=payload.description,
        sort_order=payload.sort_order,
    )
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/failure-modes/{fm_id}", response_model=OkResponse)
def update_failure_mode(
    fm_id: int, payload: FailureModeUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyFailureMode, fm_id, "Failure mode")
    if payload.code is not None:
        row.code = payload.code.strip() or None
    if payload.failure_mode is not None:
        row.failure_mode = payload.failure_mode.strip()
    if payload.description is not None:
        row.description = payload.description
    if payload.sort_order is not None:
        row.sort_order = payload.sort_order
    db.commit()
    return OkResponse()


@router.delete("/failure-modes/{fm_id}", response_model=OkResponse)
def delete_failure_mode(
    fm_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyFailureMode, fm_id, "Failure mode")
    db.delete(row)
    db.commit()
    return OkResponse()


# --------------------------------------------------------------------------- #
# Reports
# --------------------------------------------------------------------------- #
@router.get("/failure-modes/{fm_id}/reports", response_model=list[ReportListItem])
def list_reports(
    fm_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> list[ReportListItem]:
    _require(db, WhyWhyFailureMode, fm_id, "Failure mode")
    reports = db.scalars(
        select(WhyWhyReport)
        .where(WhyWhyReport.failure_mode_id == fm_id)
        .options(selectinload(WhyWhyReport.tasks))
        .order_by(WhyWhyReport.version.desc())
    ).all()
    return [
        ReportListItem(
            id=r.id,
            failure_mode_id=r.failure_mode_id,
            title=r.title,
            version=r.version,
            status=r.status,
            reporter=r.reporter,
            occurred_at=r.occurred_at,
            updated_at=r.updated_at,
            task_summary=TaskSummary(**report_task_summary(r)),
        )
        for r in reports
    ]


@router.post("/failure-modes/{fm_id}/reports", response_model=dict, status_code=201)
def create_report(
    fm_id: int,
    payload: ReportCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> dict:
    _require(db, WhyWhyFailureMode, fm_id, "Failure mode")
    version = next_report_version(db, fm_id)
    report = WhyWhyReport(
        failure_mode_id=fm_id,
        title=payload.title.strip() or "Why-Why Report",
        version=version,
        status="draft",
        created_by_id=current_user.id,
    )
    db.add(report)
    db.flush()

    # Carry over content from the latest previous version, if any.
    previous = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.failure_mode_id == fm_id, WhyWhyReport.id != report.id)
        .options(
            selectinload(WhyWhyReport.why_nodes),
            selectinload(WhyWhyReport.tasks),
        )
        .order_by(WhyWhyReport.version.desc())
        .limit(1)
    )
    if previous is not None:
        report.incident_description = previous.incident_description
        report.problem_statement = previous.problem_statement
        report.impact = previous.impact
        report.yy_summary = previous.yy_summary
        clone_report_content(db, previous, report)
        db.flush()
        recompute_root_causes(db, report.id)

    db.commit()
    return {"id": report.id, "version": report.version}


def _build_detail(db: Session, report: WhyWhyReport) -> ReportDetail:
    fm = db.get(WhyWhyFailureMode, report.failure_mode_id)
    loc = failure_mode_location(db, fm) if fm else {}
    why_nodes = sorted(report.why_nodes, key=lambda n: (n.level, n.sort_order, n.id))
    return ReportDetail(
        id=report.id,
        failure_mode_id=report.failure_mode_id,
        failure_mode_name=fm.failure_mode if fm else "",
        machine_type_name=loc.get("machine_type_name"),
        machine_name=loc.get("machine_name"),
        component_name=loc.get("component_name"),
        equipment_name=loc.get("equipment_name"),
        title=report.title,
        version=report.version,
        incident_description=report.incident_description,
        problem_statement=report.problem_statement,
        occurred_at=report.occurred_at,
        downtime_minutes=report.downtime_minutes,
        impact=report.impact,
        yy_summary=report.yy_summary,
        reporter=report.reporter,
        shift=report.shift,
        occurrence_trend=report.occurrence_trend,
        status=report.status,
        submitted_at=report.submitted_at,
        created_at=report.created_at,
        updated_at=report.updated_at,
        why_nodes=[WhyNodeOut.model_validate(n) for n in why_nodes],
        tasks=[TaskOut.model_validate(t) for t in sorted(report.tasks, key=lambda t: t.id)],
    )


@router.get("/reports/{report_id}", response_model=ReportDetail)
def get_report(report_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> ReportDetail:
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(selectinload(WhyWhyReport.why_nodes), selectinload(WhyWhyReport.tasks))
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")
    return _build_detail(db, report)


@router.put("/reports/{report_id}", response_model=ReportDetail)
def update_report(
    report_id: int, payload: ReportUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> ReportDetail:
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(selectinload(WhyWhyReport.why_nodes), selectinload(WhyWhyReport.tasks))
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")

    data = payload.model_dump(exclude_unset=True)
    tasks_payload = data.pop("tasks", None)
    status_value = data.pop("status", None)

    for field, value in data.items():
        setattr(report, field, value)

    if status_value is not None and status_value != report.status:
        report.status = status_value
        report.submitted_at = utcnow() if status_value == "submitted" else None

    if tasks_payload is not None:
        _sync_tasks(db, report, tasks_payload)

    db.commit()
    db.refresh(report)
    return _build_detail(db, report)


def _sync_tasks(db: Session, report: WhyWhyReport, tasks_payload: list[dict]) -> None:
    existing = {t.id: t for t in report.tasks}
    keep_ids: set[int] = set()
    valid_node_ids = {n.id for n in report.why_nodes}

    for item in tasks_payload:
        tid = item.get("id")
        node_id = item.get("why_node_id")
        if node_id is not None and node_id not in valid_node_ids:
            node_id = None
        fields = {
            "why_node_id": node_id,
            "corrective_action": item.get("corrective_action"),
            "countermeasure_type": item.get("countermeasure_type"),
            "countermeasure_level": item.get("countermeasure_level"),
            "responsible": item.get("responsible"),
            "verifier": item.get("verifier"),
            "due_date": item.get("due_date"),
            "completion_date": item.get("completion_date"),
            "verification_date": item.get("verification_date"),
            "completion_summary": item.get("completion_summary"),
            "verification": item.get("verification"),
            "verification_status": item.get("verification_status", "open"),
        }
        fields["is_completed"] = task_is_completed(fields["verification_status"], fields["verifier"])
        if tid and tid in existing:
            task = existing[tid]
            for k, v in fields.items():
                setattr(task, k, v)
            keep_ids.add(tid)
        else:
            task = WhyWhyTask(report_id=report.id, **fields)
            db.add(task)

    for tid, task in existing.items():
        if tid not in keep_ids:
            db.delete(task)


@router.delete("/reports/{report_id}", response_model=OkResponse)
def delete_report(report_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    report = _require(db, WhyWhyReport, report_id, "Report")
    db.delete(report)
    db.commit()
    return OkResponse()


# --------------------------------------------------------------------------- #
# Why nodes
# --------------------------------------------------------------------------- #
@router.post("/reports/{report_id}/why-nodes", response_model=dict, status_code=201)
def create_why_node(
    report_id: int, payload: WhyNodeCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    report = _require(db, WhyWhyReport, report_id, "Report")

    if payload.parent_id is None:
        existing_root = db.scalar(
            select(WhyWhyNode).where(WhyWhyNode.report_id == report.id, WhyWhyNode.parent_id.is_(None))
        )
        if existing_root is not None:
            raise HTTPException(status_code=400, detail="A root Why node already exists for this report")
        level = 1
    else:
        parent = db.get(WhyWhyNode, payload.parent_id)
        if parent is None or parent.report_id != report.id:
            raise HTTPException(status_code=400, detail="Invalid parent node")
        if parent.level >= 6:
            raise HTTPException(status_code=400, detail="Maximum Why depth (6) reached")
        level = parent.level + 1

    node = WhyWhyNode(
        report_id=report.id,
        parent_id=payload.parent_id,
        level=level,
        sort_order=payload.sort_order,
        title=payload.title.strip(),
        description=payload.description,
        is_irrelevant=payload.is_irrelevant,
    )
    db.add(node)
    db.flush()
    recompute_root_causes(db, report.id)
    db.commit()
    return {"id": node.id}


@router.put("/why-nodes/{node_id}", response_model=OkResponse)
def update_why_node(
    node_id: int, payload: WhyNodeUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    node = _require(db, WhyWhyNode, node_id, "Why node")
    if payload.title is not None:
        node.title = payload.title.strip()
    if payload.description is not None:
        node.description = payload.description
    if payload.is_irrelevant is not None:
        node.is_irrelevant = payload.is_irrelevant
    if payload.sort_order is not None:
        node.sort_order = payload.sort_order
    db.flush()
    recompute_root_causes(db, node.report_id)
    db.commit()
    return OkResponse()


@router.delete("/why-nodes/{node_id}", response_model=OkResponse)
def delete_why_node(
    node_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    node = _require(db, WhyWhyNode, node_id, "Why node")
    report_id = node.report_id
    db.delete(node)  # ON DELETE CASCADE removes descendants; tasks set NULL.
    db.flush()
    recompute_root_causes(db, report_id)
    db.commit()
    return OkResponse()


# --------------------------------------------------------------------------- #
# Tasks
# --------------------------------------------------------------------------- #
@router.post("/reports/{report_id}/tasks", response_model=TaskOut, status_code=201)
def create_task(
    report_id: int, payload: TaskCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> TaskOut:
    report = _require(db, WhyWhyReport, report_id, "Report")
    node_id = payload.why_node_id
    if node_id is not None:
        node = db.get(WhyWhyNode, node_id)
        if node is None or node.report_id != report.id:
            raise HTTPException(status_code=400, detail="Invalid why node")
    task = WhyWhyTask(
        report_id=report.id,
        why_node_id=node_id,
        corrective_action=payload.corrective_action,
        countermeasure_type=payload.countermeasure_type,
        countermeasure_level=payload.countermeasure_level,
        responsible=payload.responsible,
        verifier=payload.verifier,
        due_date=payload.due_date,
        completion_date=payload.completion_date,
        verification_date=payload.verification_date,
        completion_summary=payload.completion_summary,
        verification=payload.verification,
        verification_status=payload.verification_status,
        is_completed=task_is_completed(payload.verification_status, payload.verifier),
    )
    db.add(task)
    db.commit()
    db.refresh(task)
    return TaskOut.model_validate(task)


@router.delete("/tasks/{task_id}", response_model=OkResponse)
def delete_task(task_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    task = _require(db, WhyWhyTask, task_id, "Task")
    db.delete(task)
    db.commit()
    return OkResponse()
