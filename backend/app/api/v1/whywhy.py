from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Response, status
from sqlalchemy import Integer, case, func, select
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, Machine
from app.models.org import JobTitle, UserOrgScope
from app.models.simulator import KpiDefinition
from app.models.user import User
from app.models.whywhy import (
    WhyWhyApprovalFlow,
    WhyWhyApprovalFlowStep,
    WhyWhyComponent,
    WhyWhyCountermeasureLevel,
    WhyWhyEquipment,
    WhyWhyFailureMode,
    WhyWhyMachine,
    WhyWhyMachineType,
    WhyWhyNode,
    WhyWhyNodePhoto,
    WhyWhyReport,
    WhyWhyReportApproval,
    WhyWhyReportLog,
    WhyWhyReportMachine,
    WhyWhyReportPhoto,
    WhyWhyTask,
    WhyWhyTaskKpi,
    WhyWhyTaskMachine,
    WhyWhyTaskPhoto,
    WhyWhyYYLevel,
)
from app.schemas.whywhy import (
    ApprovalActionIn,
    ApprovalFlowListItem,
    ApprovalFlowOut,
    ApprovalFlowStepOut,
    ApprovalFlowUpdate,
    ApprovalHistoryItem,
    ApprovalPipelineStep,
    CmLevelCreate,
    CmLevelOut,
    CmLevelUpdate,
    CodedNodeCreate,
    CodedNodeUpdate,
    ComponentNode,
    EquipmentNode,
    FailureModeCreate,
    FailureModeNode,
    FailureModeUpdate,
    MachineKpiOption,
    MachineNode,
    MachineTypeCreate,
    MachineTypeNode,
    MachineTypeUpdate,
    MdMachineOption,
    NamedNodeCreate,
    NamedNodeUpdate,
    OkResponse,
    PhotoOut,
    PhotoUpload,
    ReportCreate,
    ReportDetail,
    ReportListItem,
    ReportLogOut,
    ReportUpdate,
    ResponsibleContext,
    ResponsibleUser,
    TaskCreate,
    TaskKpiRef,
    TaskOut,
    TaskSummary,
    TrackingCounts,
    TrackingResult,
    TrackingRow,
    WhyNodeCreate,
    WhyNodeOut,
    WhyNodeUpdate,
    WhyWhyTree,
    YyLevelCreate,
    YyLevelOut,
    YyLevelUpdate,
)
from app.services import whywhy_storage
from app.services.whywhy import (
    approval_flow_for_level,
    approval_steps_for_level,
    clone_report_content,
    close_alarms_for_report,
    eligible_user_count_for_step,
    failure_mode_location,
    get_eval_config,
    machine_label,
    md_machine_options,
    next_report_version,
    recompute_root_causes,
    report_action_key,
    report_lifecycle,
    report_status_display,
    report_task_summary,
    report_task_summary_full,
    resolve_report_org,
    report_hpt_id,
    task_is_completed,
    user_can_approve_step,
    utcnow,
    write_log,
    yy_level_name,
)

router = APIRouter()


def _media_url(scope: str, filename: str) -> str:
    return f"/whywhy/media/{scope}/{filename}"


# --------------------------------------------------------------------------- #
# Helpers
# --------------------------------------------------------------------------- #
def _require(db: Session, model, entity_id: int, label: str):
    entity = db.get(model, entity_id)
    if entity is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"{label} not found")
    return entity


