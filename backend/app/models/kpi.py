from __future__ import annotations

from datetime import datetime

from sqlalchemy import (
    CheckConstraint,
    DateTime,
    Float,
    ForeignKey,
    Integer,
    String,
    Text,
    UniqueConstraint,
    func,
)
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


PLANT_KPI_CATEGORIES = ("safety", "quality_waste", "delivery", "cost")
MU_KPI_CATEGORIES = ("safety", "quality", "delivery", "cost_waste", "people")
HPT_KPI_CATEGORIES = MU_KPI_CATEGORIES
MU_HPT_KPI_CATEGORIES = ("safety", "quality", "delivery", "cost_waste", "people")

KPI_TYPES = ("daily", "weekly", "monthly")

MONTH_COLUMN_NAMES = (
    "jan", "feb", "mar", "apr", "may", "jun",
    "jul", "aug", "sep", "oct", "nov", "dec",
)


class _KpiRecordMixin:
    """Shared column definitions for plant / mu / hpt kpi records.

    Each subclass declares its own primary FK column (plant_id / mu_id / hpt_id)
    plus the table-level constraints, but the rest of the schema is identical.
    """

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    year: Mapped[int] = mapped_column(Integer, nullable=False, index=True)
    category: Mapped[str] = mapped_column(String(20), nullable=False, index=True)
    name: Mapped[str] = mapped_column(String(160), nullable=False)
    kpi_type: Mapped[str] = mapped_column(String(16), nullable=False, default="monthly")
    owner: Mapped[str | None] = mapped_column(String(120), nullable=True)
    unit: Mapped[str | None] = mapped_column(String(32), nullable=True)

    prev_y2_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    prev_y2_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    prev_y1_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    prev_y1_goal: Mapped[float | None] = mapped_column(Float, nullable=True)

    ytd_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    ytd_goal: Mapped[float | None] = mapped_column(Float, nullable=True)

    jan_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    feb_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    mar_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    apr_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    may_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    jun_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    jul_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    aug_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    sep_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    oct_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    nov_actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    dec_actual: Mapped[float | None] = mapped_column(Float, nullable=True)

    jan_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    feb_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    mar_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    apr_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    may_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    jun_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    jul_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    aug_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    sep_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    oct_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    nov_goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    dec_goal: Mapped[float | None] = mapped_column(Float, nullable=True)

    comments: Mapped[str | None] = mapped_column(Text, nullable=True)
    display_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    updated_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id"), nullable=True)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )


class _KpiDailyValueMixin:
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    year: Mapped[int] = mapped_column(Integer, nullable=False)
    month: Mapped[int] = mapped_column(Integer, nullable=False)
    day: Mapped[int] = mapped_column(Integer, nullable=False)
    actual: Mapped[float | None] = mapped_column(Float, nullable=True)
    goal: Mapped[float | None] = mapped_column(Float, nullable=True)
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )


# ---------- Plant ----------

class PlantKpiRecord(_KpiRecordMixin, Base):
    __tablename__ = "plant_kpi_records"
    __table_args__ = (
        UniqueConstraint("plant_id", "year", "category", "name", name="uq_plant_kpi_plant_year_cat_name"),
        CheckConstraint(
            "category IN ('safety','quality_waste','delivery','cost')",
            name="ck_plant_kpi_category",
        ),
        CheckConstraint(
            "kpi_type IN ('daily','weekly','monthly')",
            name="ck_plant_kpi_type",
        ),
    )

    plant_id: Mapped[int] = mapped_column(
        ForeignKey("plants.id", ondelete="CASCADE"), nullable=False, index=True
    )

    daily_values: Mapped[list["PlantKpiDailyValue"]] = relationship(
        back_populates="record",
        cascade="all, delete-orphan",
        order_by="(PlantKpiDailyValue.year, PlantKpiDailyValue.month, PlantKpiDailyValue.day)",
    )


class PlantKpiDailyValue(_KpiDailyValueMixin, Base):
    __tablename__ = "plant_kpi_daily_values"
    __table_args__ = (
        UniqueConstraint("kpi_id", "year", "month", "day", name="uq_plant_kpi_daily_kpi_ymd"),
        CheckConstraint("month BETWEEN 1 AND 12", name="ck_plant_kpi_daily_month"),
        CheckConstraint("day BETWEEN 1 AND 31", name="ck_plant_kpi_daily_day"),
    )

    kpi_id: Mapped[int] = mapped_column(
        ForeignKey("plant_kpi_records.id", ondelete="CASCADE"), nullable=False, index=True
    )
    record: Mapped[PlantKpiRecord] = relationship(back_populates="daily_values")


# ---------- MU ----------

