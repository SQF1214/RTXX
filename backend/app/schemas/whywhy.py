from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field

ReportStatus = Literal["draft", "submitted"]
VerificationStatus = Literal["open", "pending_verification", "verified"]
CountermeasureType = Literal["temporary", "preventive"]
OccurrenceTrend = Literal["increasing", "decreasing", "sporadic"]


# --------------------------------------------------------------------------- #
# Master-data tree
# --------------------------------------------------------------------------- #
class NamedNodeCreate(BaseModel):
    code: str | None = Field(default=None, max_length=64)
    name: str = Field(min_length=1, max_length=120)
    sort_order: int = Field(default=0, ge=0)


class NamedNodeUpdate(BaseModel):
    code: str | None = Field(default=None, max_length=64)
    name: str | None = Field(default=None, min_length=1, max_length=120)
    sort_order: int | None = Field(default=None, ge=0)
    is_active: bool | None = None


class CodedNodeCreate(BaseModel):
    code: str = Field(min_length=1, max_length=64)
    name: str | None = Field(default=None, max_length=120)
    sort_order: int = Field(default=0, ge=0)


class CodedNodeUpdate(BaseModel):
    code: str | None = Field(default=None, min_length=1, max_length=64)
    name: str | None = Field(default=None, max_length=120)
    sort_order: int | None = Field(default=None, ge=0)
    is_active: bool | None = None


class FailureModeCreate(BaseModel):
    code: str | None = Field(default=None, max_length=64)
    failure_mode: str = Field(min_length=1, max_length=200)
    description: str | None = None
    sort_order: int = Field(default=0, ge=0)


class FailureModeUpdate(BaseModel):
    code: str | None = Field(default=None, max_length=64)
    failure_mode: str | None = Field(default=None, min_length=1, max_length=200)
    description: str | None = None
    sort_order: int | None = Field(default=None, ge=0)


class FailureModeNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str | None = None
    failure_mode: str
    description: str | None = None
    sort_order: int = 0
    report_count: int = 0
    open_report_count: int = 0


class EquipmentNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str
    name: str | None = None
    sort_order: int = 0
    is_active: bool = True
    failure_modes: list[FailureModeNode] = Field(default_factory=list)


class ComponentNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str | None = None
    name: str
    sort_order: int = 0
    is_active: bool = True
    equipments: list[EquipmentNode] = Field(default_factory=list)


class MachineNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str
    name: str | None = None
    sort_order: int = 0
    is_active: bool = True
    components: list[ComponentNode] = Field(default_factory=list)


class MachineTypeNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str | None = None
    name: str
    sort_order: int = 0
    is_active: bool = True
    machines: list[MachineNode] = Field(default_factory=list)


class WhyWhyTree(BaseModel):
    items: list[MachineTypeNode]


# --------------------------------------------------------------------------- #
# Reports
# --------------------------------------------------------------------------- #
class TaskSummary(BaseModel):
    total: int = 0
    done: int = 0
    pending_verification: int = 0


class ReportListItem(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    failure_mode_id: int
    title: str
    version: int
    status: ReportStatus
    reporter: str | None = None
    occurred_at: str | None = None
    updated_at: datetime
    task_summary: TaskSummary = Field(default_factory=TaskSummary)


class WhyNodeOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    parent_id: int | None = None
    level: int
    sort_order: int = 0
    title: str
    description: str | None = None
    is_irrelevant: bool = False
    is_root_cause: bool = False


class TaskOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    why_node_id: int | None = None
    corrective_action: str | None = None
    countermeasure_type: str | None = None
    countermeasure_level: int | None = None
    responsible: str | None = None
    verifier: str | None = None
    due_date: str | None = None
    completion_date: str | None = None
    verification_date: str | None = None
    completion_summary: str | None = None
    verification: str | None = None
    verification_status: VerificationStatus = "open"
    is_completed: bool = False


class ReportDetail(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    failure_mode_id: int
    failure_mode_name: str
    machine_type_name: str | None = None
    machine_name: str | None = None
    component_name: str | None = None
    equipment_name: str | None = None
    title: str
    version: int
    incident_description: str | None = None
    problem_statement: str | None = None
    occurred_at: str | None = None
    downtime_minutes: int | None = None
    impact: str | None = None
    yy_summary: str | None = None
    reporter: str | None = None
    shift: str | None = None
    occurrence_trend: str | None = None
    status: ReportStatus
    submitted_at: datetime | None = None
    created_at: datetime
    updated_at: datetime
    why_nodes: list[WhyNodeOut] = Field(default_factory=list)
    tasks: list[TaskOut] = Field(default_factory=list)


class ReportCreate(BaseModel):
    title: str = Field(default="Why-Why Report", min_length=1, max_length=200)


class TaskInput(BaseModel):
    id: int | None = None
    why_node_id: int | None = None
    corrective_action: str | None = None
    countermeasure_type: CountermeasureType | None = None
    countermeasure_level: int | None = Field(default=None, ge=0)
    responsible: str | None = Field(default=None, max_length=100)
    verifier: str | None = Field(default=None, max_length=100)
    due_date: str | None = Field(default=None, max_length=20)
    completion_date: str | None = Field(default=None, max_length=20)
    verification_date: str | None = Field(default=None, max_length=20)
    completion_summary: str | None = None
    verification: str | None = None
    verification_status: VerificationStatus = "open"


class ReportUpdate(BaseModel):
    title: str | None = Field(default=None, min_length=1, max_length=200)
    incident_description: str | None = None
    problem_statement: str | None = None
    occurred_at: str | None = Field(default=None, max_length=50)
    downtime_minutes: int | None = Field(default=None, ge=0)
    impact: str | None = None
    yy_summary: str | None = None
    reporter: str | None = Field(default=None, max_length=100)
    shift: str | None = Field(default=None, max_length=20)
    occurrence_trend: OccurrenceTrend | None = None
    status: ReportStatus | None = None
    tasks: list[TaskInput] | None = None


# --------------------------------------------------------------------------- #
# Why nodes
# --------------------------------------------------------------------------- #
class WhyNodeCreate(BaseModel):
    parent_id: int | None = None
    title: str = Field(min_length=1, max_length=300)
    description: str | None = None
    is_irrelevant: bool = False
    sort_order: int = Field(default=0, ge=0)


class WhyNodeUpdate(BaseModel):
    title: str | None = Field(default=None, min_length=1, max_length=300)
    description: str | None = None
    is_irrelevant: bool | None = None
    sort_order: int | None = Field(default=None, ge=0)


class TaskCreate(BaseModel):
    why_node_id: int | None = None
    corrective_action: str | None = None
    countermeasure_type: CountermeasureType | None = None
    countermeasure_level: int | None = Field(default=None, ge=0)
    responsible: str | None = Field(default=None, max_length=100)
    verifier: str | None = Field(default=None, max_length=100)
    due_date: str | None = Field(default=None, max_length=20)
    completion_date: str | None = Field(default=None, max_length=20)
    verification_date: str | None = Field(default=None, max_length=20)
    completion_summary: str | None = None
    verification: str | None = None
    verification_status: VerificationStatus = "open"


class OkResponse(BaseModel):
    message: str = "OK"
