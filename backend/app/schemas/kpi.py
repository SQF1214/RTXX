from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field

PlantKpiCategory = Literal["safety", "quality_waste", "delivery", "cost"]
MuKpiCategory = Literal["safety", "quality", "delivery", "cost_waste", "people"]
HptKpiCategory = MuKpiCategory
MuHptKpiCategory = MuKpiCategory

KpiType = Literal["daily", "weekly", "monthly"]

MONTH_KEYS: tuple[str, ...] = (
    "jan", "feb", "mar", "apr", "may", "jun",
    "jul", "aug", "sep", "oct", "nov", "dec",
)

# ----------------- shared fields -----------------


class _KpiRecordCommon(BaseModel):
    year: int = Field(ge=2000, le=2100)
    name: str = Field(min_length=1, max_length=160)
    kpi_type: KpiType = "monthly"
    owner: str | None = Field(default=None, max_length=120)
    unit: str | None = Field(default=None, max_length=32)

    prev_y2_actual: float | None = None
    prev_y2_goal: float | None = None
    prev_y1_actual: float | None = None
    prev_y1_goal: float | None = None

    ytd_actual: float | None = None
    ytd_goal: float | None = None

    jan_actual: float | None = None
    feb_actual: float | None = None
    mar_actual: float | None = None
    apr_actual: float | None = None
    may_actual: float | None = None
    jun_actual: float | None = None
    jul_actual: float | None = None
    aug_actual: float | None = None
    sep_actual: float | None = None
    oct_actual: float | None = None
    nov_actual: float | None = None
    dec_actual: float | None = None

    jan_goal: float | None = None
    feb_goal: float | None = None
    mar_goal: float | None = None
    apr_goal: float | None = None
    may_goal: float | None = None
    jun_goal: float | None = None
    jul_goal: float | None = None
    aug_goal: float | None = None
    sep_goal: float | None = None
    oct_goal: float | None = None
    nov_goal: float | None = None
    dec_goal: float | None = None

    comments: str | None = Field(default=None, max_length=2000)
    display_order: int = Field(default=0, ge=0, le=10_000)


class _KpiRecordUpdateCommon(BaseModel):
    """All fields optional; used for PATCH."""

    year: int | None = Field(default=None, ge=2000, le=2100)
    name: str | None = Field(default=None, min_length=1, max_length=160)
    kpi_type: KpiType | None = None
    owner: str | None = Field(default=None, max_length=120)
    unit: str | None = Field(default=None, max_length=32)

    prev_y2_actual: float | None = None
    prev_y2_goal: float | None = None
    prev_y1_actual: float | None = None
    prev_y1_goal: float | None = None

    ytd_actual: float | None = None
    ytd_goal: float | None = None

    jan_actual: float | None = None
    feb_actual: float | None = None
    mar_actual: float | None = None
    apr_actual: float | None = None
    may_actual: float | None = None
    jun_actual: float | None = None
    jul_actual: float | None = None
    aug_actual: float | None = None
    sep_actual: float | None = None
    oct_actual: float | None = None
    nov_actual: float | None = None
    dec_actual: float | None = None

    jan_goal: float | None = None
    feb_goal: float | None = None
    mar_goal: float | None = None
    apr_goal: float | None = None
    may_goal: float | None = None
    jun_goal: float | None = None
    jul_goal: float | None = None
    aug_goal: float | None = None
    sep_goal: float | None = None
    oct_goal: float | None = None
    nov_goal: float | None = None
    dec_goal: float | None = None

    comments: str | None = Field(default=None, max_length=2000)
    display_order: int | None = Field(default=None, ge=0, le=10_000)


# ----------------- Plant -----------------


class PlantKpiRecordCreate(_KpiRecordCommon):
    plant_id: int
    category: PlantKpiCategory


class PlantKpiRecordUpdate(_KpiRecordUpdateCommon):
    category: PlantKpiCategory | None = None


class PlantKpiRecordOut(_KpiRecordCommon):
    model_config = ConfigDict(from_attributes=True)

    id: int
    plant_id: int
    category: PlantKpiCategory
    updated_at: datetime


class PlantKpiRecordList(BaseModel):
    items: list[PlantKpiRecordOut]
    total: int
    year: int
    plant_id: int


# ----------------- MU -----------------


class MuKpiRecordCreate(_KpiRecordCommon):
    mu_id: int
    category: MuKpiCategory


class MuKpiRecordUpdate(_KpiRecordUpdateCommon):
    category: MuKpiCategory | None = None


class MuKpiRecordOut(_KpiRecordCommon):
    model_config = ConfigDict(from_attributes=True)

    id: int
    mu_id: int
    category: MuKpiCategory
    updated_at: datetime


class MuKpiRecordList(BaseModel):
    items: list[MuKpiRecordOut]
    total: int
    year: int
    mu_id: int


# ----------------- HPT -----------------


class HptKpiRecordCreate(_KpiRecordCommon):
    hpt_id: int
    category: HptKpiCategory


class HptKpiRecordUpdate(_KpiRecordUpdateCommon):
    category: HptKpiCategory | None = None


class HptKpiRecordOut(_KpiRecordCommon):
    model_config = ConfigDict(from_attributes=True)

    id: int
    hpt_id: int
    category: HptKpiCategory
    updated_at: datetime


class HptKpiRecordList(BaseModel):
    items: list[HptKpiRecordOut]
    total: int
    year: int
    hpt_id: int


# ----------------- MU-HPT (HPT data under MU page) -----------------


class MuHptKpiRecordCreate(_KpiRecordCommon):
    hpt_id: int
    category: MuHptKpiCategory
    kpi_type: KpiType = "daily"


class MuHptKpiRecordUpdate(_KpiRecordUpdateCommon):
    category: MuHptKpiCategory | None = None


class MuHptKpiRecordOut(_KpiRecordCommon):
    model_config = ConfigDict(from_attributes=True)

    id: int
    hpt_id: int
    category: MuHptKpiCategory
    updated_at: datetime


class MuHptKpiRecordList(BaseModel):
    items: list[MuHptKpiRecordOut]
    total: int
    year: int
    hpt_id: int


# ----------------- Daily values -----------------


class KpiDailyValueInput(BaseModel):
    """One day's value as supplied inside a bulk upsert.

    The month is taken from the surrounding `KpiDailyValueBulkUpsert.month` to
    avoid having to repeat it on every entry.
    """

    day: int = Field(ge=1, le=31)
    actual: float | None = None
    goal: float | None = None


class KpiDailyValueOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    year: int
    month: int = Field(ge=1, le=12)
    day: int = Field(ge=1, le=31)
    actual: float | None = None
    goal: float | None = None


class KpiDailyValueBulkUpsert(BaseModel):
    """Replace all daily values for the KPI in the given year+month with the
    provided rows. Days not present in `values` will be deleted for that month.
    """

    year: int = Field(ge=2000, le=2100)
    month: int = Field(ge=1, le=12)
    values: list[KpiDailyValueInput]


class KpiDailyValueList(BaseModel):
    items: list[KpiDailyValueOut]
    year: int
    kpi_id: int
