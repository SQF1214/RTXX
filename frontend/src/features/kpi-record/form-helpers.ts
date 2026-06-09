import { KpiCommonFields, KpiType, MONTH_KEYS, MonthKey, actualKey, goalKey } from "./constants";

/** Form state mirrors KpiCommonFields but all numerics are strings for input binding. */
export interface KpiFormState {
  name: string;
  kpi_type: KpiType;
  owner: string;
  unit: string;
  display_order: string;
  comments: string;

  prev_y2_actual: string;
  prev_y2_goal: string;
  prev_y1_actual: string;
  prev_y1_goal: string;

  ytd_actual: string;
  ytd_goal: string;

  monthly_actuals: Record<MonthKey, string>;
  monthly_goals: Record<MonthKey, string>;
}

export function emptyMonthly(): Record<MonthKey, string> {
  return MONTH_KEYS.reduce((acc, m) => ({ ...acc, [m]: "" }), {} as Record<MonthKey, string>);
}

export function emptyForm(): KpiFormState {
  return {
    name: "",
    kpi_type: "monthly",
    owner: "",
    unit: "",
    display_order: "0",
    comments: "",
    prev_y2_actual: "",
    prev_y2_goal: "",
    prev_y1_actual: "",
    prev_y1_goal: "",
    ytd_actual: "",
    ytd_goal: "",
    monthly_actuals: emptyMonthly(),
    monthly_goals: emptyMonthly(),
  };
}

export function recordToForm(rec: KpiCommonFields): KpiFormState {
  const ma = MONTH_KEYS.reduce((acc, m) => {
    const v = rec[actualKey(m)];
    return { ...acc, [m]: v !== null && v !== undefined ? String(v) : "" };
  }, {} as Record<MonthKey, string>);
  const mg = MONTH_KEYS.reduce((acc, m) => {
    const v = rec[goalKey(m)];
    return { ...acc, [m]: v !== null && v !== undefined ? String(v) : "" };
  }, {} as Record<MonthKey, string>);
  return {
    name: rec.name,
    kpi_type: rec.kpi_type,
    owner: rec.owner ?? "",
    unit: rec.unit ?? "",
    display_order: String(rec.display_order ?? 0),
    comments: rec.comments ?? "",
    prev_y2_actual: rec.prev_y2_actual !== null ? String(rec.prev_y2_actual) : "",
    prev_y2_goal: rec.prev_y2_goal !== null ? String(rec.prev_y2_goal) : "",
    prev_y1_actual: rec.prev_y1_actual !== null ? String(rec.prev_y1_actual) : "",
    prev_y1_goal: rec.prev_y1_goal !== null ? String(rec.prev_y1_goal) : "",
    ytd_actual: rec.ytd_actual !== null ? String(rec.ytd_actual) : "",
    ytd_goal: rec.ytd_goal !== null ? String(rec.ytd_goal) : "",
    monthly_actuals: ma,
    monthly_goals: mg,
  };
}

export function parseNumberInput(value: string): number | null {
  const trimmed = value.trim();
  if (trimmed === "") return null;
  const num = Number(trimmed);
  return Number.isFinite(num) ? num : null;
}

/** Build the partial payload from form state. Does NOT include scope (plant_id/mu_id/hpt_id) or category. */
export function formToCommonPayload(form: KpiFormState): Partial<KpiCommonFields> & { name: string } {
  const out: Partial<KpiCommonFields> & { name: string } = {
    name: form.name.trim(),
    kpi_type: form.kpi_type,
    owner: form.owner.trim() || null,
    unit: form.unit.trim() || null,
    display_order: Number(form.display_order) || 0,
    comments: form.comments.trim() || null,
    prev_y2_actual: parseNumberInput(form.prev_y2_actual),
    prev_y2_goal: parseNumberInput(form.prev_y2_goal),
    prev_y1_actual: parseNumberInput(form.prev_y1_actual),
    prev_y1_goal: parseNumberInput(form.prev_y1_goal),
    ytd_actual: parseNumberInput(form.ytd_actual),
    ytd_goal: parseNumberInput(form.ytd_goal),
  };
  for (const m of MONTH_KEYS) {
    out[actualKey(m)] = parseNumberInput(form.monthly_actuals[m]);
    out[goalKey(m)] = parseNumberInput(form.monthly_goals[m]);
  }
  return out;
}

export function formatCellNumber(value: number | null | undefined): string {
  if (value === null || value === undefined || !Number.isFinite(value)) return "—";
  const abs = Math.abs(value);
  if (abs !== 0 && (abs < 0.01 || abs >= 100000)) return value.toExponential(2);
  return Number(value.toFixed(2)).toString();
}
