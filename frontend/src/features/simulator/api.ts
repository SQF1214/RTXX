import { apiFetch } from "@/lib/api";

export type KpiPattern = "random_walk" | "pure_random";
export type KpiOwnerKind = "plant" | "mu" | "hpt" | "machine";
export type KpiValueType = "decimal" | "integer";
export type KpiZeroHandling = "include_zero" | "exclude_zero";
export type KpiSourceType = "automatic" | "manual" | "computed";
export type KpiManualFrequency = "shift" | "daily" | "weekly" | "monthly";
export type AlarmAction = "ack_close" | "investigation" | "why_why";

export interface AlarmPolicy {
  red_action: AlarmAction;
  yellow_action: AlarmAction;
  red_escalation_action: AlarmAction | null;
  red_escalation_window: number | null;
  red_escalation_count: number | null;
  yellow_escalation_action: AlarmAction | null;
  yellow_escalation_window: number | null;
  yellow_escalation_count: number | null;
}

export interface KpiDefinition {
  id: number;
  owner_kind: KpiOwnerKind;
  plant_id: number | null;
  manufacturing_unit_id: number | null;
  hpt_id: number | null;
  machine_id: number | null;
  data_business_area_id: number | null;
  name: string;
  unit: string;
  min_value: number;
  max_value: number;
  value_type: KpiValueType;
  zero_handling: KpiZeroHandling;
  higher_better: boolean;
  history_start: string;
  history_end: string;
  frequency_seconds: number;
  pattern: KpiPattern;
  source_type: KpiSourceType;
  is_simulated: boolean;
  data_hub_topic: string | null;
  manual_frequency: KpiManualFrequency | null;
  is_live: boolean;
  computation_kind?: "input" | "rollup" | "temporal" | "formula";
  metric_id?: number | null;
  agg_method?: string | null;
  temporal_period?: string | null;
  source_ids?: number[];
  latest_is_complete?: boolean;
  data_point_count: number;
  latest_value: number | null;
  latest_timestamp: string | null;
  created_at: string;
  updated_at: string;
}

export interface KpiDataPoint {
  id: number;
  kpi_definition_id: number;
  timestamp: string;
  value: number;
}

export interface KpiDataResponse {
  kpi_id: number;
  total: number;
  items: KpiDataPoint[];
}

export interface KpiThresholdInput {
  warn_low?: number | null;
  warn_high?: number | null;
  crit_low?: number | null;
  crit_high?: number | null;
  is_enabled: boolean;
}

export interface KpiDefinitionCreate {
  owner_kind: KpiOwnerKind;
  owner_id: number;
  data_business_area_id?: number | null;
  name: string;
  unit: string;
  min_value: number;
  max_value: number;
  value_type: KpiValueType;
  zero_handling?: KpiZeroHandling;
  higher_better?: boolean;
  history_start: string;
  history_end: string;
  frequency_seconds: number;
  pattern: KpiPattern;
  source_type: KpiSourceType;
  is_simulated: boolean;
  data_hub_topic?: string | null;
  manual_frequency?: KpiManualFrequency | null;
  threshold?: KpiThresholdInput | null;
}

export interface KpiDefinitionUpdate {
  name?: string;
  unit?: string;
  data_business_area_id?: number | null;
  min_value?: number;
  max_value?: number;
  value_type?: KpiValueType;
  zero_handling?: KpiZeroHandling;
  higher_better?: boolean;
  history_start?: string;
  history_end?: string;
  frequency_seconds?: number;
  pattern?: KpiPattern;
  source_type?: KpiSourceType;
  is_simulated?: boolean;
  data_hub_topic?: string | null;
  manual_frequency?: KpiManualFrequency | null;
}

export interface KpiListFilters {
  machine_id?: number;
  owner_kind?: KpiOwnerKind;
  owner_id?: number;
}

export function listKpis(filters: KpiListFilters = {}): Promise<KpiDefinition[]> {
  const params = new URLSearchParams();
  if (filters.machine_id !== undefined) params.set("machine_id", String(filters.machine_id));
  if (filters.owner_kind !== undefined) params.set("owner_kind", filters.owner_kind);
  if (filters.owner_id !== undefined) params.set("owner_id", String(filters.owner_id));
  const qs = params.toString();
  return apiFetch<KpiDefinition[]>(`/simulator/kpis${qs ? `?${qs}` : ""}`);
}

