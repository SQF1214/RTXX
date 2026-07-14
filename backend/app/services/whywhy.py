from __future__ import annotations

from datetime import datetime, timedelta, timezone

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit
from app.models.org import UserOrgScope
from app.models.user import User
from app.models.whywhy import (
    WhyWhyApprovalFlow,
    WhyWhyApprovalFlowStep,
    WhyWhyEquipment,
    WhyWhyEvalConfig,
    WhyWhyFailureMode,
    WhyWhyMachineType,
    WhyWhyNode,
    WhyWhyReport,
    WhyWhyReportMachine,
    WhyWhyTask,
    WhyWhyTaskKpi,
    WhyWhyTaskMachine,
    WhyWhyYYLevel,
)


def recompute_root_causes(db: Session, report_id: int) -> None:
    """A node is a root cause when it is a leaf (no children) and not marked irrelevant."""
    nodes = db.scalars(select(WhyWhyNode).where(WhyWhyNode.report_id == report_id)).all()
    parent_ids = {n.parent_id for n in nodes if n.parent_id is not None}
    for node in nodes:
        is_leaf = node.id not in parent_ids
        node.is_root_cause = is_leaf and not node.is_irrelevant


def task_is_completed(verification_status: str, verifier: str | None) -> bool:
    # A countermeasure counts as complete once it is verified. The verifier name is
    # optional metadata and no longer gates completion.
    return (verification_status or "").strip().lower() == "verified"


def report_task_summary(report: WhyWhyReport) -> dict[str, int]:
    total = len(report.tasks)
    done = sum(1 for t in report.tasks if t.is_completed)
    pending = sum(1 for t in report.tasks if t.verification_status == "pending_verification")
    return {"total": total, "done": done, "pending_verification": pending}


def _today_iso() -> str:
    return datetime.now(timezone.utc).date().isoformat()


def report_task_summary_full(report: WhyWhyReport) -> dict:
    """Rich task summary for the report list (matches the 8080 action pill logic)."""
    today = _today_iso()
    total = len(report.tasks)
    done = 0
    overdue = 0
    pending = 0
    latest_completed_at = ""
    latest_planned_due = ""
    for t in report.tasks:
        completed = bool(t.is_completed)
        due = (t.due_date or "").strip()
        if completed:
            done += 1
            ca = t.completion_date or (t.updated_at.isoformat(sep=" ", timespec="seconds") if t.updated_at else "")
            if ca and (not latest_completed_at or ca > latest_completed_at):
                latest_completed_at = ca
        elif due and due < today:
            overdue += 1
        if (
            not completed
            and (t.verification_status or "").strip().lower() == "pending_verification"
            and str(t.corrective_action or "").strip()
        ):
            pending += 1
        if due and (not latest_planned_due or due > latest_planned_due):
            latest_planned_due = due
    return {
        "total": total,
        "done": done,
        "pending_verification": pending,
        "overdue_count": overdue,
        "is_overdue": overdue > 0,
        "latest_completed_at": latest_completed_at,
        "latest_planned_due_date": latest_planned_due,
    }


def report_action_key(summary: dict) -> str:
    """One of: none / overdue / done / pending_verification / progress."""
    total = int(summary.get("total") or 0)
    if total == 0:
        return "none"
    if summary.get("is_overdue"):
        return "overdue"
    if int(summary.get("done") or 0) >= total:
        return "done"
    if int(summary.get("pending_verification") or 0) > 0:
        return "pending_verification"
    return "progress"


def write_log(
    db: Session,
    report_id: int,
    action: str,
    actor_id: int | None = None,
    field_name: str | None = None,
    old_value: str | None = None,
    new_value: str | None = None,
    extra: dict | None = None,
) -> None:
    from app.models.whywhy import WhyWhyReportLog

    db.add(
        WhyWhyReportLog(
            report_id=report_id,
            action=action,
            field_name=field_name,
            old_value=old_value,
            new_value=new_value,
            actor_id=actor_id,
            extra_json=extra,
        )
    )


