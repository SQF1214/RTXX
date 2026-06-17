import { apiFetch } from "@/lib/api";

export type AlarmStatus = "open" | "acknowledged" | "closed";
export type AlarmKind = "low" | "high";
export type AlarmOwnerKind = "plant" | "mu" | "hpt" | "machine";
export type AlarmResolutionType = "quick_close" | "investigation" | "why_why";

export interface AlarmEvent {
  id: number;
  kpi_definition_id: number;
  kpi_name: string;
  unit: string;
  kind: AlarmKind;
  threshold_value: number;
  value: number;
  status: AlarmStatus;
  triggered_at: string;
  acknowledged_at: string | null;
  closed_at: string | null;
  resolution_type: AlarmResolutionType | null;
  breach_count: number;
  last_value: number | null;
  last_triggered_at: string | null;
  recovered_at: string | null;
  owner_kind: AlarmOwnerKind;
  plant_name: string | null;
  mu_name: string | null;
  hpt_name: string | null;
  machine_code: string | null;
  machine_name: string | null;
}

export interface InvestigationReport {
  id: number;
  alarm_event_id: number;
  problem_description: string;
  immediate_action: string;
  suspected_cause: string;
  corrective_action: string;
  responsible_person: string;
  target_date: string | null;
  status: "draft" | "submitted";
  submitted_at: string | null;
}

export interface InvestigationReportInput {
  problem_description: string;
  immediate_action: string;
  suspected_cause: string;
  corrective_action: string;
  responsible_person: string;
  target_date: string | null;
  submit: boolean;
}

export interface WhyWhyAnalysis {
  id: number;
  alarm_event_id: number;
  problem_statement: string;
  whys: string[];
  root_cause: string;
  corrective_action: string;
  preventive_action: string;
  responsible_person: string;
  target_date: string | null;
  status: "draft" | "submitted";
  submitted_at: string | null;
}

export interface WhyWhyAnalysisInput {
  problem_statement: string;
  whys: string[];
  root_cause: string;
  corrective_action: string;
  preventive_action: string;
  responsible_person: string;
  target_date: string | null;
  submit: boolean;
}

export function listAlarms(status?: AlarmStatus): Promise<AlarmEvent[]> {
  const qs = status ? `?status=${status}` : "";
  return apiFetch<AlarmEvent[]>(`/close-loop/alarms${qs}`);
}

export function getAlarm(id: number): Promise<AlarmEvent> {
  return apiFetch<AlarmEvent>(`/close-loop/alarms/${id}`);
}

export function acknowledgeAlarm(id: number): Promise<AlarmEvent> {
  return apiFetch<AlarmEvent>(`/close-loop/alarms/${id}/acknowledge`, { method: "POST" });
}

export function quickCloseAlarm(id: number): Promise<AlarmEvent> {
  return apiFetch<AlarmEvent>(`/close-loop/alarms/${id}/close`, { method: "POST" });
}

export function getInvestigation(alarmId: number): Promise<InvestigationReport | null> {
  return apiFetch<InvestigationReport | null>(`/close-loop/alarms/${alarmId}/investigation`);
}

export function saveInvestigation(
  alarmId: number,
  body: InvestigationReportInput,
): Promise<InvestigationReport> {
  return apiFetch<InvestigationReport>(`/close-loop/alarms/${alarmId}/investigation`, {
    method: "PUT",
    body,
  });
}

export function getWhyWhy(alarmId: number): Promise<WhyWhyAnalysis | null> {
  return apiFetch<WhyWhyAnalysis | null>(`/close-loop/alarms/${alarmId}/why-why`);
}

export function saveWhyWhy(alarmId: number, body: WhyWhyAnalysisInput): Promise<WhyWhyAnalysis> {
  return apiFetch<WhyWhyAnalysis>(`/close-loop/alarms/${alarmId}/why-why`, {
    method: "PUT",
    body,
  });
}