export function createKpi(payload: KpiDefinitionCreate): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>("/simulator/kpis", { method: "POST", body: payload });
}

export function getKpi(id: number): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>(`/simulator/kpis/${id}`);
}

export function updateKpi(id: number, payload: KpiDefinitionUpdate): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>(`/simulator/kpis/${id}`, { method: "PUT", body: payload });
}

export function deleteKpi(id: number): Promise<void> {
  return apiFetch<void>(`/simulator/kpis/${id}`, { method: "DELETE" });
}

export type DerivedKind = "rollup" | "temporal";
export type TemporalPeriod = "mtd" | "ytd" | "monthly" | "weekly";

export interface SubtreeCandidate {
  id: number;
  name: string;
  owner_kind: KpiOwnerKind;
  owner_label: string;
  computation_kind: string;
}

export interface DerivedKpiCreate {
  owner_kind: KpiOwnerKind;
  owner_id: number;
  name?: string;
  unit?: string;
  value_type?: KpiValueType;
  zero_handling?: KpiZeroHandling;
  higher_better?: boolean;
  computation_kind: DerivedKind;
  agg_method: string; // rollup: sum|avg|min|max ; temporal: sum|avg|last
  temporal_period?: TemporalPeriod | null;
  source_ids: number[];
}

export function listSubtreeCandidates(owner_kind: KpiOwnerKind, owner_id: number): Promise<SubtreeCandidate[]> {
  const params = new URLSearchParams({ owner_kind, owner_id: String(owner_id) });
  return apiFetch<SubtreeCandidate[]>(`/simulator/kpis/subtree-candidates?${params.toString()}`);
}

export function createDerivedKpi(payload: DerivedKpiCreate): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>("/simulator/kpis/derived", { method: "POST", body: payload });
}

export interface DerivedKpiUpdate {
  name?: string;
  unit?: string;
  value_type?: KpiValueType;
  zero_handling?: KpiZeroHandling;
  higher_better?: boolean;
  agg_method: string;
  temporal_period?: TemporalPeriod | null;
  source_ids: number[];
}

export function updateDerivedKpi(id: number, payload: DerivedKpiUpdate): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>(`/simulator/kpis/${id}/derived`, { method: "PUT", body: payload });
}

export function generateKpiHistory(id: number): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>(`/simulator/kpis/${id}/generate`, { method: "POST" });
}

export function startLive(id: number): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>(`/simulator/kpis/${id}/live/start`, { method: "POST" });
}

export function stopLive(id: number): Promise<KpiDefinition> {
  return apiFetch<KpiDefinition>(`/simulator/kpis/${id}/live/stop`, { method: "POST" });
}

export function getKpiData(id: number, limit = 50): Promise<KpiDataResponse> {
  return apiFetch<KpiDataResponse>(`/simulator/kpis/${id}/data?limit=${limit}`);
}

export interface DataBusinessArea {
  id: number;
  name: string;
  is_active: boolean;
  display_order: number;
  created_at: string;
  updated_at: string;
}

export interface DataBusinessAreaCreate {
  name: string;
  is_active?: boolean;
  display_order?: number;
}

export interface DataBusinessAreaUpdate {
  name?: string;
  is_active?: boolean;
  display_order?: number;
}

export function listBusinessAreas(includeInactive = true): Promise<DataBusinessArea[]> {
  return apiFetch<DataBusinessArea[]>(`/simulator/business-areas?include_inactive=${includeInactive}`);
}

export function createBusinessArea(payload: DataBusinessAreaCreate): Promise<DataBusinessArea> {
  return apiFetch<DataBusinessArea>("/simulator/business-areas", { method: "POST", body: payload });
}

export function updateBusinessArea(id: number, payload: DataBusinessAreaUpdate): Promise<DataBusinessArea> {
  return apiFetch<DataBusinessArea>(`/simulator/business-areas/${id}`, { method: "PUT", body: payload });
}

export function deleteBusinessArea(id: number): Promise<void> {
  return apiFetch<void>(`/simulator/business-areas/${id}`, { method: "DELETE" });
}

