from __future__ import annotations

from pydantic import BaseModel, ConfigDict, EmailStr, Field


class UserOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    email: EmailStr
    full_name: str | None = None
    role: str
    is_active: bool


class UserAdminOut(BaseModel):
    """User record shown in the user management screen."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    email: EmailStr
    full_name: str | None = None
    role: str
    role_id: int | None = None
    role_name: str | None = None
    job_title_id: int | None = None
    job_title: str | None = None
    is_active: bool
    # Number of organization-scope grants assigned to this user.
    org_scope_count: int = 0


class UserCreate(BaseModel):
    email: EmailStr
    full_name: str | None = Field(default=None, max_length=255)
    password: str = Field(min_length=5, max_length=128)
    role_id: int | None = None
    job_title_id: int | None = None
    is_active: bool = True


class UserUpdate(BaseModel):
    email: EmailStr | None = None
    full_name: str | None = Field(default=None, max_length=255)
    password: str | None = Field(default=None, min_length=5, max_length=128)
    role_id: int | None = None
    job_title_id: int | None = None
    is_active: bool | None = None
