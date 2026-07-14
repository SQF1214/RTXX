import { useMemo, type ReactNode } from "react";
import { useQuery } from "@tanstack/react-query";
import ReactECharts from "echarts-for-react";
import { CheckCircle2, ChevronLeft, ChevronRight, Layers3, Minus, MonitorCog, TrendingDown, TrendingUp, TriangleAlert, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import type { HptItem, MachineItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";
import { getHptOee2MachineCards, getHptOee2Summary, getHptKpiHighlights, getHptOee2ProductionV2, type KpiHighlight, type Oee2MachineCardData, type Oee2Metric, type Oee2ProductionV2Series } from "@/features/dashboard/api";
import { buildMachineProductionDemo } from "@/features/dashboard/demoData";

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
  productionV2,
  onSelectView,
  onSelectPlant,
  onOpenMu,
}: {
  plant: PlantItem;
  plants: PlantItem[];
  loading: boolean;
  productionV2: boolean;
  onSelectView: (v2: boolean) => void;
  onSelectPlant: (plantId: number) => void;
  onOpenMu: (mu: ManufacturingUnitItem) => void;
}) {
  const items = plant.manufacturing_units;
  const sortedMus = sortByDisplayOrder(items);

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-md border bg-background px-3 py-1.5">
        <ViewTabsBar v2Active={productionV2} onSelectView={onSelectView} />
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

      {/* MU columns */}
      {items.length === 0 ? <EmptyState text="No manufacturing units under this plant." /> : null}
      {items.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 gap-3"
          style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}
        >
          {sortedMus.map((mu) => (
            <PlantMuColumn key={mu.id} mu={mu} v2={productionV2} onClick={() => onOpenMu(mu)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function MuView({
  selectedMu,
  productionV2 = false,
  onSelectView,
  onBack,
  onOpenHpt,
}: {
  selectedMu: ManufacturingUnitItem | null;
  productionV2?: boolean;
  onSelectView?: (v2: boolean) => void;
  onBack: () => void;
  onOpenHpt: (hpt: HptItem) => void;
}) {
  if (!selectedMu) return <EmptyState text="Select a manufacturing unit from Production View." />;
  const items = selectedMu.hpts;

  return (
    <div className="flex h-full min-h-[680px] flex-col gap-4">
      {/* Slim toolbar: view tabs + back button (empty summary section removed) */}
      <div className="flex flex-wrap items-center gap-2 rounded-md border bg-background px-3 py-1.5">
        <ViewTabsBar v2Active={productionV2} onSelectView={onSelectView} />
        <div className="ml-auto">
          <BackButton label="Plant View" onClick={onBack} />
        </div>
      </div>

      {/* HPT columns — each shows its real OEE2 KPI rollup; HPTs without data stay blank */}
      {items.length === 0 ? <EmptyState text="No HPT under this manufacturing unit." /> : null}
      {items.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 gap-3"
          style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}
        >
          {sortByDisplayOrder(items).map((hpt) => (
            <MuHptColumn key={hpt.id} hpt={hpt} v2={productionV2} onClick={() => onOpenHpt(hpt)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

/** MU-level HPT column: shows the HPT's own OEE2 / AR / PR / QR KPIs (sourced
 * directly from the HPT's manual data points, not rolled up from machines): a
 * combined 7-day trend chart plus a statistical KPI table (latest value, alarm
 * status, trend vs the 7-day average, and threshold). HPTs without OEE2 data
 * render blank. Click still drills into the HPT view (navigation unchanged). */
function MuHptColumn({ hpt, v2 = false, onClick }: { hpt: HptItem; v2?: boolean; onClick: () => void }) {
  const query = useQuery({
    queryKey: ["dashboard-oee2-summary", hpt.id],
    queryFn: () => getHptOee2Summary(hpt.id, 7),
  });
  const isMixing =
    (hpt.code ?? "").toUpperCase() === "MIXING" || (hpt.name ?? "").toUpperCase().includes("MIXING");
  const showV2Charts = v2 && isMixing;
  const v2Query = useQuery({
    queryKey: ["hpt-oee2-production-v2", hpt.id],
    queryFn: () => getHptOee2ProductionV2(hpt.id),
    enabled: showV2Charts,
  });
  const summary = query.data ?? null;
  const hasData = !!summary && (summary.oee2?.value != null || summary.ar?.value != null);
  const oeeColor =
    summary?.oee2_status === "crit" ? "#e11d48" : summary?.oee2_status === "warn" ? "#d97706" : "#0d47a1";
  const status = summary ? OEE2_STATUS_STYLE[summary.oee2_status] ?? OEE2_STATUS_STYLE.none : null;
  const chartOption = useMemo(
    () =>
      buildOee2TrendOption(
        { oee2: summary?.oee2 ?? null, ar: summary?.ar ?? null, pr: summary?.pr ?? null, qr: summary?.qr ?? null },
        oeeColor,
      ),
    [summary, oeeColor],
  );

  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-full flex-col rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      <div className="flex items-center gap-2 border-b px-3 py-2">
        <div className="flex min-w-0 items-center gap-1.5 text-xs uppercase text-muted-foreground">
          <Users className="h-4 w-4" />
          <span className="truncate">{hpt.code}</span>
        </div>
        {hasData && status ? (
          <span className={cn("shrink-0 rounded-full px-2 py-0.5 text-[11px] font-semibold", status.className)}>
            {status.label}
          </span>
        ) : null}
        {hasData && shortDate(summary!.latest_date) ? (
          <span className="shrink-0 text-[10px] font-normal text-muted-foreground">· {shortDate(summary!.latest_date)}</span>
        ) : null}
        {hasData ? (
          <>
            <OpenAlarmsBadge label="HPT" count={summary!.open_alarms} className="ml-auto" />
            <OpenAlarmsBadge label="Mach" count={summary!.machine_open_alarms} />
          </>
        ) : null}
        <ChevronRight className={cn("h-3.5 w-3.5 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5", hasData ? "" : "ml-auto")} />
      </div>
      <div className="flex min-h-0 flex-1 flex-col gap-2 p-3">
        {showV2Charts ? (
          <div className="grid min-h-0 flex-1 grid-cols-1 grid-rows-4 gap-2">
            {(["oee2", "ar", "qr", "pr"] as const).map((k) => (
              <Oee2ProductionV2Chart
                key={k}
                series={v2Query.data?.metrics.find((m) => m.kind === k)}
                title={k.toUpperCase()}
                loading={v2Query.isLoading}
              />
            ))}
          </div>
        ) : hasData ? (
          <>
            {/* Full-width horizontal OEE2 / AR / PR / QR 7-day trend chart (short) */}
            <div className="h-24 w-full shrink-0">
              <ReactECharts
                option={chartOption}
                style={{ height: "100%", width: "100%" }}
                opts={{ renderer: "svg" }}
              />
            </div>
            {/* OEE2 / AR / PR / QR headline values + 7-day trend, bold, side by side */}
            <div className="grid shrink-0 grid-cols-4 gap-2 border-t pt-2">
              <MainKpiCell label="OEE2" color={oeeColor} metric={summary!.oee2} />
              <MainKpiCell label="AR" color={RATE_COLORS.ar} metric={summary!.ar} />
              <MainKpiCell label="PR" color={RATE_COLORS.pr} metric={summary!.pr} />
              <MainKpiCell label="QR" color={RATE_COLORS.qr} metric={summary!.qr} />
            </div>
            {/* The HPT's other KPIs in two columns, spread to fill the height */}
            {/* The HPT's other KPIs: each shows its past-7-day values as squares,
                colored by that day's alarm status (red = critical, amber = warning). */}
            <div className="flex min-h-0 flex-1 flex-col gap-1.5 overflow-y-auto border-t pt-2">
              {summary!.others.map((o) => (
                <OtherKpi7DayRow key={o.name} name={o.name} metric={o.metric} />
              ))}
            </div>
          </>
        ) : (
          <div className="flex flex-1 items-center justify-center text-xs text-muted-foreground">
            {query.isLoading ? "Loading…" : "No KPI data."}
          </div>
        )}
      </div>
    </button>
  );
}

/** A headline OEE2 / AR / PR / QR cell shown below the chart: line-colored label,
 * then the latest value and 7-day trend (Δ vs 7-day avg) stacked, both bold. */
function MainKpiCell({ label, color, metric }: { label: string; color: string; metric: Oee2Metric | null }) {
  const v = metricValue(metric);
  const tone = toneClass(metric);
  return (
    <div className="min-w-0">
      <div className="truncate text-[10px] font-semibold uppercase leading-none" style={{ color }}>
        {label}
      </div>
      <div className={cn("mt-1 truncate text-base font-bold leading-none tabular-nums", tone)}>
        {v == null ? "—" : formatValueUnit(v, metric?.unit)}
      </div>
      <div className="mt-0.5">
        <TrendBadge metric={metric} />
      </div>
    </div>
  );
}

/** One row in the HPT column's "other KPIs" list: the KPI name on its own line,
 * then the latest value (alarm-colored) + the 7-day up/down trend. */
function kpi7dayStatus(metric: Oee2Metric, v: number | null): "crit" | "warn" | "ok" | "none" {
  if (v == null) return "none";
  const { warn_limit: w, crit_limit: c, higher_better: hb } = metric;
  if (hb) {
    if (c != null && v < c) return "crit";
    if (w != null && v < w) return "warn";
  } else {
    if (c != null && v > c) return "crit";
    if (w != null && v > w) return "warn";
  }
  return "ok";
}
function kpi7dayCellClass(s: string): string {
  return s === "crit"
    ? "bg-rose-500 text-white"
    : s === "warn"
    ? "bg-amber-400 text-white"
    : s === "ok"
    ? "bg-emerald-100 text-emerald-800"
    : "bg-slate-100 text-slate-300";
}
function kpi7dayFmt(v: number): string {
  return Math.abs(v) < 10 ? String(Number(v.toFixed(1))) : String(Math.round(v));
}
function kpi7daySlots(metric: Oee2Metric): (number | null)[] {
  const pts = metric.trend.slice(-7);
  return [...Array(Math.max(0, 7 - pts.length)).fill(null), ...pts.map((p) => p.value)];
}

/** A "past 7 days" row: the KPI name with 7 value squares below it, each colored
 * by that day's alarm status (red = critical, amber = warning, green = ok). The
 * most recent day is on the right; missing days are padded on the left. */
function OtherKpi7DayRow({ name, metric }: { name: string; metric: Oee2Metric }) {
  const slots = kpi7daySlots(metric);
  return (
    <div className="min-w-0">
      <div className="truncate text-[10px] font-medium text-slate-600" title={name}>
        {name}
      </div>
      <div className="mt-0.5 flex gap-0.5">
        {slots.map((v, i) => {
          const s = kpi7dayStatus(metric, v);
          return (
            <div
              key={i}
              className={cn(
                "flex h-6 flex-1 items-center justify-center rounded-[2px] text-[10px] font-semibold tabular-nums",
                kpi7dayCellClass(s),
              )}
              title={v == null ? "no data" : `${kpi7dayFmt(v)}${metric.unit || ""}`}
            >
              {v == null ? "" : kpi7dayFmt(v)}
            </div>
          );
        })}
      </div>
    </div>
  );
}

/** Compact machine-card variant of the 7-day squares: the KPI label on the left
 * and 7 value squares on the right, one line per KPI to fit the machine card. */
function MachineKpi7DayRow({ label, metric }: { label: string; metric: Oee2Metric | null }) {
  const slots = metric ? kpi7daySlots(metric) : Array(7).fill(null);
  return (
    <div className="flex min-h-0 flex-1 items-stretch gap-1">
      <span className="flex w-[54px] shrink-0 items-center truncate text-[9px] font-semibold text-slate-600" title={label}>
        {label}
      </span>
      <div className="flex flex-1 items-stretch gap-0.5">
        {slots.map((v, i) => {
          const s = metric ? kpi7dayStatus(metric, v) : "none";
          return (
            <div
              key={i}
              className={cn(
                "flex flex-1 items-center justify-center rounded-[2px] text-[10px] font-semibold tabular-nums",
                kpi7dayCellClass(s),
              )}
              title={v == null ? "no data" : `${kpi7dayFmt(v)}${metric?.unit || ""}`}
            >
              {v == null ? "" : kpi7dayFmt(v)}
            </div>
          );
        })}
      </div>
    </div>
  );
}

export function HptView({
  selectedMu,
  selectedHpt,
  onBack,
  onOpenMachine,
}: {
  selectedMu: ManufacturingUnitItem | null;
  selectedHpt: HptItem | null;
  onBack: () => void;
  onOpenMachine: (machine: MachineItem) => void;
}) {
  if (!selectedMu || !selectedHpt) return <EmptyState text="Select an HPT from MU View." />;
  const machines = selectedHpt.machines;
  const blockCount = machines.length % 2 === 0 ? machines.length : machines.length + 1;
  const blankBlockCount = blockCount - machines.length;

  const oee2Query = useQuery({
    queryKey: ["dashboard-oee2-cards", selectedHpt.id],
    queryFn: () => getHptOee2MachineCards(selectedHpt.id, 7),
  });
  const oee2ByMachine = useMemo(() => {
    const map = new Map<number, Oee2MachineCardData>();
    for (const c of oee2Query.data?.machines ?? []) map.set(c.machine_id, c);
    return map;
  }, [oee2Query.data]);

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <div className="flex flex-wrap items-center gap-2 rounded-md border bg-background px-3 py-1.5">
        <ViewTabsBar />
        <div className="ml-auto">
          <BackButton label="MU View" onClick={onBack} />
        </div>
      </div>
      {machines.length === 0 ? <EmptyState text="No machine IDs under this HPT." /> : null}
      {machines.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 grid-cols-2 gap-3"
          style={{ gridTemplateRows: `repeat(${Math.ceil(blockCount / 2)}, minmax(0, 1fr))` }}
        >
          {sortByDisplayOrder(machines).map((machine) => {
            const card = oee2ByMachine.get(machine.id);
            const hasOee2 = !!card && (card.oee2?.value != null || card.output?.value != null);
            return hasOee2 ? (
              <Oee2MachineBand key={machine.id} card={card!} machine={machine} onClick={() => onOpenMachine(machine)} />
            ) : (
              <MachineBand key={machine.id} machine={machine} onClick={() => onOpenMachine(machine)} />
            );
          })}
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
  tabs,
}: {
  icon: ReactNode;
  title: string;
  subtitle: string;
  children?: ReactNode;
  tabs?: ReactNode;
}) {
  return (
    <div className="flex flex-col gap-2 rounded-md border bg-background px-3 py-1.5">
      {tabs ? <div className="border-b pb-2">{tabs}</div> : null}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="min-w-0">
          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
            {icon}
            {subtitle}
          </div>
          <h2 className="truncate text-base font-semibold leading-tight">{title}</h2>
        </div>
        {children}
      </div>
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

function ViewTab({ children, active = false, onClick }: { children: ReactNode; active?: boolean; onClick?: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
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

/** Demo view-switch tabs shown on the Production / MU / HPT pages. On the plant
 * Production View, "Production View" and "Production View v2" are interactive
 * (v2 swaps the MIXING box for an OEE2 bar chart); the rest are placeholders. */
function ViewTabsBar({ v2Active, onSelectView }: { v2Active?: boolean; onSelectView?: (v2: boolean) => void }) {
  const interactive = onSelectView != null;
  return (
    <div className="flex min-w-0 flex-wrap items-center gap-1.5">
      <ViewTab active={interactive ? !v2Active : true} onClick={interactive ? () => onSelectView!(false) : undefined}>
        Production View
      </ViewTab>
      <ViewTab active={interactive ? !!v2Active : false} onClick={interactive ? () => onSelectView!(true) : undefined}>
        Production View v2
      </ViewTab>
      <ViewTab>Quality View</ViewTab>
      <ViewTab>Safety View</ViewTab>
      <ViewTab>Cost View</ViewTab>
      <ViewTab>People View</ViewTab>
    </div>
  );
}

/** A blank, clickable Manufacturing Unit box on the Production View: shows the
 * MU code/name; clicking opens the MU View. The MEC box additionally shows, in
 * ~1/3 width, its MIXING HPT KPI highlights (7-day avg + 30-day trend). */
function PlantMuColumn({ mu, v2 = false, onClick }: { mu: ManufacturingUnitItem; v2?: boolean; onClick: () => void }) {
  const mixingHpt = mu.hpts.find(
    (h) => (h.code ?? "").toUpperCase() === "MIXING" || (h.name ?? "").toUpperCase().includes("MIXING"),
  );
  const hlQuery = useQuery({
    queryKey: ["hpt-kpi-highlights", mixingHpt?.id],
    queryFn: () => getHptKpiHighlights(mixingHpt!.id),
    enabled: mixingHpt != null && !v2,
  });
  const v2Query = useQuery({
    queryKey: ["hpt-oee2-production-v2", mixingHpt?.id],
    queryFn: () => getHptOee2ProductionV2(mixingHpt!.id),
    enabled: mixingHpt != null && v2,
  });
  const highlights = hlQuery.data?.highlights ?? [];
  const hasHighlights = highlights.length > 0;
  const showV2 = v2 && mixingHpt != null;

  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-full flex-col rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      <div className="flex items-center gap-2 border-b px-3 py-2">
        <div className="flex min-w-0 items-center gap-1.5 text-xs uppercase text-muted-foreground">
          <Layers3 className="h-4 w-4" />
          <span className="truncate">{mu.code}</span>
        </div>
        {hasHighlights ? <OpenAlarmsBadge label="HPT" count={hlQuery.data?.open_alarms ?? 0} className="ml-auto" /> : null}
        <ChevronRight className={cn("h-3.5 w-3.5 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5", hasHighlights ? "" : "ml-auto")} />
      </div>
      <div className="flex min-h-0 flex-1 flex-col gap-2 p-3">
        {showV2 ? (
          <div className="min-h-0" style={{ flex: "0 0 34%" }}>
            <Oee2ProductionV2Chart
              series={v2Query.data?.metrics.find((m) => m.kind === "oee2")}
              title="OEE2"
              loading={v2Query.isLoading}
            />
          </div>
        ) : hasHighlights ? (
          <div className="flex min-h-0 flex-1 flex-col gap-2">
            {/* Horizontal ~1/3-height strip: the 4 MIXING HPT KPIs side by side */}
            <div className="rounded-md border bg-slate-50/60 p-2">
              <div className="text-[10px] font-semibold uppercase tracking-wide text-muted-foreground">
                MIXING · {shortDate(hlQuery.data?.latest_date ?? null) ?? "latest"} / 7 valid avg / trend
              </div>
              <div className="mt-2 grid grid-cols-4 gap-3">
                {highlights.map((h) => (
                  <HighlightCell key={h.key} h={h} />
                ))}
              </div>
              <div className="mt-2 text-[8px] leading-tight text-muted-foreground">
                <span className="font-semibold">Value</span> = latest OEE2-dated HPT reading
                (as of {shortDate(hlQuery.data?.latest_date ?? null) ?? "latest data"}), colored by its alarm
                threshold (<span className="text-rose-600">red</span> critical ·{" "}
                <span className="text-amber-500">amber</span> warning ·{" "}
                <span className="text-emerald-600">green</span> ok).{" "}
                <span className="font-semibold">7 valid avg</span>{" "}
                = mean of the last 7 non-zero data points. <span className="font-semibold">7d / 30d</span>{" "}
                = linear-fit slope of the values (0s excluded; 7d = last 7 valid points, 30d = last 30 days):{" "}
                <span className="text-rose-600">red</span>{" "}
                worsening · <span className="text-emerald-600">green</span> improving/flat; flat when
                |slope ÷ mean| &lt; 0.2%/day.
              </div>
            </div>
            <div className="flex flex-1 items-center justify-center text-xs text-muted-foreground">
              No summary data yet.
            </div>
          </div>
        ) : (
          <div className="flex flex-1 items-center justify-center text-xs text-muted-foreground">
            No summary data yet.
          </div>
        )}
      </div>
    </button>
  );
}

/** OEE2-style bar chart (year / month / week / day) for a single metric. Bars,
 * left → right, with a small gap between each segment: YTD avg · each month's avg
 * · this month's weekly avgs (W1…) · the last 5 days' daily values. */
function Oee2ProductionV2Chart({ series, title, loading }: { series?: Oee2ProductionV2Series; title: string; loading?: boolean }) {
  const option = useMemo(() => {
    if (!series) return null;
    type Item = {
      value: number | null;
      itemStyle: { color: string; borderRadius: number[] };
      label?: Record<string, unknown>;
    };
    const cats: string[] = [];
    const items: Item[] = [];
    const push = (label: string, value: number | null, color: string, itemLabel?: Record<string, unknown>) => {
      cats.push(label);
      items.push({ value, itemStyle: { color, borderRadius: [2, 2, 0, 0] }, label: itemLabel });
    };
    const spacer = () => push("", null, "transparent");

    push("YTD", series.ytd_avg, "#1d4ed8"); // year
    spacer();
    for (const m of series.months) push(m.label, m.value, "#60a5fa"); // months
    spacer();
    for (const w of series.weeks) push(w.label, w.value, "#7c3aed"); // weeks
    spacer();
    // Daily bars: colored by each day's alarm status (red = critical, amber =
    // warning, else teal). The latest day's value is emphasized (larger + bold).
    series.last5.forEach((d, i) => {
      const color = d.status === "crit" ? "#e11d48" : d.status === "warn" ? "#f59e0b" : "#14b8a6";
      const latest = i === series.last5.length - 1;
      push(
        d.label,
        d.value,
        color,
        latest
          ? {
              show: true,
              position: "top",
              fontSize: 13,
              fontWeight: "bold",
              color: "#0f172a",
              formatter: (p: { value: number | null }) => (p.value == null ? "" : `${p.value}`),
            }
          : undefined,
      );
    });

    const unit = series.unit || "%";
    return {
      grid: { left: 30, right: 6, top: 22, bottom: 30 },
      tooltip: {
        trigger: "axis",
        axisPointer: { type: "shadow" },
        valueFormatter: (v: number | null) => (v == null ? "—" : `${v}${unit}`),
      },
      xAxis: {
        type: "category",
        data: cats,
        axisLabel: { fontSize: 8, interval: 0, rotate: cats.length > 10 ? 45 : 0, color: "#64748b" },
        axisTick: { show: false },
      },
      yAxis: {
        type: "value",
        axisLabel: { fontSize: 8, formatter: `{value}${unit}`, color: "#64748b" },
        splitLine: { lineStyle: { color: "#f1f5f9" } },
      },
      series: [
        {
          type: "bar",
          data: items,
          barMaxWidth: 18,
          label: {
            show: true,
            position: "top",
            fontSize: 7,
            color: "#475569",
            formatter: (p: { value: number | null }) => (p.value == null ? "" : `${p.value}`),
          },
        },
      ],
    };
  }, [series]);

  return (
    <div className="flex h-full min-h-0 flex-col rounded-md border bg-slate-50/60 p-1.5">
      <div className="text-[10px] font-semibold uppercase tracking-wide text-muted-foreground">{title}</div>
      <div className="min-h-0 flex-1">
        {loading ? (
          <div className="flex h-full items-center justify-center text-xs text-muted-foreground">Loading…</div>
        ) : option ? (
          <ReactECharts option={option} style={{ height: "100%", minHeight: 80, width: "100%" }} notMerge />
        ) : (
          <div className="flex h-full items-center justify-center text-xs text-muted-foreground">No data.</div>
        )}
      </div>
    </div>
  );
}

const HIGHLIGHT_LABELS: Record<string, string> = {
  oee2: "OEE2",
  schedule: "Sched Rate",
  bd: "B/D",
  minor_stop: "Minor Stop",
};

function statusToneClass(status: string, hasValue: boolean): string {
  if (!hasValue) return "text-slate-400";
  if (status === "warn") return "text-amber-500";
  if (status === "crit") return "text-rose-600";
  return "text-emerald-600"; // ok / none
}

/** A small trend chip ("7d ↘") for the MEC highlights: arrow from slope sign,
 * colored red when worsening else green. */
function TrendChip({ label, direction, slope }: { label: string; direction: string; slope: number | null }) {
  const tone = direction === "worsening" ? "text-rose-600" : "text-emerald-600";
  const s = slope ?? 0;
  const Arrow = direction === "flat" || s === 0 ? Minus : s > 0 ? TrendingUp : TrendingDown;
  return (
    <span className="inline-flex items-center gap-0.5 text-[9px] text-muted-foreground" title={`${label} slope ${slope == null ? "n/a" : `${slope}/day`} (${direction})`}>
      {label}
      <Arrow className={cn("h-3 w-3", tone)} />
    </span>
  );
}

/** One KPI column in the MEC highlights strip: label, today's value (alarm-colored),
 * 7-day average, and the 7-day + 30-day trend chips. */
function HighlightCell({ h }: { h: KpiHighlight }) {
  const label = HIGHLIGHT_LABELS[h.key] ?? h.name;
  const todayTone = statusToneClass(h.today_status, h.today != null);
  return (
    <div className="min-w-0">
      <div className="truncate text-[10px] font-semibold uppercase text-muted-foreground" title={h.name}>
        {label}
      </div>
      <div className={cn("mt-0.5 text-base font-bold leading-none tabular-nums", todayTone)}>
        {h.today == null ? "—" : formatValueUnit(h.today, h.unit)}
      </div>
      <div className="mt-1 whitespace-nowrap text-[9px] text-muted-foreground">
        7 valid avg <span className="font-semibold tabular-nums text-foreground">{h.avg_7d == null ? "—" : formatValueUnit(h.avg_7d, h.unit)}</span>
      </div>
      <div className="mt-0.5 flex items-center gap-2">
        <TrendChip label="7d" direction={h.trend_7d} slope={h.trend_7d_slope} />
        <TrendChip label="30d" direction={h.trend_30d} slope={h.trend_30d_slope} />
      </div>
    </div>
  );
}

function formatKpiValue(value: number) {
  return Number.isInteger(value) ? value.toString() : value.toFixed(1);
}

/** Format a value with its unit: no space before "%", a space before other
 * units (e.g. "159 min"), nothing when the KPI has no unit. */
function formatValueUnit(value: number, unit: string | null | undefined): string {
  const s = formatKpiValue(value);
  if (!unit) return s;
  return unit === "%" ? `${s}%` : `${s} ${unit}`;
}

function formatOutputValue(value: number) {
  return value.toLocaleString("en-US");
}

const OEE2_STATUS_STYLE: Record<string, { label: string; className: string }> = {
  ok: { label: "On Track", className: "bg-emerald-50 text-emerald-700" },
  warn: { label: "Watch", className: "bg-amber-50 text-amber-700" },
  crit: { label: "Critical", className: "bg-rose-50 text-rose-700" },
  none: { label: "No data", className: "bg-slate-100 text-slate-500" },
};

function metricValue(m: Oee2Metric | null | undefined): number | null {
  return m && m.value != null ? m.value : null;
}

const RATE_COLORS = { ar: "#0ea5e9", pr: "#10b981", qr: "#f59e0b" } as const;

function statusOf(m: Oee2Metric | null | undefined): string {
  return m?.status ?? "none";
}

/** Text color for a metric's label + value: green when not triggered (ok/none),
 * amber on the yellow limit, red on the red limit, muted when there is no data. */
function toneClass(metric: Oee2Metric | null): string {
  if (metricValue(metric) == null) return "text-slate-400";
  const st = statusOf(metric);
  if (st === "warn") return "text-amber-500";
  if (st === "crit") return "text-rose-600";
  return "text-emerald-600";
}

/** A trend badge: direction arrow + signed delta vs the 7-day average, colored
 * good/bad. `big` renders a larger font (used in the KPI table). */
function TrendBadge({ metric, big = false }: { metric: Oee2Metric | null | undefined; big?: boolean }) {
  const iconCls = big ? "h-4 w-4" : "h-3 w-3";
  const textCls = big ? "text-xs" : "text-[10px]";
  if (!metric || metric.trend_delta == null || metric.trend_dir === "flat") {
    return (
      <span className={cn("inline-flex items-center text-slate-400", textCls)}>
        <Minus className={iconCls} />
      </span>
    );
  }
  const up = metric.trend_dir === "up";
  // Color by whether the move is "good" for this KPI (improving) when known —
  // e.g. a rising loss/stop metric (lower-better) is red; otherwise up=green.
  const tone =
    metric.improving == null
      ? up
        ? "text-emerald-600"
        : "text-rose-600"
      : metric.improving
        ? "text-emerald-600"
        : "text-rose-600";
  const Icon = up ? TrendingUp : TrendingDown;
  const delta = metric.trend_delta;
  return (
    <span className={cn("inline-flex items-center gap-0.5 font-bold tabular-nums", textCls, tone)}>
      <Icon className={iconCls} />
      {delta > 0 ? "+" : ""}
      {formatKpiValue(delta)}
    </span>
  );
}

const MONTH_ABBR = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
function shortDate(iso: string | null): string | null {
  if (!iso) return null;
  const [, m, d] = iso.split("-").map(Number);
  if (!m || !d) return iso;
  return `${MONTH_ABBR[m - 1]} ${d}`;
}

/** Header badge: how many close-loop alarms for the in-scope KPIs are still open
 * (their close-loop process is not yet completed). Rose when >0, green when 0.
 * An optional `label` (e.g. "HPT" / "Mach") prefixes the count. */
function OpenAlarmsBadge({ count, label, className }: { count: number; label?: string; className?: string }) {
  const open = count > 0;
  const scope = label ? `${label} ` : "";
  return (
    <span
      className={cn(
        "inline-flex shrink-0 items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-semibold",
        open ? "bg-rose-50 text-rose-700" : "bg-emerald-50 text-emerald-700",
        className,
      )}
      title={
        open
          ? `${label ? label + ": " : ""}${count} open close-loop alarm${count > 1 ? "s" : ""} (not yet closed)`
          : `${label ? label + ": " : ""}No open close-loop alarms`
      }
    >
      {open ? <TriangleAlert className="h-3 w-3" /> : <CheckCircle2 className="h-3 w-3" />}
      {open ? `${scope}${count}` : `${scope}0`}
    </span>
  );
}

/** Combined OEE2 / AR / PR / QR 7-day trend chart: OEE2 prominent (filled),
 * AR / PR / QR thin & faded. 0 = "no production" → nulled so it never distorts
 * the axis. Shared by the machine card and the HPT summary column. */
function buildOee2TrendOption(
  metrics: { oee2: Oee2Metric | null; ar: Oee2Metric | null; pr: Oee2Metric | null; qr: Oee2Metric | null },
  oeeColor: string,
) {
  const lines: { name: string; color: string; main: boolean; metric: Oee2Metric | null }[] = [
    { name: "OEE2", color: oeeColor, main: true, metric: metrics.oee2 },
    { name: "AR", color: RATE_COLORS.ar, main: false, metric: metrics.ar },
    { name: "PR", color: RATE_COLORS.pr, main: false, metric: metrics.pr },
    { name: "QR", color: RATE_COLORS.qr, main: false, metric: metrics.qr },
  ];
  const dateSet = new Set<string>();
  for (const l of lines) for (const p of l.metric?.trend ?? []) dateSet.add(p.date);
  const dates = Array.from(dateSet).sort();
  const nonZero = (m: Oee2Metric | null) => {
    const byDate = new Map((m?.trend ?? []).map((p) => [p.date, p.value] as const));
    return dates.map((d) => {
      const v = byDate.get(d);
      return v == null || v === 0 ? null : v;
    });
  };
  return {
    grid: { left: 26, right: 6, top: 18, bottom: 16 },
    legend: {
      show: true,
      top: 0,
      left: "center",
      itemWidth: 10,
      itemHeight: 5,
      itemGap: 8,
      textStyle: { fontSize: 9, color: "#475569" },
      data: lines.map((l) => l.name),
    },
    xAxis: {
      type: "category",
      data: dates,
      boundaryGap: false,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: "#cbd5e1" } },
      axisLabel: {
        fontSize: 8,
        color: "#94a3b8",
        hideOverlap: true,
        formatter: (d: string) => (typeof d === "string" ? d.slice(5) : d),
      },
    },
    yAxis: {
      type: "value",
      scale: true,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { fontSize: 8, color: "#94a3b8" },
      splitLine: { lineStyle: { color: "#eef2f7" } },
    },
    tooltip: {
      trigger: "axis",
      confine: true,
      valueFormatter: (v: number | null) => (v == null ? "—" : `${formatKpiValue(v)}%`),
    },
    series: lines.map((l) => ({
      name: l.name,
      type: "line",
      data: nonZero(l.metric),
      smooth: false,
      symbol: "none",
      connectNulls: true,
      z: l.main ? 10 : 2,
      lineStyle: { width: l.main ? 2.5 : 1, color: l.color, opacity: l.main ? 1 : 0.45 },
      itemStyle: { color: l.color },
      areaStyle: l.main ? { color: l.color, opacity: 0.1 } : undefined,
    })),
  };
}

function Oee2MachineBand({
  card,
  machine,
  onClick,
}: {
  card: Oee2MachineCardData;
  machine: MachineItem;
  onClick: () => void;
}) {
  const status = OEE2_STATUS_STYLE[card.oee2_status] ?? OEE2_STATUS_STYLE.none;
  const oeeColor = card.oee2_status === "crit" ? "#e11d48" : card.oee2_status === "warn" ? "#d97706" : "#0d47a1";

  const chartOption = useMemo(
    () => buildOee2TrendOption({ oee2: card.oee2, ar: card.ar, pr: card.pr, qr: card.qr }, oeeColor),
    [card.oee2, card.ar, card.pr, card.qr, oeeColor],
  );

  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-0 flex-col overflow-hidden rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      <div className="flex items-center gap-2 border-b px-3 py-1.5 text-sm font-semibold">
        <MonitorCog className="h-4 w-4 shrink-0 text-muted-foreground" />
        <span className="truncate">{machine.machine_id}</span>
        <span className={cn("ml-1 shrink-0 rounded-full px-2 py-0.5 text-[11px] font-semibold", status.className)}>
          {status.label}
        </span>
        {shortDate(card.latest_date) ? (
          <span className="shrink-0 text-[10px] font-normal text-muted-foreground">· {shortDate(card.latest_date)}</span>
        ) : null}
        <OpenAlarmsBadge count={card.open_alarms} className="ml-auto" />
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
      </div>
      <div className="flex min-h-0 flex-1 gap-2 p-2">
        {/* Left: 7-day combined trend chart */}
        <div className="flex min-h-0 min-w-0 flex-[5] flex-col">
          <ReactECharts
            option={chartOption}
            style={{ height: "100%", width: "100%", minHeight: 120 }}
            opts={{ renderer: "svg" }}
          />
        </div>
        {/* Right: the machine's 7 KPIs, each as a "past 7 days" square strip
            (value + alarm color), one line per KPI, stretched to fill height. */}
        <div className="flex min-h-0 min-w-0 flex-[6] flex-col justify-between gap-1">
          <MachineKpi7DayRow label="OEE2" metric={card.oee2} />
          <MachineKpi7DayRow label="AR" metric={card.ar} />
          <MachineKpi7DayRow label="PR" metric={card.pr} />
          <MachineKpi7DayRow label="QR" metric={card.qr} />
          <MachineKpi7DayRow label="Output" metric={card.output} />
          <MachineKpi7DayRow label="B/D" metric={card.bd} />
          <MachineKpi7DayRow label="Minor Stop" metric={card.minor_stop} />
        </div>
      </div>
    </button>
  );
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
