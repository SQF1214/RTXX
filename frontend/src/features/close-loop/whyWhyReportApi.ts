import { apiFetch } from "@/lib/api";
import { apiFetchBlobUrl } from "@/lib/api";

export type ReportStatus = "draft" | "pending_approval" | "approved" | "revision_required";
export type VerificationStatus = "open" | "pending_verification" | "verified";
export type CountermeasureType = "temporary" | "preventive";
export type OccurrenceTrend = "increasing" | "decreasing" | "sporadic";
export type ScopeLevel = "plant" | "mu" | "hpt";

export interface FailureModeNode {
  id: number;
  code: string | null;
  failure_mode: string;
  description: string | null;
  sort_order: number;
  report_count: number;
  open_report_count: number;
}

export interface EquipmentNode {
  id: number;
  code: string;
  name: string | null;
  sort_order: number;
  is_active: boolean;
  failure_mode_count: number;
  report_count: number;
  open_report_count: number;
  failure_modes: FailureModeNode[];
}

export interface ComponentNode {
  id: number;
  code: string | null;
  name: string;
  sort_order: number;
  is_active: boolean;
  failure_mode_count: number;
  report_count: number;
  open_report_count: number;
  equipments: EquipmentNode[];
}

export interface MachineNode {
  id: number;
  code: string;
  name: string | null;
  sort_order: number;
  is_active: boolean;
  failure_mode_count: number;
  report_count: number;
  open_report_count: number;
  components: ComponentNode[];
}

export interface MachineTypeNode {
  id: number;
  code: string | null;
  name: string;
  hpt_id: number | null;
  hpt_name: string | null;
  sort_order: number;
  is_active: boolean;
  failure_mode_count: number;
  report_count: number;
  open_report_count: number;
  machines: MachineNode[];
}

export interface WhyWhyTree {
  items: MachineTypeNode[];
}

export interface TaskSummary {
  total: number;
  done: number;
  pending_verification: number;
  overdue_count: number;
  is_overdue: boolean;
  latest_completed_at: string;
  latest_planned_due_date: string;
}

export interface ReportListItem {
  id: number;
  failure_mode_id: number;
  title: string;
  version: number;
  status: ReportStatus;
  status_display: string;
  action_key: string;
  reporter: string | null;
  occurred_at: string | null;
  updated_at: string;
  task_summary: TaskSummary;
}

export interface Photo {
  id: number;
  filename: string;
  url: string;
  kind?: string | null;
}

export interface WhyNode {
  id: number;
  parent_id: number | null;
  level: number;
  sort_order: number;
  title: string;
  description: string | null;
  is_irrelevant: boolean;
  is_root_cause: boolean;
  photos: Photo[];
}

export interface WhyWhyTask {
  id: number;
  why_node_id: number | null;
  corrective_action: string | null;
  cm_ladder: string | null;
  countermeasure_type: CountermeasureType | null;
  countermeasure_level: number | null;
  countermeasure_level_id: number | null;
  countermeasure_level_no: number | null;
  countermeasure_level_description: string | null;
  responsible: string | null;
  verifier: string | null;
  due_date: string | null;
  completion_date: string | null;
  verification_date: string | null;
  completion_summary: string | null;
  verification: string | null;
  verification_status: VerificationStatus;
  is_completed: boolean;
  machine_ids: number[];
  kpi_ids: number[];
  kpis: TaskKpiRef[];
  photos: Photo[];
}

export interface TaskKpiRef {
  id: number;
  name: string;
  unit: string | null;
  machine_id: number | null;
  machine_label: string | null;
}

export interface MachineKpiOption {
  id: number;
  name: string;
  unit: string | null;
  machine_id: number;
  machine_label: string | null;
}

export interface ApprovalPipelineStep {
  step_order: number;
  scope_level: ScopeLevel;
  job_title_id: number;
  job_title_name: string;
}

