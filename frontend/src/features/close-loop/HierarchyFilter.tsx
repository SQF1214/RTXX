import { useMemo } from "react";

/** Common hierarchy/location fields carried by alarm & investigation rows. */
export interface HierarchyFields {
  plant_name: string | null;
  mu_name: string | null;
  hpt_name: string | null;
  machine_code: string | null;
  machine_name: string | null;
  kpi_name: string;
}

export interface HierarchySelection {
  plant: string;
  mu: string;
  hpt: string;
  machine: string;
  kpi: string;
}

/** Plant pre-selected by default per business requirement. */
export const DEFAULT_PLANT = "Pulandian";

export const DEFAULT_HIERARCHY: HierarchySelection = {
  plant: DEFAULT_PLANT,
  mu: "",
  hpt: "",
  machine: "",
  kpi: "",
};

function machineLabel(r: HierarchyFields): string {
  return r.machine_name ?? r.machine_code ?? "";
}

function uniqueSorted(values: (string | null | undefined)[]): string[] {
  const set = new Set<string>();
  for (const v of values) {
    if (v) set.add(v);
  }
  return Array.from(set).sort((a, b) => a.localeCompare(b));
}

/** Narrow a list of rows to the current hierarchy selection. Empty = "all". */
export function applyHierarchyFilter<T extends HierarchyFields>(
  rows: T[],
  sel: HierarchySelection,
): T[] {
  return rows.filter((r) => {
    if (sel.plant && (r.plant_name ?? "") !== sel.plant) return false;
    if (sel.mu && (r.mu_name ?? "") !== sel.mu) return false;
    if (sel.hpt && (r.hpt_name ?? "") !== sel.hpt) return false;
    if (sel.machine && machineLabel(r) !== sel.machine) return false;
    if (sel.kpi && r.kpi_name !== sel.kpi) return false;
    return true;
  });
}

function FilterSelect({
  label,
  value,
  options,
  allLabel,
  onChange,
}: {
  label: string;
  value: string;
  options: string[];
  allLabel: string;
  onChange: (value: string) => void;
}) {
  return (
    <label className="flex items-center gap-1 text-xs text-muted-foreground">
      <span className="font-medium">{label}</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="h-8 rounded-md border border-input bg-background px-2 text-xs text-slate-700 outline-none focus:ring-2 focus:ring-ring"
      >
        <option value="">{allLabel}</option>
        {options.map((o) => (
          <option key={o} value={o}>
            {o}
          </option>
        ))}
      </select>
    </label>
  );
}

/**
 * Cascading Plant → MU → HPT → Machine → KPI filter driven entirely by the rows
 * already loaded. Selecting a level narrows the options of every level below it
 * and resets the downstream selections.
 */
export function HierarchyFilter<T extends HierarchyFields>({
  rows,
  value,
  onChange,
  leafLabel = "KPI",
  allLeafLabel = "All KPIs",
}: {
  rows: T[];
  value: HierarchySelection;
  onChange: (next: HierarchySelection) => void;
  leafLabel?: string;
  allLeafLabel?: string;
}) {
  const plants = useMemo(() => uniqueSorted(rows.map((r) => r.plant_name)), [rows]);

  const mus = useMemo(
    () =>
      uniqueSorted(
        rows.filter((r) => !value.plant || r.plant_name === value.plant).map((r) => r.mu_name),
      ),
    [rows, value.plant],
  );

  const hpts = useMemo(
    () =>
      uniqueSorted(
        rows
          .filter(
            (r) =>
              (!value.plant || r.plant_name === value.plant) &&
              (!value.mu || r.mu_name === value.mu),
          )
          .map((r) => r.hpt_name),
      ),
    [rows, value.plant, value.mu],
  );

  const machines = useMemo(
    () =>
      uniqueSorted(
        rows
          .filter(
            (r) =>
              (!value.plant || r.plant_name === value.plant) &&
              (!value.mu || r.mu_name === value.mu) &&
              (!value.hpt || r.hpt_name === value.hpt),
          )
          .map((r) => machineLabel(r)),
      ),
    [rows, value.plant, value.mu, value.hpt],
  );

  const kpis = useMemo(
    () =>
      uniqueSorted(
        rows
          .filter(
            (r) =>
              (!value.plant || r.plant_name === value.plant) &&
              (!value.mu || r.mu_name === value.mu) &&
              (!value.hpt || r.hpt_name === value.hpt) &&
              (!value.machine || machineLabel(r) === value.machine),
          )
          .map((r) => r.kpi_name),
      ),
    [rows, value.plant, value.mu, value.hpt, value.machine],
  );

  const anySelected = value.plant || value.mu || value.hpt || value.machine || value.kpi;

  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-2">
      <FilterSelect
        label="Plant"
        value={value.plant}
        options={plants}
        allLabel="All plants"
        onChange={(v) => onChange({ plant: v, mu: "", hpt: "", machine: "", kpi: "" })}
      />
      <FilterSelect
        label="MU"
        value={value.mu}
        options={mus}
        allLabel="All MUs"
        onChange={(v) => onChange({ ...value, mu: v, hpt: "", machine: "", kpi: "" })}
      />
      <FilterSelect
        label="HPT"
        value={value.hpt}
        options={hpts}
        allLabel="All HPTs"
        onChange={(v) => onChange({ ...value, hpt: v, machine: "", kpi: "" })}
      />
      <FilterSelect
        label="Machine"
        value={value.machine}
        options={machines}
        allLabel="All machines"
        onChange={(v) => onChange({ ...value, machine: v, kpi: "" })}
      />
      <FilterSelect
        label={leafLabel}
        value={value.kpi}
        options={kpis}
        allLabel={allLeafLabel}
        onChange={(v) => onChange({ ...value, kpi: v })}
      />
      {anySelected ? (
        <button
          type="button"
          onClick={() => onChange({ plant: "", mu: "", hpt: "", machine: "", kpi: "" })}
          className="text-xs font-medium text-slate-500 underline-offset-2 hover:text-slate-700 hover:underline"
        >
          Clear
        </button>
      ) : null}
    </div>
  );
}
