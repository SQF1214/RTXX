from __future__ import annotations

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field

ReportStatus = Literal["draft", "pending_approval", "approved", "revision_required"]
VerificationStatus = Literal["open", "pending_verification", "verified"]
CountermeasureType = Literal["temporary", "preventive"]
OccurrenceTrend = Literal["increasing", "decreasing", "sporadic"]
ScopeLevel = Literal["plant", "mu", "hpt"]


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


class MachineTypeCreate(NamedNodeCreate):
    """Why-Why machine type; ``hpt_id`` maps it to a master-data HPT for approval routing."""

    hpt_id: int | None = None


class MachineTypeUpdate(NamedNodeUpdate):
    hpt_id: int | None = None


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
    failure_mode_count: int = 0
    report_count: int = 0
    open_report_count: int = 0
    failure_modes: list[FailureModeNode] = Field(default_factory=list)


class ComponentNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str | None = None
    name: str
    sort_order: int = 0
    is_active: bool = True
    failure_mode_count: int = 0
    report_count: int = 0
    open_report_count: int = 0
    equipments: list[EquipmentNode] = Field(default_factory=list)


class MachineNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str
    name: str | None = None
    sort_order: int = 0
    is_active: bool = True
    failure_mode_count: int = 0
    report_count: int = 0
    open_report_count: int = 0
    components: list[ComponentNode] = Field(default_factory=list)


