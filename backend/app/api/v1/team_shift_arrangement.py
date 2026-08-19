from __future__ import annotations

from calendar import monthrange
from datetime import date

from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from sqlalchemy import and_, delete, or_, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, selectinload

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, Machine, ManufacturingUnit
from app.models.org import UserOrgScope
from app.models.team_shift_arrangement import (
    MachineCurrentTeam,
    MachineCurrentTeamMember,
    MachineShiftAssignment,
    MachineTeam,
    ShiftWorker,
)
from app.models.user import User
from app.schemas.team_shift_arrangement import (
    CurrentTeamOptionOut,
    CurrentTeamOut,
    CurrentTeamMemberOut,
    CurrentTeamUpdate,
    MachineArrangementOut,
    ShiftAssignmentBulkUpdate,
    ShiftAssignmentOut,
    ShiftWorkerCreate,
    ShiftWorkerOut,
    ShiftWorkerUpdate,
)

router = APIRouter()
TEAM_CODES = ("A", "B", "C", "D")


def _machine_context(db: Session, machine_id: int) -> tuple[Machine, int, int, int]:
    row = db.execute(
        select(
            Machine,
            ManufacturingUnit.plant_id,
            ManufacturingUnit.id,
            HighPerformanceTeam.id,
        )
        .join(HighPerformanceTeam, Machine.hpt_id == HighPerformanceTeam.id)
        .join(
            ManufacturingUnit,
            HighPerformanceTeam.manufacturing_unit_id == ManufacturingUnit.id,
        )
        .where(Machine.id == machine_id, Machine.is_active.is_(True))
    ).one_or_none()
    if row is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, detail="Active machine not found"
        )
    return row[0], row[1], row[2], row[3]


def _assert_machine_access(
    db: Session,
    user: User,
    plant_id: int,
    mu_id: int,
    hpt_id: int,
) -> None:
    if (user.role or "").strip().lower() == "admin":
        return
    grant = db.scalar(
        select(UserOrgScope.id).where(
            UserOrgScope.user_id == user.id,
            UserOrgScope.plant_id == plant_id,
            or_(
                UserOrgScope.mu_id.is_(None),
                and_(UserOrgScope.mu_id == mu_id, UserOrgScope.hpt_id.is_(None)),
                and_(
                    UserOrgScope.mu_id == mu_id,
                    UserOrgScope.hpt_id == hpt_id,
                ),
            ),
        )
    )
    if grant is None:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="No access to this machine scope",
        )


def _authorized_machine(db: Session, user: User, machine_id: int) -> Machine:
    machine, plant_id, mu_id, hpt_id = _machine_context(db, machine_id)
    _assert_machine_access(db, user, plant_id, mu_id, hpt_id)
    return machine


def _ensure_teams(db: Session, machine_id: int, user_id: int) -> None:
    existing = set(
        db.scalars(
            select(MachineTeam.code).where(MachineTeam.machine_id == machine_id)
        ).all()
    )
    for code in TEAM_CODES:
        if code not in existing:
            db.add(
                MachineTeam(
                    machine_id=machine_id, code=code, created_by_id=user_id
                )
            )
    if len(existing) < len(TEAM_CODES):
        db.commit()


def _current_team_out(db: Session, machine_id: int) -> CurrentTeamOut:
    teams = db.scalars(
        select(MachineTeam)
        .options(selectinload(MachineTeam.workers))
        .where(MachineTeam.machine_id == machine_id)
        .order_by(MachineTeam.code)
    ).all()
    current = db.get(MachineCurrentTeam, machine_id)
    selected_member_ids = list(
        db.scalars(
            select(MachineCurrentTeamMember.worker_id)
            .where(MachineCurrentTeamMember.machine_id == machine_id)
            .order_by(MachineCurrentTeamMember.worker_id)
        ).all()
    )
    return CurrentTeamOut(
        machine_id=machine_id,
        current_team_code=current.team_code if current is not None else None,
        selected_member_ids=selected_member_ids,
        teams=[
            CurrentTeamOptionOut(
                code=team.code,
                members=[
                    CurrentTeamMemberOut(
                        id=worker.id,
                        worker_code=worker.worker_code,
                        name=worker.name,
                    )
                    for worker in team.workers
                ],
            )
            for team in teams
        ],
        updated_at=current.updated_at if current is not None else None,
    )


@router.get("/machines/{machine_id}/current-team", response_model=CurrentTeamOut)
def get_current_team(
    machine_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> CurrentTeamOut:
    _authorized_machine(db, current_user, machine_id)
    _ensure_teams(db, machine_id, current_user.id)
    return _current_team_out(db, machine_id)


@router.put("/machines/{machine_id}/current-team", response_model=CurrentTeamOut)
def update_current_team(
    machine_id: int,
    payload: CurrentTeamUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> CurrentTeamOut:
    _authorized_machine(db, current_user, machine_id)
    _ensure_teams(db, machine_id, current_user.id)
    team = db.scalar(
        select(MachineTeam)
        .options(selectinload(MachineTeam.workers))
        .where(
            MachineTeam.machine_id == machine_id,
            MachineTeam.code == payload.team_code,
        )
    )
    if team is None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Selected Team is not available for this Machine",
        )
    available_member_ids = {worker.id for worker in team.workers}
    selected_member_ids = set(payload.member_ids)
    if not selected_member_ids.issubset(available_member_ids):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Every selected member must belong to the selected Team",
        )
    current = db.get(MachineCurrentTeam, machine_id)
    if current is None:
        current = MachineCurrentTeam(machine_id=machine_id)
        db.add(current)
    current.team_code = payload.team_code
    current.updated_by_id = current_user.id
    db.flush()
    db.execute(
        delete(MachineCurrentTeamMember).where(
            MachineCurrentTeamMember.machine_id == machine_id
        )
    )
    db.add_all(
        [
            MachineCurrentTeamMember(machine_id=machine_id, worker_id=worker_id)
            for worker_id in sorted(selected_member_ids)
        ]
    )
    db.commit()
    return _current_team_out(db, machine_id)


