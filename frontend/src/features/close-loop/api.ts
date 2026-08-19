import { apiFetch } from "@/lib/api";

export type AlarmStatus = "open" | "acknowledged" | "to_be_closed" | "closed";
export type AlarmKind = "low" | "high";
export type AlarmSeverity = "warning" | "critical";
export type AlarmOwnerKind = "plant" | "mu" | "hpt" | "machine";
export type AlarmResolutionType = "quick_close" | "investigation" | "why_why" | "whywhy_report";
export type AlarmAction = "ack_close" | "investigation" | "why_why";

export interface AlarmEvent {
  id: number;
  kpi_definition_id: number | null;
  equipment_alarm_rule_id: number | null;
  source_type: "kpi" | "equipment_sensor";
  kpi_name: string;
  unit: string;
  kind: AlarmKind;
  severity: AlarmSeverity;
  threshold_value: number;
  value: number;
  status: AlarmStatus;
  triggered_at: string;
  kpi_date: string | null;
  trigger_kind:
    | "single"
    | "escalation"
    | "consecutive_points"
    | "continuous_duration"
    | "exceedances_in_window";
  escalation_count: number | null;
  escalation_window: number | null;
  yellow_value: number | null;
  red_value: number | null;
  acknowledged_at: string | null;
  closed_at: string | null;
  resolution_type: AlarmResolutionType | null;
  closure_cause: string | null;
  handling_person_id: number | null;
  handling_person_name: string | null;
  handling_person_code: string | null;
  checklist_data: Record<string, boolean>;
  checklist_items: Array<{
    key: string;
    label: string;
    is_required: boolean;
  }>;
  checklist_template_names: string[];
  handling_description: string | null;
  root_cause: string | null;
  required_action: AlarmAction | null;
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
  function_location_name: string | null;
  equipment_name: string | null;
  primary_sensor_name: string | null;
  secondary_sensor_name: string | null;
  whywhy_report_id: number | null;
  whywhy_report_status: string | null;
  whywhy_report_title: string | null;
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

export function closeAlarmWithCause(id: number, cause: string): Promise<AlarmEvent> {
  return apiFetch<AlarmEvent>(`/close-loop/alarms/${id}/close-with-cause`, {
    method: "POST",
    body: { cause },
  });
}

export interface AlarmHandlingUpdate {
  handling_person_id: number | null;
  checklist_data: Record<string, boolean>;
  description: string | null;
  root_cause: string | null;
}

export interface AlarmHandlingPerson {
  id: number;
  worker_code: string;
  name: string;
  team_code: string;
}

export function listAlarmHandlingPeople(
  id: number,
): Promise<AlarmHandlingPerson[]> {
  return apiFetch<AlarmHandlingPerson[]>(
    `/close-loop/alarms/${id}/handling-people`,
  );
}

export function updateAlarmHandling(
  id: number,
  payload: AlarmHandlingUpdate,
): Promise<AlarmEvent> {
  return apiFetch<AlarmEvent>(`/close-loop/alarms/${id}/handling`, {
    method: "PUT",
    body: payload,
  });
}

export interface AlarmChartSeries {
  name: string;
  unit: string;
  expected_interval_seconds: number;
  points: Array<{ timestamp: string; value: number }>;
}

export interface AlarmDetailChart {
  start: string;
  end: string;
  source_type: "kpi" | "equipment_sensor";
  series: AlarmChartSeries[];
  warn_low: number | null;
  warn_high: number | null;
  crit_low: number | null;
  crit_high: number | null;
}

export function getAlarmChart(id: number): Promise<AlarmDetailChart> {
  return apiFetch<AlarmDetailChart>(`/close-loop/alarms/${id}/chart`);
}

export function deleteAlarm(id: number): Promise<void> {
  return apiFetch<void>(`/close-loop/alarms/${id}`, { method: "DELETE" });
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

export interface InvestigationListItem {
  id: number;
  alarm_event_id: number;
  kpi_name: string;
  unit: string;
  severity: AlarmSeverity;
  kind: AlarmKind;
  value: number;
  threshold_value: number;
  triggered_at: string;
  alarm_status: AlarmStatus;
  status: "draft" | "submitted";
  submitted_at: string | null;
  updated_at: string | null;
  responsible_person: string;
  target_date: string | null;
  problem_description: string;
  corrective_action: string;
  plant_name: string | null;
  mu_name: string | null;
  hpt_name: string | null;
  machine_code: string | null;
  machine_name: string | null;
}

export function listInvestigations(status?: "draft" | "submitted"): Promise<InvestigationListItem[]> {
  const qs = status ? `?status=${status}` : "";
  return apiFetch<InvestigationListItem[]>(`/close-loop/investigations${qs}`);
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

export interface StartWhyWhyReportInput {
  /** Provide exactly one: link an existing report, or create one under a failure mode. */
  report_id?: number | null;
  failure_mode_id?: number | null;
  title?: string | null;
}

export function startWhyWhyReport(
  alarmId: number,
  body: StartWhyWhyReportInput,
): Promise<AlarmEvent> {
  return apiFetch<AlarmEvent>(`/close-loop/alarms/${alarmId}/why-why-report`, {
    method: "POST",
    body,
  });
}

export function unlinkWhyWhyReport(alarmId: number): Promise<AlarmEvent> {
  return apiFetch<AlarmEvent>(`/close-loop/alarms/${alarmId}/why-why-report`, {
    method: "DELETE",
  });
}

export interface AnalysisSeriesPoint {
  t: string;
  v: number;
}

export interface AnalysisCountermeasure {
  task_id: number;
  report_id: number;
  report_title: string;
  trigger_note: string | null;
  corrective_action: string | null;
  root_cause: string | null;
  countermeasure_type: string | null;
  countermeasure_level_no: number | null;
  responsible: string | null;
  verifier: string | null;
  due_date: string | null;
  completion_date: string | null;
  verification_status: string;
  is_completed: boolean;
  marker_at: string;
  marker_value: number | null;
  machine_labels: string[];
}

export interface KpiCountermeasureAnalysis {
  kpi: { id: number; name: string; unit: string; value_type: string };
  days: number;
  start: string;
  end: string;
  series: AnalysisSeriesPoint[];
  countermeasures: AnalysisCountermeasure[];
  thresholds: {
    warn_low: number | null;
    warn_high: number | null;
    crit_low: number | null;
    crit_high: number | null;
  } | null;
}

export function getKpiCountermeasureAnalysis(
  kpiId: number,
  days: number,
): Promise<KpiCountermeasureAnalysis> {
  return apiFetch<KpiCountermeasureAnalysis>(
    `/close-loop/analysis/kpi-countermeasures?kpi_id=${kpiId}&days=${days}`,
  );
}

