from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Response, status
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.core.security import hash_password
from app.db.session import get_db
from app.models.master_data import HighPerformanceTeam, ManufacturingUnit, Plant
from app.models.org import JobTitle, Role, UserOrgScope
from app.models.user import User
from app.schemas.org import OrgScopeOut, UserScopesUpdate
from app.schemas.user import UserAdminOut, UserCreate, UserOut, UserUpdate

router = APIRouter()


def _serialize(user: User, db: Session) -> UserAdminOut:
    role = db.get(Role, user.role_id) if user.role_id else None
    title = db.get(JobTitle, user.job_title_id) if user.job_title_id else None
    scope_count = db.scalar(
        select(func.count()).select_from(UserOrgScope).where(UserOrgScope.user_id == user.id)
    ) or 0
    return UserAdminOut(
        id=user.id,
        email=user.email,
        full_name=user.full_name,
        role=user.role,
        role_id=user.role_id,
        role_name=role.name if role else None,
        job_title_id=user.job_title_id,
        job_title=title.title if title else None,
        is_active=user.is_active,
        org_scope_count=scope_count,
    )


def _validate_refs(db: Session, role_id: int | None, job_title_id: int | None) -> None:
    if role_id is not None and db.get(Role, role_id) is None:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid role_id")
    if job_title_id is not None and db.get(JobTitle, job_title_id) is None:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid job_title_id")


@router.get("/me", response_model=UserOut)
def read_me(current_user: User = Depends(get_current_user)) -> User:
    return current_user


@router.get("", response_model=list[UserAdminOut])
def list_users(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[UserAdminOut]:
    del current_user
    users = db.scalars(select(User).order_by(User.id)).all()
    return [_serialize(u, db) for u in users]


@router.post("", response_model=UserAdminOut, status_code=status.HTTP_201_CREATED)
def create_user(
    payload: UserCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> UserAdminOut:
    del current_user
    _validate_refs(db, payload.role_id, payload.job_title_id)
    user = User(
        email=payload.email.lower().strip(),
        hashed_password=hash_password(payload.password),
        full_name=(payload.full_name or "").strip() or None,
        role="user",
        role_id=payload.role_id,
        job_title_id=payload.job_title_id,
        is_active=payload.is_active,
    )
    db.add(user)
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Email already exists") from None
    db.refresh(user)
    return _serialize(user, db)


@router.patch("/{user_id}", response_model=UserAdminOut)
def update_user(
    user_id: int,
    payload: UserUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> UserAdminOut:
    del current_user
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="User not found")
    _validate_refs(db, payload.role_id, payload.job_title_id)
    data = payload.model_dump(exclude_unset=True)
    if "email" in data and data["email"]:
        user.email = data["email"].lower().strip()
    if "full_name" in data:
        user.full_name = (data["full_name"] or "").strip() or None
    if "password" in data and data["password"]:
        user.hashed_password = hash_password(data["password"])
    if "role_id" in data:
        user.role_id = data["role_id"]
    if "job_title_id" in data:
        user.job_title_id = data["job_title_id"]
    if "is_active" in data and data["is_active"] is not None:
        user.is_active = data["is_active"]
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Email already exists") from None
    db.refresh(user)
    return _serialize(user, db)


@router.delete("/{user_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_user(
    user_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="User not found")
    if user.id == current_user.id:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Cannot delete your own account")
    db.delete(user)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


# ── Organization scopes ───────────────────────────────────────────────────────

def _require_user(db: Session, user_id: int) -> User:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="User not found")
    return user


@router.get("/{user_id}/scopes", response_model=list[OrgScopeOut])
def list_user_scopes(
    user_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[UserOrgScope]:
    del current_user
    _require_user(db, user_id)
    rows = db.scalars(
        select(UserOrgScope).where(UserOrgScope.user_id == user_id).order_by(UserOrgScope.id)
    ).all()
    return list(rows)


@router.put("/{user_id}/scopes", response_model=list[OrgScopeOut])
def replace_user_scopes(
    user_id: int,
    payload: UserScopesUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[UserOrgScope]:
    del current_user
    _require_user(db, user_id)

    seen: set[tuple[int, int | None, int | None]] = set()
    validated: list[tuple[int, int | None, int | None]] = []
    for grant in payload.scopes:
        plant = db.get(Plant, grant.plant_id)
        if plant is None:
            raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=f"Invalid plant_id {grant.plant_id}")
        mu_id = grant.mu_id
        hpt_id = grant.hpt_id
        if hpt_id is not None and mu_id is None:
            raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="hpt_id requires mu_id")
        if mu_id is not None:
            mu = db.get(ManufacturingUnit, mu_id)
            if mu is None or mu.plant_id != plant.id:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST, detail=f"MU {mu_id} does not belong to plant {plant.id}"
                )
        if hpt_id is not None:
            hpt = db.get(HighPerformanceTeam, hpt_id)
            if hpt is None or hpt.manufacturing_unit_id != mu_id:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST, detail=f"HPT {hpt_id} does not belong to MU {mu_id}"
                )
        key = (plant.id, mu_id, hpt_id)
        if key in seen:
            continue
        seen.add(key)
        validated.append(key)

    db.execute(UserOrgScope.__table__.delete().where(UserOrgScope.user_id == user_id))
    for plant_id, mu_id, hpt_id in validated:
        db.add(UserOrgScope(user_id=user_id, plant_id=plant_id, mu_id=mu_id, hpt_id=hpt_id))
    db.commit()

    rows = db.scalars(
        select(UserOrgScope).where(UserOrgScope.user_id == user_id).order_by(UserOrgScope.id)
    ).all()
    return list(rows)
