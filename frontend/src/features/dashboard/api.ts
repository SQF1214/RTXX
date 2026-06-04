import { apiFetch } from "@/lib/api";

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
  display_mode: "today_summary" | "trend_chart";
  chart_type: "line" | "bar";
  time_window_days: number;
  column_span: 1 | 2;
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
  display_mode: "today_summary" | "trend_chart";
  chart_type: "line" | "bar";
  time_window_days: number;
  column_span: 1 | 2;
}

export interface WidgetUpdate {
  title?: string | null;
  display_mode?: "today_summary" | "trend_chart";
  chart_type?: "line" | "bar";
  time_window_days?: number;
  column_span?: 1 | 2;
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
