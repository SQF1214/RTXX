import { useEffect } from "react";
import { createPortal } from "react-dom";
import {
  X,
  Gauge,
  GanttChart,
  AlertTriangle,
  ArrowRight,
  Droplets,
  Weight,
} from "lucide-react";
import ReactECharts from "echarts-for-react";
import { cn } from "@/lib/utils";

// ── Sparkline helpers ────────────────────────────────────────────────────────

function makeSparklineOption(
  data: number[],
  color: string,
  unit: string,
  yMin?: number,
  yMax?: number,
) {
  return {
    animation: false,
    tooltip: { trigger: "axis" as const, valueFormatter: (v: number) => `${v} ${unit}` },
    grid: { top: 8, right: 4, bottom: 4, left: 4 },
    xAxis: { show: false, data: data.map((_, i) => i) },
    yAxis: { show: false, min: yMin, max: yMax, scale: yMin == null },
    series: [
      {
        type: "line" as const,
        data,
        smooth: true,
        showSymbol: false,
        lineStyle: { color, width: 1.5 },
        areaStyle: { color: { x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color }, { offset: 1, color: "rgba(255,255,255,0)" }] as any }, opacity: 0.18 },
      },
    ],
  };
}

function generateRecentSamples(min: number, max: number, count: number): number[] {
  const samples: number[] = [];
  let v = min + Math.random() * (max - min);
  for (let i = 0; i < count; i++) {
    v += (Math.random() - 0.5) * (max - min) * 0.15;
    v = Math.max(min, Math.min(max, v));
    samples.push(Math.round(v * 10) / 10);
  }
  return samples;
}

// ── Static demo data ─────────────────────────────────────────────────────────

type StepStatus = "running" | "waiting" | "fault";

const DEMO = {
  machineName: "Mixing Line #1",
  machineCode: "MIX-001",
  muName: "MU-1",
  hptName: "HPT-A",
  status: "Running" as const,

  /** 4-stage process */
  stages: [
    {
      key: "feeding",
      label: "Feeding",
      status: "running" as StepStatus,
      statusText: "In Progress",
      icon: Weight,
      params: [
        { label: "Carbon Black", set: 85, actual: 84.8, unit: "kg" },
        { label: "Process Oil", set: 22, actual: 22.1, unit: "kg" },
        { label: "Rubber", set: 140, actual: 139.7, unit: "kg" },
        { label: "Chemicals", set: 33, actual: 33.2, unit: "kg" },
      ],
    },
    {
      key: "mixing",
      label: "Mixing",
      status: "running" as StepStatus,
      statusText: "In Progress",
      icon: GanttChart,
      params: [
        { label: "Rotor Speed", set: 40, actual: 40, unit: "RPM" },
        { label: "Ram Pressure", set: 0.6, actual: 0.59, unit: "MPa" },
        { label: "Mix Time", set: 240, actual: 152, unit: "s" },
        { label: "Chamber Temp", set: 80, actual: 82, unit: "°C" },
      ],
    },
    {
      key: "discharge",
      label: "Discharge",
      status: "waiting" as StepStatus,
      statusText: "Standby",
      icon: Droplets,
      params: [
        { label: "Dump Temp", set: 150, actual: "--", unit: "°C" },
        { label: "Dump Energy", set: 18.5, actual: "--", unit: "kWh" },
        { label: "Batch Weight", set: 280, actual: "--", unit: "kg" },
        { label: "Mooney Visc.", set: 45, actual: "--", unit: "MU" },
      ],
    },
    {
      key: "downstream",
      label: "Downstream",
      status: "waiting" as StepStatus,
      statusText: "Standby",
      icon: Gauge,
      params: [
        { label: "Mill Gap", set: 8, actual: "--", unit: "mm" },
        { label: "Cooling Temp", set: 35, actual: "--", unit: "°C" },
        { label: "Belt Speed", set: 18, actual: "--", unit: "m/min" },
        { label: "Stacker Count", set: 0, actual: "--", unit: "pcs" },
      ],
    },
  ],

  kpis: [
    { label: "OEE", value: "85.2", unit: "%", sub: "Target 82%", onTrack: true },
    { label: "Output Rate", value: "52", unit: "batches/h", sub: "Target 48", onTrack: true },
    { label: "Cycle Time", value: "24", unit: "s", sub: "Target 28s", onTrack: true },
    { label: "Total Batches", value: "1,042", unit: "today", sub: "Plan 1,100", onTrack: true },
    { label: "Yield", value: "99.4", unit: "%", sub: "Target 99%", onTrack: true },
  ],

  alarms: [
    { code: "TMP-204", label: "Discharge temperature approaching upper limit", severity: "warning" as const },
    { code: "VIB-118", label: "Rotor bearing vibration elevated", severity: "warning" as const },
  ],

  currentBatch: { id: "B-1043", startTime: "14:32:05", elapsed: "2m 38s", progress: 58 },

  /** Sparkline chart data — static demo series. */
  charts: {
    tempTrend: generateRecentSamples(75, 95, 60),
    ramPressureTrend: generateRecentSamples(0.45, 0.7, 60),
    rotorSpeedTrend: generateRecentSamples(35, 44, 60),
    batchWeightTrend: generateRecentSamples(278, 282, 30),
  },

  equipment: [
    { name: "Main Motor", status: "Running", load: "87%", current: "215 A" },
    { name: "Ram Cylinder", status: "Active", load: "62%", current: "--" },
    { name: "Dust Collector", status: "Running", load: "45%", current: "12 A" },
    { name: "Oil Pump", status: "Running", load: "71%", current: "28 A" },
    { name: "Cooling Pump", status: "Running", load: "55%", current: "18 A" },
  ],

  recentBatches: [
    { batch: "B-1042", time: "14:28", weight: 279.5, temp: 147, status: "OK" },
    { batch: "B-1041", time: "14:24", weight: 280.2, temp: 149, status: "OK" },
    { batch: "B-1040", time: "14:20", weight: 278.8, temp: 146, status: "Warn" },
    { batch: "B-1039", time: "14:16", weight: 280.1, temp: 148, status: "OK" },
    { batch: "B-1038", time: "14:12", weight: 280.5, temp: 150, status: "OK" },
    { batch: "B-1037", time: "14:08", weight: 279.3, temp: 147, status: "OK" },
  ],
};

