from __future__ import annotations

from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field


# ── Roles ─────────────────────────────────────────────────────────────────────

class RoleCreate(BaseModel):
    name: str = Field(min_length=1, max_length=50)
    permissions: dict = Field(default_factory=dict)


class RoleUpdate(BaseModel):
    name: str | None = Field(default=None, min_length=1, max_length=50)
    permissions: dict | None = None


class RoleOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    name: str
    permissions: dict = Field(default_factory=dict)
    created_at: datetime
    updated_at: datetime


# ── Job Titles ────────────────────────────────────────────────────────────────

class JobTitleCreate(BaseModel):
    title: str = Field(min_length=1, max_length=100)


class JobTitleUpdate(BaseModel):
    title: str = Field(min_length=1, max_length=100)


class JobTitleOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    title: str
    created_at: datetime
    updated_at: datetime


# ── User org scopes ───────────────────────────────────────────────────────────

class OrgScopeGrant(BaseModel):
    """One scope grant. Set the deepest level you want to grant:
    plant only / plant+mu / plant+mu+hpt."""

    plant_id: int
    mu_id: int | None = None
    hpt_id: int | None = None


class OrgScopeOut(OrgScopeGrant):
    model_config = ConfigDict(from_attributes=True)

    id: int


class UserScopesUpdate(BaseModel):
    scopes: list[OrgScopeGrant] = Field(default_factory=list)

