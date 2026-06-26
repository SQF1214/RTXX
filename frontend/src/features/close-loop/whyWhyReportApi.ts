import { apiFetch } from "@/lib/api";

export type ReportStatus = "draft" | "submitted";
export type VerificationStatus = "open" | "pending_verification" | "verified";
export type CountermeasureType = "temporary" | "preventive";
export type OccurrenceTrend = "increasing" | "decreasing" | "sporadic";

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
  failure_modes: FailureModeNode[];
}

export interface ComponentNode {
  id: number;
  code: string | null;
  name: string;
  sort_order: number;
  is_active: boolean;
  equipments: EquipmentNode[];
}

export interface MachineNode {
  id: number;
  code: string;
  name: string | null;
  sort_order: number;
  is_active: boolean;
  components: ComponentNode[];
}

export interface MachineTypeNode {
  id: number;
  code: string | null;
  name: string;
  sort_order: number;
  is_active: boolean;
  machines: MachineNode[];
}

export interface WhyWhyTree {
  items: MachineTypeNode[];
}

export interface TaskSummary {
  total: number;
  done: number;
  pending_verification: number;
}

export interface ReportListItem {
  id: number;
  failure_mode_id: number;
  title: string;
  version: number;
  status: ReportStatus;
  reporter: string | null;
  occurred_at: string | null;
  updated_at: string;
  task_summary: TaskSummary;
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
}

export interface WhyWhyTask {
  id: number;
  why_node_id: number | null;
  corrective_action: string | null;
  countermeasure_type: CountermeasureType | null;
  countermeasure_level: number | null;
  responsible: string | null;
  verifier: string | null;
  due_date: string | null;
  completion_date: string | null;
  verification_date: string | null;
  completion_summary: string | null;
  verification: string | null;
  verification_status: VerificationStatus;
  is_completed: boolean;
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
  incident_description: string | null;
  problem_statement: string | null;
  occurred_at: string | null;
  downtime_minutes: number | null;
  impact: string | null;
  yy_summary: string | null;
  reporter: string | null;
  shift: string | null;
  occurrence_trend: OccurrenceTrend | null;
  status: ReportStatus;
  submitted_at: string | null;
  created_at: string;
  updated_at: string;
  why_nodes: WhyNode[];
  tasks: WhyWhyTask[];
}

export interface TaskInput {
  id?: number | null;
  why_node_id?: number | null;
  corrective_action?: string | null;
  countermeasure_type?: CountermeasureType | null;
  countermeasure_level?: number | null;
  responsible?: string | null;
  verifier?: string | null;
  due_date?: string | null;
  completion_date?: string | null;
  verification_date?: string | null;
  completion_summary?: string | null;
  verification?: string | null;
  verification_status?: VerificationStatus;
}

export interface ReportUpdate {
  title?: string;
  incident_description?: string | null;
  problem_statement?: string | null;
  occurred_at?: string | null;
  downtime_minutes?: number | null;
  impact?: string | null;
  yy_summary?: string | null;
  reporter?: string | null;
  shift?: string | null;
  occurrence_trend?: OccurrenceTrend | null;
  status?: ReportStatus;
  tasks?: TaskInput[];
}

// --- Tree ------------------------------------------------------------------
export const getTree = () => apiFetch<WhyWhyTree>("/whywhy/tree");

// --- Master-data CRUD ------------------------------------------------------
type IdResp = { id: number };

export const createMachineType = (body: { code?: string | null; name: string; sort_order?: number }) =>
  apiFetch<IdResp>("/whywhy/machine-types", { method: "POST", body });
export const updateMachineType = (id: number, body: { code?: string | null; name?: string; sort_order?: number; is_active?: boolean }) =>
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
  "machine-type": "Machine Type",
  machine: "Machine",
  component: "Component",
  equipment: "Equipment",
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
