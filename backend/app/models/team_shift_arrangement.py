from __future__ import annotations

from datetime import date, datetime

from sqlalchemy import (
    CheckConstraint,
    Date,
    DateTime,
    ForeignKey,
    Integer,
    String,
    UniqueConstraint,
    func,
)
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class MachineTeam(Base):
    __tablename__ = "machine_teams"
    __table_args__ = (
        UniqueConstraint("machine_id", "code", name="uq_machine_teams_machine_code"),
        CheckConstraint("code IN ('A','B','C','D')", name="ck_machine_teams_code"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=False
    )
    code: Mapped[str] = mapped_column(String(1), nullable=False)
    created_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id"), nullable=True
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        server_default=func.now(),
        onupdate=func.now(),
    )

    workers: Mapped[list[ShiftWorker]] = relationship(
        back_populates="team",
        cascade="all, delete-orphan",
        order_by="ShiftWorker.worker_code",
    )


class ShiftWorker(Base):
    __tablename__ = "shift_workers"
    __table_args__ = (
        UniqueConstraint(
            "machine_team_id", "worker_code", name="uq_shift_workers_team_code"
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_team_id: Mapped[int] = mapped_column(
        ForeignKey("machine_teams.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    worker_code: Mapped[str] = mapped_column(String(64), nullable=False)
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    created_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id"), nullable=True
    )
    updated_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id"), nullable=True
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        server_default=func.now(),
        onupdate=func.now(),
    )

    team: Mapped[MachineTeam] = relationship(back_populates="workers")


class MachineShiftAssignment(Base):
    __tablename__ = "machine_shift_assignments"
    __table_args__ = (
        UniqueConstraint(
            "machine_id",
            "assignment_date",
            "shift",
            name="uq_machine_shift_assignment_slot",
        ),
        CheckConstraint("shift IN (1,2,3)", name="ck_machine_shift_assignment_shift"),
        CheckConstraint(
            "status IN ('working','holiday','stop','pm')",
            name="ck_machine_shift_assignment_status",
        ),
        CheckConstraint(
            "(status = 'working' AND team_code IN ('A','B','C','D')) "
            "OR (status <> 'working' AND team_code IS NULL)",
            name="ck_machine_shift_assignment_team_status",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=False
    )
    assignment_date: Mapped[date] = mapped_column(Date, index=True, nullable=False)
    shift: Mapped[int] = mapped_column(Integer, nullable=False)
    team_code: Mapped[str | None] = mapped_column(String(1), nullable=True)
    status: Mapped[str] = mapped_column(String(16), nullable=False)
    created_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id"), nullable=True
    )
    updated_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id"), nullable=True
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        server_default=func.now(),
        onupdate=func.now(),
    )


class MachineCurrentTeam(Base):
    __tablename__ = "machine_current_teams"
    __table_args__ = (
        CheckConstraint(
            "team_code IN ('A','B','C','D')",
            name="ck_machine_current_teams_code",
        ),
    )

    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), primary_key=True
    )
    team_code: Mapped[str] = mapped_column(String(1), nullable=False)
    updated_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id"), nullable=True
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        server_default=func.now(),
        onupdate=func.now(),
    )


class MachineCurrentTeamMember(Base):
    __tablename__ = "machine_current_team_members"

    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machine_current_teams.machine_id", ondelete="CASCADE"),
        primary_key=True,
    )
    worker_id: Mapped[int] = mapped_column(
        ForeignKey("shift_workers.id", ondelete="CASCADE"),
        primary_key=True,
    )
