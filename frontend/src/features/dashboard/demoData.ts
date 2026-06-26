export interface PlantDashboardKpiDemo {
  category: "Safety" | "Quality" | "Delivery" | "Cost / Waste" | "People";
  name: string;
  actual: number;
  target: number;
  unit: string;
  direction: "higher" | "lower";
  trend: number[];
}

export interface MuDashboardSummaryDemo {
  score: number;
  oee: number;
  output: number;
  primaryKpi: string;
  actual: number;
  target: number;
  unit: string;
  status: "on_track" | "watch";
  note: string;
  kpis: {
    category: "Safety" | "Quality" | "Delivery" | "Cost/Waste" | "People";
    label: string;
    actual: number;
    target: number;
    unit: string;
    status: "on_track" | "watch";
  }[];
}

export interface PlantDashboardDemoData {
  month: string;
  ytdScore: number;
  lastUpdated: string;
  focusArea: string;
  kpis: PlantDashboardKpiDemo[];
  muSummaries: Record<string, MuDashboardSummaryDemo>;
}

export const muSummaryFallbacks: MuDashboardSummaryDemo[] = [
  {
    score: 96,
    oee: 87.6,
    output: 1240,
    primaryKpi: "Quality FPY",
    actual: 98.8,
    target: 98,
    unit: "%",
    status: "on_track",
    note: "Stable output with quality above daily target.",
    kpis: [
      { category: "Safety", label: "RIR", actual: 0.12, target: 0.25, unit: "", status: "on_track" },
      { category: "Quality", label: "FPY", actual: 98.8, target: 98, unit: "%", status: "on_track" },
      { category: "Delivery", label: "Attain", actual: 96.4, target: 95, unit: "%", status: "on_track" },
      { category: "Cost/Waste", label: "Scrap", actual: 2.4, target: 3.1, unit: "%", status: "on_track" },
      { category: "People", label: "Training", actual: 97, target: 95, unit: "%", status: "on_track" },
    ],
  },
  {
    score: 93,
    oee: 84.2,
    output: 9820,
    primaryKpi: "Output Attainment",
    actual: 94.2,
    target: 95,
    unit: "%",
    status: "watch",
    note: "Short gap to plan; recovery action is tracking.",
    kpis: [
      { category: "Safety", label: "RIR", actual: 0.2, target: 0.25, unit: "", status: "on_track" },
      { category: "Quality", label: "FPY", actual: 97.6, target: 97.5, unit: "%", status: "on_track" },
      { category: "Delivery", label: "Attain", actual: 94.2, target: 95, unit: "%", status: "watch" },
      { category: "Cost/Waste", label: "Scrap", actual: 3.2, target: 3.1, unit: "%", status: "watch" },
      { category: "People", label: "Training", actual: 96, target: 95, unit: "%", status: "on_track" },
    ],
  },
  {
    score: 90,
    oee: 81.5,
    output: 7640,
    primaryKpi: "Schedule Attainment",
    actual: 91.4,
    target: 95,
    unit: "%",
    status: "watch",
    note: "Main focus is schedule recovery and changeover discipline.",
    kpis: [
      { category: "Safety", label: "RIR", actual: 0.18, target: 0.25, unit: "", status: "on_track" },
      { category: "Quality", label: "FPY", actual: 97.2, target: 97.5, unit: "%", status: "watch" },
      { category: "Delivery", label: "Attain", actual: 91.4, target: 95, unit: "%", status: "watch" },
      { category: "Cost/Waste", label: "Scrap", actual: 3.5, target: 3.1, unit: "%", status: "watch" },
      { category: "People", label: "Training", actual: 94, target: 95, unit: "%", status: "watch" },
    ],
  },
];

/** Generate a stable daily trend (last 30 days) hovering around a target with
 *  small realistic noise. The final value always lands on `actual`. */
function stableTrend(actual: number, target: number, days: number): number[] {
  const trend: number[] = [];
  // Start slightly offset from target, then converge to actual
  let v = target + (actual - target) * 0.6 + (Math.random() - 0.5) * Math.abs(target - actual) * 0.3;
  const step = (actual - v) / (days - 1);
  for (let i = 0; i < days - 1; i++) {
    v += step + (Math.random() - 0.5) * Math.abs(target) * 0.015;
    // Keep within a tight band around the target
    const band = Math.abs(target) * 0.04;
    v = Math.max(target - band, Math.min(target + band, v));
    trend.push(Math.round(v * 100) / 100);
  }
  trend.push(actual);
  return trend;
}