class MachineTypeNode(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    code: str | None = None
    name: str
    hpt_id: int | None = None
    hpt_name: str | None = None
    sort_order: int = 0
    is_active: bool = True
    failure_mode_count: int = 0
    report_count: int = 0
    open_report_count: int = 0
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
    overdue_count: int = 0
    is_overdue: bool = False
    latest_completed_at: str = ""
    latest_planned_due_date: str = ""


class ReportListItem(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    failure_mode_id: int
    title: str
    version: int
    status: ReportStatus
    status_display: str = "draft"
    action_key: str = "none"
    reporter: str | None = None
    occurred_at: str | None = None
    updated_at: datetime
    task_summary: TaskSummary = Field(default_factory=TaskSummary)


class TrackingRow(BaseModel):
    id: int
    failure_mode_id: int
    title: str
    version: int
    status: str
    status_display: str = "draft"
    action_key: str = "none"
    reporter: str | None = None
    updated_at: datetime
    machine_type_name: str | None = None
    machine_name: str | None = None
    component_name: str | None = None
    equipment_name: str | None = None
    failure_mode: str | None = None
    machine_labels: list[str] = Field(default_factory=list)
    yy_level_name: str | None = None
    max_cm_level: int | None = None
    pending_job_titles: str | None = None
    can_approve: bool = False
    lifecycle: str = "draft"
    reeval_bad_task_ids: list[int] = Field(default_factory=list)
    task_summary: TaskSummary = Field(default_factory=TaskSummary)


class TrackingCounts(BaseModel):
    my_tasks: int = 0
    yy_draft_or_revision: int = 0
    yy_auditing: int = 0
    yy_in_progress: int = 0
    yy_closed: int = 0
    yy_need_reeval: int = 0


class TrackingResult(BaseModel):
    rows: list[TrackingRow] = Field(default_factory=list)
    counts: TrackingCounts = Field(default_factory=TrackingCounts)


class PhotoOut(BaseModel):
    id: int
    filename: str
    url: str
    kind: str | None = None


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
    photos: list[PhotoOut] = Field(default_factory=list)


class TaskKpiRef(BaseModel):
    id: int
    name: str
    unit: str | None = None
    machine_id: int | None = None
    machine_label: str | None = None


class TaskOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    why_node_id: int | None = None
    corrective_action: str | None = None
    cm_ladder: str | None = None
    countermeasure_type: str | None = None
    countermeasure_level: int | None = None
    countermeasure_level_id: int | None = None
    countermeasure_level_no: int | None = None
    countermeasure_level_description: str | None = None
    responsible: str | None = None
    verifier: str | None = None
    due_date: str | None = None
    completion_date: str | None = None
    verification_date: str | None = None
    completion_summary: str | None = None
    verification: str | None = None
    verification_status: VerificationStatus = "open"
    is_completed: bool = False
    machine_ids: list[int] = Field(default_factory=list)
    kpi_ids: list[int] = Field(default_factory=list)
    kpis: list[TaskKpiRef] = Field(default_factory=list)
    photos: list[PhotoOut] = Field(default_factory=list)


class ApprovalPipelineStep(BaseModel):
    step_order: int
    scope_level: ScopeLevel
    job_title_id: int
    job_title_name: str = ""


class ApprovalHistoryItem(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    step_order: int
    scope_level: ScopeLevel
    job_title_id: int | None = None
    job_title_name: str = ""
    approver_id: int | None = None
    approver_name: str = ""
    comment: str | None = None
    created_at: datetime


class MdMachineOption(BaseModel):
    id: int
    machine_id: str
    name: str | None = None


class MdHptOption(BaseModel):
    id: int
    name: str


class MachineKpiOption(BaseModel):
    """A machine-owned KPI offered as a countermeasure ↔ KPI association option."""

    id: int
    name: str
    unit: str | None = None
    machine_id: int
    machine_label: str | None = None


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
    yy_level_id: int | None = None
    yy_level_name: str | None = None
    machine_ids: list[int] = Field(default_factory=list)
    machine_labels: list[str] = Field(default_factory=list)
    incident_description: str | None = None
    problem_statement: str | None = None
    occurred_at: str | None = None
    downtime_minutes: int | None = None
    impact: str | None = None
    yy_summary: str | None = None
    trigger_note: str | None = None
    reporter: str | None = None
    shift: str | None = None
    occurrence_trend: str | None = None
    status: ReportStatus
    status_display: str = "draft"
    lifecycle: str = "draft"
    reeval_bad_task_ids: list[int] = Field(default_factory=list)
    can_confirm_close: bool = False
    submitted_at: datetime | None = None
    created_at: datetime
    updated_at: datetime
    # Approval routing
    approval_mode: bool = False
    approval_current_step: int | None = None
    approval_total_steps: int = 0
    approval_pipeline: list[ApprovalPipelineStep] = Field(default_factory=list)
    pending_step_job_titles: list[str] = Field(default_factory=list)
    pending_step_scope_level: ScopeLevel | None = None
    pending_step_hpt_name: str | None = None
    can_current_user_approve: bool = False
    can_current_user_reject: bool = False
    machine_options: list[MdMachineOption] = Field(default_factory=list)
    approvals: list[ApprovalHistoryItem] = Field(default_factory=list)
    photos: list[PhotoOut] = Field(default_factory=list)
    why_nodes: list[WhyNodeOut] = Field(default_factory=list)
    tasks: list[TaskOut] = Field(default_factory=list)


class ReportCreate(BaseModel):
    title: str = Field(default="Why-Why Report", min_length=1, max_length=200)


class TaskInput(BaseModel):
    id: int | None = None
    why_node_id: int | None = None
    corrective_action: str | None = None
    cm_ladder: str | None = None
    countermeasure_type: CountermeasureType | None = None
    countermeasure_level: int | None = Field(default=None, ge=0)
    countermeasure_level_id: int | None = None
    responsible: str | None = Field(default=None, max_length=100)
    verifier: str | None = Field(default=None, max_length=100)
    due_date: str | None = Field(default=None, max_length=20)
    completion_date: str | None = Field(default=None, max_length=20)
    verification_date: str | None = Field(default=None, max_length=20)
    completion_summary: str | None = None
    verification: str | None = None
    verification_status: VerificationStatus = "open"
    machine_ids: list[int] | None = None
    kpi_ids: list[int] | None = None


class ReportUpdate(BaseModel):
    title: str | None = Field(default=None, min_length=1, max_length=200)
    yy_level_id: int | None = None
    machine_ids: list[int] | None = None
    incident_description: str | None = None
    problem_statement: str | None = None
    occurred_at: str | None = Field(default=None, max_length=50)
    downtime_minutes: int | None = Field(default=None, ge=0)
    impact: str | None = None
    yy_summary: str | None = None
    trigger_note: str | None = None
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
    cm_ladder: str | None = None
    countermeasure_type: CountermeasureType | None = None
    countermeasure_level: int | None = Field(default=None, ge=0)
    countermeasure_level_id: int | None = None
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


# --------------------------------------------------------------------------- #
# YY levels & approval flows
# --------------------------------------------------------------------------- #
class YyLevelCreate(BaseModel):
    name: str = Field(min_length=1, max_length=100)
    sort_order: int = Field(default=0, ge=0)
    is_active: bool = True


class YyLevelUpdate(BaseModel):
    name: str | None = Field(default=None, min_length=1, max_length=100)
    sort_order: int | None = Field(default=None, ge=0)
    is_active: bool | None = None


class YyLevelOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    name: str
    sort_order: int = 0
    is_active: bool = True


class ApprovalFlowStepIn(BaseModel):
    step_order: int = Field(ge=1)
    scope_level: ScopeLevel = "hpt"
    job_title_id: int


class ApprovalFlowStepOut(ApprovalFlowStepIn):
    id: int
    job_title_name: str = ""
    eligible_user_count: int = 0


class ApprovalFlowOut(BaseModel):
    yy_level_id: int
    yy_level_name: str
    is_active: bool = True
    steps: list[ApprovalFlowStepOut] = Field(default_factory=list)


class ApprovalFlowListItem(BaseModel):
    yy_level_id: int
    yy_level_name: str
    has_flow: bool = False
    step_count: int = 0


class ApprovalFlowUpdate(BaseModel):
    is_active: bool = True
    steps: list[ApprovalFlowStepIn] = Field(default_factory=list)


class ApprovalActionIn(BaseModel):
    comment: str | None = None


# --------------------------------------------------------------------------- #
# Countermeasure levels
# --------------------------------------------------------------------------- #
class CmLevelCreate(BaseModel):
    level_no: int = Field(ge=0)
    description: str = Field(min_length=1, max_length=300)
    sort_order: int = Field(default=0, ge=0)
    is_active: bool = True


class CmLevelUpdate(BaseModel):
    level_no: int | None = Field(default=None, ge=0)
    description: str | None = Field(default=None, min_length=1, max_length=300)
    sort_order: int | None = Field(default=None, ge=0)
    is_active: bool | None = None


class CmLevelOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    level_no: int
    description: str
    sort_order: int = 0
    is_active: bool = True


# --------------------------------------------------------------------------- #
# Photos, logs, person picker
# --------------------------------------------------------------------------- #
class PhotoUpload(BaseModel):
    kind: str | None = None
    filename: str | None = Field(default=None, max_length=255)
    content_type: str | None = Field(default=None, max_length=100)
    data_base64: str


class ReportLogOut(BaseModel):
    id: int
    action: str
    field_name: str | None = None
    old_value: str | None = None
    new_value: str | None = None
    actor_id: int | None = None
    actor_name: str = ""
    extra_json: dict = Field(default_factory=dict)
    log_category: str = "other"
    created_at: datetime


class ResponsibleContext(BaseModel):
    md_machine_id: int | None = None
    job_titles: list[dict] = Field(default_factory=list)


class ResponsibleUser(BaseModel):
    id: int
    name: str
    email: str = ""
    job_title_id: int | None = None
