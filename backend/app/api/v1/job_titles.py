from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Response, status
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.session import get_db
from app.models.org import JobTitle
from app.models.user import User
from app.schemas.org import JobTitleCreate, JobTitleOut, JobTitleUpdate

router = APIRouter()


@router.get("", response_model=list[JobTitleOut])
def list_job_titles(
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> list[JobTitle]:
    del current_user
    return list(db.scalars(select(JobTitle).order_by(JobTitle.title)).all())


@router.post("", response_model=JobTitleOut, status_code=status.HTTP_201_CREATED)
def create_job_title(
    payload: JobTitleCreate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> JobTitle:
    del current_user
    job_title = JobTitle(title=payload.title.strip())
    db.add(job_title)
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Job title already exists") from None
    db.refresh(job_title)
    return job_title


@router.patch("/{job_title_id}", response_model=JobTitleOut)
def update_job_title(
    job_title_id: int,
    payload: JobTitleUpdate,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> JobTitle:
    del current_user
    job_title = db.get(JobTitle, job_title_id)
    if job_title is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Job title not found")
    job_title.title = payload.title.strip()
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Job title already exists") from None
    db.refresh(job_title)
    return job_title


@router.delete("/{job_title_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_job_title(
    job_title_id: int,
    db: Session = Depends(get_db),
    current_user: User = Depends(get_current_user),
) -> Response:
    del current_user
    job_title = db.get(JobTitle, job_title_id)
    if job_title is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Job title not found")
    in_use = db.scalar(select(func.count()).select_from(User).where(User.job_title_id == job_title_id))
    if in_use:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT, detail="Cannot delete a job title that is assigned to users"
        )
    db.delete(job_title)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