export interface EvalConfig {
  window_days: number;
  deadband_pct: number;
}

export function getEvalConfig(): Promise<EvalConfig> {
  return apiFetch<EvalConfig>("/simulator/eval-config");
}

export function updateEvalConfig(payload: Partial<EvalConfig>): Promise<EvalConfig> {
  return apiFetch<EvalConfig>("/simulator/eval-config", { method: "PUT", body: payload });
}

export interface KpiAlarmThreshold {
  id: number;
  kpi_definition_id: number;
  warn_low: number | null;
  warn_high: number | null;
  crit_low: number | null;
  crit_high: number | null;
  is_enabled: boolean;
  red_action: AlarmAction;
  yellow_action: AlarmAction;
  red_escalation_action: AlarmAction | null;
  red_escalation_window: number | null;
  red_escalation_count: number | null;
  yellow_escalation_action: AlarmAction | null;
  yellow_escalation_window: number | null;
  yellow_escalation_count: number | null;
  created_at: string;
  updated_at: string;
}

export interface KpiAlarmThresholdRow {
  kpi_id: number;
  kpi_name: string;
  unit: string;
  min_value: number;
  max_value: number;
  threshold: KpiAlarmThreshold | null;
}

export interface KpiAlarmThresholdUpdate {
  warn_low: number | null;
  warn_high: number | null;
  crit_low: number | null;
  crit_high: number | null;
  is_enabled: boolean;
  red_action?: AlarmAction;
  yellow_action?: AlarmAction;
  red_escalation_action?: AlarmAction | null;
  red_escalation_window?: number | null;
  red_escalation_count?: number | null;
  yellow_escalation_action?: AlarmAction | null;
  yellow_escalation_window?: number | null;
  yellow_escalation_count?: number | null;
}

export interface KpiManualThresholdUpdate {
  warn_low: number | null;
  warn_high: number | null;
  crit_low: number | null;
  crit_high: number | null;
  is_enabled: boolean;
  red_action?: AlarmAction;
  yellow_action?: AlarmAction;
  red_escalation_action?: AlarmAction | null;
  red_escalation_window?: number | null;
  red_escalation_count?: number | null;
  yellow_escalation_action?: AlarmAction | null;
  yellow_escalation_window?: number | null;
  yellow_escalation_count?: number | null;
}

export interface KpiReplicateResult {
  child_kind: KpiOwnerKind;
  created: number;
  created_kpi_ids: number[];
}

export function listAlarmThresholds(): Promise<KpiAlarmThresholdRow[]> {
  return apiFetch<KpiAlarmThresholdRow[]>("/simulator/alarm-thresholds");
}

export function upsertAlarmThreshold(kpiId: number, payload: KpiAlarmThresholdUpdate): Promise<KpiAlarmThreshold> {
  return apiFetch<KpiAlarmThreshold>(`/simulator/kpis/${kpiId}/alarm-threshold`, { method: "PUT", body: payload });
}

export function upsertManualThreshold(kpiId: number, payload: KpiManualThresholdUpdate): Promise<KpiAlarmThreshold> {
  return apiFetch<KpiAlarmThreshold>(`/simulator/kpis/${kpiId}/manual-threshold`, { method: "PUT", body: payload });
}

export function deleteAlarmThreshold(kpiId: number): Promise<void> {
  return apiFetch<void>(`/simulator/kpis/${kpiId}/alarm-threshold`, { method: "DELETE" });
}

export interface AlarmEvaluationResult {
  evaluated: number;
  triggered: number;
  warning: number;
  critical: number;
}

export function evaluateAlarms(kpiIds?: number[]): Promise<AlarmEvaluationResult> {
  const qs =
    kpiIds && kpiIds.length > 0
      ? `?${kpiIds.map((id) => `kpi_id=${id}`).join("&")}`
      : "";
  return apiFetch<AlarmEvaluationResult>(`/simulator/alarms/evaluate${qs}`, { method: "POST" });
}

export function massCreateToChildren(payload: KpiDefinitionCreate): Promise<KpiReplicateResult> {
  return apiFetch<KpiReplicateResult>("/simulator/kpis/mass-create-to-children", { method: "POST", body: payload });
}
