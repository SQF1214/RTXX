import { apiFetch } from "@/lib/api";

export type DisplayMode = "today_summary" | "trend_chart";
export type ChartType = "line" | "bar";
export type YAxisMode = "auto" | "zero" | "tight";

export interface DashboardWidgetKpi {
  id: number;
  machine_id: number;
  name: string;
  unit: string;
  min_value: number;
  max_value: number;
  is_live: boolean;
}

export interface DashboardWidget {
  id: number;
  machine_id: number;
  kpi_definition_id: number;
  title: string | null;
  display_mode: DisplayMode;
  chart_type: ChartType;
  time_window_days: number;
  date_offset: number;
  y_axis_mode: YAxisMode;
  grid_row: number;
  grid_column: number;
  grid_row_span: number;
  grid_column_span: number;
  order_index: number;
  created_at: string;
  updated_at: string;
  kpi: DashboardWidgetKpi;
}

export interface WidgetDataSummary {
  latest: number;
  min: number;
  max: number;
  avg: number;
  count: number;
}

export interface WidgetDataSeriesPoint {
  timestamp: string;
  value: number;
}

export interface WidgetData {
  widget_id: number;
  range_start: string;
  range_end: string;
  total_points: number;
  summary: WidgetDataSummary | null;
  series: WidgetDataSeriesPoint[];
}

export interface WidgetCreate {
  kpi_definition_id: number;
  title?: string | null;
  display_mode: DisplayMode;
  chart_type: ChartType;
  time_window_days: number;
  date_offset?: number;
  y_axis_mode?: YAxisMode;
  grid_row: number;
  grid_column: number;
  grid_row_span: number;
  grid_column_span: number;
}

export interface WidgetUpdate {
  title?: string | null;
  display_mode?: DisplayMode;
  chart_type?: ChartType;
  time_window_days?: number;
  date_offset?: number;
  y_axis_mode?: YAxisMode;
  grid_row?: number;
  grid_column?: number;
  grid_row_span?: number;
  grid_column_span?: number;
}

export function listWidgets(machineId: number): Promise<DashboardWidget[]> {
  return apiFetch<DashboardWidget[]>(`/dashboard/machines/${machineId}/widgets`);
}

export function createWidget(machineId: number, payload: WidgetCreate): Promise<DashboardWidget> {
  return apiFetch<DashboardWidget>(`/dashboard/machines/${machineId}/widgets`, { method: "POST", body: payload });
}

export function updateWidget(widgetId: number, payload: WidgetUpdate): Promise<DashboardWidget> {
  return apiFetch<DashboardWidget>(`/dashboard/widgets/${widgetId}`, { method: "PUT", body: payload });
}

export function deleteWidget(widgetId: number): Promise<void> {
  return apiFetch<void>(`/dashboard/widgets/${widgetId}`, { method: "DELETE" });
}

export function reorderWidgets(machineId: number, widgetIds: number[]): Promise<DashboardWidget[]> {
  return apiFetch<DashboardWidget[]>(`/dashboard/machines/${machineId}/widgets/order`, {
    method: "PUT",
    body: { widget_ids: widgetIds },
  });
}

export function getWidgetData(widgetId: number, since: string, until: string, maxPoints = 48): Promise<WidgetData> {
  const params = new URLSearchParams({ since, until, max_points: String(maxPoints) });
  return apiFetch<WidgetData>(`/dashboard/widgets/${widgetId}/data?${params.toString()}`);
}

// ---- MIXING HPT OEE2 machine cards (real OEE2 Database data) ----

export interface Oee2TrendPoint {
  date: string;
  value: number;
}

export interface Oee2Metric {
  value: number | null;
  unit: string;
  status: "ok" | "warn" | "crit" | "none";
  warn_limit: number | null;
  crit_limit: number | null;
  higher_better: boolean | null;
  trend_delta: number | null;
  trend_dir: "up" | "down" | "flat";
  improving: boolean | null;
  trend_from: number | null;
  trend: Oee2TrendPoint[];
}

export interface Oee2MachineCardData {
  machine_id: number;
  machine_code: string;
  name: string | null;
  latest_date: string | null;
  open_alarms: number;
  ar: Oee2Metric | null;
  pr: Oee2Metric | null;
  qr: Oee2Metric | null;
  oee2: Oee2Metric | null;
  output: Oee2Metric | null;
  bd: Oee2Metric | null;
  minor_stop: Oee2Metric | null;
  oee2_status: "ok" | "warn" | "crit" | "none";
}

export interface Oee2HptCards {
  hpt_id: number;
  days: number;
  machines: Oee2MachineCardData[];
}

export function getHptOee2MachineCards(hptId: number, days = 7): Promise<Oee2HptCards> {
  return apiFetch<Oee2HptCards>(`/dashboard/hpt/${hptId}/oee2-machines?days=${days}`);
}

export interface Oee2NamedMetric {
  name: string;
  metric: Oee2Metric;
}

export interface Oee2HptSummary {
  hpt_id: number;
  days: number;
  latest_date: string | null;
  open_alarms: number;
  machine_open_alarms: number;
  oee2: Oee2Metric | null;
  ar: Oee2Metric | null;
  pr: Oee2Metric | null;
  qr: Oee2Metric | null;
  oee2_status: "ok" | "warn" | "crit" | "none";
  others: Oee2NamedMetric[];
}

export function getHptOee2Summary(hptId: number, days = 7): Promise<Oee2HptSummary> {
  return apiFetch<Oee2HptSummary>(`/dashboard/hpt/${hptId}/oee2-summary?days=${days}`);
}

export interface KpiHighlight {
  key: string;
  name: string;
  unit: string;
  today: number | null;
  today_status: "ok" | "warn" | "crit" | "none";
  avg_7d: number | null;
  trend_7d: "improving" | "worsening" | "flat";
  trend_7d_slope: number | null;
  trend_30d: "improving" | "worsening" | "flat";
  trend_30d_slope: number | null;
  higher_better: boolean;
}

export interface HptKpiHighlights {
  hpt_id: number;
  days_avg: number;
  days_trend_short: number;
  days_trend_long: number;
  flat_eps: number;
  latest_date: string | null;
  open_alarms: number;
  highlights: KpiHighlight[];
}

export function getHptKpiHighlights(hptId: number): Promise<HptKpiHighlights> {
  return apiFetch<HptKpiHighlights>(`/dashboard/hpt/${hptId}/kpi-highlights`);
}

export interface Oee2BarPoint {
  label: string;
  value: number | null;
  status?: string | null;
}

export interface Oee2ProductionV2Series {
  kind: string;
  label: string;
  unit: string;
  ytd_avg: number | null;
  months: Oee2BarPoint[];
  weeks: Oee2BarPoint[];
  last5: Oee2BarPoint[];
}

export interface Oee2ProductionV2 {
  hpt_id: number;
  year: number;
  metrics: Oee2ProductionV2Series[];
}

export function getHptOee2ProductionV2(hptId: number): Promise<Oee2ProductionV2> {
  return apiFetch<Oee2ProductionV2>(`/dashboard/hpt/${hptId}/oee2-production-v2`);
}
