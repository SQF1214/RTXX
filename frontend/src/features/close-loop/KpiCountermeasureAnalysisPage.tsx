import { useEffect, useMemo, useRef, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import ReactECharts from "echarts-for-react";
import { LineChart as LineChartIcon, RefreshCw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import {
  AnalysisCountermeasure,
  getKpiCountermeasureAnalysis,
} from "@/features/close-loop/api";
import { getEvalConfig, listKpis } from "@/features/simulator/api";
import { fetchMasterData } from "@/features/master-data/api";

const RANGES = [
  { days: 30, label: "30d" },
  { days: 90, label: "90d" },
  { days: 180, label: "180d" },
  { days: 365, label: "1y" },
];

const selectClass =
  "h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-[#004ea8]/30";

function cmColor(c: AnalysisCountermeasure): string {
  const today = new Date().toISOString().slice(0, 10);
  if (c.verification_status === "verified") return "#16a34a";
  if (c.verification_status === "pending_verification") return "#d97706";
  if (!c.is_completed && c.due_date && c.due_date < today) return "#dc2626";
  return "#004ea8";
}

const V_STATUS_STYLE: Record<string, string> = {
  open: "bg-slate-100 text-slate-600",
  pending_verification: "bg-amber-100 text-amber-700",
  verified: "bg-emerald-100 text-emerald-700",
};

export function KpiCountermeasureAnalysisPage() {
  const [kpiId, setKpiId] = useState<number | null>(null);
  const [plantId, setPlantId] = useState<number | null>(null);
  const [muId, setMuId] = useState<number | null>(null);
  const [hptId, setHptId] = useState<number | null>(null);
  const [machineId, setMachineId] = useState<number | null>(null);
  const [days, setDays] = useState(30);
  const [selectedTaskId, setSelectedTaskId] = useState<number | null>(null);
  const chartRef = useRef<ReactECharts>(null);
  const rowRefs = useRef<Record<number, HTMLTableRowElement | null>>({});

  const { data: kpis = [] } = useQuery({ queryKey: ["analysis-kpis"], queryFn: () => listKpis({}) });
  const { data: md } = useQuery({ queryKey: ["analysis-master-data"], queryFn: () => fetchMasterData("") });
  const { data: evalCfg } = useQuery({ queryKey: ["cm-eval-config"], queryFn: getEvalConfig });

  // Default the plant filter to Pulandian once master data loads.
  useEffect(() => {
    if (plantId == null && (md?.items?.length ?? 0) > 0) {
      const pref = md!.items.find((p) => p.name === "Pulandian") ?? md!.items[0];
      if (pref) setPlantId(pref.id);
    }
  }, [md, plantId]);

  const ownerMaps = useMemo(() => {
    const machine = new Map<number, string>();
    const hpt = new Map<number, string>();
    const mu = new Map<number, string>();
    const plant = new Map<number, string>();
    for (const p of md?.items ?? []) {
      plant.set(p.id, p.name);
      for (const u of p.manufacturing_units) {
        mu.set(u.id, u.name);
        for (const h of u.hpts) {
          hpt.set(h.id, h.name);
          for (const m of h.machines) {
            machine.set(m.id, m.name || m.machine_id);
          }
        }
      }
    }
    return { machine, hpt, mu, plant };
  }, [md]);

  const ownerLabel = (k: {
    owner_kind: string;
    machine_id: number | null;
    hpt_id: number | null;
    manufacturing_unit_id: number | null;
    plant_id: number | null;
  }): string => {
    if (k.owner_kind === "machine" && k.machine_id != null) return ownerMaps.machine.get(k.machine_id) ?? "";
    if (k.owner_kind === "hpt" && k.hpt_id != null) return ownerMaps.hpt.get(k.hpt_id) ?? "";
    if (k.owner_kind === "mu" && k.manufacturing_unit_id != null) return ownerMaps.mu.get(k.manufacturing_unit_id) ?? "";
    if (k.owner_kind === "plant" && k.plant_id != null) return ownerMaps.plant.get(k.plant_id) ?? "";
    return "";
  };

  const selectedKpi = kpiId != null ? kpis.find((k) => k.id === kpiId) : undefined;
  const machinesLabel = (c: AnalysisCountermeasure): string =>
    c.machine_labels && c.machine_labels.length ? c.machine_labels.join(", ") : "—";

  // Resolve every KPI to its full plant/mu/hpt/machine path so the hierarchy
  // filter can narrow the KPI list the same way alarm/investigation filters do.
  const paths = useMemo(() => {
    const machine = new Map<number, { plant: number; mu: number; hpt: number; machine: number }>();
    const hpt = new Map<number, { plant: number; mu: number; hpt: number }>();
    const mu = new Map<number, { plant: number; mu: number }>();
    for (const p of md?.items ?? []) {
      for (const u of p.manufacturing_units) {
        mu.set(u.id, { plant: p.id, mu: u.id });
        for (const h of u.hpts) {
          hpt.set(h.id, { plant: p.id, mu: u.id, hpt: h.id });
          for (const m of h.machines) machine.set(m.id, { plant: p.id, mu: u.id, hpt: h.id, machine: m.id });
        }
      }
    }
    return { machine, hpt, mu };
  }, [md]);

  const kpiPath = (k: {
    owner_kind: string;
    machine_id: number | null;
    hpt_id: number | null;
    manufacturing_unit_id: number | null;
    plant_id: number | null;
  }): { plant?: number; mu?: number; hpt?: number; machine?: number } | null => {
    if (k.owner_kind === "machine" && k.machine_id != null) return paths.machine.get(k.machine_id) ?? null;
    if (k.owner_kind === "hpt" && k.hpt_id != null) return paths.hpt.get(k.hpt_id) ?? null;
    if (k.owner_kind === "mu" && k.manufacturing_unit_id != null) return paths.mu.get(k.manufacturing_unit_id) ?? null;
    if (k.owner_kind === "plant" && k.plant_id != null) return { plant: k.plant_id };
    return null;
  };

  const plantOptions = md?.items ?? [];
  const muOptions = plantOptions.find((p) => p.id === plantId)?.manufacturing_units ?? [];
  const hptOptions = muOptions.find((u) => u.id === muId)?.hpts ?? [];
  const machineOptions = hptOptions.find((h) => h.id === hptId)?.machines ?? [];

  const filteredKpis = useMemo(
    () =>
      kpis.filter((k) => {
        const path = kpiPath(k);
        if (!path) return false;
        if (plantId != null && path.plant !== plantId) return false;
        if (muId != null && path.mu !== muId) return false;
        if (hptId != null && path.hpt !== hptId) return false;
        if (machineId != null && path.machine !== machineId) return false;
        return true;
      }),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [kpis, plantId, muId, hptId, machineId, paths],
  );

  const clearKpi = () => {
    setKpiId(null);
    setSelectedTaskId(null);
  };

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ["kpi-cm-analysis", kpiId, days],
    queryFn: () => getKpiCountermeasureAnalysis(kpiId!, days),
    enabled: kpiId != null,
  });

  const series = data?.series ?? [];
  const cms = data?.countermeasures ?? [];
  const unit = data?.kpi.unit ?? "";

  // Effectiveness: average value in the window before vs after each countermeasure.
  // The window matches the system-maintained CM effectiveness config (Data
  // Connection → CM Effectiveness), so the analysis mirrors the re-evaluation.
  const windowDays = evalCfg?.window_days ?? 30;
  const effectiveness = useMemo(() => {
    const out: Record<number, { before: number | null; after: number | null; delta: number | null }> = {};
    const pts = series.map((s) => ({ t: new Date(s.t).getTime(), v: s.v }));
    const win = windowDays * 24 * 3600 * 1000;
    for (const c of cms) {
      const m = new Date(c.marker_at).getTime();
      const before = pts.filter((p) => p.t >= m - win && p.t < m).map((p) => p.v);
      const after = pts.filter((p) => p.t > m && p.t <= m + win).map((p) => p.v);
      const avg = (a: number[]) => (a.length ? a.reduce((x, y) => x + y, 0) / a.length : null);
      const b = avg(before);
      const a = avg(after);
      out[c.task_id] = { before: b, after: a, delta: b != null && a != null ? a - b : null };
    }
    return out;
  }, [series, cms, windowDays]);

  // Valid-value count in range + how many breached the red / yellow bands.
  const bandStats = useMemo(() => {
    const th = data?.thresholds ?? null;
    let red = 0;
    let yellow = 0;
    if (th) {
      for (const s of series) {
        const v = s.v;
        const isRed =
          (th.crit_high != null && v >= th.crit_high) || (th.crit_low != null && v <= th.crit_low);
        const isYellow =
          !isRed &&
          ((th.warn_high != null && v >= th.warn_high) || (th.warn_low != null && v <= th.warn_low));
        if (isRed) red += 1;
        else if (isYellow) yellow += 1;
      }
    }
    return { valid: series.length, red, yellow, hasThresholds: th != null };
  }, [series, data?.thresholds]);

  const option = useMemo(() => {
    const th = data?.thresholds ?? null;
    const markLineData = th
      ? ([
          [th.crit_high, "#dc2626"],
          [th.warn_high, "#f59e0b"],
          [th.warn_low, "#f59e0b"],
          [th.crit_low, "#dc2626"],
        ]
          .filter(([v]) => v != null)
          .map(([v, color]) => ({
            yAxis: v as number,
            lineStyle: { color: color as string, type: "dashed", width: 1.5 },
            label: { show: false },
          })))
      : [];
    return {
      grid: { left: 56, right: 24, top: 24, bottom: 40 },
      tooltip: {
        trigger: "axis",
        axisPointer: { type: "line" },
        formatter: (params: unknown) => {
          const arr = params as { seriesName: string; data: [string, number]; marker: string }[];
          if (!arr.length) return "";
          const t = new Date(arr[0].data[0]).toLocaleString();
          const lines = arr.map((p) => `${p.marker}${p.seriesName}: <b>${p.data[1]}</b> ${unit}`);
          return `${t}<br/>${lines.join("<br/>")}`;
        },
      },
      xAxis: { type: "time", boundaryGap: false },
      yAxis: { type: "value", name: unit, scale: true },
      series: [
        {
          name: data?.kpi.name ?? "KPI",
          type: "line",
          showSymbol: false,
          smooth: false,
          lineStyle: { color: "#004ea8", width: 2 },
          itemStyle: { color: "#004ea8" },
          areaStyle: { color: "rgba(0,78,168,0.06)" },
          data: series.map((s) => [s.t, s.v]),
          markLine: markLineData.length
            ? { silent: true, symbol: "none", data: markLineData }
            : undefined,
          z: 1,
        },
        {
          name: "Countermeasure",
          type: "scatter",
          symbol: "pin",
          symbolSize: 26,
          z: 5,
          data: cms.map((c) => ({
            value: [c.marker_at, c.marker_value ?? (series.length ? series[series.length - 1].v : 0)],
            itemStyle: { color: cmColor(c) },
            cmTaskId: c.task_id,
          })),
        },
      ],
    };
  }, [series, cms, unit, data?.kpi.name, data?.thresholds]);

  const onChartClick = (params: { seriesType?: string; data?: { cmTaskId?: number } }) => {
    if (params.seriesType === "scatter" && params.data?.cmTaskId != null) {
      const id = params.data.cmTaskId;
      setSelectedTaskId(id);
      rowRefs.current[id]?.scrollIntoView({ behavior: "smooth", block: "center" });
    }
  };

  const highlightMarker = (taskId: number) => {
    setSelectedTaskId(taskId);
    const idx = cms.findIndex((c) => c.task_id === taskId);
    const inst = chartRef.current?.getEchartsInstance();
    if (inst && idx >= 0) {
      inst.dispatchAction({ type: "downplay", seriesIndex: 1 });
      inst.dispatchAction({ type: "highlight", seriesIndex: 1, dataIndex: idx });
    }
  };

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <div className="border-b bg-background px-6 py-4">
        <div className="flex flex-wrap items-center gap-3">
          <div className="min-w-0">
            <h1 className="flex items-center gap-2 text-xl font-semibold text-slate-800">
              <LineChartIcon className="h-5 w-5 text-[#004ea8]" />
              KPI History & Countermeasures
            </h1>
            <p className="mt-1 text-sm text-muted-foreground">
              {selectedKpi
                ? `${selectedKpi.name}${ownerLabel(selectedKpi) ? ` · ${ownerLabel(selectedKpi)}` : ""}`
                : "Review a KPI's trend and whether the linked Why-Why countermeasures moved the needle."}
            </p>
          </div>
          <div className="ml-auto flex flex-wrap items-center gap-2">
            <select
              className={selectClass}
              value={plantId ?? ""}
              onChange={(e) => {
                setPlantId(e.target.value ? Number(e.target.value) : null);
                setMuId(null);
                setHptId(null);
                setMachineId(null);
                clearKpi();
              }}
            >
              <option value="">All plants</option>
              {plantOptions.map((p) => (
                <option key={p.id} value={p.id}>{p.name}</option>
              ))}
            </select>
            <select
              className={selectClass}
              value={muId ?? ""}
              onChange={(e) => {
                setMuId(e.target.value ? Number(e.target.value) : null);
                setHptId(null);
                setMachineId(null);
                clearKpi();
              }}
            >
              <option value="">All MUs</option>
              {muOptions.map((u) => (
                <option key={u.id} value={u.id}>{u.name}</option>
              ))}
            </select>
            <select
              className={selectClass}
              value={hptId ?? ""}
              onChange={(e) => {
                setHptId(e.target.value ? Number(e.target.value) : null);
                setMachineId(null);
                clearKpi();
              }}
            >
              <option value="">All HPTs</option>
              {hptOptions.map((h) => (
                <option key={h.id} value={h.id}>{h.name}</option>
              ))}
            </select>
            <select
              className={selectClass}
              value={machineId ?? ""}
              onChange={(e) => {
                setMachineId(e.target.value ? Number(e.target.value) : null);
                clearKpi();
              }}
            >
              <option value="">All machines</option>
              {machineOptions.map((m) => (
                <option key={m.id} value={m.id}>{m.name || m.machine_id}</option>
              ))}
            </select>
            <select
              className={selectClass}
              value={kpiId ?? ""}
              onChange={(e) => {
                setKpiId(e.target.value ? Number(e.target.value) : null);
                setSelectedTaskId(null);
              }}
            >
              <option value="">Select a KPI…</option>
              {filteredKpis.map((k) => (
                <option key={k.id} value={k.id}>{k.name}</option>
              ))}
            </select>
            <div className="flex overflow-hidden rounded-md border">
              {RANGES.map((r) => (
                <button
                  key={r.days}
                  type="button"
                  onClick={() => setDays(r.days)}
                  className={cn(
                    "px-3 py-1.5 text-xs font-medium",
                    days === r.days ? "bg-[#004ea8] text-white" : "bg-white text-slate-600 hover:bg-slate-50",
                  )}
                >
                  {r.label}
                </button>
              ))}
            </div>
            <Button
              variant="outline"
              size="sm"
              onClick={() => refetch()}
              disabled={kpiId == null || isFetching}
            >
              <RefreshCw className={cn("mr-1 h-4 w-4", isFetching && "animate-spin")} />
              Refresh
            </Button>
          </div>
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-auto p-6">
        {kpiId == null ? (
          <div className="rounded-md border border-dashed bg-white p-10 text-center text-sm text-muted-foreground">
            Select a KPI to see its trend and linked countermeasures.
          </div>
        ) : isLoading ? (
          <div className="text-sm text-muted-foreground">Loading…</div>
        ) : (
          <>
            <div className="rounded-md border bg-white p-3">
              {series.length === 0 ? (
                <div className="p-8 text-center text-sm text-muted-foreground">
                  No data points for this KPI in the selected range.
                </div>
              ) : (
                <>
                  <div className="mb-2 flex flex-wrap items-center gap-2 text-[11px]">
                    <span className="rounded-full bg-slate-100 px-2 py-0.5 font-semibold text-slate-600">
                      Valid values: {bandStats.valid}
                    </span>
                    {bandStats.hasThresholds ? (
                      <>
                        <span className="rounded-full bg-rose-50 px-2 py-0.5 font-semibold text-rose-700">
                          Red: {bandStats.red}
                        </span>
                        <span className="rounded-full bg-amber-50 px-2 py-0.5 font-semibold text-amber-700">
                          Yellow: {bandStats.yellow}
                        </span>
                      </>
                    ) : (
                      <span className="text-muted-foreground">No thresholds configured for this KPI.</span>
                    )}
                  </div>
                  <ReactECharts
                    ref={chartRef}
                    option={option}
                    notMerge
                    style={{ height: 360, width: "100%" }}
                    opts={{ renderer: "canvas" }}
                    onEvents={{ click: onChartClick }}
                  />
                </>
              )}
              <div className="mt-2 flex flex-wrap items-center gap-4 px-1 text-[11px] text-muted-foreground">
                <LegendDot color="#16a34a" label="Verified" />
                <LegendDot color="#d97706" label="Pending verification" />
                <LegendDot color="#dc2626" label="Open / overdue" />
                <LegendDot color="#004ea8" label="Open (on track)" />
                {bandStats.hasThresholds ? (
                  <div className="ml-auto flex items-center gap-4">
                    <LegendLine color="#dc2626" label="Red threshold" />
                    <LegendLine color="#f59e0b" label="Yellow threshold" />
                  </div>
                ) : null}
              </div>
            </div>

            <div className="mt-4">
              <h3 className="mb-2 text-sm font-semibold text-slate-700">
                Countermeasures in range ({cms.length})
              </h3>
              {cms.length === 0 ? (
                <div className="rounded-md border border-dashed bg-white p-6 text-center text-sm text-muted-foreground">
                  No countermeasures associated with this KPI in the selected range.
                </div>
              ) : (
                <div className="overflow-x-auto rounded-md border bg-white">
                  <table className="w-full text-sm">
                    <thead className="bg-slate-50 text-xs text-muted-foreground">
                      <tr>
                        <th className="px-3 py-2 text-left">When</th>
                        <th className="px-3 py-2 text-left">Machines</th>
                        <th className="px-3 py-2 text-left">Countermeasure</th>
                        <th className="px-3 py-2 text-left">Root cause</th>
                        <th className="px-3 py-2 text-center">CM level</th>
                        <th className="px-3 py-2 text-left">Responsible</th>
                        <th className="px-3 py-2 text-center">Status</th>
                        <th className="px-3 py-2 text-right">Before</th>
                        <th className="px-3 py-2 text-right">After</th>
                        <th className="px-3 py-2 text-right">Δ ({windowDays}d)</th>
                      </tr>
                    </thead>
                    <tbody>
                      {cms.map((c) => {
                        const eff = effectiveness[c.task_id];
                        const fmt = (n: number | null) => (n == null ? "—" : n.toFixed(1));
                        return (
                          <tr
                            key={c.task_id}
                            ref={(el) => (rowRefs.current[c.task_id] = el)}
                            onClick={() => highlightMarker(c.task_id)}
                            className={cn(
                              "cursor-pointer border-t hover:bg-slate-50",
                              selectedTaskId === c.task_id && "bg-[#eff6ff] ring-1 ring-inset ring-[#004ea8]/40",
                            )}
                          >
                            <td className="px-3 py-2 text-xs">
                              <span
                                className="mr-1 inline-block h-2 w-2 rounded-full align-middle"
                                style={{ background: cmColor(c) }}
                              />
                              {new Date(c.marker_at).toLocaleDateString()}
                            </td>
                            <td className="px-3 py-2 text-xs text-muted-foreground">{machinesLabel(c)}</td>
                            <td className="px-3 py-2">
                              {c.corrective_action || "—"}
                            </td>
                            <td className="px-3 py-2 text-muted-foreground">{c.root_cause || "—"}</td>
                            <td className="px-3 py-2 text-center tabular-nums">
                              {c.countermeasure_level_no != null ? `L${c.countermeasure_level_no}` : "—"}
                            </td>
                            <td className="px-3 py-2">{c.responsible || "—"}</td>
                            <td className="px-3 py-2 text-center">
                              <span
                                className={cn(
                                  "rounded-full px-2 py-0.5 text-[10px] font-semibold uppercase",
                                  V_STATUS_STYLE[c.verification_status] ?? "bg-slate-100 text-slate-600",
                                )}
                              >
                                {c.verification_status.replace("_", " ")}
                              </span>
                            </td>
                            <td className="px-3 py-2 text-right tabular-nums text-muted-foreground">
                              {fmt(eff?.before ?? null)}
                            </td>
                            <td className="px-3 py-2 text-right tabular-nums text-muted-foreground">
                              {fmt(eff?.after ?? null)}
                            </td>
                            <td
                              className={cn(
                                "px-3 py-2 text-right font-medium tabular-nums",
                                eff?.delta == null
                                  ? "text-muted-foreground"
                                  : eff.delta > 0
                                    ? "text-emerald-600"
                                    : eff.delta < 0
                                      ? "text-red-600"
                                      : "text-slate-500",
                              )}
                            >
                              {eff?.delta == null ? "—" : `${eff.delta > 0 ? "+" : ""}${eff.delta.toFixed(1)}`}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        )}
      </div>
    </div>
  );
}

function LegendDot({ color, label }: { color: string; label: string }) {
  return (
    <span className="inline-flex items-center gap-1">
      <span className="inline-block h-2.5 w-2.5 rounded-full" style={{ background: color }} />
      {label}
    </span>
  );
}

function LegendLine({ color, label }: { color: string; label: string }) {
  return (
    <span className="inline-flex items-center gap-1">
      <span
        className="inline-block h-0 w-5 border-t-2 border-dashed"
        style={{ borderColor: color }}
      />
      {label}
    </span>
  );
}
