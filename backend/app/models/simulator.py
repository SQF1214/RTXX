from __future__ import annotations

from datetime import datetime

from sqlalchemy import Boolean, DateTime, Float, ForeignKey, Integer, String, func
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class KpiDefinition(Base):
    __tablename__ = "kpi_definitions"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_id: Mapped[int] = mapped_column(
        ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=False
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