export const defaultPlantDashboardDemo: PlantDashboardDemoData = {
  month: "Jun 2026",
  ytdScore: 94,
  lastUpdated: "Today 08:00",
  focusArea: "All KPIs are stable and on track. Delivery adherence has recovered to within plan tolerance.",
  kpis: [
    { category: "Safety", name: "Recordable Incident Rate", actual: 0.18, target: 0.25, unit: "RIR", direction: "lower", trend: stableTrend(0.18, 0.25, 30) },
    { category: "Quality", name: "First Pass Yield", actual: 98.4, target: 97.5, unit: "%", direction: "higher", trend: stableTrend(98.4, 97.8, 30) },
    { category: "Delivery", name: "Schedule Attainment", actual: 94.6, target: 95, unit: "%", direction: "higher", trend: stableTrend(94.6, 94.5, 30) },
    { category: "Cost / Waste", name: "Scrap Rate", actual: 2.8, target: 3.1, unit: "%", direction: "lower", trend: stableTrend(2.8, 3.0, 30) },
    { category: "People", name: "Training Completion", actual: 96, target: 95, unit: "%", direction: "higher", trend: stableTrend(96, 95, 30) },
  ],
  muSummaries: {
    MIX: { ...muSummaryFallbacks[0], primaryKpi: "Mixing FPY", note: "Stable quality and scrap below goal." },
    COMP: { ...muSummaryFallbacks[1], primaryKpi: "Component Output", note: "Output gap driven by calender downtime." },
    CUR: { ...muSummaryFallbacks[2], primaryKpi: "Curing Attainment", note: "Schedule recovery is the main focus." },
    TBM: { ...muSummaryFallbacks[0], score: 94, primaryKpi: "TBM Attainment", actual: 95.7, target: 95, status: "on_track", note: "Plan adherence is slightly above target." },
    FIN: { ...muSummaryFallbacks[2], score: 89, primaryKpi: "Finish Rework", actual: 3.8, target: 3.2, status: "watch", note: "Rework trend needs containment." },
  },
};

export const plantDashboardDemoByPlantCode: Record<string, PlantDashboardDemoData> = {
  AKR: defaultPlantDashboardDemo,
  SHA: {
    ...defaultPlantDashboardDemo,
    ytdScore: 91,
    focusArea: "Quality is above goal; next operating review should focus on waste trend stability.",
  },
};

// ============================================================================
// Drill-down demo data (MU view / HPT columns / machine cards).
// Values are derived deterministically from each entity's code/name so the
// same MU / HPT / machine always renders identical demo numbers across renders.
// This is purely presentational demo content — no real data is involved.
// ============================================================================

/** Stable 0..1 pseudo-random value from a string (FNV-1a hash, normalised). */
function demoSeed(text: string): number {
  let h = 2166136261;
  for (let i = 0; i < text.length; i += 1) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0) / 0xffffffff;
}

/** Deterministic daily trend that converges to `actual` around `target`. */
function seededTrend(actual: number, target: number, days: number, seed: number): number[] {
  const trend: number[] = [];
  const band = Math.abs(target) * 0.04 || 0.04;
  let v = target + (actual - target) * 0.55;
  const step = (actual - v) / (days - 1);
  for (let i = 0; i < days - 1; i += 1) {
    const wobble = Math.sin((i + 1) * (1.3 + seed * 2.4)) * band * 0.55;
    v += step;
    const val = Math.max(target - band, Math.min(target + band, v + wobble));
    trend.push(Math.round(val * 100) / 100);
  }
  trend.push(actual);
  return trend;
}