export interface ApprovalHistoryItem {
  id: number;
  step_order: number;
  scope_level: ScopeLevel;
  job_title_id: number | null;
  job_title_name: string;
  approver_id: number | null;
  approver_name: string;
  comment: string | null;
  created_at: string;
}

export interface MdMachineOption {
  id: number;
  machine_id: string;
  name: string | null;
}

export interface MdHptOption {
  id: number;
  name: string;
}

export interface ReportDetail {
  id: number;
  failure_mode_id: number;
  failure_mode_name: string;
  machine_type_name: string | null;
  machine_name: string | null;
  component_name: string | null;
  equipment_name: string | null;
  title: string;
  version: number;
  yy_level_id: number | null;
  yy_level_name: string | null;
  machine_ids: number[];
  machine_labels: string[];
  incident_description: string | null;
  problem_statement: string | null;
  occurred_at: string | null;
  downtime_minutes: number | null;
  impact: string | null;
  yy_summary: string | null;
  trigger_note: string | null;
  reporter: string | null;
  shift: string | null;
  occurrence_trend: OccurrenceTrend | null;
  status: ReportStatus;
  status_display: string;
  lifecycle: string;
  reeval_bad_task_ids: number[];
  can_confirm_close: boolean;
  submitted_at: string | null;
  created_at: string;
  updated_at: string;
  approval_mode: boolean;
  approval_current_step: number | null;
  approval_total_steps: number;
  approval_pipeline: ApprovalPipelineStep[];
  pending_step_job_titles: string[];
  pending_step_scope_level: ScopeLevel | null;
  pending_step_hpt_name: string | null;
  can_current_user_approve: boolean;
  can_current_user_reject: boolean;
  machine_options: MdMachineOption[];
  approvals: ApprovalHistoryItem[];
  photos: Photo[];
  why_nodes: WhyNode[];
  tasks: WhyWhyTask[];
}

export interface TaskInput {
  id?: number | null;
  why_node_id?: number | null;
  corrective_action?: string | null;
  cm_ladder?: string | null;
  countermeasure_type?: CountermeasureType | null;
  countermeasure_level?: number | null;
  countermeasure_level_id?: number | null;
  responsible?: string | null;
  verifier?: string | null;
  due_date?: string | null;
  completion_date?: string | null;
  verification_date?: string | null;
  completion_summary?: string | null;
  verification?: string | null;
  verification_status?: VerificationStatus;
  machine_ids?: number[];
  kpi_ids?: number[];
}

export interface ReportUpdate {
  title?: string;
  yy_level_id?: number | null;
  machine_ids?: number[];
  incident_description?: string | null;
  problem_statement?: string | null;
  occurred_at?: string | null;
  downtime_minutes?: number | null;
  impact?: string | null;
  yy_summary?: string | null;
  trigger_note?: string | null;
  reporter?: string | null;
  shift?: string | null;
  occurrence_trend?: OccurrenceTrend | null;
  status?: ReportStatus;
  tasks?: TaskInput[];
}

// --- Tree ------------------------------------------------------------------
export const getTree = () => apiFetch<WhyWhyTree>("/whywhy/tree");

// --- Machine-owned KPI options (countermeasure ↔ KPI picker) ---------------
export const listMachineKpis = (machineIds: number[]) => {
  if (!machineIds.length) return Promise.resolve<MachineKpiOption[]>([]);
  return apiFetch<MachineKpiOption[]>(`/whywhy/machine-kpis?machine_ids=${machineIds.join(",")}`);
};

// --- Tracking --------------------------------------------------------------
export interface TrackingRow {
  id: number;
  failure_mode_id: number;
  title: string;
  version: number;
  status: ReportStatus;
  status_display: string;
  action_key: string;
  reporter: string | null;
  updated_at: string;
  machine_type_name: string | null;
  machine_name: string | null;
  component_name: string | null;
  equipment_name: string | null;
  failure_mode: string | null;
  machine_labels: string[];
  yy_level_name: string | null;
  max_cm_level: number | null;
  pending_job_titles: string | null;
  can_approve: boolean;
  lifecycle: string;
  reeval_bad_task_ids: number[];
  task_summary: TaskSummary;
}

