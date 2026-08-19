from __future__ import annotations

from datetime import date, datetime
from typing import Literal

from pydantic import BaseModel, Field, model_validator

TeamCode = Literal["A", "B", "C", "D"]
AssignmentStatus = Literal["working", "holiday", "stop", "pm"]


class ShiftWorkerCreate(BaseModel):
    team_code: TeamCode
    worker_code: str = Field(min_length=1, max_length=64)
    name: str = Field(min_length=1, max_length=120)


class ShiftWorkerUpdate(ShiftWorkerCreate):
    pass


class ShiftWorkerOut(BaseModel):
    id: int
    worker_code: str
    name: str
    created_at: datetime
    updated_at: datetime

    model_config = {"from_attributes": True}


class MachineTeamOut(BaseModel):
    id: int
    code: TeamCode
    workers: list[ShiftWorkerOut]

    model_config = {"from_attributes": True}


class ShiftAssignmentInput(BaseModel):
    assignment_date: date
    shift: Literal[1, 2, 3]
    status: Literal["working", "holiday", "stop", "pm", "unassigned"]
    team_code: TeamCode | None = None

    @model_validator(mode="after")
    def validate_team_status(self):
        if self.status == "working" and self.team_code is None:
            raise ValueError("team_code is required for a working shift")
        if self.status != "working" and self.team_code is not None:
            raise ValueError("team_code is only allowed for a working shift")
        return self


class ShiftAssignmentBulkUpdate(BaseModel):
    items: list[ShiftAssignmentInput] = Field(min_length=1, max_length=100)


class ShiftAssignmentOut(BaseModel):
    id: int
    assignment_date: date
    shift: Literal[1, 2, 3]
    status: AssignmentStatus
    team_code: TeamCode | None
    updated_at: datetime

    model_config = {"from_attributes": True}


class MachineArrangementOut(BaseModel):
    machine_id: int
    machine_label: str
    year: int
    month: int
    teams: list[MachineTeamOut]
    assignments: list[ShiftAssignmentOut]


class CurrentTeamUpdate(BaseModel):
    team_code: TeamCode
    member_ids: list[int] = Field(default_factory=list)


class CurrentTeamMemberOut(BaseModel):
    id: int
    worker_code: str
    name: str


class CurrentTeamOptionOut(BaseModel):
    code: TeamCode
    members: list[CurrentTeamMemberOut]


class CurrentTeamOut(BaseModel):
    machine_id: int
    current_team_code: TeamCode | None
    selected_member_ids: list[int]
    teams: list[CurrentTeamOptionOut]
    updated_at: datetime | None = None