class MuKpiRecord(_KpiRecordMixin, Base):
    __tablename__ = "mu_kpi_records"
    __table_args__ = (
        UniqueConstraint("mu_id", "year", "category", "name", name="uq_mu_kpi_mu_year_cat_name"),
        CheckConstraint(
            "category IN ('safety','quality','delivery','cost_waste','people')",
            name="ck_mu_kpi_records_category",
        ),
        CheckConstraint(
            "kpi_type IN ('daily','weekly','monthly')",
            name="ck_mu_kpi_type",
        ),
    )

    mu_id: Mapped[int] = mapped_column(
        ForeignKey("manufacturing_units.id", ondelete="CASCADE"), nullable=False, index=True
    )

    daily_values: Mapped[list["MuKpiDailyValue"]] = relationship(
        back_populates="record",
        cascade="all, delete-orphan",
        order_by="(MuKpiDailyValue.year, MuKpiDailyValue.month, MuKpiDailyValue.day)",
    )


class MuKpiDailyValue(_KpiDailyValueMixin, Base):
    __tablename__ = "mu_kpi_daily_values"
    __table_args__ = (
        UniqueConstraint("kpi_id", "year", "month", "day", name="uq_mu_kpi_daily_kpi_ymd"),
        CheckConstraint("month BETWEEN 1 AND 12", name="ck_mu_kpi_daily_month"),
        CheckConstraint("day BETWEEN 1 AND 31", name="ck_mu_kpi_daily_day"),
    )

    kpi_id: Mapped[int] = mapped_column(
        ForeignKey("mu_kpi_records.id", ondelete="CASCADE"), nullable=False, index=True
    )
    record: Mapped[MuKpiRecord] = relationship(back_populates="daily_values")


# ---------- HPT ----------

class HptKpiRecord(_KpiRecordMixin, Base):
    __tablename__ = "hpt_kpi_records"
    __table_args__ = (
        UniqueConstraint("hpt_id", "year", "category", "name", name="uq_hpt_kpi_hpt_year_cat_name"),
        CheckConstraint(
            "category IN ('safety','quality','delivery','cost_waste','people')",
            name="ck_hpt_kpi_records_category",
        ),
        CheckConstraint(
            "kpi_type IN ('daily','weekly','monthly')",
            name="ck_hpt_kpi_type",
        ),
    )

    hpt_id: Mapped[int] = mapped_column(
        ForeignKey("high_performance_teams.id", ondelete="CASCADE"), nullable=False, index=True
    )

    daily_values: Mapped[list["HptKpiDailyValue"]] = relationship(
        back_populates="record",
        cascade="all, delete-orphan",
        order_by="(HptKpiDailyValue.year, HptKpiDailyValue.month, HptKpiDailyValue.day)",
    )


class HptKpiDailyValue(_KpiDailyValueMixin, Base):
    __tablename__ = "hpt_kpi_daily_values"
    __table_args__ = (
        UniqueConstraint("kpi_id", "year", "month", "day", name="uq_hpt_kpi_daily_kpi_ymd"),
        CheckConstraint("month BETWEEN 1 AND 12", name="ck_hpt_kpi_daily_month"),
        CheckConstraint("day BETWEEN 1 AND 31", name="ck_hpt_kpi_daily_day"),
    )

    kpi_id: Mapped[int] = mapped_column(
        ForeignKey("hpt_kpi_records.id", ondelete="CASCADE"), nullable=False, index=True
    )
    record: Mapped[HptKpiRecord] = relationship(back_populates="daily_values")


# ---------- MU-HPT (HPT data accessed from MU page) ----------

class MuHptKpiRecord(_KpiRecordMixin, Base):
    __tablename__ = "mu_hpt_kpi_records"
    __table_args__ = (
        UniqueConstraint(
            "hpt_id", "year", "category", "name",
            name="uq_mu_hpt_kpi_records_parent_year_cat_name",
        ),
        CheckConstraint(
            "category IN ('safety','quality','delivery','cost_waste','people')",
            name="ck_mu_hpt_kpi_records_category",
        ),
        CheckConstraint(
            "kpi_type IN ('daily','weekly','monthly')",
            name="ck_mu_hpt_kpi_records_type",
        ),
    )

    hpt_id: Mapped[int] = mapped_column(
        ForeignKey("high_performance_teams.id", ondelete="CASCADE"), nullable=False, index=True
    )

    daily_values: Mapped[list["MuHptKpiDailyValue"]] = relationship(
        back_populates="record",
        cascade="all, delete-orphan",
        order_by="(MuHptKpiDailyValue.year, MuHptKpiDailyValue.month, MuHptKpiDailyValue.day)",
    )


class MuHptKpiDailyValue(_KpiDailyValueMixin, Base):
    __tablename__ = "mu_hpt_kpi_daily_values"
    __table_args__ = (
        UniqueConstraint(
            "kpi_id", "year", "month", "day",
            name="uq_mu_hpt_kpi_daily_values_kpi_ymd",
        ),
        CheckConstraint("month BETWEEN 1 AND 12", name="ck_mu_hpt_kpi_daily_values_month"),
        CheckConstraint("day BETWEEN 1 AND 31", name="ck_mu_hpt_kpi_daily_values_day"),
    )

    kpi_id: Mapped[int] = mapped_column(
        ForeignKey("mu_hpt_kpi_records.id", ondelete="CASCADE"), nullable=False, index=True
    )
    record: Mapped[MuHptKpiRecord] = relationship(back_populates="daily_values")

