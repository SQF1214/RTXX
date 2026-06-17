from __future__ import annotations

from datetime import datetime

from sqlalchemy import DateTime, ForeignKey, Integer, String, UniqueConstraint, func
from sqlalchemy.dialects.postgresql import JSONB
from sqlalchemy.orm import Mapped, mapped_column

from app.db.base import Base


class Role(Base):
    __tablename__ = "roles"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    name: Mapped[str] = mapped_column(String(50), unique=True, index=True, nullable=False)
    # Flexible permission config blob. Concrete schema is defined later by the
    # consuming feature; stored as-is so it can be maintained without code changes.
    permissions: Mapped[dict] = mapped_column(JSONB, nullable=False, default=dict, server_default="{}")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )


class JobTitle(Base):
    __tablename__ = "job_titles"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    title: Mapped[str] = mapped_column(String(100), unique=True, index=True, nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )


class UserOrgScope(Base):
    """A single organization-scope grant for a user.

    Granularity is expressed by which column is the deepest one set:
      - plant_id only            → whole plant (covers future MUs/HPTs)
      - plant_id + mu_id         → whole MU
      - plant_id + mu_id + hpt_id → a single HPT (≈ one machine type)

    A user may have many rows, including rows across different plants
    (cross-plant access).
    """

    __tablename__ = "user_org_scopes"
    __table_args__ = (
        UniqueConstraint("user_id", "plant_id", "mu_id", "hpt_id", name="uq_user_org_scopes_target"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    user_id: Mapped[int] = mapped_column(
        ForeignKey("users.id", ondelete="CASCADE"), index=True, nullable=False
    )
    plant_id: Mapped[int] = mapped_column(
        ForeignKey("plants.id", ondelete="CASCADE"), index=True, nullable=False
    )
    mu_id: Mapped[int | None] = mapped_column(
        ForeignKey("manufacturing_units.id", ondelete="CASCADE"), index=True, nullable=True
    )
    hpt_id: Mapped[int | None] = mapped_column(
        ForeignKey("high_performance_teams.id", ondelete="CASCADE"), index=True, nullable=True
    )
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, server_default=func.now())
