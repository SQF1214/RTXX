from __future__ import annotations

from datetime import datetime
from typing import TYPE_CHECKING

from sqlalchemy import DateTime, ForeignKey, Integer, String, Text, UniqueConstraint, func
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base

if TYPE_CHECKING:
    from app.models.equipment_sensor import EquipmentSensor
    from app.models.master_data import Machine


class MachineStructureTemplate(Base):
    __tablename__ = "machine_structure_templates"
    __table_args__ = (
        UniqueConstraint("hpt_id", "name", name="uq_machine_structure_templates_hpt_name"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    hpt_id: Mapped[int] = mapped_column(
        ForeignKey("high_performance_teams.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    description: Mapped[str | None] = mapped_column(Text, nullable=True)
    created_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id", ondelete="SET NULL"), nullable=True
    )
    updated_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id", ondelete="SET NULL"), nullable=True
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

    function_locations: Mapped[list[MachineStructureTemplateFunctionLocation]] = relationship(
        back_populates="template",
        cascade="all, delete-orphan",
        order_by="MachineStructureTemplateFunctionLocation.display_order",
    )


class MachineStructureTemplateFunctionLocation(Base):
    __tablename__ = "machine_structure_template_function_locations"
    __table_args__ = (
        UniqueConstraint(
            "template_id",
            "name",
            name="uq_machine_structure_template_function_locations_name",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    template_id: Mapped[int] = mapped_column(
        ForeignKey("machine_structure_templates.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    template: Mapped[MachineStructureTemplate] = relationship(
        back_populates="function_locations"
    )
    equipments: Mapped[list[MachineStructureTemplateEquipment]] = relationship(
        back_populates="function_location",
        cascade="all, delete-orphan",
        order_by="MachineStructureTemplateEquipment.display_order",
    )


class MachineStructureTemplateEquipment(Base):
    __tablename__ = "machine_structure_template_equipments"
    __table_args__ = (
        UniqueConstraint(
            "function_location_id",
            "name",
            name="uq_machine_structure_template_equipments_name",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    function_location_id: Mapped[int] = mapped_column(
        ForeignKey(
            "machine_structure_template_function_locations.id",
            ondelete="CASCADE",
        ),
        index=True,
        nullable=False,
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    function_location: Mapped[MachineStructureTemplateFunctionLocation] = relationship(
        back_populates="equipments"
    )


class MachineStructureAssignment(Base):
    __tablename__ = "machine_structure_assignments"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"),
        unique=True,
        nullable=False,
    )
    source_template_id: Mapped[int | None] = mapped_column(
        ForeignKey("machine_structure_templates.id", ondelete="SET NULL"),
        index=True,
        nullable=True,
    )
    source_template_name: Mapped[str] = mapped_column(String(120), nullable=False)
    assigned_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id", ondelete="SET NULL"), nullable=True
    )
    assigned_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        server_default=func.now(),
        onupdate=func.now(),
    )

    machine: Mapped["Machine"] = relationship(back_populates="structure_assignment")
    function_locations: Mapped[list[MachineFunctionLocation]] = relationship(
        back_populates="assignment",
        cascade="all, delete-orphan",
        order_by="MachineFunctionLocation.display_order",
    )


class MachineFunctionLocation(Base):
    __tablename__ = "machine_function_locations"
    __table_args__ = (
        UniqueConstraint(
            "assignment_id",
            "name",
            name="uq_machine_function_locations_assignment_name",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    assignment_id: Mapped[int] = mapped_column(
        ForeignKey("machine_structure_assignments.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    assignment: Mapped[MachineStructureAssignment] = relationship(
        back_populates="function_locations"
    )
    equipments: Mapped[list[MachineEquipment]] = relationship(
        back_populates="function_location",
        cascade="all, delete-orphan",
        order_by="MachineEquipment.display_order",
    )


class MachineEquipment(Base):
    __tablename__ = "machine_equipments"
    __table_args__ = (
        UniqueConstraint(
            "function_location_id",
            "name",
            name="uq_machine_equipments_function_location_name",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    function_location_id: Mapped[int] = mapped_column(
        ForeignKey("machine_function_locations.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    function_location: Mapped[MachineFunctionLocation] = relationship(
        back_populates="equipments"
    )
    sensors: Mapped[list["EquipmentSensor"]] = relationship(
        back_populates="equipment",
        cascade="all, delete-orphan",
        order_by="EquipmentSensor.sensor_id",
    )

    @property
    def sensor_count(self) -> int:
        return len(self.sensors)
