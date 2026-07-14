/**
 * Built-in, code-defined forms shown in the Form Center. Each is grouped under a
 * Form Center category (matched by name) and opens a dedicated route. These are
 * the category-based forms that replace the removed flexible custom-form builder.
 */
export interface BuiltinForm {
  slug: string;
  name: string;
  description: string;
  /** Matches a FormCategory name (case-insensitive) for chip filtering. */
  categoryName: string;
  /** Route the card opens. */
  route: string;
  /** Optional plant name this form is scoped to (for the scope filter + badge). */
  plantName?: string;
  /** Optional HPT name this form is scoped to (takes precedence over plantName). */
  hptName?: string;
  /**
   * Names of the Data Connection **manual input** data points that this form
   * provides an entry window for. Hard-coded here when a form is built — this is
   * how a manual data point surfaces its entry form in Data Connection. Matched
   * case-insensitively against the data point (KPI) name.
   */
  entryDataPointNames?: string[];
}

export const BUILTIN_FORMS: BuiltinForm[] = [
  {
    slug: "oee2-machines",
    name: "OEE2 Machine KPIs",
    description: "Daily OEE2 entry for the 6 mixers — each machine's AR / PR / QR / OEE2 / Output.",
    categoryName: "Production",
    route: "/forms/oee2-machines",
    hptName: "MIXING",
  },
  {
    slug: "oee2-hpt",
    name: "OEE2 HPT KPIs",
    description: "Daily OEE2 entry for the MIXING HPT's own KPIs — OEE2, rates, losses, over temp.",
    categoryName: "Production",
    route: "/forms/oee2-hpt",
    hptName: "MIXING",
  },
];

/**
 * Find the built-in form (if any) that provides an entry window for a manual
 * data point, matched by the data point (KPI) name. Returns `undefined` when no
 * form has been built for it yet — in which case Data Connection shows the entry
 * form as empty.
 */
export function findEntryFormForDataPoint(kpiName: string): BuiltinForm | undefined {
  const target = kpiName.trim().toLowerCase();
  if (!target) return undefined;
  return BUILTIN_FORMS.find((form) =>
    (form.entryDataPointNames ?? []).some((name) => name.trim().toLowerCase() === target)
  );
}