/** MU-level dashboard demo reusing the plant summary layout/style. */
export function buildMuDashboardDemo(code: string, name: string): PlantDashboardDemoData {
  const s = demoSeed(`${code}:${name}`);
  const j = (base: number, spread: number, min = -Infinity) =>
    Math.max(min, Math.round((base + (s - 0.5) * spread) * 10) / 10);
  const kpis: PlantDashboardKpiDemo[] = [
    { category: "Safety", name: "Recordable Incident Rate", actual: j(0.18, 0.16, 0), target: 0.25, unit: "RIR", direction: "lower", trend: [] },
    { category: "Quality", name: "First Pass Yield", actual: j(98.2, 1.8), target: 97.5, unit: "%", direction: "higher", trend: [] },
    { category: "Delivery", name: "Schedule Attainment", actual: j(94.8, 4), target: 95, unit: "%", direction: "higher", trend: [] },
    { category: "Cost / Waste", name: "Scrap Rate", actual: j(2.9, 1.2, 0), target: 3.1, unit: "%", direction: "lower", trend: [] },
    { category: "People", name: "Training Completion", actual: j(96, 4), target: 95, unit: "%", direction: "higher", trend: [] },
  ];
  kpis.forEach((kpi, i) => {
    kpi.trend = seededTrend(kpi.actual, kpi.target, 30, demoSeed(`${code}:${i}`));
  });
  return {
    month: "Jun 2026",
    ytdScore: Math.round(88 + s * 10),
    lastUpdated: "Today 08:00",
    focusArea: `${name} demo snapshot — KPI groups generated for layout preview.`,
    kpis,
    muSummaries: {},
  };
}

const HPT_PRIMARY_KPIS = ["FPY", "Output Attainment", "Schedule Attainment", "Scrap Rate", "Uptime"];

/** Per-HPT summary card demo (reuses the MU summary column visual layout). */
export function buildHptSummaryDemo(code: string, name: string): MuDashboardSummaryDemo {
  const s = demoSeed(`hpt:${code}:${name}`);
  const watch = s > 0.66;
  const j = (base: number, spread: number, min = -Infinity) =>
    Math.max(min, Math.round((base + (s - 0.5) * spread) * 10) / 10);
  const fpy = j(watch ? 97.2 : 98.4, 1.4);
  const attain = j(watch ? 92.5 : 96.2, 3);
  const scrap = j(watch ? 3.4 : 2.5, 1, 0);
  return {
    score: Math.round(88 + s * 9),
    oee: j(84, 8),
    output: Math.round(800 + s * 9000),
    primaryKpi: HPT_PRIMARY_KPIS[Math.floor(s * 997) % HPT_PRIMARY_KPIS.length],
    actual: attain,
    target: 95,
    unit: "%",
    status: watch ? "watch" : "on_track",
    note: watch
      ? "Output slightly behind plan; recovery action in progress."
      : "Running to plan with quality above target.",
    kpis: [
      { category: "Safety", label: "RIR", actual: j(0.18, 0.14, 0), target: 0.25, unit: "", status: "on_track" },
      { category: "Quality", label: "FPY", actual: fpy, target: 97.5, unit: "%", status: fpy >= 97.5 ? "on_track" : "watch" },
      { category: "Delivery", label: "Attain", actual: attain, target: 95, unit: "%", status: attain >= 95 ? "on_track" : "watch" },
      { category: "Cost/Waste", label: "Scrap", actual: scrap, target: 3.1, unit: "%", status: scrap <= 3.1 ? "on_track" : "watch" },
      { category: "People", label: "Training", actual: j(96, 4), target: 95, unit: "%", status: "on_track" },
    ],
  };
}

export interface MachineProductionDemo {
  status: "running" | "idle" | "down";
  oee: number;
  output: number;
  outputUnit: string;
  goodRate: number;
  cycleTime: number;
  uptime: number;
  product: string;
  shift: string;
}

const MACHINE_PRODUCTS = [
  "Tread compound A21",
  "Sidewall SBR-330",
  "Inner liner IIR-12",
  "Apex APX-07",
  "Belt skim BS-44",
  "Bead filler BF-09",
  "Carcass ply CP-18",
];

/** Production demo metrics for an individual machine card. */
export function buildMachineProductionDemo(machineId: string, name: string | null): MachineProductionDemo {
  const s = demoSeed(`mc:${machineId}:${name ?? ""}`);
  const round1 = (n: number) => Math.round(n * 10) / 10;
  const status: MachineProductionDemo["status"] = s > 0.88 ? "down" : s > 0.78 ? "idle" : "running";
  return {
    status,
    oee: round1(78 + s * 16),
    output: Math.round(120 + s * 480),
    outputUnit: "kg/h",
    goodRate: round1(96 + s * 3.5),
    cycleTime: round1(40 + s * 50),
    uptime: round1(88 + s * 11),
    product: MACHINE_PRODUCTS[Math.floor(s * 997) % MACHINE_PRODUCTS.length],
    shift: s > 0.5 ? "Shift A" : "Shift B",
  };
}
