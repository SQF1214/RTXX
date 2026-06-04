import { apiFetch } from "@/lib/api";

export type KpiPattern = "random_walk" | "pure_random";

export interface KpiDefinition {
  id: number;
  machine_id: number;
  name: string;
  unit: string;
  min_value: number;
  max_value: number;
  history_start: string;
  history_end: string;
  frequency_seconds: number;
  pattern: KpiPattern;
  is_live: boolean;
  data_point_count: number;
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
  machine_id: number;
  name: string;
  unit: string;
  min_value: number;
  max_value: number;
  history_start: string;
  history_end: string;
  frequency_seconds: number;
  pattern: KpiPattern;
}

export interface KpiDefinitionUpdate {
  name?: string;
  unit?: string;
  min_value?: number;
  max_value?: number;
  history_start?: string;
  history_end?: string;
  frequency_seconds?: number;
  pattern?: KpiPattern;
}

export function listKpis(machine_id?: number): Promise<KpiDefinition[]> {
  const params = new URLSearchParams();
  if (machine_id !== undefined) params.set("machine_id", String(machine_id));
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