export interface TrackingCounts {
  my_tasks: number;
  yy_draft_or_revision: number;
  yy_auditing: number;
  yy_in_progress: number;
  yy_closed: number;
  yy_need_reeval: number;
}

export interface TrackingResult {
  rows: TrackingRow[];
  counts: TrackingCounts;
}

export interface TrackingFilters {
  scope?: string;
  machine_type_ids?: string;
  machine_id?: number | null;
  component_id?: number | null;
  equipment_id?: number | null;
  failure_mode_id?: number | null;
  md_machine_id?: number | null;
  md_machine_ids?: string;
  max_cm_levels?: string;
}

export const getTracking = (filters: TrackingFilters = {}) => {
  const p = new URLSearchParams();
  for (const [k, v] of Object.entries(filters)) {
    if (v != null && v !== "") p.set(k, String(v));
  }
  const qs = p.toString();
  return apiFetch<TrackingResult>(`/whywhy/tracking${qs ? `?${qs}` : ""}`);
};

export interface CountermeasureLevel {
  id: number;
  level_no: number;
  description: string | null;
  sort_order: number;
  is_active: boolean;
}

export const listCountermeasureLevels = () =>
  apiFetch<CountermeasureLevel[]>("/whywhy/countermeasure-levels");

// --- Master-data CRUD ------------------------------------------------------
type IdResp = { id: number };

export const createMachineType = (body: { code?: string | null; name: string; hpt_id?: number | null; sort_order?: number }) =>
  apiFetch<IdResp>("/whywhy/machine-types", { method: "POST", body });
export const updateMachineType = (id: number, body: { code?: string | null; name?: string; hpt_id?: number | null; sort_order?: number; is_active?: boolean }) =>
  apiFetch("/whywhy/machine-types/" + id, { method: "PUT", body });
export const deleteMachineType = (id: number) =>
  apiFetch("/whywhy/machine-types/" + id, { method: "DELETE" });

export const createMachine = (typeId: number, body: { code: string; name?: string | null; sort_order?: number }) =>
  apiFetch<IdResp>(`/whywhy/machine-types/${typeId}/machines`, { method: "POST", body });
export const updateMachine = (id: number, body: { code?: string; name?: string | null; sort_order?: number; is_active?: boolean }) =>
  apiFetch("/whywhy/machines/" + id, { method: "PUT", body });
export const deleteMachine = (id: number) => apiFetch("/whywhy/machines/" + id, { method: "DELETE" });

export const createComponent = (machineId: number, body: { code?: string | null; name: string; sort_order?: number }) =>
  apiFetch<IdResp>(`/whywhy/machines/${machineId}/components`, { method: "POST", body });
export const updateComponent = (id: number, body: { code?: string | null; name?: string; sort_order?: number; is_active?: boolean }) =>
  apiFetch("/whywhy/components/" + id, { method: "PUT", body });
export const deleteComponent = (id: number) => apiFetch("/whywhy/components/" + id, { method: "DELETE" });

export const createEquipment = (componentId: number, body: { code: string; name?: string | null; sort_order?: number }) =>
  apiFetch<IdResp>(`/whywhy/components/${componentId}/equipments`, { method: "POST", body });
export const updateEquipment = (id: number, body: { code?: string; name?: string | null; sort_order?: number; is_active?: boolean }) =>
  apiFetch("/whywhy/equipments/" + id, { method: "PUT", body });
export const deleteEquipment = (id: number) => apiFetch("/whywhy/equipments/" + id, { method: "DELETE" });

