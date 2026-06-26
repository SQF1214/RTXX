import { useState } from "react";
import {
  Activity,
  BarChart3,
  Boxes,
  CheckCircle2,
  ChevronDown,
  Gauge,
  LayoutDashboard,
  ShieldCheck,
  TrendingDown,
  TrendingUp,
  X,
} from "lucide-react";
import { cn } from "@/lib/utils";

/**
 * Floating plant performance board for the Digital Twin.
 *
 * A collapsible overlay (top-right of the scene) showing a demo snapshot of
 * plant-wide KPIs: per-HPT performance, overall OEE, inventory and quality, each
 * compared against its target. All figures are static demo placeholders — this
 * panel is not wired to live system data.
 */

interface MetricTarget {
  /** Current value. */
  value: number;
  /** Target value. */
  target: number;
  /** Unit suffix shown after the value, e.g. "%". */
  unit?: string;
  /** When true a *lower* value is better (e.g. scrap, inventory days). */
  lowerIsBetter?: boolean;
}

interface HptPerf extends MetricTarget {
  name: string;
}

/** Deterministic demo dataset — no live system link. */
const HPT_PERFORMANCE: HptPerf[] = [
  { name: "Mixing", value: 91, target: 88, unit: "%" },
  { name: "Extrusion", value: 86, target: 88, unit: "%" },
  { name: "Calendering", value: 93, target: 90, unit: "%" },
  { name: "Assembly", value: 84, target: 87, unit: "%" },
  { name: "Curing", value: 95, target: 92, unit: "%" },
];

const OVERALL_OEE: MetricTarget = { value: 89, target: 90, unit: "%" };
const QUALITY_FPY: MetricTarget = { value: 97.6, target: 97, unit: "%" };
const INVENTORY_COVER: MetricTarget = { value: 4.2, target: 5, unit: "d", lowerIsBetter: true };

/** True when the metric meets or beats its target (direction-aware). */
function meetsTarget(m: MetricTarget): boolean {
  return m.lowerIsBetter ? m.value <= m.target : m.value >= m.target;
}

