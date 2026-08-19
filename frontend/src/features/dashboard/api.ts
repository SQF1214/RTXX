import { apiFetch } from "@/lib/api";

export type DisplayMode = "today_summary" | "last_value" | "trend_chart" | "period_bars";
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

export interface FunctionLocationSensorStatus {
  id: number;
  sensor_id: string;
  name: string;
  unit: string | null;
  latest_value: number | null;
  latest_timestamp: string | null;
  alarm_count: number;
  alarm_severity: "warning" | "critical" | null;
  alarm_workflow_status: "open" | "acknowledged" | "to_be_closed" | null;
  alarms: Array<{
    id: number;
    rule_name: string;
    severity: "warning" | "critical";
    workflow_status: "open" | "acknowledged" | "to_be_closed";
    kind: "low" | "high";
    value: number;
    threshold_value: number;
    triggered_at: string;
  }>;
}

export interface FunctionLocationEquipmentStatus {
  id: number;
  name: string;
  sensor_count: number;
  alarm_count: number;
  critical_count: number;
  warning_count: number;
  open_count: number;
  in_progress_count: number;
  to_be_closed_count: number;
  alarming_sensor_names: string[];
  sensors: FunctionLocationSensorStatus[];
}

export interface FunctionLocationStatus {
  id: number;
  name: string;
  display_order: number;
  equipments: FunctionLocationEquipmentStatus[];
}

export interface MachineFunctionLocationDashboard {
  machine_id: number;
  machine_code: string;
  function_locations: FunctionLocationStatus[];
}

export interface MachineAlarmSummary {
  machine_id: number;
  critical_count: number;
  warning_count: number;
  open_count: number;
  in_progress_count: number;
  to_be_closed_count: number;
  function_locations: Array<{
    function_location_id: number;
    critical_count: number;
    warning_count: number;
    open_count: number;
    in_progress_count: number;
    to_be_closed_count: number;
    red_equipment_count: number;
    yellow_equipment_count: number;
  }>;
}

export function getMachineAlarmSummaries(): Promise<MachineAlarmSummary[]> {
  return apiFetch<MachineAlarmSummary[]>("/dashboard/machines/alarm-summaries");
}

export function getMachineFunctionLocationDashboard(
  machineId: number,
): Promise<MachineFunctionLocationDashboard> {
  return apiFetch<MachineFunctionLocationDashboard>(
    `/dashboard/machines/${machineId}/function-locations`,
  );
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

export interface WidgetPeriodBars {
  widget_id: number;
  kpi_definition_id: number;
  kpi_name: string;
  year: number;
  unit: string;
  ytd_avg: number | null;
  months: Oee2BarPoint[];
  weeks: Oee2BarPoint[];
  last5: Oee2BarPoint[];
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

export function getWidgetPeriodBars(widgetId: number): Promise<WidgetPeriodBars> {
  return apiFetch<WidgetPeriodBars>(`/dashboard/widgets/${widgetId}/period-bars`);
}

export interface Oee2BarPoint {
  label: string;
  value: number | null;
  status?: string | null;
}
