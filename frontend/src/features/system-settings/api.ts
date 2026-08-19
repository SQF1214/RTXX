import { apiFetch } from "@/lib/api";

export interface MaintainedType {
  id: number;
  name: string;
  is_active: boolean;
  created_at: string;
  updated_at: string;
}

export type MaintainedTypeKind = "sensor-types" | "alert-types";

export function fetchMaintainedTypes(kind: MaintainedTypeKind) {
  return apiFetch<MaintainedType[]>(`/system-settings/${kind}`);
}

export function createMaintainedType(kind: MaintainedTypeKind, name: string) {
  return apiFetch<MaintainedType>(`/system-settings/${kind}`, {
    method: "POST",
    body: { name },
  });
}

export function updateMaintainedType(
  kind: MaintainedTypeKind,
  id: number,
  payload: { name?: string; is_active?: boolean },
) {
  return apiFetch<MaintainedType>(`/system-settings/${kind}/${id}`, {
    method: "PATCH",
    body: payload,
  });
}

export function deleteMaintainedType(kind: MaintainedTypeKind, id: number) {
  return apiFetch<void>(`/system-settings/${kind}/${id}`, {
    method: "DELETE",
  });
}

export interface ChecklistTemplateItem {
  id?: number;
  label: string;
  display_order?: number;
  is_required: boolean;
}

export interface ChecklistTemplate {
  id: number;
  name: string;
  sensor_type_id: number | null;
  sensor_type_name: string | null;
  alert_type_id: number | null;
  alert_type_name: string | null;
  description: string | null;
  is_active: boolean;
  items: ChecklistTemplateItem[];
  created_at: string;
  updated_at: string;
}

export interface ChecklistTemplatePayload {
  name: string;
  sensor_type_id: number | null;
  alert_type_id: number | null;
  description: string | null;
  is_active: boolean;
  items: Array<{ label: string; is_required: boolean }>;
}

export function fetchChecklistTemplates() {
  return apiFetch<ChecklistTemplate[]>(
    "/system-settings/checklist-templates",
  );
}

export function createChecklistTemplate(payload: ChecklistTemplatePayload) {
  return apiFetch<ChecklistTemplate>("/system-settings/checklist-templates", {
    method: "POST",
    body: payload,
  });
}

export function updateChecklistTemplate(
  id: number,
  payload: ChecklistTemplatePayload,
) {
  return apiFetch<ChecklistTemplate>(
    `/system-settings/checklist-templates/${id}`,
    { method: "PUT", body: payload },
  );
}

export function deleteChecklistTemplate(id: number) {
  return apiFetch<void>(`/system-settings/checklist-templates/${id}`, {
    method: "DELETE",
  });
}