// ── Helpers ──────────────────────────────────────────────────────────────────

function stageBorder(s: StepStatus) {
  const m: Record<StepStatus, string> = {
    running: "border-emerald-400 bg-emerald-50/40",
    waiting: "border-slate-200 bg-white",
    fault: "border-red-300 bg-red-50/40",
  };
  return m[s];
}

// ── Main component ───────────────────────────────────────────────────────────

interface MixingMachineDetailProps {
  machineName: string;
  machineCode: string;
  onClose: () => void;
}

export function MixingMachineDetail({
  machineName,
  machineCode,
  onClose,
}: MixingMachineDetailProps) {
  useEffect(() => {
    const prev = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => { document.body.style.overflow = prev; };
  }, []);

  useEffect(() => {
    function onKey(e: KeyboardEvent) {
      if (e.key === "Escape") onClose();
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  return createPortal(
    <div
      className="fixed inset-0 z-[100] flex items-center justify-center bg-black/40 backdrop-blur-sm"
      onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}
    >
      <div
        className="flex h-[94vh] w-[1520px] max-w-[98vw] flex-col overflow-hidden rounded-md border bg-background shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        {/* ── Header ── */}
        <div className="flex shrink-0 items-center justify-between border-b px-6 py-3">
          <div className="flex items-center gap-4">
            <div>
              <div className="flex items-center gap-2.5">
                <h2 className="text-base font-semibold leading-tight truncate text-foreground">
                  {machineName}
                </h2>
                <span className="inline-flex items-center rounded-full bg-emerald-50 px-2 py-0.5 text-[11px] font-semibold text-emerald-700">
                  {DEMO.status}
                </span>
              </div>
              <div className="mt-0.5 flex items-center gap-3 text-xs text-muted-foreground">
                <span>{machineCode}</span>
                <span className="text-slate-300">|</span>
                <span>{DEMO.muName} · {DEMO.hptName}</span>
                <span className="text-slate-300">|</span>
                <span>Current Batch: <b className="text-foreground">{DEMO.currentBatch.id}</b></span>
                <span className="text-slate-300">|</span>
                <span>Elapsed: <b className="text-foreground">{DEMO.currentBatch.elapsed}</b></span>
              </div>
            </div>
          </div>
          <button
            onClick={onClose}
            className="flex h-8 w-8 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-slate-100 hover:text-foreground"
            title="Close (Esc)"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* ── Body: no-scroll 3-column ── */}
        <div className="flex flex-1 min-h-0">
          {/* LEFT: Stage details */}
          <div className="w-[340px] shrink-0 border-r bg-slate-50/60 p-4 flex flex-col gap-3">
            <h3 className="text-xs font-semibold uppercase text-muted-foreground tracking-wide">
              Process Stages
            </h3>
            {DEMO.stages.map((stage, i) => (
              <div
                key={stage.key}
                className={cn("rounded-md border-2 p-3", stageBorder(stage.status))}
              >
                <div className="flex items-center justify-between mb-2">
                  <div className="flex items-center gap-2">
                    <stage.icon className={cn(
                      "h-4 w-4",
                      stage.status === "running" ? "text-emerald-600" :
                      stage.status === "fault" ? "text-red-500" : "text-slate-400",
                    )} />
                    <span className="text-sm font-semibold text-foreground">
                      {i + 1}. {stage.label}
                    </span>
                  </div>
                  <span className={cn(
                    "inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold",
                    stage.status === "running"
                      ? "bg-emerald-50 text-emerald-700"
                      : stage.status === "fault"
                        ? "bg-red-50 text-red-700"
                        : "bg-slate-100 text-slate-500",
                  )}>
                    {stage.statusText}
                  </span>
                </div>
                <div className="space-y-1">
                  {stage.params.map((p) => (
                    <div
                      key={p.label}
                      className="flex items-center justify-between rounded bg-white/80 px-2 py-1 text-[11px]"
                    >
                      <span className="text-muted-foreground">{p.label}</span>
                      <div className="flex items-center gap-1.5">
                        <span className="text-slate-400">Set {p.set}</span>
                        <span className="font-semibold tabular-nums text-foreground">{p.actual}</span>
                        <span className="text-[10px] text-slate-400">{p.unit}</span>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>

          {/* CENTER: Flow + KPIs + Equipment */}
          <div className="flex-1 flex flex-col min-h-0 p-4 gap-3">
            {/* KPIs */}
            <div className="grid grid-cols-5 gap-2">
              {DEMO.kpis.map((kpi) => (
                <div key={kpi.label} className="flex flex-col rounded-md border bg-card p-3">
                  <div className="text-[11px] font-semibold uppercase text-muted-foreground truncate">
                    {kpi.label}
                  </div>
                  <div className="mt-1 flex items-baseline gap-1">
                    <span className="text-2xl font-bold leading-none tabular-nums text-foreground">
                      {kpi.value}
                    </span>
                    <span className="text-xs text-muted-foreground">{kpi.unit}</span>
                  </div>
                  <div className="mt-1 flex items-center gap-1.5">
                    <span className={cn(
                      "inline-block h-1.5 w-1.5 rounded-full",
                      kpi.onTrack ? "bg-emerald-500" : "bg-amber-500",
                    )} />
                    <span className="text-[10px] text-muted-foreground">{kpi.sub}</span>
                  </div>
                </div>
              ))}
            </div>

            {/* Trend Charts */}
            <div className="grid grid-cols-3 gap-2">
              {[
                { title: "Chamber Temp", unit: "°C", data: DEMO.charts.tempTrend, color: "#ef4444", yMin: 65, yMax: 100 },
                { title: "Ram Pressure", unit: "MPa", data: DEMO.charts.ramPressureTrend, color: "#6366f1", yMin: 0.4, yMax: 0.75 },
                { title: "Rotor Speed", unit: "RPM", data: DEMO.charts.rotorSpeedTrend, color: "#14b8a6", yMin: 30, yMax: 50 },
              ].map((c) => (
                <div key={c.title} className="rounded-md border bg-card p-3">
                  <div className="flex items-center justify-between mb-1">
                    <span className="text-[10px] font-semibold uppercase text-muted-foreground">{c.title}</span>
                    <span className="text-[11px] font-bold tabular-nums text-foreground">
                      {c.data[c.data.length - 1]} <span className="text-[10px] font-normal text-muted-foreground">{c.unit}</span>
                    </span>
                  </div>
                  <div className="h-[60px]">
                    <ReactECharts
                      option={makeSparklineOption(c.data, c.color, c.unit, c.yMin, c.yMax)}
                      notMerge
                      style={{ height: "100%", width: "100%" }}
                      opts={{ renderer: "canvas" }}
                    />
                  </div>
                </div>
              ))}
            </div>

            {/* Process Flow */}
            <div className="rounded-md border bg-card p-4">
              <h3 className="mb-4 text-xs font-semibold uppercase text-muted-foreground tracking-wide">
                Process Flow Status
              </h3>
              <div className="flex items-stretch">
                {DEMO.stages.map((stage, i) => (
                  <div key={stage.key} className="flex items-stretch">
                    <div className={cn(
                      "flex w-[170px] flex-col items-center rounded-md border-2 px-4 py-4 text-center",
                      stageBorder(stage.status),
                    )}>
                      <span className={cn(
                        "inline-block h-2 w-2 rounded-full mb-2",
                        stage.status === "running" ? "bg-emerald-500" :
                        stage.status === "fault" ? "bg-red-500" : "bg-slate-300",
                        stage.status === "running" && "animate-pulse",
                      )} />
                      <stage.icon className={cn(
                        "mb-2 h-8 w-8",
                        stage.status === "running" ? "text-foreground" :
                        stage.status === "fault" ? "text-red-500" : "text-slate-300",
                      )} />
                      <div className="text-sm font-semibold text-foreground">{stage.label}</div>
                      <div className="text-[10px] text-muted-foreground mt-0.5">{stage.statusText}</div>
                      <div className="mt-3 space-y-0.5 w-full">
                        {stage.params.slice(0, 2).map((p) => (
                          <div key={p.label} className="flex justify-between text-[10px]">
                            <span className="text-muted-foreground">{p.label}</span>
                            <span className="font-semibold tabular-nums text-foreground">
                              {p.actual} {p.unit}
                            </span>
                          </div>
                        ))}
                      </div>
                    </div>
                    {i < DEMO.stages.length - 1 ? (
                      <div className="flex w-8 shrink-0 items-center justify-center">
                        <ArrowRight className={cn(
                          "h-4 w-4",
                          stage.status === "running" && DEMO.stages[i + 1].status !== "fault"
                            ? "text-emerald-500"
                            : "text-slate-300",
                        )} />
                      </div>
                    ) : null}
                  </div>
                ))}
              </div>
              {/* Progress bar */}
              <div className="mt-4 border-t pt-3">
                <div className="flex items-center justify-between mb-1.5 text-xs">
                  <span className="font-medium text-foreground">
                    Batch {DEMO.currentBatch.id} — Mix Progress
                  </span>
                  <span className="font-semibold tabular-nums text-foreground">{DEMO.currentBatch.progress}%</span>
                </div>
                <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                  <div
                    className="h-full rounded-full bg-emerald-500 transition-all"
                    style={{ width: `${DEMO.currentBatch.progress}%` }}
                  />
                </div>
                <div className="mt-1 flex justify-between text-[10px] text-muted-foreground">
                  <span>Start {DEMO.currentBatch.startTime}</span>
                  <span>Est. remaining 1m 52s</span>
                </div>
              </div>
            </div>

            {/* Equipment Status */}
            <div className="rounded-md border bg-card p-4 flex-1">
              <h3 className="mb-2 text-xs font-semibold uppercase text-muted-foreground tracking-wide">
                Equipment Status
              </h3>
              <table className="w-full text-xs">
                <thead>
                  <tr className="border-b text-left text-[10px] font-semibold uppercase text-muted-foreground">
                    <th className="pb-1.5 pr-2">Equipment</th>
                    <th className="pb-1.5 pr-2">Status</th>
                    <th className="pb-1.5 pr-2 text-right">Load</th>
                    <th className="pb-1.5 text-right">Current</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-50">
                  {DEMO.equipment.map((eq) => (
                    <tr key={eq.name}>
                      <td className="py-1.5 pr-2 text-foreground">{eq.name}</td>
                      <td className="py-1.5 pr-2">
                        <span className="inline-flex items-center gap-1.5">
                          <span className="inline-block h-1.5 w-1.5 rounded-full bg-emerald-500" />
                          <span className="text-emerald-700">{eq.status}</span>
                        </span>
                      </td>
                      <td className="py-1.5 pr-2 text-right tabular-nums text-foreground">{eq.load}</td>
                      <td className="py-1.5 text-right tabular-nums text-foreground">{eq.current}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* RIGHT: Alarms + Batches + Timeline */}
          <div className="w-[320px] shrink-0 border-l bg-slate-50/60 p-4 flex flex-col gap-3">
            {/* Alarms */}
            <div className="rounded-md border bg-card p-3">
              <div className="flex items-center gap-2 mb-2">
                <AlertTriangle className="h-3.5 w-3.5 text-amber-500" />
                <h3 className="text-xs font-semibold uppercase text-muted-foreground">Alarms</h3>
                <span className="ml-auto rounded-full bg-amber-50 px-2 py-0.5 text-[10px] font-semibold text-amber-700">
                  {DEMO.alarms.length}
                </span>
              </div>
              {DEMO.alarms.length === 0 ? (
                <p className="text-xs text-muted-foreground py-1">No active alarms</p>
              ) : (
                <div className="space-y-1.5">
                  {DEMO.alarms.map((a) => (
                    <div key={a.code} className="rounded bg-amber-50/70 px-2.5 py-2">
                      <div className="flex items-center gap-2">
                        <span className="inline-block h-1.5 w-1.5 shrink-0 rounded-full bg-amber-500" />
                        <span className="text-[10px] font-bold text-amber-600">{a.code}</span>
                      </div>
                      <p className="mt-0.5 text-[11px] text-slate-600">{a.label}</p>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* Batch Weight Trend */}
            <div className="rounded-md border bg-card p-3">
              <div className="flex items-center justify-between mb-1">
                <h3 className="text-xs font-semibold uppercase text-muted-foreground">Batch Weight Trend</h3>
                <span className="text-[11px] font-bold tabular-nums text-foreground">
                  280.2 <span className="text-[10px] font-normal text-muted-foreground">kg avg</span>
                </span>
              </div>
              <div className="h-[72px]">
                <ReactECharts
                  option={makeSparklineOption(DEMO.charts.batchWeightTrend, "#6366f1", "kg", 277, 283)}
                  notMerge
                  style={{ height: "100%", width: "100%" }}
                  opts={{ renderer: "canvas" }}
                />
              </div>
            </div>

            {/* Recent Batches */}
            <div className="rounded-md border bg-card p-3 flex-1">
              <h3 className="mb-2 text-xs font-semibold uppercase text-muted-foreground">
                Recent Batches
              </h3>
              <table className="w-full text-xs">
                <thead>
                  <tr className="border-b text-left text-[10px] font-semibold uppercase text-muted-foreground">
                    <th className="pb-1.5">Batch</th>
                    <th className="pb-1.5">Time</th>
                    <th className="pb-1.5 text-right">Wt</th>
                    <th className="pb-1.5 text-right">Temp</th>
                    <th className="pb-1.5 text-center">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-50">
                  {DEMO.recentBatches.map((b) => (
                    <tr key={b.batch}>
                      <td className="py-1 font-medium text-foreground">{b.batch}</td>
                      <td className="py-1 text-muted-foreground">{b.time}</td>
                      <td className="py-1 text-right tabular-nums text-foreground">{b.weight}</td>
                      <td className="py-1 text-right tabular-nums text-foreground">{b.temp}</td>
                      <td className="py-1 text-center">
                        <span className={cn(
                          "inline-block rounded-full px-1.5 py-0.5 text-[9px] font-semibold",
                          b.status === "OK"
                            ? "bg-emerald-50 text-emerald-700"
                            : "bg-amber-50 text-amber-700",
                        )}>
                          {b.status}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {/* Cycle Timeline */}
            <div className="rounded-md border bg-card p-3">
              <h3 className="mb-2 text-xs font-semibold uppercase text-muted-foreground">
                Cycle Timeline
              </h3>
              <div className="space-y-1">
                {DEMO.stages.map((stage, i) => (
                  <div key={stage.key} className="flex items-center gap-2.5">
                    <div className="flex flex-col items-center">
                      <span className={cn(
                        "inline-block h-2.5 w-2.5 rounded-full border-2",
                        stage.status === "running" ? "border-emerald-500 bg-emerald-500" :
                        stage.status === "fault" ? "border-red-500 bg-red-500" :
                        "border-slate-300 bg-white",
                      )} />
                      {i < DEMO.stages.length - 1 && <div className="h-4 w-px bg-slate-200" />}
                    </div>
                    <div className="flex-1 flex items-center justify-between rounded bg-white px-2.5 py-1 border border-slate-100">
                      <span className="text-xs text-foreground">{stage.label}</span>
                      <span className={cn(
                        "text-[10px] font-semibold",
                        stage.status === "running" ? "text-emerald-600" :
                        stage.status === "fault" ? "text-red-500" : "text-muted-foreground",
                      )}>
                        {stage.statusText}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>,
    document.body,
  );
}

export default MixingMachineDetail;