def collect_descendant_ids(db: Session, report_id: int, root_id: int) -> list[int]:
    """Return root_id plus all descendant node ids within the report."""
    nodes = db.scalars(select(WhyWhyNode).where(WhyWhyNode.report_id == report_id)).all()
    children: dict[int | None, list[int]] = {}
    for n in nodes:
        children.setdefault(n.parent_id, []).append(n.id)
    result: list[int] = []
    stack = [root_id]
    while stack:
        current = stack.pop()
        result.append(current)
        stack.extend(children.get(current, []))
    return result


def next_report_version(db: Session, failure_mode_id: int) -> int:
    current = db.scalar(
        select(func.max(WhyWhyReport.version)).where(WhyWhyReport.failure_mode_id == failure_mode_id)
    )
    return int(current or 0) + 1


def create_report_for_failure_mode(
    db: Session, failure_mode_id: int, title: str | None, created_by_id: int | None
) -> WhyWhyReport:
    """Create a fresh Why-Why report under a failure mode, cloning the latest
    version's content when one exists. Mirrors the `POST /failure-modes/{id}/reports`
    endpoint so it can be reused when starting an analysis from an alarm event.
    The caller is responsible for committing."""
    version = next_report_version(db, failure_mode_id)
    report = WhyWhyReport(
        failure_mode_id=failure_mode_id,
        title=(title or "").strip() or "Why-Why Report",
        version=version,
        status="draft",
        created_by_id=created_by_id,
    )
    db.add(report)
    db.flush()

    previous = db.scalar(
        select(WhyWhyReport)
        .where(WhyWhyReport.failure_mode_id == failure_mode_id, WhyWhyReport.id != report.id)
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

    return report


def clone_report_content(db: Session, source: WhyWhyReport, target: WhyWhyReport) -> None:
    """Copy why-tree + tasks from a previous report version into a fresh one."""
    # Copy why nodes preserving structure (remap old id -> new node).
    src_nodes = sorted(source.why_nodes, key=lambda n: (n.level, n.sort_order, n.id))
    id_map: dict[int, WhyWhyNode] = {}
    # Insert level by level so parents exist (flush to get ids).
    for level in sorted({n.level for n in src_nodes}):
        for src in [n for n in src_nodes if n.level == level]:
            new_node = WhyWhyNode(
                report_id=target.id,
                parent_id=id_map[src.parent_id].id if src.parent_id in id_map else None,
                level=src.level,
                sort_order=src.sort_order,
                title=src.title,
                description=src.description,
                is_irrelevant=src.is_irrelevant,
                is_root_cause=src.is_root_cause,
            )
            db.add(new_node)
            db.flush()
            id_map[src.id] = new_node

    for src_task in source.tasks:
        new_task = WhyWhyTask(
            report_id=target.id,
            why_node_id=id_map[src_task.why_node_id].id if src_task.why_node_id in id_map else None,
            corrective_action=src_task.corrective_action,
            cm_ladder=src_task.cm_ladder,
            countermeasure_type=src_task.countermeasure_type,
            countermeasure_level=src_task.countermeasure_level,
            countermeasure_level_id=src_task.countermeasure_level_id,
            responsible=src_task.responsible,
            # Reset verification for the new version.
            verifier=None,
            due_date=src_task.due_date,
            completion_date=None,
            verification_date=None,
            completion_summary=None,
            verification=None,
            verification_status="open",
            is_completed=False,
        )
        db.add(new_task)
        db.flush()
        for link in src_task.machine_links:
            db.add(WhyWhyTaskMachine(task_id=new_task.id, machine_id=link.machine_id))
        for link in src_task.kpi_links:
            db.add(WhyWhyTaskKpi(task_id=new_task.id, kpi_definition_id=link.kpi_definition_id))

    # Copy the report's analysis-target machines.
    for link in source.machine_links:
        db.add(WhyWhyReportMachine(report_id=target.id, machine_id=link.machine_id))


def failure_mode_location(db: Session, fm: WhyWhyFailureMode) -> dict[str, str | None]:
    equipment = db.get(WhyWhyEquipment, fm.equipment_id)
    component = equipment.component if equipment else None
    machine = component.machine if component else None
    machine_type = machine.machine_type if machine else None
    return {
        "equipment_name": (equipment.name or equipment.code) if equipment else None,
        "component_name": component.name if component else None,
        "machine_name": (machine.name or machine.code) if machine else None,
        "machine_type_name": machine_type.name if machine_type else None,
    }


def utcnow() -> datetime:
    return datetime.now(timezone.utc)


# --------------------------------------------------------------------------- #
# Approval workflow helpers
# --------------------------------------------------------------------------- #
def machine_type_hpt_id(db: Session, machine_type_id: int | None) -> int | None:
    """The master-data HPT that a Why-Why machine type maps to (approval anchor)."""
    if not machine_type_id:
        return None
    mt = db.get(WhyWhyMachineType, int(machine_type_id))
    return int(mt.hpt_id) if mt and mt.hpt_id else None


def failure_mode_machine_type_id(db: Session, failure_mode_id: int) -> int | None:
    fm = db.get(WhyWhyFailureMode, failure_mode_id)
    if not fm:
        return None
    equipment = db.get(WhyWhyEquipment, fm.equipment_id)
    component = equipment.component if equipment else None
    machine = component.machine if component else None
    return int(machine.machine_type_id) if machine else None


def report_hpt_id(db: Session, report: WhyWhyReport) -> int | None:
    """HPT anchoring a report (approval routing): the HPT that the report's
    Why-Why machine type maps to. All of a report's target machines live under
    this HPT."""
    mt_id = failure_mode_machine_type_id(db, report.failure_mode_id)
    return machine_type_hpt_id(db, mt_id)


def resolve_hpt_org(db: Session, hpt_id: int | None) -> dict | None:
    """Return {plant_id, mu_id, hpt_id} for an HPT, or None."""
    if not hpt_id:
        return None
    hpt = db.get(HighPerformanceTeam, int(hpt_id))
    if not hpt:
        return None
    mu = db.get(ManufacturingUnit, int(hpt.manufacturing_unit_id)) if hpt.manufacturing_unit_id else None
    return {
        "plant_id": int(mu.plant_id) if mu else None,
        "mu_id": int(mu.id) if mu else None,
        "hpt_id": int(hpt.id),
    }


def resolve_report_org(db: Session, report: WhyWhyReport) -> dict | None:
    return resolve_hpt_org(db, report_hpt_id(db, report))


def md_machine_options(db: Session, failure_mode_id: int) -> list[dict]:
    """Master-data machines under the HPT that the report's machine type maps to."""
    mt_id = failure_mode_machine_type_id(db, failure_mode_id)
    hpt_id = machine_type_hpt_id(db, mt_id)
    if not hpt_id:
        return []
    rows = db.scalars(
        select(Machine)
        .where(Machine.hpt_id == hpt_id, Machine.is_active.is_(True))
        .order_by(Machine.display_order, Machine.machine_id, Machine.id)
    ).all()
    return [{"id": int(r.id), "machine_id": r.machine_id, "name": r.name} for r in rows]


def machine_label(db: Session, machine: Machine | None) -> str | None:
    if machine is None:
        return None
    return machine.name or machine.machine_id



def approval_flow_for_level(db: Session, yy_level_id: int | None) -> WhyWhyApprovalFlow | None:
    if not yy_level_id:
        return None
    return db.scalar(
        select(WhyWhyApprovalFlow).where(
            WhyWhyApprovalFlow.yy_level_id == int(yy_level_id),
            WhyWhyApprovalFlow.is_active.is_(True),
        )
    )


def approval_steps_for_level(db: Session, yy_level_id: int | None) -> list[WhyWhyApprovalFlowStep]:
    flow = approval_flow_for_level(db, yy_level_id)
    if not flow:
        return []
    return list(
        db.scalars(
            select(WhyWhyApprovalFlowStep)
            .where(WhyWhyApprovalFlowStep.flow_id == flow.id)
            .order_by(WhyWhyApprovalFlowStep.step_order, WhyWhyApprovalFlowStep.id)
        ).all()
    )


def user_can_approve_step(
    db: Session, user: User, step: WhyWhyApprovalFlowStep, org: dict | None
) -> bool:
    """Whether a user may act on an approval step.

    An **admin** (``user.role == "admin"``) may approve any step (parity with the
    legacy system). Otherwise the user's job title must match the step AND they
    must hold an org scope **at exactly the step's scope level** for the report's
    node — no higher-scope-covers-lower. A step may list several approver rows;
    passing any one is sufficient (checked by the caller).
    """
    if (user.role or "").strip().lower() == "admin":
        return True
    if not user.job_title_id or int(user.job_title_id) != int(step.job_title_id):
        return False
    if not org:
        return False
    scopes = db.scalars(select(UserOrgScope).where(UserOrgScope.user_id == user.id)).all()
    level = step.scope_level
    for s in scopes:
        if level == "hpt" and s.hpt_id is not None and org.get("hpt_id") and int(s.hpt_id) == int(org["hpt_id"]):
            return True
        if (
            level == "mu"
            and s.hpt_id is None
            and s.mu_id is not None
            and org.get("mu_id")
            and int(s.mu_id) == int(org["mu_id"])
        ):
            return True
        if (
            level == "plant"
            and s.hpt_id is None
            and s.mu_id is None
            and org.get("plant_id")
            and int(s.plant_id) == int(org["plant_id"])
        ):
            return True
    return False


def eligible_user_count_for_step(db: Session, scope_level: str, job_title_id: int) -> int:
    """Count active users with the required job title and at least one scope at the level."""
    stmt = select(func.count(func.distinct(User.id))).select_from(User).join(
        UserOrgScope, UserOrgScope.user_id == User.id
    ).where(User.is_active.is_(True), User.job_title_id == int(job_title_id))
    if scope_level == "hpt":
        stmt = stmt.where(UserOrgScope.hpt_id.is_not(None))
    elif scope_level == "mu":
        stmt = stmt.where(UserOrgScope.hpt_id.is_(None), UserOrgScope.mu_id.is_not(None))
    else:  # plant
        stmt = stmt.where(UserOrgScope.hpt_id.is_(None), UserOrgScope.mu_id.is_(None))
    return int(db.scalar(stmt) or 0)


def report_has_open_tasks(report: WhyWhyReport) -> bool:
    return any(not bool(t.is_completed) for t in report.tasks)


def report_status_display(report: WhyWhyReport) -> str:
    status = (report.status or "draft").strip().lower()
    if status == "approved" and not report_has_open_tasks(report):
        return "completed"
    return status


def close_alarms_for_report(db: Session, report: WhyWhyReport) -> int:
    """Auto-close any alarm events linked to this Why-Why report once the report is
    **completed** (approved with every countermeasure task verified). Returns the
    number of alarms closed. The caller is responsible for committing."""
    from app.models.simulator import AlarmEvent  # local import avoids a cycle

    db.flush()
    db.refresh(report, attribute_names=["tasks"])
    if report_status_display(report) != "completed":
        return 0

    now = utcnow()
    alarms = db.scalars(
        select(AlarmEvent).where(
            AlarmEvent.whywhy_report_id == report.id, AlarmEvent.status != "closed"
        )
    ).all()
    for alarm in alarms:
        if alarm.acknowledged_at is None:
            alarm.acknowledged_at = now
        alarm.status = "closed"
        alarm.resolution_type = "whywhy_report"
        alarm.closed_at = now
    return len(alarms)


def yy_level_name(db: Session, yy_level_id: int | None) -> str | None:
    if not yy_level_id:
        return None
    lvl = db.get(WhyWhyYYLevel, int(yy_level_id))
    return lvl.name if lvl else None


# --------------------------------------------------------------------------- #
# Countermeasure effectiveness re-evaluation
# --------------------------------------------------------------------------- #
def get_eval_config(db: Session) -> WhyWhyEvalConfig:
    """The singleton effectiveness-evaluation config (window_days, deadband_pct)."""
    cfg = db.get(WhyWhyEvalConfig, 1)
    if cfg is None:
        cfg = WhyWhyEvalConfig(id=1, window_days=30, deadband_pct=2.0)
        db.add(cfg)
        db.flush()
    return cfg


def _parse_day_noon(value: str | None) -> datetime | None:
    if not value:
        return None
    try:
        d = datetime.strptime(value.strip()[:10], "%Y-%m-%d")
    except (TypeError, ValueError):
        return None
    return d.replace(hour=12, tzinfo=timezone.utc)


def _kpi_avg(db: Session, kpi, start: datetime, end: datetime) -> float | None:
    """Average non-zero KPI value in [start, end). Zero = "no production", excluded."""
    from app.models.simulator import KpiDataPoint  # local import avoids a cycle

    values: list[float] = []
    if kpi.source_type == "computed":
        from app.services.kpi_metric import compute_series

        for (ts, value, _complete) in compute_series(db, kpi):
            t = ts if ts.tzinfo else ts.replace(tzinfo=timezone.utc)
            if start <= t < end and value != 0:
                values.append(value)
    else:
        pts = db.scalars(
            select(KpiDataPoint).where(
                KpiDataPoint.kpi_definition_id == kpi.id,
                KpiDataPoint.timestamp >= start,
                KpiDataPoint.timestamp < end,
            )
        ).all()
        values = [p.value for p in pts if p.value != 0]
    if not values:
        return None
    return sum(values) / len(values)


def _kpi_effect(
    db: Session, kpi, marker: datetime, window_days: int, deadband_pct: float
) -> str:
    """Classify a countermeasure's effect on one KPI as positive / negative / none.

    Compares the average value in the window before ``marker`` with the window
    after it. ``none`` when data is missing or the relative change is within the
    deadband; direction judged by ``kpi.higher_better``."""
    win = timedelta(days=window_days)
    before = _kpi_avg(db, kpi, marker - win, marker)
    after = _kpi_avg(db, kpi, marker + timedelta(seconds=1), marker + win)
    if before is None or after is None:
        return "none"
    delta = after - before
    denom = abs(before) if before != 0 else None
    rel = (delta / denom * 100.0) if denom else (100.0 if delta != 0 else 0.0)
    if abs(rel) < float(deadband_pct):
        return "none"
    improved = (delta > 0) == bool(kpi.higher_better)
    return "positive" if improved else "negative"


def evaluate_report_reeval(
    db: Session, report: WhyWhyReport, cfg: WhyWhyEvalConfig, now: datetime | None = None
) -> tuple[str, list[int]]:
    """For a **completed** report (approved + all CM verified), decide its bucket:

    - ``need_reeval`` + the offending task ids, if any countermeasure whose
      evaluation window has already elapsed shows a none/negative effect on an
      associated KPI.
    - ``closed`` otherwise. A completed report is closed as soon as it is approved
      with all countermeasures verified; it only leaves ``closed`` for
      ``need_reeval`` once enough post-countermeasure data has accumulated (the
      after-window has elapsed) and the measured effect is none/negative.
    """
    from app.models.simulator import KpiDefinition  # local import avoids a cycle

    now = now or utcnow()
    win = timedelta(days=int(cfg.window_days))
    bad_task_ids: list[int] = []
    for task in report.tasks:
        kpi_ids = [int(k.kpi_definition_id) for k in task.kpi_links]
        if not kpi_ids:
            continue
        marker = (
            _parse_day_noon(task.completion_date)
            or _parse_day_noon(task.due_date)
            or (report.created_at if report.created_at.tzinfo else report.created_at.replace(tzinfo=timezone.utc))
        )
        # Trigger gate: only evaluate once the after-window has fully elapsed.
        if now < marker + win:
            continue
        task_bad = False
        for kid in kpi_ids:
            kpi = db.get(KpiDefinition, kid)
            if kpi is None:
                continue
            if _kpi_effect(db, kpi, marker, int(cfg.window_days), float(cfg.deadband_pct)) in ("none", "negative"):
                task_bad = True
        if task_bad:
            bad_task_ids.append(int(task.id))
    if bad_task_ids:
        return "need_reeval", bad_task_ids
    return "closed", []


def report_lifecycle(
    db: Session, report: WhyWhyReport, cfg: WhyWhyEvalConfig | None = None, now: datetime | None = None
) -> tuple[str, list[int]]:
    """Overall tracking lifecycle bucket for a report + offending task ids.

    One of: ``draft`` (draft/revision_required) · ``approval_evaluation``
    (pending_approval) · ``in_progress`` · ``need_reeval`` · ``closed``."""
    st = (report.status or "draft").strip().lower()
    if st in ("draft", "revision_required"):
        return "draft", []
    if st == "pending_approval":
        return "approval_evaluation", []
    if st == "approved":
        if report_has_open_tasks(report):
            return "in_progress", []
        if report.reeval_confirmed_at is not None:
            return "closed", []
        cfg = cfg or get_eval_config(db)
        return evaluate_report_reeval(db, report, cfg, now)
    return "draft", []
