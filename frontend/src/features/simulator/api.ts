import { apiFetch } from "@/lib/api";

export type KpiPattern = "random_walk" | "pure_random";
export type KpiOwnerKind = "plant" | "mu" | "hpt" | "machine";
export type KpiValueType = "decimal" | "integer";
export type KpiSourceType = "automatic" | "manual";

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
  history_start: string;
  history_end: string;
  frequency_seconds: number;
  pattern: KpiPattern;
  source_type: KpiSourceType;
  is_simulated: boolean;
  data_hub_topic: string | null;
  is_live: boolean;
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

export interface KpiDefinitionCreate {
  owner_kind: KpiOwnerKind;
  owner_id: number;
  data_business_area_id?: number | null;
  name: string;
  unit: string;
  min_value: number;
  max_value: number;
  value_type: KpiValueType;
  history_start: string;
  history_end: string;
  frequency_seconds: number;
  pattern: KpiPattern;
  source_type: KpiSourceType;
  is_simulated: boolean;
  data_hub_topic?: string | null;
}

export interface KpiDefinitionUpdate {
  name?: string;
  unit?: string;
  data_business_area_id?: number | null;
  min_value?: number;
  max_value?: number;
  value_type?: KpiValueType;
  history_start?: string;
  history_end?: string;
  frequency_seconds?: number;
  pattern?: KpiPattern;
  source_type?: KpiSourceType;
  is_simulated?: boolean;
  data_hub_topic?: string | null;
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

export interface KpiAlarmThreshold {
  id: number;
  kpi_definition_id: number;
  low_value: number | null;
  high_value: number | null;
  is_enabled: boolean;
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
  low_value: number | null;
  high_value: number | null;
  is_enabled: boolean;
}

export function listAlarmThresholds(): Promise<KpiAlarmThresholdRow[]> {
  return apiFetch<KpiAlarmThresholdRow[]>("/simulator/alarm-thresholds");
}

export function upsertAlarmThreshold(kpiId: number, payload: KpiAlarmThresholdUpdate): Promise<KpiAlarmThreshold> {
  return apiFetch<KpiAlarmThreshold>(`/simulator/kpis/${kpiId}/alarm-threshold`, { method: "PUT", body: payload });
}

export function deleteAlarmThreshold(kpiId: number): Promise<void> {
  return apiFetch<void>(`/simulator/kpis/${kpiId}/alarm-threshold`, { method: "DELETE" });
}