export function PlantPerformancePanel() {
  const [open, setOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(false);

  const onTargetCount = [OVERALL_OEE, QUALITY_FPY, INVENTORY_COVER, ...HPT_PERFORMANCE].filter(
    meetsTarget
  ).length;
  const totalCount = HPT_PERFORMANCE.length + 3;

  if (!open) {
    return (
      <button
        type="button"
        onClick={() => setOpen(true)}
        title="Open plant performance board"
        className="absolute right-3 top-3 flex items-center gap-2 rounded-lg border border-slate-200 bg-white/95 px-3 py-2 text-sm font-medium text-slate-700 shadow-md backdrop-blur transition hover:bg-white"
      >
        <LayoutDashboard className="h-4 w-4 text-blue-600" />
        Plant Performance
      </button>
    );
  }

  return (
    <div className="absolute right-3 top-3 w-80 overflow-hidden rounded-xl border border-slate-200 bg-white/95 shadow-xl backdrop-blur">
      {/* Header */}
      <div className="flex items-center justify-between gap-2 border-b border-slate-100 bg-gradient-to-r from-slate-50 to-white px-3 py-2.5">
        <div className="flex min-w-0 items-center gap-2">
          <LayoutDashboard className="h-4 w-4 shrink-0 text-blue-600" />
          <div className="min-w-0">
            <div className="truncate text-sm font-semibold text-slate-800">Plant Performance</div>
            <div className="text-[10px] text-slate-400">Demo snapshot · not live data</div>
          </div>
        </div>
        <div className="flex shrink-0 items-center gap-0.5">
          <button
            type="button"
            onClick={() => setCollapsed((c) => !c)}
            title={collapsed ? "Expand" : "Collapse"}
            className="flex h-7 w-7 items-center justify-center rounded-md text-slate-400 transition hover:bg-slate-100 hover:text-slate-600"
          >
            <ChevronDown
              className={cn("h-4 w-4 transition-transform", collapsed && "-rotate-90")}
            />
          </button>
          <button
            type="button"
            onClick={() => setOpen(false)}
            title="Close"
            className="flex h-7 w-7 items-center justify-center rounded-md text-slate-400 transition hover:bg-slate-100 hover:text-slate-600"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      </div>

      {collapsed ? null : (
        <div className="max-h-[calc(100vh-9rem)] overflow-y-auto">
          {/* Target compliance summary */}
          <div className="flex items-center gap-2 px-3 py-2.5">
            <CheckCircle2
              className={cn(
                "h-5 w-5 shrink-0",
                onTargetCount === totalCount ? "text-emerald-500" : "text-amber-500"
              )}
            />
            <div className="text-xs text-slate-600">
              <span className="font-semibold text-slate-800">{onTargetCount}</span>
              <span className="text-slate-400"> / {totalCount}</span> KPIs on target
            </div>
          </div>

          {/* Headline KPIs */}
          <div className="grid grid-cols-3 gap-px border-y border-slate-100 bg-slate-100">
            <HeadlineKpi icon={Gauge} label="Overall OEE" metric={OVERALL_OEE} />
            <HeadlineKpi icon={ShieldCheck} label="Quality FPY" metric={QUALITY_FPY} />
            <HeadlineKpi icon={Boxes} label="Inventory" metric={INVENTORY_COVER} />
          </div>

          {/* Per-HPT performance */}
          <div className="px-3 py-2.5">
            <div className="mb-1.5 flex items-center gap-1.5 text-[10px] font-semibold uppercase tracking-wide text-slate-400">
              <BarChart3 className="h-3.5 w-3.5" /> HPT Performance
            </div>
            <ul className="space-y-2">
              {HPT_PERFORMANCE.map((hpt) => (
                <HptRow key={hpt.name} hpt={hpt} />
              ))}
            </ul>
          </div>
        </div>
      )}
    </div>
  );
}

function HeadlineKpi({
  icon: Icon,
  label,
  metric,
}: {
  icon: typeof Gauge;
  label: string;
  metric: MetricTarget;
}) {
  const ok = meetsTarget(metric);
  return (
    <div className="bg-white px-2.5 py-2">
      <div className="flex items-center gap-1 text-[10px] text-slate-400">
        <Icon className="h-3 w-3" /> {label}
      </div>
      <div className="mt-0.5 flex items-baseline gap-1">
        <span className="text-lg font-semibold text-slate-800">{metric.value}</span>
        <span className="text-[10px] text-slate-400">{metric.unit}</span>
      </div>
      <div
        className={cn(
          "mt-0.5 flex items-center gap-0.5 text-[10px] font-medium",
          ok ? "text-emerald-600" : "text-rose-600"
        )}
      >
        {ok ? <TrendingUp className="h-3 w-3" /> : <TrendingDown className="h-3 w-3" />}
        <span>
          Tgt {metric.target}
          {metric.unit}
        </span>
      </div>
    </div>
  );
}

function HptRow({ hpt }: { hpt: HptPerf }) {
  const ok = meetsTarget(hpt);
  const pct = Math.max(0, Math.min(100, hpt.value));
  const targetPct = Math.max(0, Math.min(100, hpt.target));
  return (
    <li>
      <div className="mb-1 flex items-center justify-between text-[11px]">
        <span className="flex items-center gap-1.5 font-medium text-slate-700">
          <Activity className="h-3 w-3 text-slate-400" />
          {hpt.name}
        </span>
        <span className={cn("font-semibold", ok ? "text-emerald-600" : "text-rose-600")}>
          {hpt.value}
          {hpt.unit}
        </span>
      </div>
      <div className="relative h-1.5 overflow-hidden rounded-full bg-slate-100">
        <div
          className={cn("h-full rounded-full", ok ? "bg-emerald-500" : "bg-rose-500")}
          style={{ width: `${pct}%` }}
        />
        {/* Target marker. */}
        <div
          className="absolute top-1/2 h-2.5 w-0.5 -translate-y-1/2 bg-slate-500"
          style={{ left: `${targetPct}%` }}
          title={`Target ${hpt.target}${hpt.unit ?? ""}`}
        />
      </div>
    </li>
  );
}