export const createFailureMode = (equipmentId: number, body: { code?: string | null; failure_mode: string; description?: string | null; sort_order?: number }) =>
  apiFetch<IdResp>(`/whywhy/equipments/${equipmentId}/failure-modes`, { method: "POST", body });
export const updateFailureMode = (id: number, body: { code?: string | null; failure_mode?: string; description?: string | null; sort_order?: number }) =>
  apiFetch("/whywhy/failure-modes/" + id, { method: "PUT", body });
export const deleteFailureMode = (id: number) => apiFetch("/whywhy/failure-modes/" + id, { method: "DELETE" });

// --- Reports ---------------------------------------------------------------
export const listReports = (failureModeId: number) =>
  apiFetch<ReportListItem[]>(`/whywhy/failure-modes/${failureModeId}/reports`);
export const createReport = (failureModeId: number, body: { title?: string }) =>
  apiFetch<{ id: number; version: number }>(`/whywhy/failure-modes/${failureModeId}/reports`, { method: "POST", body });
export const getReport = (id: number) => apiFetch<ReportDetail>("/whywhy/reports/" + id);
export const updateReport = (id: number, body: ReportUpdate) =>
  apiFetch<ReportDetail>("/whywhy/reports/" + id, { method: "PUT", body });
export const deleteReport = (id: number) => apiFetch("/whywhy/reports/" + id, { method: "DELETE" });

// --- Why nodes -------------------------------------------------------------
export const createWhyNode = (
  reportId: number,
  body: { parent_id: number | null; title: string; description?: string | null; is_irrelevant?: boolean; sort_order?: number },
) => apiFetch<IdResp>(`/whywhy/reports/${reportId}/why-nodes`, { method: "POST", body });
export const updateWhyNode = (
  id: number,
  body: { title?: string; description?: string | null; is_irrelevant?: boolean; sort_order?: number },
) => apiFetch("/whywhy/why-nodes/" + id, { method: "PUT", body });
export const deleteWhyNode = (id: number) => apiFetch("/whywhy/why-nodes/" + id, { method: "DELETE" });

// --- Tasks -----------------------------------------------------------------
export const createTask = (reportId: number, body: TaskInput) =>
  apiFetch<WhyWhyTask>(`/whywhy/reports/${reportId}/tasks`, { method: "POST", body });
export const deleteTask = (id: number) => apiFetch("/whywhy/tasks/" + id, { method: "DELETE" });

// --- Approval actions ------------------------------------------------------
export const approveReport = (id: number, comment?: string) =>
  apiFetch<ReportDetail>(`/whywhy/reports/${id}/approve`, { method: "POST", body: { comment: comment ?? null } });
export const rejectReport = (id: number, comment?: string) =>
  apiFetch<ReportDetail>(`/whywhy/reports/${id}/reject`, { method: "POST", body: { comment: comment ?? null } });
export const confirmCloseReport = (id: number) =>
  apiFetch<ReportDetail>(`/whywhy/reports/${id}/confirm-close`, { method: "POST" });

