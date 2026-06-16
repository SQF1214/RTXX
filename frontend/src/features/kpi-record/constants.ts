export const MONTH_KEYS = [
  "jan", "feb", "mar", "apr", "may", "jun",
  "jul", "aug", "sep", "oct", "nov", "dec",
] as const;

export type MonthKey = (typeof MONTH_KEYS)[number];

export const MONTH_LABELS: Record<MonthKey, string> = {
  jan: "Jan", feb: "Feb", mar: "Mar", apr: "Apr", may: "May", jun: "Jun",
  jul: "Jul", aug: "Aug", sep: "Sep", oct: "Oct", nov: "Nov", dec: "Dec",
};

export const MONTH_INDEX: Record<MonthKey, number> = {
  jan: 1, feb: 2, mar: 3, apr: 4, may: 5, jun: 6,
  jul: 7, aug: 8, sep: 9, oct: 10, nov: 11, dec: 12,
};

export type KpiType = "daily" | "weekly" | "monthly";

export const KPI_TYPE_OPTIONS: { value: KpiType; label: string }[] = [
  { value: "daily", label: "Daily" },
  { value: "weekly", label: "Weekly" },
  { value: "monthly", label: "Monthly" },
];

// Categories — Plant / MU / HPT share the same five DOR groups.
export type MuHptKpiCategory = "safety" | "quality" | "delivery" | "cost_waste" | "people";
export type PlantKpiCategory = MuHptKpiCategory;

export const PLANT_CATEGORY_OPTIONS: { value: PlantKpiCategory; label: string }[] = [
  { value: "safety", label: "Safety" },
  { value: "quality", label: "Quality" },
  { value: "delivery", label: "Delivery" },
  { value: "cost_waste", label: "Cost / Waste" },
  { value: "people", label: "People" },
];

export const MU_HPT_CATEGORY_OPTIONS: { value: MuHptKpiCategory; label: string }[] = [
  { value: "safety", label: "Safety" },
  { value: "quality", label: "Quality" },
  { value: "delivery", label: "Delivery" },
  { value: "cost_waste", label: "Cost / Waste" },
  { value: "people", label: "People" },
];

export interface KpiCommonFields {
  year: number;
  name: string;
  kpi_type: KpiType;
  owner: string | null;
  unit: string | null;

  prev_y2_actual: number | null;
  prev_y2_goal: number | null;
  prev_y1_actual: number | null;
  prev_y1_goal: number | null;

  ytd_actual: number | null;
  ytd_goal: number | null;

  jan_actual: number | null; feb_actual: number | null; mar_actual: number | null;
  apr_actual: number | null; may_actual: number | null; jun_actual: number | null;
  jul_actual: number | null; aug_actual: number | null; sep_actual: number | null;
  oct_actual: number | null; nov_actual: number | null; dec_actual: number | null;

  jan_goal: number | null; feb_goal: number | null; mar_goal: number | null;
  apr_goal: number | null; may_goal: number | null; jun_goal: number | null;
  jul_goal: number | null; aug_goal: number | null; sep_goal: number | null;
  oct_goal: number | null; nov_goal: number | null; dec_goal: number | null;

  comments: string | null;
  display_order: number;
}

export type KpiActualKey = `${MonthKey}_actual`;
export type KpiGoalKey = `${MonthKey}_goal`;

export function actualKey(m: MonthKey): KpiActualKey { return `${m}_actual` as KpiActualKey; }
export function goalKey(m: MonthKey): KpiGoalKey { return `${m}_goal` as KpiGoalKey; }