@router.get("/machines/{machine_id}", response_model=MachineArrangementOut)
def get_machine_arrangement(
    machine_id: int,
    year: int = Query(..., ge=2000, le=2100),
    month: int = Query(..., ge=1, le=12),
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> MachineArrangementOut:
    machine = _authorized_machine(db, current_user, machine_id)
    _ensure_teams(db, machine_id, current_user.id)
    teams = db.scalars(
        select(MachineTeam)
        .options(selectinload(MachineTeam.workers))
        .where(MachineTeam.machine_id == machine_id)
        .order_by(MachineTeam.code)
    ).all()
    start_date = date(year, month, 1)
    end_date = date(year, month, monthrange(year, month)[1])
    assignments = db.scalars(
        select(MachineShiftAssignment)
        .where(
            MachineShiftAssignment.machine_id == machine_id,
            MachineShiftAssignment.assignment_date.between(start_date, end_date),
        )
        .order_by(
            MachineShiftAssignment.assignment_date,
            MachineShiftAssignment.shift,
        )
    ).all()
    return MachineArrangementOut(
        machine_id=machine.id,
        machine_label=machine.machine_id
        + (f" · {machine.name}" if machine.name else ""),
        year=year,
        month=month,
        teams=list(teams),
        assignments=list(assignments),
    )


@router.post(
    "/machines/{machine_id}/workers",
    response_model=ShiftWorkerOut,
    status_code=status.HTTP_201_CREATED,
)
def create_worker(
    machine_id: int,
    payload: ShiftWorkerCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> ShiftWorker:
    _authorized_machine(db, current_user, machine_id)
    _ensure_teams(db, machine_id, current_user.id)
    team = db.scalar(
        select(MachineTeam).where(
            MachineTeam.machine_id == machine_id,
            MachineTeam.code == payload.team_code,
        )
    )
    if team is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, detail="Machine team not found"
        )
    worker = ShiftWorker(
        machine_team_id=team.id,
        worker_code=payload.worker_code.strip(),
        name=payload.name.strip(),
        created_by_id=current_user.id,
        updated_by_id=current_user.id,
    )
    db.add(worker)
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Worker ID already exists in this machine team",
        ) from exc
    db.refresh(worker)
    return worker


@router.patch(
    "/machines/{machine_id}/workers/{worker_id}",
    response_model=ShiftWorkerOut,
)
def update_worker(
    machine_id: int,
    worker_id: int,
    payload: ShiftWorkerUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> ShiftWorker:
    _authorized_machine(db, current_user, machine_id)
    worker = db.scalar(
        select(ShiftWorker)
        .join(MachineTeam, ShiftWorker.machine_team_id == MachineTeam.id)
        .where(
            ShiftWorker.id == worker_id, MachineTeam.machine_id == machine_id
        )
    )
    if worker is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, detail="Worker not found"
        )
    team = db.scalar(
        select(MachineTeam).where(
            MachineTeam.machine_id == machine_id,
            MachineTeam.code == payload.team_code,
        )
    )
    if team is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, detail="Machine team not found"
        )
    worker.machine_team_id = team.id
    worker.worker_code = payload.worker_code.strip()
    worker.name = payload.name.strip()
    worker.updated_by_id = current_user.id
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Worker ID already exists in the target machine team",
        ) from exc
    db.refresh(worker)
    return worker


@router.delete(
    "/machines/{machine_id}/workers/{worker_id}",
    status_code=status.HTTP_204_NO_CONTENT,
)
def delete_worker(
    machine_id: int,
    worker_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    _authorized_machine(db, current_user, machine_id)
    worker = db.scalar(
        select(ShiftWorker)
        .join(MachineTeam, ShiftWorker.machine_team_id == MachineTeam.id)
        .where(
            ShiftWorker.id == worker_id, MachineTeam.machine_id == machine_id
        )
    )
    if worker is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND, detail="Worker not found"
        )
    db.delete(worker)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.put(
    "/machines/{machine_id}/assignments",
    response_model=list[ShiftAssignmentOut],
)
def update_assignments(
    machine_id: int,
    payload: ShiftAssignmentBulkUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[MachineShiftAssignment]:
    _authorized_machine(db, current_user, machine_id)
    slots = {(item.assignment_date, item.shift) for item in payload.items}
    if len(slots) != len(payload.items):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Duplicate date/shift slots in request",
        )
    existing_rows = db.scalars(
        select(MachineShiftAssignment).where(
            MachineShiftAssignment.machine_id == machine_id,
            or_(
                *[
                    and_(
                        MachineShiftAssignment.assignment_date == assignment_date,
                        MachineShiftAssignment.shift == shift_number,
                    )
                    for assignment_date, shift_number in slots
                ]
            ),
        )
    ).all()
    existing = {(row.assignment_date, row.shift): row for row in existing_rows}
    changed: list[MachineShiftAssignment] = []
    for item in payload.items:
        key = (item.assignment_date, item.shift)
        row = existing.get(key)
        if item.status == "unassigned":
            if row is not None:
                db.delete(row)
            continue
        if row is None:
            row = MachineShiftAssignment(
                machine_id=machine_id,
                assignment_date=item.assignment_date,
                shift=item.shift,
                created_by_id=current_user.id,
            )
            db.add(row)
        row.status = item.status
        row.team_code = item.team_code
        row.updated_by_id = current_user.id
        changed.append(row)
    db.commit()
    for row in changed:
        db.refresh(row)
    return changed
