from __future__ import annotations

from datetime import datetime, timezone

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models.whywhy import (
    WhyWhyEquipment,
    WhyWhyFailureMode,
    WhyWhyNode,
    WhyWhyReport,
    WhyWhyTask,
)


def recompute_root_causes(db: Session, report_id: int) -> None:
    """A node is a root cause when it is a leaf (no children) and not marked irrelevant."""
    nodes = db.scalars(select(WhyWhyNode).where(WhyWhyNode.report_id == report_id)).all()
    parent_ids = {n.parent_id for n in nodes if n.parent_id is not None}
    for node in nodes:
        is_leaf = node.id not in parent_ids
        node.is_root_cause = is_leaf and not node.is_irrelevant


def task_is_completed(verification_status: str, verifier: str | None) -> bool:
    return verification_status == "verified" and bool((verifier or "").strip())


def report_task_summary(report: WhyWhyReport) -> dict[str, int]:
    total = len(report.tasks)
    done = sum(1 for t in report.tasks if t.is_completed)
    pending = sum(1 for t in report.tasks if t.verification_status == "pending_verification")
    return {"total": total, "done": done, "pending_verification": pending}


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
        db.add(
            WhyWhyTask(
                report_id=target.id,
                why_node_id=id_map[src_task.why_node_id].id if src_task.why_node_id in id_map else None,
                corrective_action=src_task.corrective_action,
                countermeasure_type=src_task.countermeasure_type,
                countermeasure_level=src_task.countermeasure_level,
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
        )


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
