import { apiFetch } from "@/lib/api";
import type { KpiOwnerKind } from "@/features/simulator/api";

/**
 * Catalog shape of a form shown in the Form Center list. The flexible
 * custom-form builder (fields bound to manual data points, grid layout, entry,
 * cross-owner copy) has been removed; category-based forms will populate this
 * list separately. It is currently empty.
 */
export interface ManualForm {
  id: number;
  name: string;
  description: string | null;
  category_id: number | null;
  category_name: string | null;
  category_color: string | null;
  owner_kind: KpiOwnerKind | null;
  owner_id: number | null;
  owner_scope_label: string | null;
  is_active: boolean;
}

export interface FormCategory {
  id: number;
  name: string;
  color: string | null;
  display_order: number;
  form_count: number;
}

export interface FormCategoryCreate {
  name: string;
  color?: string | null;
  display_order?: number;
}

export interface FormCategoryUpdate {
  name?: string;
  color?: string | null;
  display_order?: number;
}

// ---- Categories ----

export function listFormCategories(): Promise<FormCategory[]> {
  return apiFetch<FormCategory[]>("/manual-forms/categories");
}

export function createFormCategory(payload: FormCategoryCreate): Promise<FormCategory> {
  return apiFetch<FormCategory>("/manual-forms/categories", { method: "POST", body: payload });
}

export function updateFormCategory(id: number, payload: FormCategoryUpdate): Promise<FormCategory> {
  return apiFetch<FormCategory>(`/manual-forms/categories/${id}`, { method: "PATCH", body: payload });
}

export function deleteFormCategory(id: number): Promise<void> {
  return apiFetch<void>(`/manual-forms/categories/${id}`, { method: "DELETE" });
}

// ---- Built-in form entry grids (scoped to Data Connection manual data points by name) ----

export type ValueType = "decimal" | "integer";

/** Enabled alarm limits for a grid row, used to tint entry cells by band. */
export interface RowThreshold {
  warn_low: number | null;
  warn_high: number | null;
  crit_low: number | null;
  crit_high: number | null;
}

export interface FormInputRow {
  kpi_definition_id: number;
  node_kind: string;
  node_label: string;
  values: Record<number, number>;
  threshold?: RowThreshold | null;
}

export interface FormInputGrid {
  name: string;
  unit: string;
  value_type: ValueType;
  base_level: string;
  year: number;
  month: number;
  days_in_month: number;
  rows: FormInputRow[];
}

export interface FormEntryItem {
  kpi_definition_id: number;
  day: number;
  value: number | null;
}

export function getFormInputGrid(name: string, year: number, month: number): Promise<FormInputGrid> {
  const params = new URLSearchParams({ name, year: String(year), month: String(month) });
  return apiFetch<FormInputGrid>(`/manual-forms/input-grid?${params.toString()}`);
}

export function submitFormInputEntries(
  year: number,
  month: number,
  items: FormEntryItem[]
): Promise<{ written: number; deleted: number }> {
  return apiFetch<{ written: number; deleted: number }>(`/manual-forms/input-entries`, {
    method: "POST",
    body: { year, month, items },
  });
}

export interface FormWeeklyCol {
  week_start: string; // ISO date (Monday)
  iso_week: number;
  label: string;
  month_label: string;
  is_current: boolean;
}

export interface FormWeeklyRow {
  kpi_definition_id: number;
  node_kind: string;
  node_label: string;
  values: Record<string, number>; // week_start ISO -> value
  threshold?: RowThreshold | null;
}

export interface FormWeeklyGrid {
  name: string;
  unit: string;
  value_type: ValueType;
  base_level: string;
  weeks: FormWeeklyCol[];
  rows: FormWeeklyRow[];
}

export interface FormWeeklyEntryItem {
  kpi_definition_id: number;
  week_start: string;
  value: number | null;
}

export function getFormWeeklyGrid(name: string, count = 13): Promise<FormWeeklyGrid> {
  const params = new URLSearchParams({ name, count: String(count) });
  return apiFetch<FormWeeklyGrid>(`/manual-forms/weekly-grid?${params.toString()}`);
}

export function submitFormWeeklyEntries(
  items: FormWeeklyEntryItem[]
): Promise<{ written: number; deleted: number }> {
  return apiFetch<{ written: number; deleted: number }>(`/manual-forms/weekly-entries`, {
    method: "POST",
    body: { items },
  });
}

// ---- Business-area daily grid (many differently-named KPIs, one row each) ----

export interface FormAreaRow {
  kpi_definition_id: number;
  name: string;
  unit: string;
  node_kind: string;
  node_label: string;
  values: Record<number, number>;
  threshold?: RowThreshold | null;
}

export interface FormAreaGrid {
  area_id: number;
  area_name: string;
  year: number;
  month: number;
  days_in_month: number;
  rows: FormAreaRow[];
}

export function getFormAreaGrid(
  areaId: number,
  year: number,
  month: number,
  ownerKind?: string,
): Promise<FormAreaGrid> {
  const params = new URLSearchParams({ area_id: String(areaId), year: String(year), month: String(month) });
  if (ownerKind) params.set("owner_kind", ownerKind);
  return apiFetch<FormAreaGrid>(`/manual-forms/area-grid?${params.toString()}`);
}