def _report_counts(db: Session) -> dict[int, dict[str, int]]:
    """Per failure-mode report counts: total and open (not yet approved)."""
    rows = db.execute(
        select(
            WhyWhyReport.failure_mode_id,
            func.count(WhyWhyReport.id),
            func.sum(case((WhyWhyReport.status != "approved", 1), else_=0)).cast(Integer),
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
    hpt_ids = {mt.hpt_id for mt in machine_types if mt.hpt_id}
    hpt_names: dict[int, str] = {}
    if hpt_ids:
        for h in db.scalars(select(HighPerformanceTeam).where(HighPerformanceTeam.id.in_(hpt_ids))).all():
            hpt_names[h.id] = h.name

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

    def build_equipment(eq: WhyWhyEquipment) -> EquipmentNode:
        fms = [fm_node(fm) for fm in sort(eq.failure_modes)]
        return EquipmentNode(
            id=eq.id, code=eq.code, name=eq.name, sort_order=eq.sort_order, is_active=eq.is_active,
            failure_mode_count=len(fms),
            report_count=sum(f.report_count for f in fms),
            open_report_count=sum(f.open_report_count for f in fms),
            failure_modes=fms,
        )

    def build_component(cp: WhyWhyComponent) -> ComponentNode:
        eqs = [build_equipment(eq) for eq in sort(cp.equipments)]
        return ComponentNode(
            id=cp.id, code=cp.code, name=cp.name, sort_order=cp.sort_order, is_active=cp.is_active,
            failure_mode_count=sum(e.failure_mode_count for e in eqs),
            report_count=sum(e.report_count for e in eqs),
            open_report_count=sum(e.open_report_count for e in eqs),
            equipments=eqs,
        )

    def build_machine(m: WhyWhyMachine) -> MachineNode:
        cps = [build_component(cp) for cp in sort(m.components)]
        return MachineNode(
            id=m.id, code=m.code, name=m.name, sort_order=m.sort_order, is_active=m.is_active,
            failure_mode_count=sum(c.failure_mode_count for c in cps),
            report_count=sum(c.report_count for c in cps),
            open_report_count=sum(c.open_report_count for c in cps),
            components=cps,
        )

    def build_machine_type(mt: WhyWhyMachineType) -> MachineTypeNode:
        ms = [build_machine(m) for m in sort(mt.machines)]
        return MachineTypeNode(
            id=mt.id, code=mt.code, name=mt.name,
            hpt_id=mt.hpt_id, hpt_name=hpt_names.get(mt.hpt_id) if mt.hpt_id else None,
            sort_order=mt.sort_order, is_active=mt.is_active,
            failure_mode_count=sum(m.failure_mode_count for m in ms),
            report_count=sum(m.report_count for m in ms),
            open_report_count=sum(m.open_report_count for m in ms),
            machines=ms,
        )

    items = [build_machine_type(mt) for mt in sort(machine_types)]
    return WhyWhyTree(items=items)


# ---- Machine types -------------------------------------------------------- #
@router.post("/machine-types", response_model=dict, status_code=201)
def create_machine_type(
    payload: MachineTypeCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    if payload.hpt_id is not None and db.get(HighPerformanceTeam, payload.hpt_id) is None:
        raise HTTPException(status_code=400, detail="Invalid hpt_id")
    row = WhyWhyMachineType(
        code=(payload.code or "").strip() or None,
        name=payload.name.strip(),
        hpt_id=payload.hpt_id,
        sort_order=payload.sort_order,
    )
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/machine-types/{type_id}", response_model=OkResponse)
def update_machine_type(
    type_id: int, payload: MachineTypeUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyMachineType, type_id, "Machine type")
    data = payload.model_dump(exclude_unset=True)
    if "code" in data:
        row.code = (data["code"] or "").strip() or None
    if "name" in data and data["name"] is not None:
        row.name = data["name"].strip()
    if "hpt_id" in data:
        if data["hpt_id"] is not None and db.get(HighPerformanceTeam, data["hpt_id"]) is None:
            raise HTTPException(status_code=400, detail="Invalid hpt_id")
        row.hpt_id = data["hpt_id"]
    if "sort_order" in data and data["sort_order"] is not None:
        row.sort_order = data["sort_order"]
    if "is_active" in data and data["is_active"] is not None:
        row.is_active = data["is_active"]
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
            status_display=report_status_display(r),
            action_key=report_action_key(report_task_summary_full(r)),
            reporter=r.reporter,
            occurred_at=r.occurred_at,
            updated_at=r.updated_at,
            task_summary=TaskSummary(**report_task_summary_full(r)),
        )
        for r in reports
    ]


def _tracking_csv_ints(raw: str) -> set[int]:
    out: set[int] = set()
    for part in (raw or "").split(","):
        t = part.strip()
        if not t:
            continue
        try:
            out.add(int(t))
        except ValueError:
            raise HTTPException(status_code=400, detail="Expected comma separated integers")
    return out


@router.get("/tracking", response_model=TrackingResult)
def whywhy_tracking(
    scope: str = "my_tasks",
    machine_type_ids: str = "",
    machine_id: int | None = None,
    component_id: int | None = None,
    equipment_id: int | None = None,
    failure_mode_id: int | None = None,
    md_machine_id: int | None = None,
    md_machine_ids: str = "",
    max_cm_levels: str = "",
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> TrackingResult:
    """Cross-tree Why-Why report tracking list + scope counts. Reports are joined
    up the Why-Why master-data tree and filtered by the tree cascade, the analysis
    machine, and the max countermeasure level; `scope` selects the active tab."""
    sc = (scope or "my_tasks").strip().lower()
    if sc not in ("my_tasks", "draft", "approval_evaluation", "in_progress", "need_re_evaluation", "closed"):
        raise HTTPException(status_code=400, detail="Invalid scope")
    mt_ids = _tracking_csv_ints(machine_type_ids)
    max_levels = _tracking_csv_ints(max_cm_levels)

    q = (
        select(WhyWhyReport)
        .join(WhyWhyFailureMode, WhyWhyReport.failure_mode_id == WhyWhyFailureMode.id)
        .join(WhyWhyEquipment, WhyWhyFailureMode.equipment_id == WhyWhyEquipment.id)
        .join(WhyWhyComponent, WhyWhyEquipment.component_id == WhyWhyComponent.id)
        .join(WhyWhyMachine, WhyWhyComponent.machine_id == WhyWhyMachine.id)
        .join(WhyWhyMachineType, WhyWhyMachine.machine_type_id == WhyWhyMachineType.id)
        .options(selectinload(WhyWhyReport.tasks))
    )
    if mt_ids:
        q = q.where(WhyWhyMachineType.id.in_(tuple(mt_ids)))
    if machine_id is not None:
        q = q.where(WhyWhyMachine.id == machine_id)
    if component_id is not None:
        q = q.where(WhyWhyComponent.id == component_id)
    if equipment_id is not None:
        q = q.where(WhyWhyEquipment.id == equipment_id)
    if failure_mode_id is not None:
        q = q.where(WhyWhyReport.failure_mode_id == failure_mode_id)
    if md_machine_id is not None:
        q = q.where(
            WhyWhyReport.id.in_(
                select(WhyWhyReportMachine.report_id).where(WhyWhyReportMachine.machine_id == md_machine_id)
            )
        )
    md_machine_id_set = _tracking_csv_ints(md_machine_ids)
    if md_machine_id_set:
        q = q.where(
            WhyWhyReport.id.in_(
                select(WhyWhyReportMachine.report_id).where(
                    WhyWhyReportMachine.machine_id.in_(tuple(md_machine_id_set))
                )
            )
        )

    reports = list(
        db.scalars(q.order_by(WhyWhyReport.updated_at.desc(), WhyWhyReport.id.desc())).all()
    )

    # Lookups: countermeasure level numbers + analysis-machine labels.
    cm_level_no = {
        int(x.id): int(x.level_no)
        for x in db.scalars(select(WhyWhyCountermeasureLevel)).all()
    }
    report_ids = [int(r.id) for r in reports]
    machine_labels_by_report: dict[int, list[str]] = {}
    if report_ids:
        links = db.scalars(
            select(WhyWhyReportMachine).where(WhyWhyReportMachine.report_id.in_(tuple(report_ids)))
        ).all()
        md_ids = {int(l.machine_id) for l in links}
        md_label: dict[int, str] = {}
        if md_ids:
            for m in db.scalars(select(Machine).where(Machine.id.in_(tuple(md_ids)))).all():
                md_label[int(m.id)] = m.name or m.machine_id
        for l in links:
            machine_labels_by_report.setdefault(int(l.report_id), []).append(
                md_label.get(int(l.machine_id), f"#{l.machine_id}")
            )

    # Identity tokens used to match a countermeasure's free-text responsible /
    # verifier to the current user (no user FK on tasks).
    my_names = {
        (current_user.full_name or "").strip().lower(),
        (current_user.email or "").strip().lower(),
    }
    my_names.discard("")

    def _related_to_me(report: WhyWhyReport) -> bool:
        """The current user owns an **unfinished** countermeasure on this report
        (responsible or verifier, matched by name/email since those are free text)."""
        if not my_names:
            return False
        for t in report.tasks:
            if bool(t.is_completed):
                continue
            for who in (t.responsible, t.verifier):
                if who and who.strip().lower() in my_names:
                    return True
        return False

    def _max_cm(report: WhyWhyReport) -> int | None:
        levels = [
            cm_level_no.get(int(t.countermeasure_level_id))
            for t in report.tasks
            if t.countermeasure_level_id is not None
        ]
        levels = [x for x in levels if x is not None]
        return max(levels) if levels else None

    def _pending_titles(report: WhyWhyReport) -> str | None:
        if (report.status or "").strip().lower() != "pending_approval" or not report.approval_current_step:
            return None
        steps = [
            s for s in approval_steps_for_level(db, report.yy_level_id)
            if int(s.step_order) == int(report.approval_current_step)
        ]
        titles: list[str] = []
        for s in steps:
            jt = db.get(JobTitle, s.job_title_id)
            label = (jt.title if jt else str(s.job_title_id)) or str(s.job_title_id)
            if label not in titles:
                titles.append(label)
        return " / ".join(titles) if titles else None

    def _can_approve(report: WhyWhyReport) -> bool:
        if (report.status or "").strip().lower() != "pending_approval" or not report.approval_current_step:
            return False
        org = resolve_report_org(db, report)
        steps = [
            s for s in approval_steps_for_level(db, report.yy_level_id)
            if int(s.step_order) == int(report.approval_current_step)
        ]
        return any(user_can_approve_step(db, current_user, s, org) for s in steps)

    # Precompute per-report facts, honoring the max-cm filter for the whole base.
    eval_cfg = get_eval_config(db)
    now = utcnow()
    facts: list[dict] = []
    for r in reports:
        mc = _max_cm(r)
        if max_levels and (mc is None or mc not in max_levels):
            continue
        summary = report_task_summary_full(r)
        status = (r.status or "draft").strip().lower()
        has_open = int(summary.get("total") or 0) > int(summary.get("done") or 0)
        lifecycle, bad_task_ids = report_lifecycle(db, r, eval_cfg, now)
        can_approve = _can_approve(r)
        facts.append(
            {
                "report": r,
                "summary": summary,
                "status": status,
                "max_cm": mc,
                "has_open": has_open,
                "can_approve": can_approve,
                "my_task": can_approve or _related_to_me(r),
                "lifecycle": lifecycle,
                "reeval_bad_task_ids": bad_task_ids,
            }
        )

    counts = TrackingCounts(
        my_tasks=sum(1 for f in facts if f["my_task"]),
        yy_draft_or_revision=sum(1 for f in facts if f["lifecycle"] == "draft"),
        yy_auditing=sum(1 for f in facts if f["lifecycle"] == "approval_evaluation"),
        yy_in_progress=sum(1 for f in facts if f["lifecycle"] == "in_progress"),
        yy_closed=sum(1 for f in facts if f["lifecycle"] == "closed"),
        yy_need_reeval=sum(1 for f in facts if f["lifecycle"] == "need_reeval"),
    )

    if sc == "my_tasks":
        facts = [f for f in facts if f["my_task"]]
    elif sc == "draft":
        facts = [f for f in facts if f["lifecycle"] == "draft"]
    elif sc == "approval_evaluation":
        facts = [f for f in facts if f["lifecycle"] == "approval_evaluation"]
    elif sc == "in_progress":
        facts = [f for f in facts if f["lifecycle"] == "in_progress"]
    elif sc == "need_re_evaluation":
        facts = [f for f in facts if f["lifecycle"] == "need_reeval"]
    elif sc == "closed":
        facts = [f for f in facts if f["lifecycle"] == "closed"]

    rows: list[TrackingRow] = []
    for f in facts:
        r = f["report"]
        loc = failure_mode_location(db, r.failure_mode)
        rows.append(
            TrackingRow(
                id=r.id,
                failure_mode_id=r.failure_mode_id,
                title=r.title,
                version=r.version,
                status=f["status"],
                status_display=report_status_display(r),
                action_key=report_action_key(f["summary"]),
                reporter=r.reporter,
                updated_at=r.updated_at,
                machine_type_name=loc.get("machine_type_name"),
                machine_name=loc.get("machine_name"),
                component_name=loc.get("component_name"),
                equipment_name=loc.get("equipment_name"),
                failure_mode=r.failure_mode.failure_mode if r.failure_mode else None,
                machine_labels=machine_labels_by_report.get(int(r.id), []),
                yy_level_name=yy_level_name(db, r.yy_level_id),
                max_cm_level=f["max_cm"],
                pending_job_titles=_pending_titles(r),
                can_approve=f["can_approve"],
                lifecycle=f["lifecycle"],
                reeval_bad_task_ids=f["reeval_bad_task_ids"],
                task_summary=TaskSummary(**f["summary"]),
            )
        )

    db.commit()
    return TrackingResult(rows=rows, counts=counts)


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
        report.trigger_note = previous.trigger_note
        clone_report_content(db, previous, report)
        db.flush()
        recompute_root_causes(db, report.id)

    db.commit()
    return {"id": report.id, "version": report.version}


def _cm_level_map(db: Session) -> dict[int, WhyWhyCountermeasureLevel]:
    return {int(x.id): x for x in db.scalars(select(WhyWhyCountermeasureLevel)).all()}


def _report_photos(db: Session, report_id: int) -> list[PhotoOut]:
    rows = db.scalars(
        select(WhyWhyReportPhoto).where(WhyWhyReportPhoto.report_id == report_id).order_by(WhyWhyReportPhoto.id)
    ).all()
    return [
        PhotoOut(id=p.id, filename=p.original_filename or p.stored_filename, url=_media_url("report", p.stored_filename), kind=p.kind)
        for p in rows
    ]


def _node_photos_map(db: Session, node_ids: list[int]) -> dict[int, list[PhotoOut]]:
    out: dict[int, list[PhotoOut]] = {}
    if not node_ids:
        return out
    for p in db.scalars(
        select(WhyWhyNodePhoto).where(WhyWhyNodePhoto.why_node_id.in_(node_ids)).order_by(WhyWhyNodePhoto.id)
    ).all():
        out.setdefault(int(p.why_node_id), []).append(
            PhotoOut(id=p.id, filename=p.original_filename or p.stored_filename, url=_media_url("node", p.stored_filename))
        )
    return out


def _task_photos_map(db: Session, task_ids: list[int]) -> dict[int, list[PhotoOut]]:
    out: dict[int, list[PhotoOut]] = {}
    if not task_ids:
        return out
    for p in db.scalars(
        select(WhyWhyTaskPhoto).where(WhyWhyTaskPhoto.task_id.in_(task_ids)).order_by(WhyWhyTaskPhoto.id)
    ).all():
        out.setdefault(int(p.task_id), []).append(
            PhotoOut(id=p.id, filename=p.original_filename or p.stored_filename, url=_media_url("task", p.stored_filename))
        )
    return out


def _serialize_task(
    db: Session,
    t: WhyWhyTask,
    cm_map: dict[int, WhyWhyCountermeasureLevel] | None = None,
    photos: list[PhotoOut] | None = None,
    kpi_ref_map: dict[int, TaskKpiRef] | None = None,
) -> TaskOut:
    cm_map = cm_map if cm_map is not None else _cm_level_map(db)
    lvl = cm_map.get(int(t.countermeasure_level_id)) if t.countermeasure_level_id else None
    if photos is None:
        photos = _task_photos_map(db, [t.id]).get(t.id, [])
    machine_ids = [int(m.machine_id) for m in t.machine_links]
    kpi_ids = [int(k.kpi_definition_id) for k in t.kpi_links]
    ref_map = kpi_ref_map if kpi_ref_map is not None else _kpi_ref_map(db, kpi_ids)
    kpis = [ref_map[kid] for kid in kpi_ids if kid in ref_map]
    return TaskOut(
        id=t.id,
        why_node_id=t.why_node_id,
        corrective_action=t.corrective_action,
        cm_ladder=t.cm_ladder,
        countermeasure_type=t.countermeasure_type,
        countermeasure_level=t.countermeasure_level,
        countermeasure_level_id=t.countermeasure_level_id,
        countermeasure_level_no=lvl.level_no if lvl else None,
        countermeasure_level_description=lvl.description if lvl else None,
        responsible=t.responsible,
        verifier=t.verifier,
        due_date=t.due_date,
        completion_date=t.completion_date,
        verification_date=t.verification_date,
        completion_summary=t.completion_summary,
        verification=t.verification,
        verification_status=t.verification_status,
        is_completed=t.is_completed,
        machine_ids=machine_ids,
        kpi_ids=kpi_ids,
        kpis=kpis,
        photos=photos,
    )


def _kpi_ref_map(db: Session, kpi_ids: list[int]) -> dict[int, TaskKpiRef]:
    """Resolve a set of KPI ids to display refs (name/unit + owning machine label)."""
    ids = {int(k) for k in kpi_ids}
    if not ids:
        return {}
    out: dict[int, TaskKpiRef] = {}
    machine_ids: set[int] = set()
    kpis = db.scalars(select(KpiDefinition).where(KpiDefinition.id.in_(tuple(ids)))).all()
    for k in kpis:
        if k.machine_id is not None:
            machine_ids.add(int(k.machine_id))
    labels: dict[int, str] = {}
    if machine_ids:
        for m in db.scalars(select(Machine).where(Machine.id.in_(tuple(machine_ids)))).all():
            labels[int(m.id)] = machine_label(db, m) or ""
    for k in kpis:
        out[int(k.id)] = TaskKpiRef(
            id=int(k.id),
            name=k.name,
            unit=k.unit,
            machine_id=int(k.machine_id) if k.machine_id is not None else None,
            machine_label=labels.get(int(k.machine_id)) if k.machine_id is not None else None,
        )
    return out


def _build_detail(db: Session, report: WhyWhyReport, current_user: User | None = None) -> ReportDetail:
    fm = db.get(WhyWhyFailureMode, report.failure_mode_id)
    loc = failure_mode_location(db, fm) if fm else {}
    why_nodes = sorted(report.why_nodes, key=lambda n: (n.level, n.sort_order, n.id))
    node_photos = _node_photos_map(db, [n.id for n in why_nodes])
    task_photos = _task_photos_map(db, [t.id for t in report.tasks])
    cm_map = _cm_level_map(db)

    # Resolve every KPI referenced by any task once, for the task cards.
    all_kpi_ids: list[int] = []
    for t in report.tasks:
        all_kpi_ids.extend(int(k.kpi_definition_id) for k in t.kpi_links)
    kpi_ref_map = _kpi_ref_map(db, all_kpi_ids)

    # Tracking lifecycle + which countermeasures failed re-evaluation.
    lifecycle, reeval_bad_task_ids = report_lifecycle(db, report)

    # Analysis-target machines.
    machine_ids = [int(m.machine_id) for m in report.machine_links]
    machine_labels: list[str] = []
    if machine_ids:
        by_id = {int(m.id): m for m in db.scalars(select(Machine).where(Machine.id.in_(tuple(machine_ids)))).all()}
        machine_labels = [machine_label(db, by_id.get(mid)) or f"#{mid}" for mid in machine_ids]

    status_now = (report.status or "draft").strip().lower()
    steps = approval_steps_for_level(db, report.yy_level_id)
    total_steps = max((int(s.step_order) for s in steps), default=0)
    org = resolve_report_org(db, report)
    cur = int(report.approval_current_step or 1)
    pending_rows = [s for s in steps if int(s.step_order) == cur]

    can_approve = False
    if current_user and steps and status_now == "pending_approval":
        can_approve = any(user_can_approve_step(db, current_user, s, org) for s in pending_rows)
    can_reject = bool(can_approve and total_steps > 0)

    jt_names: dict[int, str] = {}
    jt_ids = {s.job_title_id for s in steps}
    if jt_ids:
        for jt in db.scalars(select(JobTitle).where(JobTitle.id.in_(jt_ids))).all():
            jt_names[jt.id] = jt.title

    pending_hpt_name = None
    if status_now == "pending_approval" and pending_rows:
        hpt_id = report_hpt_id(db, report)
        if hpt_id:
            hpt = db.get(HighPerformanceTeam, hpt_id)
            pending_hpt_name = hpt.name if hpt else None

    approvals = sorted(report.approvals, key=lambda a: a.id)
    approver_ids = {a.approver_id for a in approvals if a.approver_id}
    approver_names: dict[int, str] = {}
    if approver_ids:
        for u in db.scalars(select(User).where(User.id.in_(approver_ids))).all():
            approver_names[u.id] = u.full_name or u.email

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
        yy_level_id=report.yy_level_id,
        yy_level_name=yy_level_name(db, report.yy_level_id),
        machine_ids=machine_ids,
        machine_labels=machine_labels,
        incident_description=report.incident_description,
        problem_statement=report.problem_statement,
        occurred_at=report.occurred_at,
        downtime_minutes=report.downtime_minutes,
        impact=report.impact,
        yy_summary=report.yy_summary,
        trigger_note=report.trigger_note,
        reporter=report.reporter,
        shift=report.shift,
        occurrence_trend=report.occurrence_trend,
        status=report.status,
        status_display=report_status_display(report),
        lifecycle=lifecycle,
        reeval_bad_task_ids=reeval_bad_task_ids,
        can_confirm_close=(lifecycle == "need_reeval"),
        submitted_at=report.submitted_at,
        created_at=report.created_at,
        updated_at=report.updated_at,
        approval_mode=bool(steps),
        approval_current_step=report.approval_current_step,
        approval_total_steps=total_steps,
        approval_pipeline=[
            ApprovalPipelineStep(
                step_order=s.step_order,
                scope_level=s.scope_level,
                job_title_id=s.job_title_id,
                job_title_name=jt_names.get(s.job_title_id, ""),
            )
            for s in steps
        ],
        pending_step_job_titles=[jt_names.get(s.job_title_id, str(s.job_title_id)) for s in pending_rows]
        if status_now == "pending_approval"
        else [],
        pending_step_scope_level=(pending_rows[0].scope_level if (status_now == "pending_approval" and pending_rows) else None),
        pending_step_hpt_name=pending_hpt_name,
        can_current_user_approve=can_approve,
        can_current_user_reject=can_reject,
        machine_options=[MdMachineOption(**o) for o in md_machine_options(db, report.failure_mode_id)],
        approvals=[
            ApprovalHistoryItem(
                id=a.id,
                step_order=a.step_order,
                scope_level=a.scope_level,
                job_title_id=a.job_title_id,
                job_title_name=jt_names.get(a.job_title_id, "") if a.job_title_id else "",
                approver_id=a.approver_id,
                approver_name=approver_names.get(a.approver_id, "") if a.approver_id else "",
                comment=a.comment,
                created_at=a.created_at,
            )
            for a in approvals
        ],
        photos=_report_photos(db, report.id),
        why_nodes=[
            WhyNodeOut(
                id=n.id,
                parent_id=n.parent_id,
                level=n.level,
                sort_order=n.sort_order,
                title=n.title,
                description=n.description,
                is_irrelevant=n.is_irrelevant,
                is_root_cause=n.is_root_cause,
                photos=node_photos.get(n.id, []),
            )
            for n in why_nodes
        ],
        tasks=[
            _serialize_task(db, t, cm_map, task_photos.get(t.id, []), kpi_ref_map)
            for t in sorted(report.tasks, key=lambda t: t.id)
        ],
    )


@router.get("/reports/{report_id}", response_model=ReportDetail)
def get_report(
    report_id: int, db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> ReportDetail:
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(
            selectinload(WhyWhyReport.why_nodes),
            selectinload(WhyWhyReport.tasks),
            selectinload(WhyWhyReport.approvals),
        )
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")
    return _build_detail(db, report, current_user)


@router.get("/reports/{report_id}/export.pdf")
def export_report_pdf(
    report_id: int, db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> Response:
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(
            selectinload(WhyWhyReport.why_nodes),
            selectinload(WhyWhyReport.tasks),
            selectinload(WhyWhyReport.approvals),
        )
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")
    from app.services.whywhy_pdf import build_report_pdf

    detail = _build_detail(db, report, current_user)
    pdf_bytes = build_report_pdf(detail)
    return Response(
        content=pdf_bytes,
        media_type="application/pdf",
        headers={"Content-Disposition": f'attachment; filename="whywhy-report-{report_id}.pdf"'},
    )


@router.put("/reports/{report_id}", response_model=ReportDetail)
def update_report(
    report_id: int, payload: ReportUpdate, db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> ReportDetail:
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(
            selectinload(WhyWhyReport.why_nodes),
            selectinload(WhyWhyReport.tasks),
            selectinload(WhyWhyReport.approvals),
        )
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")

    old_status = (report.status or "draft").strip().lower()
    approval_started = old_status in ("pending_approval", "approved")

    data = payload.model_dump(exclude_unset=True)
    tasks_payload = data.pop("tasks", None)
    status_value = data.pop("status", None)
    machine_ids_payload = data.pop("machine_ids", None)
    changed_fields: list[str] = []

    # Validate + apply yy_level_id / machine_ids explicitly (they are locked once submitted).
    if "yy_level_id" in data:
        new_level = data.pop("yy_level_id")
        if new_level is not None and db.get(WhyWhyYYLevel, new_level) is None:
            raise HTTPException(status_code=400, detail="Invalid yy_level_id")
        if approval_started and new_level != report.yy_level_id:
            raise HTTPException(status_code=400, detail="Cannot change YY level after submission")
        if new_level != report.yy_level_id:
            changed_fields.append("yy_level_id")
        report.yy_level_id = new_level

    if machine_ids_payload is not None:
        new_ids = _sync_report_machines(db, report, machine_ids_payload, approval_started)
        if new_ids is not None:
            changed_fields.append("machine_ids")

    for field, value in data.items():
        if getattr(report, field, None) != value:
            changed_fields.append(field)
        setattr(report, field, value)

    if changed_fields:
        write_log(
            db,
            report.id,
            action="report_fields_updated",
            actor_id=current_user.id,
            field_name="report_body",
            new_value=",".join(changed_fields),
            extra={"fields": changed_fields},
        )

    if status_value is not None:
        _apply_report_status_transition(db, report, old_status, status_value, current_user.id)

    if tasks_payload is not None:
        _sync_tasks(db, report, tasks_payload)
        write_log(db, report.id, action="tasks_saved", actor_id=current_user.id, field_name="tasks")

    close_alarms_for_report(db, report)
    db.commit()
    db.refresh(report)
    return _build_detail(db, report, current_user)


def _apply_report_status_transition(
    db: Session, report: WhyWhyReport, old_status: str, next_status: str, actor_id: int | None = None
) -> None:
    next_status = (next_status or "").strip().lower()
    # Legacy clients may still send `submitted`; treat as submit intent.
    if next_status == "submitted":
        next_status = "pending_approval"

    if next_status == old_status:
        return

    if next_status == "pending_approval":
        if old_status not in ("draft", "revision_required"):
            raise HTTPException(status_code=400, detail="Report cannot be submitted from its current state")
        if not report.machine_links:
            raise HTTPException(status_code=400, detail="Select at least one analysis machine before submitting")
        allowed = {o["id"] for o in md_machine_options(db, report.failure_mode_id)}
        if allowed:
            for link in report.machine_links:
                if int(link.machine_id) not in allowed:
                    raise HTTPException(status_code=400, detail="Machine is not under this failure mode's HPT")
        steps = approval_steps_for_level(db, report.yy_level_id)
        if steps:
            report.status = "pending_approval"
            report.approval_current_step = 1
            report.submitted_at = utcnow()
            write_log(db, report.id, action="submit", actor_id=actor_id, field_name="status",
                      old_value=old_status, new_value="pending_approval")
        else:
            # No approval flow configured → auto-approve.
            report.status = "approved"
            report.approval_current_step = None
            report.submitted_at = utcnow()
            write_log(db, report.id, action="submit_direct_complete", actor_id=actor_id, field_name="status",
                      old_value=old_status, new_value="approved")
    elif next_status == "draft":
        if old_status != "revision_required":
            raise HTTPException(status_code=400, detail="Cannot revert to draft")
        report.status = "draft"
        report.approval_current_step = None
        write_log(db, report.id, action="status_to_draft", actor_id=actor_id, field_name="status",
                  old_value=old_status, new_value="draft")
    elif next_status in ("approved", "revision_required"):
        raise HTTPException(status_code=400, detail="Use the approve/reject actions instead")
    else:
        raise HTTPException(status_code=400, detail="Invalid status")


@router.post("/reports/{report_id}/approve", response_model=ReportDetail)
def approve_report(
    report_id: int,
    payload: ApprovalActionIn | None = None,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> ReportDetail:
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(
            selectinload(WhyWhyReport.why_nodes),
            selectinload(WhyWhyReport.tasks),
            selectinload(WhyWhyReport.approvals),
        )
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")
    if (report.status or "").strip().lower() != "pending_approval":
        raise HTTPException(status_code=400, detail="Report is not awaiting approval")

    steps = approval_steps_for_level(db, report.yy_level_id)
    if not steps:
        raise HTTPException(status_code=400, detail="No approval flow configured")
    org = resolve_report_org(db, report)
    if not org and (current_user.role or "").strip().lower() != "admin":
        raise HTTPException(status_code=400, detail="Cannot resolve the report's HPT for approval")

    comment = (payload.comment.strip() if payload and payload.comment else None) or None
    cur_step = int(report.approval_current_step or 1)
    step_rows = [s for s in steps if int(s.step_order) == cur_step]
    matched = next((s for s in step_rows if user_can_approve_step(db, current_user, s, org)), None)
    if not matched:
        raise HTTPException(status_code=403, detail="You cannot approve this step")

    already = db.scalar(
        select(WhyWhyReportApproval).where(
            WhyWhyReportApproval.report_id == report.id,
            WhyWhyReportApproval.step_order == cur_step,
            WhyWhyReportApproval.approver_id == current_user.id,
        )
    )
    if already:
        raise HTTPException(status_code=400, detail="You already approved this step")

    db.add(
        WhyWhyReportApproval(
            report_id=report.id,
            step_order=cur_step,
            scope_level=matched.scope_level,
            job_title_id=matched.job_title_id,
            approver_id=current_user.id,
            comment=comment,
        )
    )
    max_step = max((int(s.step_order) for s in steps), default=cur_step)
    if cur_step >= max_step:
        report.status = "approved"
        report.approval_current_step = None
        write_log(db, report.id, action="approved_final", actor_id=current_user.id, field_name="status",
                  old_value="pending_approval", new_value="approved",
                  extra={"step": cur_step, "comment": comment})
    else:
        report.approval_current_step = cur_step + 1
        write_log(db, report.id, action="approval_step_passed", actor_id=current_user.id,
                  field_name="approval_current_step", old_value=str(cur_step), new_value=str(cur_step + 1),
                  extra={"step": cur_step, "comment": comment})
    close_alarms_for_report(db, report)
    db.commit()
    db.refresh(report)
    return _build_detail(db, report, current_user)


@router.post("/reports/{report_id}/reject", response_model=ReportDetail)
def reject_report(
    report_id: int,
    payload: ApprovalActionIn | None = None,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> ReportDetail:
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(
            selectinload(WhyWhyReport.why_nodes),
            selectinload(WhyWhyReport.tasks),
            selectinload(WhyWhyReport.approvals),
        )
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")
    if (report.status or "").strip().lower() != "pending_approval":
        raise HTTPException(status_code=400, detail="Report is not awaiting approval")

    steps = approval_steps_for_level(db, report.yy_level_id)
    if not steps:
        raise HTTPException(status_code=400, detail="No approval flow configured")
    org = resolve_report_org(db, report)
    if not org and (current_user.role or "").strip().lower() != "admin":
        raise HTTPException(status_code=400, detail="Cannot resolve the report's HPT for approval")

    cur_step = int(report.approval_current_step or 1)
    step_rows = [s for s in steps if int(s.step_order) == cur_step]
    matched = next((s for s in step_rows if user_can_approve_step(db, current_user, s, org)), None)
    if not matched:
        raise HTTPException(status_code=403, detail="You cannot reject this step")

    comment = (payload.comment.strip() if payload and payload.comment else None) or None
    # Send back for revision; clear the approval trail so a resubmit restarts at step 1.
    db.execute(
        WhyWhyReportApproval.__table__.delete().where(WhyWhyReportApproval.report_id == report.id)
    )
    report.status = "revision_required"
    report.approval_current_step = None
    db.commit()
    db.refresh(report)
    return _build_detail(db, report, current_user)


@router.post("/reports/{report_id}/confirm-close", response_model=ReportDetail)
def confirm_close_report(
    report_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> ReportDetail:
    """Manually close a report that needs re-evaluation (a completed report whose
    countermeasure had no / a negative effect on its KPIs). This is a review step
    only — no approval flow. Once confirmed the report counts as closed."""
    report = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.id == report_id)
        .options(
            selectinload(WhyWhyReport.why_nodes),
            selectinload(WhyWhyReport.tasks),
            selectinload(WhyWhyReport.approvals),
        )
    )
    if report is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Report not found")
    lifecycle, _bad = report_lifecycle(db, report)
    if lifecycle != "need_reeval":
        raise HTTPException(status_code=400, detail="Report does not need re-evaluation")
    report.reeval_confirmed_at = utcnow()
    write_log(
        db,
        report.id,
        action="reeval_confirmed_close",
        actor_id=current_user.id,
        field_name="reeval_confirmed_at",
        new_value=report.reeval_confirmed_at.isoformat(),
    )
    db.commit()
    db.refresh(report)
    return _build_detail(db, report, current_user)


def _sync_report_machines(
    db: Session, report: WhyWhyReport, machine_ids: list[int], approval_started: bool
) -> list[int] | None:
    """Replace the report's analysis-target machines. Returns the applied id list
    when it changed, else None. Machines are locked once the report is submitted."""
    allowed = {o["id"] for o in md_machine_options(db, report.failure_mode_id)}
    seen: set[int] = set()
    ids: list[int] = []
    for raw in machine_ids or []:
        mid = int(raw)
        if mid in seen:
            continue
        if allowed and mid not in allowed:
            raise HTTPException(status_code=400, detail="Machine is not under this failure mode's HPT")
        seen.add(mid)
        ids.append(mid)
    current = {int(m.machine_id) for m in report.machine_links}
    if set(ids) == current:
        return None
    if approval_started:
        raise HTTPException(status_code=400, detail="Cannot change analysis machines after submission")
    # Reconcile in place: keep existing link rows, only drop/add the diff so we
    # never re-insert an (report_id, machine_id) pair that still exists (which
    # would violate uq_whywhy_report_machine within a single flush).
    desired = set(ids)
    report.machine_links[:] = [m for m in report.machine_links if int(m.machine_id) in desired]
    have = {int(m.machine_id) for m in report.machine_links}
    for mid in ids:
        if mid not in have:
            report.machine_links.append(WhyWhyReportMachine(machine_id=mid))
    db.flush()
    return ids


def _machine_kpi_ids(db: Session, machine_ids: set[int]) -> set[int]:
    """Machine-owned KPI ids for a set of machines (association candidates)."""
    if not machine_ids:
        return set()
    rows = db.execute(
        select(KpiDefinition.id).where(
            KpiDefinition.owner_kind == "machine",
            KpiDefinition.machine_id.in_(tuple(machine_ids)),
        )
    ).all()
    return {int(r[0]) for r in rows}


def _sync_tasks(db: Session, report: WhyWhyReport, tasks_payload: list[dict]) -> None:
    existing = {t.id: t for t in report.tasks}
    keep_ids: set[int] = set()
    valid_node_ids = {n.id for n in report.why_nodes}
    report_machine_ids = {int(m.machine_id) for m in report.machine_links}

    for item in tasks_payload:
        tid = item.get("id")
        node_id = item.get("why_node_id")
        if node_id is not None and node_id not in valid_node_ids:
            node_id = None
        # Related machines: restricted to the report's machine set.
        raw_machines = item.get("machine_ids")
        task_machine_ids: list[int] = []
        if raw_machines is not None:
            seen: set[int] = set()
            for raw in raw_machines:
                mid = int(raw)
                if mid in seen or mid not in report_machine_ids:
                    continue
                seen.add(mid)
                task_machine_ids.append(mid)
        # Related KPIs: restricted to KPIs owned by the task's machines.
        raw_kpis = item.get("kpi_ids")
        task_kpi_ids: list[int] = []
        if raw_kpis is not None:
            candidate_kpis = _machine_kpi_ids(db, set(task_machine_ids))
            seen_k: set[int] = set()
            for raw in raw_kpis:
                kid = int(raw)
                if kid in seen_k or kid not in candidate_kpis:
                    continue
                seen_k.add(kid)
                task_kpi_ids.append(kid)
        fields = {
            "why_node_id": node_id,
            "corrective_action": item.get("corrective_action"),
            "cm_ladder": item.get("cm_ladder"),
            "countermeasure_type": item.get("countermeasure_type"),
            "countermeasure_level": item.get("countermeasure_level"),
            "countermeasure_level_id": item.get("countermeasure_level_id"),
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
        db.flush()
        if raw_machines is not None:
            desired_m = set(task_machine_ids)
            task.machine_links[:] = [m for m in task.machine_links if int(m.machine_id) in desired_m]
            have_m = {int(m.machine_id) for m in task.machine_links}
            for mid in task_machine_ids:
                if mid not in have_m:
                    task.machine_links.append(WhyWhyTaskMachine(machine_id=mid))
        if raw_kpis is not None:
            desired_k = set(task_kpi_ids)
            task.kpi_links[:] = [k for k in task.kpi_links if int(k.kpi_definition_id) in desired_k]
            have_k = {int(k.kpi_definition_id) for k in task.kpi_links}
            for kid in task_kpi_ids:
                if kid not in have_k:
                    task.kpi_links.append(WhyWhyTaskKpi(kpi_definition_id=kid))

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
    report_id: int, payload: WhyNodeCreate, db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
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
    write_log(db, report.id, action="why_node_created", actor_id=current_user.id, field_name="whyNode",
              new_value=node.title, extra={"level": level})
    db.commit()
    return {"id": node.id}


@router.put("/why-nodes/{node_id}", response_model=OkResponse)
def update_why_node(
    node_id: int, payload: WhyNodeUpdate, db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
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
    write_log(db, node.report_id, action="why_node_updated", actor_id=current_user.id, field_name="whyNode",
              new_value=node.title, extra={"level": node.level})
    db.commit()
    return OkResponse()


@router.delete("/why-nodes/{node_id}", response_model=OkResponse)
def delete_why_node(
    node_id: int, db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> OkResponse:
    node = _require(db, WhyWhyNode, node_id, "Why node")
    report_id = node.report_id
    node_title = node.title
    node_level = node.level
    db.delete(node)  # ON DELETE CASCADE removes descendants; tasks set NULL.
    db.flush()
    recompute_root_causes(db, report_id)
    write_log(db, report_id, action="why_node_deleted", actor_id=current_user.id, field_name="whyNode",
              old_value=node_title, extra={"level": node_level})
    db.commit()
    return OkResponse()


# --------------------------------------------------------------------------- #
# Tasks
# --------------------------------------------------------------------------- #
@router.post("/reports/{report_id}/tasks", response_model=TaskOut, status_code=201)
def create_task(
    report_id: int, payload: TaskCreate, db: Session = Depends(get_db), current_user: User = Depends(get_current_user)
) -> TaskOut:
    report = _require(db, WhyWhyReport, report_id, "Report")
    node_id = payload.why_node_id
    if node_id is not None:
        node = db.get(WhyWhyNode, node_id)
        if node is None or node.report_id != report.id:
            raise HTTPException(status_code=400, detail="Invalid why node")
    if payload.countermeasure_level_id is not None and db.get(WhyWhyCountermeasureLevel, payload.countermeasure_level_id) is None:
        raise HTTPException(status_code=400, detail="Invalid countermeasure_level_id")
    task = WhyWhyTask(
        report_id=report.id,
        why_node_id=node_id,
        corrective_action=payload.corrective_action,
        cm_ladder=payload.cm_ladder,
        countermeasure_type=payload.countermeasure_type,
        countermeasure_level=payload.countermeasure_level,
        countermeasure_level_id=payload.countermeasure_level_id,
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
    db.flush()
    write_log(db, report.id, action="task_created", actor_id=current_user.id, field_name="tasks", new_value=str(task.id))
    db.commit()
    db.refresh(task)
    return _serialize_task(db, task)


@router.delete("/tasks/{task_id}", response_model=OkResponse)
def delete_task(task_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    task = _require(db, WhyWhyTask, task_id, "Task")
    db.delete(task)
    db.commit()
    return OkResponse()


# --------------------------------------------------------------------------- #
# Countermeasure levels (lookup master data)
# --------------------------------------------------------------------------- #
@router.get("/countermeasure-levels", response_model=list[CmLevelOut])
def list_cm_levels(
    include_inactive: bool = False, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> list[WhyWhyCountermeasureLevel]:
    stmt = select(WhyWhyCountermeasureLevel)
    if not include_inactive:
        stmt = stmt.where(WhyWhyCountermeasureLevel.is_active.is_(True))
    return list(db.scalars(stmt.order_by(WhyWhyCountermeasureLevel.sort_order, WhyWhyCountermeasureLevel.level_no, WhyWhyCountermeasureLevel.id)).all())


@router.post("/countermeasure-levels", response_model=dict, status_code=201)
def create_cm_level(payload: CmLevelCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> dict:
    row = WhyWhyCountermeasureLevel(
        level_no=payload.level_no, description=payload.description.strip(),
        sort_order=payload.sort_order, is_active=payload.is_active,
    )
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/countermeasure-levels/{level_id}", response_model=OkResponse)
def update_cm_level(level_id: int, payload: CmLevelUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    row = _require(db, WhyWhyCountermeasureLevel, level_id, "Countermeasure level")
    data = payload.model_dump(exclude_unset=True)
    if "level_no" in data and data["level_no"] is not None:
        row.level_no = data["level_no"]
    if "description" in data and data["description"] is not None:
        row.description = data["description"].strip()
    if "sort_order" in data and data["sort_order"] is not None:
        row.sort_order = data["sort_order"]
    if "is_active" in data and data["is_active"] is not None:
        row.is_active = data["is_active"]
    db.commit()
    return OkResponse()


@router.delete("/countermeasure-levels/{level_id}", response_model=OkResponse)
def delete_cm_level(level_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    row = _require(db, WhyWhyCountermeasureLevel, level_id, "Countermeasure level")
    db.delete(row)
    db.commit()
    return OkResponse()


# --------------------------------------------------------------------------- #
# Photos (report / why-node / task) + media serving
# --------------------------------------------------------------------------- #
@router.post("/reports/{report_id}/photos", response_model=PhotoOut, status_code=201)
def upload_report_photo(
    report_id: int, payload: PhotoUpload, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> PhotoOut:
    _require(db, WhyWhyReport, report_id, "Report")
    stored = whywhy_storage.save_base64_image("report", payload.data_base64, payload.content_type)
    row = WhyWhyReportPhoto(
        report_id=report_id, kind=(payload.kind or "impact"),
        original_filename=payload.filename, stored_filename=stored, content_type=payload.content_type,
    )
    db.add(row)
    db.commit()
    return PhotoOut(id=row.id, filename=row.original_filename or row.stored_filename, url=_media_url("report", stored), kind=row.kind)


@router.delete("/report-photos/{photo_id}", response_model=OkResponse)
def delete_report_photo(photo_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    row = _require(db, WhyWhyReportPhoto, photo_id, "Photo")
    whywhy_storage.delete_file("report", row.stored_filename)
    db.delete(row)
    db.commit()
    return OkResponse()


@router.post("/why-nodes/{node_id}/photos", response_model=PhotoOut, status_code=201)
def upload_node_photo(
    node_id: int, payload: PhotoUpload, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> PhotoOut:
    _require(db, WhyWhyNode, node_id, "Why node")
    stored = whywhy_storage.save_base64_image("node", payload.data_base64, payload.content_type)
    row = WhyWhyNodePhoto(
        why_node_id=node_id, original_filename=payload.filename, stored_filename=stored, content_type=payload.content_type,
    )
    db.add(row)
    db.commit()
    return PhotoOut(id=row.id, filename=row.original_filename or row.stored_filename, url=_media_url("node", stored))


@router.delete("/node-photos/{photo_id}", response_model=OkResponse)
def delete_node_photo(photo_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    row = _require(db, WhyWhyNodePhoto, photo_id, "Photo")
    whywhy_storage.delete_file("node", row.stored_filename)
    db.delete(row)
    db.commit()
    return OkResponse()


@router.post("/tasks/{task_id}/photos", response_model=PhotoOut, status_code=201)
def upload_task_photo(
    task_id: int, payload: PhotoUpload, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> PhotoOut:
    _require(db, WhyWhyTask, task_id, "Task")
    stored = whywhy_storage.save_base64_image("task", payload.data_base64, payload.content_type)
    row = WhyWhyTaskPhoto(
        task_id=task_id, original_filename=payload.filename, stored_filename=stored, content_type=payload.content_type,
    )
    db.add(row)
    db.commit()
    return PhotoOut(id=row.id, filename=row.original_filename or row.stored_filename, url=_media_url("task", stored))


@router.delete("/task-photos/{photo_id}", response_model=OkResponse)
def delete_task_photo(photo_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)) -> OkResponse:
    row = _require(db, WhyWhyTaskPhoto, photo_id, "Photo")
    whywhy_storage.delete_file("task", row.stored_filename)
    db.delete(row)
    db.commit()
    return OkResponse()


@router.get("/media/{scope}/{filename}")
def get_media(scope: str, filename: str, _: User = Depends(get_current_user)) -> Response:
    try:
        data, ct = whywhy_storage.read_bytes(scope, filename)
    except FileNotFoundError:
        raise HTTPException(status_code=404, detail="File not found") from None
    return Response(content=data, media_type=ct)


# --------------------------------------------------------------------------- #
# Activity logs
# --------------------------------------------------------------------------- #
_APPROVAL_LOG_ACTIONS = {
    "submit", "submit_direct_complete", "approved_final", "approved_direct",
    "approval_step_passed", "approval_sent_back",
}


def _log_category(action: str) -> str:
    if action in _APPROVAL_LOG_ACTIONS:
        return "approval" if action != "submit" and action != "submit_direct_complete" else "submit"
    if action == "task_created" or action == "tasks_saved":
        return "task"
    if action == "report_fields_updated":
        return "content"
    if action.startswith("status_") or action == "status_changed":
        return "status"
    if action.startswith("why_node"):
        return "content"
    return "other"


@router.get("/reports/{report_id}/logs", response_model=list[ReportLogOut])
def list_report_logs(
    report_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> list[ReportLogOut]:
    _require(db, WhyWhyReport, report_id, "Report")
    rows = db.scalars(
        select(WhyWhyReportLog).where(WhyWhyReportLog.report_id == report_id).order_by(WhyWhyReportLog.id.desc())
    ).all()
    actor_ids = {r.actor_id for r in rows if r.actor_id}
    names: dict[int, str] = {}
    if actor_ids:
        for u in db.scalars(select(User).where(User.id.in_(actor_ids))).all():
            names[u.id] = u.full_name or u.email
    return [
        ReportLogOut(
            id=r.id, action=r.action, field_name=r.field_name, old_value=r.old_value, new_value=r.new_value,
            actor_id=r.actor_id, actor_name=names.get(r.actor_id, "") if r.actor_id else "",
            extra_json=r.extra_json or {}, log_category=_log_category(r.action), created_at=r.created_at,
        )
        for r in rows
    ]


# --------------------------------------------------------------------------- #
# Person picker (responsible / verifier)
# --------------------------------------------------------------------------- #
@router.get("/responsible/context", response_model=ResponsibleContext)
def responsible_context(
    md_machine_id: int | None = None, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> ResponsibleContext:
    titles = db.scalars(select(JobTitle).order_by(JobTitle.title, JobTitle.id)).all()
    return ResponsibleContext(
        md_machine_id=md_machine_id,
        job_titles=[{"id": t.id, "title": t.title} for t in titles],
    )


@router.get("/responsible/users", response_model=list[ResponsibleUser])
def responsible_users(
    job_title_id: int | None = None,
    md_machine_id: int | None = None,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[ResponsibleUser]:
    stmt = select(User).where(User.is_active.is_(True))
    if job_title_id:
        stmt = stmt.where(User.job_title_id == job_title_id)
    # Optionally narrow to users scoped to the machine's HPT/MU/Plant.
    if md_machine_id:
        machine = db.get(Machine, md_machine_id)
        if machine is not None:
            hpt = db.get(HighPerformanceTeam, machine.hpt_id)
            if hpt is not None:
                scoped_user_ids = select(UserOrgScope.user_id).where(
                    UserOrgScope.plant_id.is_not(None),
                    (
                        (UserOrgScope.hpt_id == hpt.id)
                        | ((UserOrgScope.hpt_id.is_(None)) & (UserOrgScope.mu_id == hpt.manufacturing_unit_id))
                        | ((UserOrgScope.hpt_id.is_(None)) & (UserOrgScope.mu_id.is_(None)))
                    ),
                )
                # Keep users either scoped or admin; do not over-filter if none scoped.
                # Only apply when at least one scoped user exists.
                if db.scalar(select(func.count()).select_from(scoped_user_ids.subquery())):
                    stmt = stmt.where(User.id.in_(scoped_user_ids))
    rows = db.scalars(stmt.order_by(User.full_name, User.email, User.id)).all()
    return [
        ResponsibleUser(id=r.id, name=r.full_name or r.email or "", email=r.email or "", job_title_id=r.job_title_id)
        for r in rows
    ]


@router.get("/machine-kpis", response_model=list[MachineKpiOption])
def machine_kpi_options(
    machine_ids: str = "",
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[MachineKpiOption]:
    """Machine-owned KPIs for a set of machines — the candidate list for
    associating a countermeasure with KPIs. `machine_ids` is comma separated."""
    ids = _tracking_csv_ints(machine_ids)
    if not ids:
        return []
    labels: dict[int, str] = {}
    for m in db.scalars(select(Machine).where(Machine.id.in_(tuple(ids)))).all():
        labels[int(m.id)] = machine_label(db, m) or ""
    kpis = db.scalars(
        select(KpiDefinition)
        .where(KpiDefinition.owner_kind == "machine", KpiDefinition.machine_id.in_(tuple(ids)))
        .order_by(KpiDefinition.name, KpiDefinition.id)
    ).all()
    return [
        MachineKpiOption(
            id=int(k.id),
            name=k.name,
            unit=k.unit,
            machine_id=int(k.machine_id),
            machine_label=labels.get(int(k.machine_id)),
        )
        for k in kpis
    ]


# --------------------------------------------------------------------------- #
# YY levels
# --------------------------------------------------------------------------- #
@router.get("/yy-levels", response_model=list[YyLevelOut])
def list_yy_levels(
    include_inactive: bool = False,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> list[WhyWhyYYLevel]:
    stmt = select(WhyWhyYYLevel)
    if not include_inactive:
        stmt = stmt.where(WhyWhyYYLevel.is_active.is_(True))
    return list(db.scalars(stmt.order_by(WhyWhyYYLevel.sort_order, WhyWhyYYLevel.id)).all())


@router.post("/yy-levels", response_model=dict, status_code=201)
def create_yy_level(
    payload: YyLevelCreate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> dict:
    if db.scalar(select(WhyWhyYYLevel).where(WhyWhyYYLevel.name == payload.name.strip())):
        raise HTTPException(status_code=409, detail="YY level already exists")
    row = WhyWhyYYLevel(name=payload.name.strip(), sort_order=payload.sort_order, is_active=payload.is_active)
    db.add(row)
    db.commit()
    return {"id": row.id}


@router.put("/yy-levels/{level_id}", response_model=OkResponse)
def update_yy_level(
    level_id: int, payload: YyLevelUpdate, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyYYLevel, level_id, "YY level")
    data = payload.model_dump(exclude_unset=True)
    if "name" in data and data["name"] is not None:
        row.name = data["name"].strip()
    if "sort_order" in data and data["sort_order"] is not None:
        row.sort_order = data["sort_order"]
    if "is_active" in data and data["is_active"] is not None:
        row.is_active = data["is_active"]
    db.commit()
    return OkResponse()


@router.delete("/yy-levels/{level_id}", response_model=OkResponse)
def delete_yy_level(
    level_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> OkResponse:
    row = _require(db, WhyWhyYYLevel, level_id, "YY level")
    in_use = db.scalar(select(WhyWhyReport.id).where(WhyWhyReport.yy_level_id == level_id).limit(1))
    if in_use:
        raise HTTPException(status_code=400, detail="YY level is used by reports")
    db.delete(row)
    db.commit()
    return OkResponse()


# --------------------------------------------------------------------------- #
# Approval flows (one per YY level)
# --------------------------------------------------------------------------- #
@router.get("/approval-flows", response_model=list[ApprovalFlowListItem])
def list_approval_flows(
    db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> list[ApprovalFlowListItem]:
    levels = db.scalars(
        select(WhyWhyYYLevel).order_by(WhyWhyYYLevel.sort_order, WhyWhyYYLevel.id)
    ).all()
    out: list[ApprovalFlowListItem] = []
    for level in levels:
        flow = db.scalar(select(WhyWhyApprovalFlow).where(WhyWhyApprovalFlow.yy_level_id == level.id))
        step_count = 0
        if flow:
            step_count = int(
                db.scalar(
                    select(func.count())
                    .select_from(WhyWhyApprovalFlowStep)
                    .where(WhyWhyApprovalFlowStep.flow_id == flow.id)
                )
                or 0
            )
        out.append(
            ApprovalFlowListItem(
                yy_level_id=level.id,
                yy_level_name=level.name,
                has_flow=bool(flow and step_count > 0),
                step_count=step_count,
            )
        )
    return out


@router.get("/approval-flows/{yy_level_id}", response_model=ApprovalFlowOut)
def get_approval_flow(
    yy_level_id: int, db: Session = Depends(get_db), _: User = Depends(get_current_user)
) -> ApprovalFlowOut:
    level = _require(db, WhyWhyYYLevel, yy_level_id, "YY level")
    flow = db.scalar(select(WhyWhyApprovalFlow).where(WhyWhyApprovalFlow.yy_level_id == yy_level_id))
    steps_out: list[ApprovalFlowStepOut] = []
    if flow:
        rows = db.scalars(
            select(WhyWhyApprovalFlowStep)
            .where(WhyWhyApprovalFlowStep.flow_id == flow.id)
            .order_by(WhyWhyApprovalFlowStep.step_order, WhyWhyApprovalFlowStep.id)
        ).all()
        for row in rows:
            jt = db.get(JobTitle, row.job_title_id)
            steps_out.append(
                ApprovalFlowStepOut(
                    id=row.id,
                    step_order=row.step_order,
                    scope_level=row.scope_level,
                    job_title_id=row.job_title_id,
                    job_title_name=jt.title if jt else "",
                    eligible_user_count=eligible_user_count_for_step(db, row.scope_level, row.job_title_id),
                )
            )
    return ApprovalFlowOut(
        yy_level_id=yy_level_id,
        yy_level_name=level.name,
        is_active=bool(flow.is_active) if flow else True,
        steps=steps_out,
    )


@router.put("/approval-flows/{yy_level_id}", response_model=OkResponse)
def update_approval_flow(
    yy_level_id: int,
    payload: ApprovalFlowUpdate,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
) -> OkResponse:
    _require(db, WhyWhyYYLevel, yy_level_id, "YY level")
    flow = db.scalar(select(WhyWhyApprovalFlow).where(WhyWhyApprovalFlow.yy_level_id == yy_level_id))
    if flow is None:
        flow = WhyWhyApprovalFlow(yy_level_id=yy_level_id, is_active=payload.is_active)
        db.add(flow)
        db.flush()
    else:
        flow.is_active = payload.is_active

    db.execute(
        WhyWhyApprovalFlowStep.__table__.delete().where(WhyWhyApprovalFlowStep.flow_id == flow.id)
    )
    for step in payload.steps:
        if db.get(JobTitle, step.job_title_id) is None:
            raise HTTPException(status_code=400, detail=f"Invalid job_title_id {step.job_title_id}")
        db.add(
            WhyWhyApprovalFlowStep(
                flow_id=flow.id,
                step_order=step.step_order,
                scope_level=step.scope_level,
                job_title_id=step.job_title_id,
            )
        )
    db.commit()
    return OkResponse()
