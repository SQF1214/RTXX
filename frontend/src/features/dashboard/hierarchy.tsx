import { useMemo, type ReactNode } from "react";
import ReactECharts from "echarts-for-react";
import { CheckCircle2, ChevronLeft, ChevronRight, Layers3, MonitorCog, Sparkles, TrendingDown, TrendingUp, TriangleAlert, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import type { HptItem, MachineItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";
import { buildHptSummaryDemo, buildMachineProductionDemo, buildMuDashboardDemo, muSummaryFallbacks, type MuDashboardSummaryDemo, type PlantDashboardDemoData, type PlantDashboardKpiDemo } from "@/features/dashboard/demoData";

/** Sort items: explicit display_order (>0) first in ascending order, then 0-order items alphabetically by name. */
function sortByDisplayOrder<T extends { display_order: number; name?: string | null; machine_id?: string }>(items: T[]): T[] {
  return [...items].sort((a, b) => {
    const aZero = a.display_order === 0;
    const bZero = b.display_order === 0;
    if (!aZero && !bZero) return a.display_order - b.display_order;
    if (!aZero && bZero) return -1;
    if (aZero && !bZero) return 1;
    const aName = a.name ?? a.machine_id ?? "";
    const bName = b.name ?? b.machine_id ?? "";
    return aName.localeCompare(bName);
  });
}

export function PlantView({
  plant,
  plants,
  loading,
  demo,
  onSelectPlant,
  onOpenMu,
}: {
  plant: PlantItem;
  plants: PlantItem[];
  loading: boolean;
  demo?: PlantDashboardDemoData;
  onSelectPlant: (plantId: number) => void;
  onOpenMu: (mu: ManufacturingUnitItem) => void;
}) {
  const items = plant.manufacturing_units;
  const sortedMus = sortByDisplayOrder(items);

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <div className="flex min-h-[360px] flex-col rounded-md border bg-background" style={{ flex: "0 0 40%" }}>
        <div className="flex flex-wrap items-center justify-between gap-2 border-b px-3 py-1.5">
          <div className="flex min-w-0 flex-wrap items-center gap-1.5">
            <ViewTab active>Summary View</ViewTab>
            <ViewTab>Production View</ViewTab>
            <ViewTab>Quality View</ViewTab>
            <ViewTab>Safety View</ViewTab>
            <ViewTab>Cost View</ViewTab>
            <ViewTab>People View</ViewTab>
          </div>
          <label className="block">
            <span className="sr-only">Plant</span>
            <select
              className="h-9 max-w-[18rem] truncate rounded-md border border-input bg-background px-2 text-sm font-semibold leading-tight outline-none focus:ring-2 focus:ring-ring"
              value={plant.id}
              onChange={(event) => onSelectPlant(Number(event.target.value))}
              disabled={loading || plants.length === 0}
            >
              {plants.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.name}
                </option>
              ))}
            </select>
          </label>
        </div>
        {demo ? <PlantDashboardDemo demo={demo} /> : <EmptyState text="No plant dashboard demo data." />}
      </div>

      {/* MU columns */}
      {items.length === 0 ? <EmptyState text="No manufacturing units under this plant." /> : null}
      {items.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 gap-3"
          style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}
        >
          {sortedMus.map((mu, index) => (
            <SummaryColumn
              key={mu.id}
              title={mu.name}
              code={mu.code}
              subtitle="MU Summary"
              outputUnit={outputUnitForMu(mu.code)}
              summary={demo?.muSummaries[mu.code] ?? muSummaryFallbacks[index % muSummaryFallbacks.length]}
              icon={<Layers3 className="h-4 w-4" />}
              onClick={() => onOpenMu(mu)}
            />
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function MuView({
  plant,
  selectedMu,
  onBack,
  onOpenHpt,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  onBack: () => void;
  onOpenHpt: (hpt: HptItem) => void;
}) {
  if (!selectedMu) return <EmptyState text="Select a manufacturing unit from Summary View." />;
  const items = selectedMu.hpts;
  const muDemo = buildMuDashboardDemo(selectedMu.code, selectedMu.name);
  const hptOutputUnit = outputUnitForMu(selectedMu.code);

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      {/* Merged: MU title/back + Overall block */}
      <div className="flex flex-col rounded-md border bg-background" style={{ flex: "0 0 40%" }}>
        <div className="flex flex-wrap items-center justify-between gap-2 border-b px-3 py-1.5">
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
              <Layers3 className="h-3.5 w-3.5" />
              {plant.name} / MU View
            </div>
            <h2 className="truncate text-base font-semibold leading-tight">{selectedMu.name}</h2>
          </div>
          <BackButton label="Summary View" onClick={onBack} />
        </div>
        <PlantDashboardDemo demo={muDemo} />
      </div>

      {/* HPT columns */}
      {items.length === 0 ? <EmptyState text="No HPT under this manufacturing unit." /> : null}
      {items.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 gap-3"
          style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}
        >
          {sortByDisplayOrder(items).map((hpt) => (
            <SummaryColumn
              key={hpt.id}
              title={hpt.name}
              code={hpt.code}
              subtitle="HPT Summary"
              outputUnit={hptOutputUnit}
              summary={buildHptSummaryDemo(hpt.code, hpt.name)}
              icon={<Users className="h-4 w-4" />}
              onClick={() => onOpenHpt(hpt)}
            />
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function HptView({
  plant,
  selectedMu,
  selectedHpt,
  onBack,
  onOpenMachine,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  selectedHpt: HptItem | null;
  onBack: () => void;
  onOpenMachine: (machine: MachineItem) => void;
}) {
  if (!selectedMu || !selectedHpt) return <EmptyState text="Select an HPT from MU View." />;
  const machines = selectedHpt.machines;
  const blockCount = machines.length % 2 === 0 ? machines.length : machines.length + 1;
  const blankBlockCount = blockCount - machines.length;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <ViewTitle
        icon={<Users className="h-3.5 w-3.5" />}
        title={selectedHpt.name}
        subtitle={`${plant.name} / ${selectedMu.name} / HPT View`}
      >
        <BackButton label="MU View" onClick={onBack} />
      </ViewTitle>
      {machines.length === 0 ? <EmptyState text="No machine IDs under this HPT." /> : null}
      {machines.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 grid-cols-2 gap-3"
          style={{ gridTemplateRows: `repeat(${Math.ceil(blockCount / 2)}, minmax(0, 1fr))` }}
        >
          {sortByDisplayOrder(machines).map((machine) => (
            <MachineBand key={machine.id} machine={machine} onClick={() => onOpenMachine(machine)} />
          ))}
          {Array.from({ length: blankBlockCount }, (_, index) => (
            <EmptyMachineBlock key={`empty-machine-block-${index}`} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function ViewTitle({
  icon,
  title,
  subtitle,
  children,
}: {
  icon: ReactNode;
  title: string;
  subtitle: string;
  children?: ReactNode;
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 rounded-md border bg-background px-3 py-1.5">
      <div className="min-w-0">
        <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
          {icon}
          {subtitle}
        </div>
        <h2 className="truncate text-base font-semibold leading-tight">{title}</h2>
      </div>
      {children}
    </div>
  );
}

export function BackButton({ label, onClick }: { label: string; onClick: () => void }) {
  return (
    <Button type="button" variant="outline" size="sm" onClick={onClick}>
      <ChevronLeft className="mr-2 h-4 w-4" />
      {label}
    </Button>
  );
}

function ViewTab({ children, active = false }: { children: ReactNode; active?: boolean }) {
  return (
    <button
      type="button"
      className={
        "rounded-md border px-2.5 py-1 text-xs font-medium transition-colors " +
        (active
          ? "border-violet-300 bg-violet-50 text-violet-700"
          : "border-input bg-background text-muted-foreground hover:bg-slate-50")
      }
    >
      {children}
    </button>
  );
}

function SummaryColumn({
  title,
  code,
  subtitle,
  outputUnit,
  summary,
  icon,
  onClick,
}: {
  title: string;
  code: string;
  subtitle: string;
  outputUnit: string;
  summary?: MuDashboardSummaryDemo;
  icon: ReactNode;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-full flex-col rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      <div className="flex items-center gap-2 px-3 py-2">
        <div className="flex min-w-0 items-center gap-1.5 text-xs uppercase text-muted-foreground">
          {icon}
          <span className="truncate">{code}</span>
        </div>
        <ChevronRight className="ml-auto h-3.5 w-3.5 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
      </div>
      <div className="flex flex-1 flex-col justify-between gap-3 p-4">
        <div className="min-w-0">
          <h3 className="truncate text-base font-semibold leading-tight text-foreground">{title}</h3>
          <p className="mt-1 text-xs text-muted-foreground">{subtitle}</p>
        </div>
        {summary ? (
          <div className="flex min-h-0 flex-1 flex-col gap-3">
            <div className="flex items-end justify-between gap-3">
              <div className="flex items-end gap-4">
                <div className="min-w-0">
                  <div className="text-xs text-muted-foreground">OEE</div>
                  <div className="mt-0.5 flex items-baseline gap-0.5">
                    <span className="text-3xl font-bold leading-none tabular-nums text-foreground">{formatKpiValue(summary.oee)}</span>
                    <span className="text-sm text-muted-foreground">%</span>
                  </div>
                </div>
                <div className="min-w-0">
                  <div className="text-xs text-muted-foreground">Output</div>
                  <div className="mt-0.5 flex items-baseline gap-1">
                    <span className="text-3xl font-bold leading-none tabular-nums text-foreground">{formatOutputValue(summary.output)}</span>
                    <span className="text-sm text-muted-foreground">{outputUnit}</span>
                  </div>
                </div>
              </div>
              <span
                className={cn(
                  "rounded-full px-2 py-0.5 text-[11px] font-semibold",
                  summary.status === "on_track" ? "bg-emerald-50 text-emerald-700" : "bg-amber-50 text-amber-700",
                )}
              >
                {summary.status === "on_track" ? "On Track" : "Watch"}
              </span>
            </div>

            <div className="grid grid-cols-3 gap-2 text-xs">
              <div className="rounded-md bg-slate-50 px-2 py-2">
                <div className="text-muted-foreground">YTD</div>
                <div className="mt-0.5 font-bold tabular-nums text-foreground">{formatKpiValue(summary.actual)}{summary.unit}</div>
              </div>
              <div className="rounded-md bg-slate-50 px-2 py-2">
                <div className="text-muted-foreground">Goal</div>
                <div className="mt-0.5 font-bold tabular-nums text-foreground">{formatKpiValue(summary.target)}{summary.unit}</div>
              </div>
              <div className="rounded-md bg-slate-50 px-2 py-2">
                <div className="text-muted-foreground">Gap</div>
                <div className={cn("mt-0.5 font-bold tabular-nums", summary.status === "on_track" ? "text-emerald-700" : "text-amber-700")}>
                  {formatSignedValue(summary.actual - summary.target)}
                </div>
              </div>
            </div>

            <div className="rounded-md border bg-white text-xs">
              <div className="border-b px-3 py-2 font-semibold text-foreground">KPI Breakdown</div>
              <div className="divide-y">
                {summary.kpis.map((kpi) => (
                  <div key={`${code}-${kpi.category}`} className="grid grid-cols-[72px_minmax(0,1fr)_auto] items-center gap-2 px-3 py-2">
                    <span className="truncate text-muted-foreground">{kpi.category}</span>
                    <span className="truncate font-medium text-foreground">{kpi.label}</span>
                    <span className={cn("tabular-nums", kpi.status === "on_track" ? "text-emerald-700" : "text-amber-700")}>
                      {formatKpiValue(kpi.actual)}{kpi.unit}
                    </span>
                  </div>
                ))}
              </div>
            </div>

            <p className="mt-auto rounded-md bg-slate-50 px-3 py-2 text-xs leading-5 text-muted-foreground">{summary.note}</p>
          </div>
        ) : (
          <div className="flex flex-1 items-center justify-center text-xs text-muted-foreground">No MU summary demo data.</div>
        )}
      </div>
    </button>
  );
}

interface PlantAiAnalysis {
  headline: string;
  sentiment: "positive" | "mixed" | "attention";
  bullets: { tone: "good" | "watch"; category: string; text: string }[];
  recommendation: string;
}

/** Derive a lightweight, deterministic "AI" narrative from the demo KPI snapshot. */
function buildPlantAiAnalysis(demo: PlantDashboardDemoData): PlantAiAnalysis {
  const evaluated = demo.kpis.map((kpi) => {
    const onTrack = isKpiOnTrack(kpi);
    const delta = kpi.direction === "higher" ? kpi.actual - kpi.target : kpi.target - kpi.actual;
    const len = kpi.trend.length;
    const momentum = len >= 2 ? kpi.trend[len - 1] - kpi.trend[0] : 0;
    const improving = kpi.direction === "higher" ? momentum > 0 : momentum < 0;
    return { kpi, onTrack, delta, improving };
  });

  const watching = evaluated.filter((item) => !item.onTrack);
  const onTrackItems = evaluated.filter((item) => item.onTrack);
  const total = evaluated.length;
  const onTrackCount = onTrackItems.length;

  const sentiment: PlantAiAnalysis["sentiment"] =
    watching.length === 0 ? "positive" : watching.length <= Math.ceil(total / 3) ? "mixed" : "attention";

  const headline =
    sentiment === "positive"
      ? `All ${total} KPI groups are at or above target — plant is performing to plan.`
      : sentiment === "mixed"
        ? `${onTrackCount}/${total} KPI groups on track; ${watching.length} need attention this period.`
        : `${watching.length}/${total} KPI groups are off target — broad recovery focus required.`;

  const bullets: PlantAiAnalysis["bullets"] = [];

  // Highlight the strongest performer.
  const topPerformer = [...onTrackItems].sort((a, b) => b.delta - a.delta)[0];
  if (topPerformer) {
    bullets.push({
      tone: "good",
      category: topPerformer.kpi.category,
      text: `${topPerformer.kpi.name} is beating target by ${formatKpiValue(Math.abs(topPerformer.delta))}${topPerformer.kpi.unit} (${formatKpiValue(topPerformer.kpi.actual)}${topPerformer.kpi.unit} vs ${formatKpiValue(topPerformer.kpi.target)}${topPerformer.kpi.unit}).`,
    });
  }

  // Surface the most pressing gap.
  const worstGap = [...watching].sort((a, b) => a.delta - b.delta)[0];
  if (worstGap) {
    const trendNote = worstGap.improving ? "recovering vs start of period" : "trending the wrong way";
    bullets.push({
      tone: "watch",
      category: worstGap.kpi.category,
      text: `${worstGap.kpi.name} is ${formatKpiValue(Math.abs(worstGap.delta))}${worstGap.kpi.unit} short of target and ${trendNote}.`,
    });
  }

  // Note momentum among on-track KPIs as a confidence signal.
  const improvingOnTrack = onTrackItems.filter((item) => item.improving);
  if (improvingOnTrack.length > 0 && bullets.length < 3) {
    bullets.push({
      tone: "good",
      category: "Trend",
      text: `${improvingOnTrack.length} on-track KPI${improvingOnTrack.length > 1 ? "s are" : " is"} still improving month-over-month, adding buffer to target.`,
    });
  }

  const recommendation = worstGap
    ? `Prioritise ${worstGap.kpi.category} (${worstGap.kpi.name}) in the daily review and confirm the recovery action is closing the gap.`
    : `Sustain current controls and protect the ${topPerformer?.kpi.category ?? "leading"} performance buffer heading into next period.`;

  return { headline, sentiment, bullets, recommendation };
}

function AiAnalysisCard({ analysis }: { analysis: PlantAiAnalysis }) {
  const sentimentBadge = {
    positive: { label: "On plan", className: "bg-emerald-50 text-emerald-700 ring-emerald-200" },
    mixed: { label: "Watch", className: "bg-amber-50 text-amber-700 ring-amber-200" },
    attention: { label: "Attention", className: "bg-rose-50 text-rose-700 ring-rose-200" },
  }[analysis.sentiment];

  return (
    <div className="flex min-h-0 flex-col gap-2.5 rounded-md border bg-card p-3.5">
      <div className="flex shrink-0 items-center justify-between gap-2">
        <div className="flex items-center gap-2 text-xs font-medium text-muted-foreground">
          <span className="flex h-6 w-6 items-center justify-center rounded-md bg-indigo-50 text-indigo-600">
            <Sparkles className="h-3.5 w-3.5" />
          </span>
          AI KPI Analysis
        </div>
        <span className={cn("rounded-full px-2 py-0.5 text-[11px] font-semibold ring-1", sentimentBadge.className)}>
          {sentimentBadge.label}
        </span>
      </div>

      <div className="flex min-h-0 flex-1 flex-col gap-2.5">
        <p className="text-[13px] font-medium leading-snug text-foreground">{analysis.headline}</p>

        <ul className="flex flex-col gap-2">
          {analysis.bullets.map((bullet, index) => (
            <li key={index} className="flex items-start gap-2 text-xs leading-snug">
              <span
                className={cn(
                  "mt-0.5 flex h-4 w-4 shrink-0 items-center justify-center rounded-full",
                  bullet.tone === "good" ? "bg-emerald-50 text-emerald-600" : "bg-amber-50 text-amber-600",
                )}
              >
                {bullet.tone === "good" ? <TrendingUp className="h-3 w-3" /> : <TrendingDown className="h-3 w-3" />}
              </span>
              <span className="text-muted-foreground">
                <span className="font-semibold text-foreground">{bullet.category}:</span> {bullet.text}
              </span>
            </li>
          ))}
        </ul>

        <div className="mt-auto rounded-md bg-indigo-50/70 px-3 py-2 text-xs leading-snug text-indigo-900">
          <span className="font-semibold">Recommended focus · </span>
          {analysis.recommendation}
        </div>
      </div>
    </div>
  );
}

function PlantDashboardDemo({ demo }: { demo: PlantDashboardDemoData }) {
  const analysis = useMemo(() => buildPlantAiAnalysis(demo), [demo]);

  return (
    <div className="grid min-h-0 flex-1 grid-cols-1 gap-3 p-3 xl:grid-cols-[380px_minmax(0,1fr)]">
      <AiAnalysisCard analysis={analysis} />

      <div className="grid min-h-0 grid-cols-1 gap-2 lg:grid-cols-5">
        {demo.kpis.map((kpi) => (
          <PlantKpiCard key={kpi.category} kpi={kpi} />
        ))}
      </div>
    </div>
  );
}

function PlantKpiCard({ kpi }: { kpi: PlantDashboardKpiDemo }) {
  const onTrack = isKpiOnTrack(kpi);
  const delta = kpi.direction === "higher" ? kpi.actual - kpi.target : kpi.target - kpi.actual;
  const option = useMemo(() => buildMiniTrendOption(kpi, onTrack), [kpi, onTrack]);

  return (
    <div className="flex min-h-[180px] min-w-0 flex-col rounded-md border bg-card p-3">
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0">
          <div className="truncate text-xs font-semibold uppercase text-muted-foreground">{kpi.category}</div>
          <div className="mt-1 line-clamp-2 text-sm font-semibold leading-tight">{kpi.name}</div>
        </div>
        <div className={cn("rounded-full p-1", onTrack ? "bg-emerald-50 text-emerald-700" : "bg-amber-50 text-amber-700")}>
          {onTrack ? <CheckCircle2 className="h-4 w-4" /> : <TriangleAlert className="h-4 w-4" />}
        </div>
      </div>
      <div className="mt-3 flex items-baseline gap-1">
        <span className="text-2xl font-bold leading-none tabular-nums">{formatKpiValue(kpi.actual)}</span>
        <span className="text-xs text-muted-foreground">{kpi.unit}</span>
      </div>
      <div className="mt-1 flex items-center justify-between gap-2 text-xs text-muted-foreground">
        <span>Target {formatKpiValue(kpi.target)} {kpi.unit}</span>
        <span className={onTrack ? "text-emerald-700" : "text-amber-700"}>{delta >= 0 ? "+" : ""}{formatKpiValue(delta)}</span>
      </div>
      <div className="mt-2 min-h-0 flex-1">
        <ReactECharts option={option} notMerge style={{ height: "100%", width: "100%" }} opts={{ renderer: "canvas" }} />
      </div>
    </div>
  );
}

function buildMiniTrendOption(kpi: PlantDashboardKpiDemo, onTrack: boolean) {
  const color = onTrack ? "#059669" : "#d97706";
  const days = kpi.trend.length;
  const labels = Array.from({ length: days }, (_, i) => `${i + 1}`);
  return {
    animation: false,
    grid: { left: 0, right: 0, top: 6, bottom: 0 },
    xAxis: {
      type: "category",
      data: labels,
      boundaryGap: false,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { show: false },
    },
    yAxis: {
      type: "value",
      scale: true,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { show: false },
      splitLine: { show: false },
    },
    series: [
      {
        type: "line",
        data: kpi.trend,
        smooth: true,
        showSymbol: false,
        lineStyle: { width: 1.8, color },
        areaStyle: {
          color: {
            type: "linear",
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color },
              { offset: 1, color: "rgba(255,255,255,0)" },
            ],
          },
          opacity: 0.22,
        },
        markLine: {
          silent: true,
          symbol: "none",
          label: { show: false },
          lineStyle: { color: "#cbd5e1", type: "dashed", width: 1 },
          data: [{ yAxis: kpi.target }],
        },
      },
    ],
    tooltip: { trigger: "axis" },
  };
}

function isKpiOnTrack(kpi: PlantDashboardKpiDemo) {
  return kpi.direction === "higher" ? kpi.actual >= kpi.target : kpi.actual <= kpi.target;
}

function formatKpiValue(value: number) {
  return Number.isInteger(value) ? value.toString() : value.toFixed(1);
}

function formatSignedValue(value: number) {
  const formatted = formatKpiValue(value);
  return value > 0 ? `+${formatted}` : formatted;
}

/** Output unit per manufacturing unit: mixing (MEC) reports tonnage, others report finished tires. */
function outputUnitForMu(code: string) {
  return code.toUpperCase().startsWith("MEC") ? "ton" : "tire";
}

function formatOutputValue(value: number) {
  return value.toLocaleString("en-US");
}

function MachineBand({ machine, onClick }: { machine: MachineItem; onClick: () => void }) {
  const demo = buildMachineProductionDemo(machine.machine_id, machine.name);
  const statusStyle = {
    running: { label: "Running", className: "bg-emerald-50 text-emerald-700" },
    idle: { label: "Idle", className: "bg-amber-50 text-amber-700" },
    down: { label: "Down", className: "bg-rose-50 text-rose-700" },
  }[demo.status];

  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-0 rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      <div className="flex min-w-0 flex-1 flex-col">
        <div className="flex items-center gap-2 border-b px-4 py-3 text-sm font-semibold">
          <MonitorCog className="h-4 w-4 text-muted-foreground" />
          <span className="truncate">{machine.machine_id}</span>
          <span className={cn("ml-1 rounded-full px-2 py-0.5 text-[11px] font-semibold", statusStyle.className)}>
            {statusStyle.label}
          </span>
          <ChevronRight className="ml-auto h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
        </div>
        <div className="flex min-h-0 flex-1 flex-col gap-3 p-4">
          <div className="flex items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="truncate text-sm font-medium text-foreground">{machine.name ?? "Machine"}</div>
              <div className="mt-0.5 truncate text-xs text-muted-foreground">{demo.product} · {demo.shift}</div>
            </div>
          </div>
          <div className="grid grid-cols-4 gap-2 text-xs">
            <MachineStat label="OEE" value={formatKpiValue(demo.oee)} unit="%" />
            <MachineStat label="Output" value={formatOutputValue(demo.output)} unit={demo.outputUnit} />
            <MachineStat label="Good" value={formatKpiValue(demo.goodRate)} unit="%" />
            <MachineStat label="Cycle" value={formatKpiValue(demo.cycleTime)} unit="s" />
          </div>
          <div className="mt-auto flex items-center justify-between gap-2 rounded-md bg-slate-50 px-3 py-2 text-xs text-muted-foreground">
            <span>Uptime</span>
            <span className="font-semibold tabular-nums text-foreground">{formatKpiValue(demo.uptime)}%</span>
          </div>
        </div>
      </div>
    </button>
  );
}

function MachineStat({ label, value, unit }: { label: string; value: string; unit?: string }) {
  return (
    <div className="min-w-0 rounded-md bg-slate-50 px-2 py-2">
      <div className="truncate text-muted-foreground">{label}</div>
      <div className="mt-0.5 flex items-baseline gap-0.5">
        <span className="truncate text-base font-bold tabular-nums text-foreground">{value}</span>
        {unit ? <span className="text-[11px] text-muted-foreground">{unit}</span> : null}
      </div>
    </div>
  );
}

function EmptyMachineBlock() {
  return (
    <div className="min-h-0 rounded-md border border-dashed bg-background/60" aria-hidden="true" />
  );
}

export function EmptyState({ text }: { text: string }) {
  return (
    <div className="flex min-h-48 items-center justify-center rounded-md border border-dashed bg-background text-sm text-muted-foreground">
      {text}
    </div>
  );
}
