from __future__ import annotations

from datetime import datetime

from sqlalchemy import DateTime, ForeignKey, Integer, String, func
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class MachineDashboardWidget(Base):
    __tablename__ = "machine_dashboard_widgets"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_id: Mapped[int] = mapped_column(ForeignKey("machines.id", ondelete="CASCADE"), index=True, nullable=False)
    kpi_definition_id: Mapped[int] = mapped_column(
        ForeignKey("kpi_definitions.id", ondelete="CASCADE"), index=True, nullable=False
    )
    title: Mapped[str | None] = mapped_column(String(120), nullable=True)
    display_mode: Mapped[str] = mapped_column(String(20), nullable=False, default="today_summary")
    chart_type: Mapped[str] = mapped_column(String(10), nullable=False, default="line")
    time_window_days: Mapped[int] = mapped_column(Integer, nullable=False, default=7)
    date_offset: Mapped[int] = mapped_column(Integer, nullable=False, default=-1)
    grid_row: Mapped[int] = mapped_column(Integer, nullable=False, default=1)
    grid_column: Mapped[int] = mapped_column(Integer, nullable=False, default=1)
    grid_row_span: Mapped[int] = mapped_column(Integer, nullable=False, default=1)
    grid_column_span: Mapped[int] = mapped_column(Integer, nullable=False, default=1)
    y_axis_mode: Mapped[str] = mapped_column(String(10), nullable=False, default="auto")
    order_index: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    updated_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    kpi_definition = relationship("KpiDefinition")
    machine = relationship("Machine")