// --- PDF export ------------------------------------------------------------
export async function downloadReportPdf(reportId: number): Promise<void> {
  const url = await apiFetchBlobUrl(`/whywhy/reports/${reportId}/export.pdf`);
  const a = document.createElement("a");
  a.href = url;
  a.download = `whywhy-report-${reportId}.pdf`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

// --- YY levels -------------------------------------------------------------
export interface YyLevel {
  id: number;
  name: string;
  sort_order: number;
  is_active: boolean;
}
export const listYyLevels = (includeInactive = false) =>
  apiFetch<YyLevel[]>(`/whywhy/yy-levels${includeInactive ? "?include_inactive=true" : ""}`);
export const createYyLevel = (body: { name: string; sort_order?: number; is_active?: boolean }) =>
  apiFetch<IdResp>("/whywhy/yy-levels", { method: "POST", body });
export const updateYyLevel = (id: number, body: { name?: string; sort_order?: number; is_active?: boolean }) =>
  apiFetch("/whywhy/yy-levels/" + id, { method: "PUT", body });
export const deleteYyLevel = (id: number) => apiFetch("/whywhy/yy-levels/" + id, { method: "DELETE" });

// --- Approval flows --------------------------------------------------------
export interface ApprovalFlowListItem {
  yy_level_id: number;
  yy_level_name: string;
  has_flow: boolean;
  step_count: number;
}
export interface ApprovalFlowStepOut {
  id: number;
  step_order: number;
  scope_level: ScopeLevel;
  job_title_id: number;
  job_title_name: string;
  eligible_user_count: number;
}
export interface ApprovalFlowDetail {
  yy_level_id: number;
  yy_level_name: string;
  is_active: boolean;
  steps: ApprovalFlowStepOut[];
}
export interface ApprovalFlowStepInput {
  step_order: number;
  scope_level: ScopeLevel;
  job_title_id: number;
}
export const listApprovalFlows = () => apiFetch<ApprovalFlowListItem[]>("/whywhy/approval-flows");
export const getApprovalFlow = (yyLevelId: number) =>
  apiFetch<ApprovalFlowDetail>("/whywhy/approval-flows/" + yyLevelId);
export const updateApprovalFlow = (
  yyLevelId: number,
  body: { is_active: boolean; steps: ApprovalFlowStepInput[] },
) => apiFetch("/whywhy/approval-flows/" + yyLevelId, { method: "PUT", body });

// --- Countermeasure levels -------------------------------------------------
export interface CmLevel {
  id: number;
  level_no: number;
  description: string;
  sort_order: number;
  is_active: boolean;
}
export const listCmLevels = (includeInactive = false) =>
  apiFetch<CmLevel[]>(`/whywhy/countermeasure-levels${includeInactive ? "?include_inactive=true" : ""}`);
export const createCmLevel = (body: { level_no: number; description: string; sort_order?: number; is_active?: boolean }) =>
  apiFetch<IdResp>("/whywhy/countermeasure-levels", { method: "POST", body });
export const updateCmLevel = (id: number, body: { level_no?: number; description?: string; sort_order?: number; is_active?: boolean }) =>
  apiFetch("/whywhy/countermeasure-levels/" + id, { method: "PUT", body });
export const deleteCmLevel = (id: number) => apiFetch("/whywhy/countermeasure-levels/" + id, { method: "DELETE" });

// --- Photos ----------------------------------------------------------------
export interface PhotoUploadBody {
  kind?: string | null;
  filename?: string | null;
  content_type?: string | null;
  data_base64: string;
}
export const uploadReportPhoto = (reportId: number, body: PhotoUploadBody) =>
  apiFetch<Photo>(`/whywhy/reports/${reportId}/photos`, { method: "POST", body });
export const deleteReportPhoto = (photoId: number) => apiFetch("/whywhy/report-photos/" + photoId, { method: "DELETE" });
export const uploadNodePhoto = (nodeId: number, body: PhotoUploadBody) =>
  apiFetch<Photo>(`/whywhy/why-nodes/${nodeId}/photos`, { method: "POST", body });
export const deleteNodePhoto = (photoId: number) => apiFetch("/whywhy/node-photos/" + photoId, { method: "DELETE" });
export const uploadTaskPhoto = (taskId: number, body: PhotoUploadBody) =>
  apiFetch<Photo>(`/whywhy/tasks/${taskId}/photos`, { method: "POST", body });
export const deleteTaskPhoto = (photoId: number) => apiFetch("/whywhy/task-photos/" + photoId, { method: "DELETE" });

// --- Activity logs ---------------------------------------------------------
export interface ReportLog {
  id: number;
  action: string;
  field_name: string | null;
  old_value: string | null;
  new_value: string | null;
  actor_id: number | null;
  actor_name: string;
  extra_json: Record<string, unknown>;
  log_category: string;
  created_at: string;
}
export const listReportLogs = (reportId: number) => apiFetch<ReportLog[]>(`/whywhy/reports/${reportId}/logs`);

// --- Person picker ---------------------------------------------------------
export interface ResponsibleContext {
  md_machine_id: number | null;
  job_titles: { id: number; title: string }[];
}
export interface ResponsibleUser {
  id: number;
  name: string;
  email: string;
  job_title_id: number | null;
}
export const getResponsibleContext = (mdMachineId?: number | null) =>
  apiFetch<ResponsibleContext>(`/whywhy/responsible/context${mdMachineId ? `?md_machine_id=${mdMachineId}` : ""}`);
export const listResponsibleUsers = (jobTitleId?: number | null, mdMachineId?: number | null) => {
  const p = new URLSearchParams();
  if (jobTitleId) p.set("job_title_id", String(jobTitleId));
  if (mdMachineId) p.set("md_machine_id", String(mdMachineId));
  const qs = p.toString();
  return apiFetch<ResponsibleUser[]>(`/whywhy/responsible/users${qs ? `?${qs}` : ""}`);
};

// --- Tree node helpers -----------------------------------------------------
export type WhyWhyNodeKind = "machine-type" | "machine" | "component" | "equipment" | "failure-mode";

export type SelectedTreeNode =
  | { kind: "machine-type"; node: MachineTypeNode }
  | { kind: "machine"; node: MachineNode }
  | { kind: "component"; node: ComponentNode }
  | { kind: "equipment"; node: EquipmentNode }
  | { kind: "failure-mode"; node: FailureModeNode };

/** The kind of child a node can create, or null for leaf (failure mode). */
export const CHILD_KIND: Record<WhyWhyNodeKind, WhyWhyNodeKind | null> = {
  "machine-type": "machine",
  machine: "component",
  component: "equipment",
  equipment: "failure-mode",
  "failure-mode": null,
};

export const NODE_KIND_LABEL: Record<WhyWhyNodeKind, string> = {
  "machine-type": "Machine",
  machine: "Category",
  component: "Equipment",
  equipment: "Sub-equipment",
  "failure-mode": "Failure Mode",
};

export const treeNodeKey = (kind: WhyWhyNodeKind, id: number) => `${kind}:${id}`;

/** Display label for a tree node of any kind. */
export function treeNodeLabel(kind: WhyWhyNodeKind, node: SelectedTreeNode["node"]): string {
  switch (kind) {
    case "machine-type":
    case "component": {
      const n = node as MachineTypeNode | ComponentNode;
      return n.code ? `${n.code} · ${n.name}` : n.name;
    }
    case "machine":
    case "equipment": {
      const n = node as MachineNode | EquipmentNode;
      return n.name ? `${n.code} · ${n.name}` : n.code;
    }
    case "failure-mode": {
      const fm = node as FailureModeNode;
      return fm.code ? `${fm.code} · ${fm.failure_mode}` : fm.failure_mode;
    }
  }
}

/** Locate a node (with its kind) in the loaded tree by kind + id. */
export function findTreeNode(
  tree: WhyWhyTree | undefined,
  kind: WhyWhyNodeKind,
  id: number,
): SelectedTreeNode | null {
  if (!tree) return null;
  for (const mt of tree.items) {
    if (kind === "machine-type" && mt.id === id) return { kind, node: mt };
    for (const m of mt.machines) {
      if (kind === "machine" && m.id === id) return { kind, node: m };
      for (const c of m.components) {
        if (kind === "component" && c.id === id) return { kind, node: c };
        for (const eq of c.equipments) {
          if (kind === "equipment" && eq.id === id) return { kind, node: eq };
          for (const fm of eq.failure_modes) {
            if (kind === "failure-mode" && fm.id === id) return { kind, node: fm };
          }
        }
      }
    }
  }
  return null;
}
