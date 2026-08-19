from __future__ import annotations

from datetime import datetime
from typing import TYPE_CHECKING

from sqlalchemy import Boolean, DateTime, ForeignKey, Integer, String, UniqueConstraint, func
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base

if TYPE_CHECKING:
    from app.models.machine_structure import MachineStructureAssignment


class Plant(Base):
    __tablename__ = "plants"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    code: Mapped[str] = mapped_column(String(32), unique=True, index=True, nullable=False)
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    updated_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    manufacturing_units: Mapped[list[ManufacturingUnit]] = relationship(
        back_populates="plant", cascade="all, delete-orphan", order_by="ManufacturingUnit.name"
    )
    # NOTE: Dashboard sort uses (display_order>0 first by order, then 0s by name) – done in frontend.


class ManufacturingUnit(Base):
    __tablename__ = "manufacturing_units"
    __table_args__ = (UniqueConstraint("plant_id", "code", name="uq_manufacturing_units_plant_code"),)

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    plant_id: Mapped[int] = mapped_column(ForeignKey("plants.id", ondelete="CASCADE"), index=True, nullable=False)
    code: Mapped[str] = mapped_column(String(32), nullable=False)
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    updated_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    plant: Mapped[Plant] = relationship(back_populates="manufacturing_units")
    hpts: Mapped[list[HighPerformanceTeam]] = relationship(
        back_populates="manufacturing_unit", cascade="all, delete-orphan", order_by="HighPerformanceTeam.name"
    )


class HighPerformanceTeam(Base):
    __tablename__ = "high_performance_teams"
    __table_args__ = (UniqueConstraint("manufacturing_unit_id", "code", name="uq_hpts_mu_code"),)

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    manufacturing_unit_id: Mapped[int] = mapped_column(
        ForeignKey("manufacturing_units.id", ondelete="CASCADE"), index=True, nullable=False
    )
    code: Mapped[str] = mapped_column(String(32), nullable=False)
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    updated_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    manufacturing_unit: Mapped[ManufacturingUnit] = relationship(back_populates="hpts")
    machines: Mapped[list[Machine]] = relationship(
        back_populates="hpt", cascade="all, delete-orphan", order_by="Machine.machine_id"
    )


class Machine(Base):
    __tablename__ = "machines"
    __table_args__ = (UniqueConstraint("hpt_id", "machine_id", name="uq_machines_hpt_machine_id"),)

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    hpt_id: Mapped[int] = mapped_column(ForeignKey("high_performance_teams.id", ondelete="CASCADE"), index=True, nullable=False)
    machine_id: Mapped[str] = mapped_column(String(64), nullable=False)
    name: Mapped[str | None] = mapped_column(String(120), nullable=True)
    serial_number: Mapped[str | None] = mapped_column(String(120), nullable=True)
    # Optional 3D model variant for the Plant Digital Twin. One of the values in
    # ``app.schemas.master_data.MachineType`` (mixing/extruder/calendar/...).
    # When NULL the twin falls back to a plain block.
    machine_type: Mapped[str | None] = mapped_column(String(32), nullable=True)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0, server_default="0")
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    updated_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    hpt: Mapped[HighPerformanceTeam] = relationship(back_populates="machines")
    structure_assignment: Mapped[MachineStructureAssignment | None] = relationship(
        back_populates="machine",
        cascade="all, delete-orphan",
        uselist=False,
    )
