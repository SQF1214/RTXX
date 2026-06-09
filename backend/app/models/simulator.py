from __future__ import annotations

from datetime import datetime

from sqlalchemy import Boolean, CheckConstraint, DateTime, Float, ForeignKey, Integer, String, func
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class KpiDefinition(Base):
    __tablename__ = "kpi_definitions"
    __table_args__ = (
        CheckConstraint(
            "owner_kind IN ('plant','mu','hpt','machine')",
            name="ck_kpi_definitions_owner_kind",
        ),
        CheckConstraint(
            """
            (
                owner_kind = 'plant'
                AND plant_id IS NOT NULL
                AND manufacturing_unit_id IS NULL
                AND hpt_id IS NULL
                AND machine_id IS NULL
            )
            OR (
                owner_kind = 'mu'
                AND plant_id IS NULL
                AND manufacturing_unit_id IS NOT NULL
                AND hpt_id IS NULL
                AND machine_id IS NULL
            )
            OR (
                owner_kind = 'hpt'
                AND plant_id IS NULL
                AND manufacturing_unit_id IS NULL
                AND hpt_id IS NOT NULL
                AND machine_id IS NULL
            )
            OR (
                owner_kind = 'machine'
                AND plant_id IS NULL
                AND manufacturing_unit_id IS NULL
                AND hpt_id IS NULL
                AND machine_id IS NOT NULL
            )
            """,
            name="ck_kpi_definitions_exact_owner",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    owner_kind: Mapped[str] = mapped_column(String(16), nullable=False, default="machine", server_default="machine")
    plant_id: Mapped[int | None] = mapped_column(
        ForeignKey("plants.id", ondelete="CASCADE"), index=True, nullable=True
    )
    manufacturing_unit_id: Mapped[int | None] = mapped_column(
        ForeignKey("manufacturing_units.id", ondelete="CASCADE"), index=True, nullable=True
    )
    hpt_id: Mapped[int | None] = mapped_column(
        ForeignKey("high_performance_teams.id", ondelete="CASCADE"), index=True, nullable=True
    )
    machine_id: Mapped[int | None] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=True
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    unit: Mapped[str] = mapped_column(String(32), nullable=False)
    min_value: Mapped[float] = mapped_column(Float, nullable=False)
    max_value: Mapped[float] = mapped_column(Float, nullable=False)
    history_start: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    history_end: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    frequency_seconds: Mapped[int] = mapped_column(Integer, nullable=False, default=60)
    pattern: Mapped[str] = mapped_column(String(20), nullable=False, default="random_walk")
    is_live: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    data_points: Mapped[list[KpiDataPoint]] = relationship(
        back_populates="kpi_definition", cascade="all, delete-orphan"
    )


class KpiDataPoint(Base):
    __tablename__ = "kpi_data_points"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    kpi_definition_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=False
    )
    timestamp: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, index=True)
    value: Mapped[float] = mapped_column(Float, nullable=False)

    kpi_definition: Mapped[KpiDefinition] = relationship(back_populates="data_points")
