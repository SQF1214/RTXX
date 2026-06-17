import { ReactNode, useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  ArrowDownToLine,
  ArrowUpFromLine,
  CheckCircle2,
  ChevronDown,
  ClipboardList,
  Cpu,
  Eye,
  GitBranch,
  RefreshCw,
  Users2,
  Zap,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import {
  AlarmEvent,
  AlarmResolutionType,
  AlarmStatus,
  listAlarms,
  quickCloseAlarm,
} from "@/features/close-loop/api";

type StatusFilter = AlarmStatus | "all";

const FILTERS: { value: StatusFilter; label: string }[] = [
  { value: "open", label: "Open" },
  { value: "acknowledged", label: "Acknowledged" },
  { value: "closed", label: "Closed" },
  { value: "all", label: "All" },
];

const RESOLUTION_LABEL: Record<AlarmResolutionType, string> = {
  quick_close: "Acknowledged & closed",
  investigation: "Investigation report",
  why_why: "Why-why analysis",
};

export function CloseLoopPage() {
  const qc = useQueryClient();
  const navigate = useNavigate();
  const [filter, setFilter] = useState<StatusFilter>("open");

  const { data: alarms = [], isLoading, isFetching, refetch } = useQuery({
    queryKey: ["close-loop-alarms", filter],
    queryFn: () => listAlarms(filter === "all" ? undefined : filter),
    refetchInterval: 10_000,
  });

  const closeMut = useMutation({
    mutationFn: (id: number) => quickCloseAlarm(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["close-loop-alarms"] }),
  });

  const openCount = alarms.filter((a) => a.status === "open").length;

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <div className="border-b bg-background px-6 py-4">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="flex items-center gap-2 text-xl font-semibold text-slate-800">
              <AlertTriangle className="h-5 w-5 text-amber-500" />
              Alarm Monitoring
            </h1>
            <p className="mt-1 text-sm text-muted-foreground">
              Live alarm events raised when KPI values breach their configured thresholds.
            </p>
          </div>
          <Button variant="outline" size="sm" onClick={() => refetch()} disabled={isFetching}>
            <RefreshCw className={cn("mr-1 h-4 w-4", isFetching && "animate-spin")} />
            Refresh
          </Button>
        </div>

        <div className="mt-4 flex items-center gap-2">
          {FILTERS.map((f) => (
            <button
              key={f.value}
              type="button"
              onClick={() => setFilter(f.value)}
              className={cn(
                "rounded-full border px-3 py-1 text-xs font-medium transition-colors",
                filter === f.value
                  ? "border-primary bg-primary text-primary-foreground"
                  : "border-slate-200 bg-white text-slate-600 hover:bg-slate-50"
              )}
            >
              {f.label}
            </button>
          ))}
          {filter !== "acknowledged" && filter !== "closed" && openCount > 0 ? (
            <span className="ml-2 rounded-full bg-red-100 px-2 py-0.5 text-xs font-semibold text-red-700">
              {openCount} open
            </span>
          ) : null}
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto p-6">
        {isLoading ? (
          <div className="text-sm text-muted-foreground">Loading...</div>
        ) : alarms.length === 0 ? (
          <div className="rounded-md border border-dashed bg-white p-10 text-center text-sm text-muted-foreground">
            No alarm events. Configure thresholds in the Simulator and run live KPIs to generate alarms.
          </div>
        ) : (
          <div className="overflow-visible rounded-md border bg-white">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-2 text-left">Status</th>
                  <th className="px-4 py-2 text-left">KPI</th>
                  <th className="px-4 py-2 text-left">HPT / Machine</th>
                  <th className="px-4 py-2 text-left">Type</th>
                  <th className="px-4 py-2 text-right">Value</th>
                  <th className="px-4 py-2 text-right">Threshold</th>
                  <th className="px-4 py-2 text-left">Triggered</th>
                  <th className="px-4 py-2 text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {alarms.map((alarm) => (
                  <AlarmRow
                    key={alarm.id}
                    alarm={alarm}
                    onQuickClose={() => closeMut.mutate(alarm.id)}
                    onInvestigate={() => navigate(`/close-loop/alarms/${alarm.id}/investigation`)}
                    onWhyWhy={() => navigate(`/close-loop/alarms/${alarm.id}/why-why`)}
                    closing={closeMut.isPending && closeMut.variables === alarm.id}
                  />
                ))}
              </tbody>
            </table>
          </div>
        )}
        {closeMut.isError ? (
          <p className="mt-3 text-sm text-destructive">{(closeMut.error as Error).message}</p>
        ) : null}
      </div>
    </div>
  );
}

function AlarmRow({
  alarm,
  onQuickClose,
  onInvestigate,
  onWhyWhy,
  closing,
}: {
  alarm: AlarmEvent;
  onQuickClose: () => void;
  onInvestigate: () => void;
  onWhyWhy: () => void;
  closing: boolean;
}) {
  const isHigh = alarm.kind === "high";
  return (
    <tr className="border-t hover:bg-slate-50">
      <td className="px-4 py-2">
        <span
          className={cn(
            "rounded-full px-2 py-0.5 text-[11px] font-semibold uppercase",
            alarm.status === "open"
              ? "bg-red-100 text-red-700"
              : alarm.status === "closed"
                ? "bg-emerald-100 text-emerald-700"
                : "bg-slate-100 text-slate-500"
          )}
        >
          {alarm.status}
        </span>
        {alarm.recovered_at && alarm.status !== "closed" ? (
          <span className="ml-1 rounded-full bg-amber-100 px-2 py-0.5 text-[11px] font-semibold uppercase text-amber-700">
            Recovered
          </span>
        ) : null}
        {alarm.breach_count > 1 ? (
          <span className="ml-1 text-[11px] text-muted-foreground">×{alarm.breach_count}</span>
        ) : null}
      </td>
      <td className="px-4 py-2">
        <div className="font-medium">{alarm.kpi_name}</div>
        <div className="text-xs text-muted-foreground">{alarm.unit}</div>
      </td>
      <td className="px-4 py-2">
        <AlarmLocation alarm={alarm} />
      </td>
      <td className="px-4 py-2">
        <span
          className={cn(
            "inline-flex items-center gap-1 text-xs font-medium",
            isHigh ? "text-orange-600" : "text-blue-600"
          )}
        >
          {isHigh ? <ArrowUpFromLine className="h-3.5 w-3.5" /> : <ArrowDownToLine className="h-3.5 w-3.5" />}
          {isHigh ? "High" : "Low"}
        </span>
      </td>
      <td className="px-4 py-2 text-right font-semibold tabular-nums">{alarm.value}</td>
      <td className="px-4 py-2 text-right tabular-nums text-muted-foreground">{alarm.threshold_value}</td>
      <td className="px-4 py-2 text-xs text-muted-foreground">{formatTime(alarm.triggered_at)}</td>
      <td className="px-4 py-2">
        <div className="flex justify-end">
          {alarm.status === "closed" ? (
            <ClosedResolution alarm={alarm} onInvestigate={onInvestigate} onWhyWhy={onWhyWhy} />
          ) : (
            <ResolveMenu
              onQuickClose={onQuickClose}
              onInvestigate={onInvestigate}
              onWhyWhy={onWhyWhy}
              closing={closing}
            />
          )}
        </div>
      </td>
    </tr>
  );
}

function ResolveMenu({
  onQuickClose,
  onInvestigate,
  onWhyWhy,
  closing,
}: {
  onQuickClose: () => void;
  onInvestigate: () => void;
  onWhyWhy: () => void;
  closing: boolean;
}) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    function onDoc(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener("mousedown", onDoc);
    return () => document.removeEventListener("mousedown", onDoc);
  }, [open]);

  return (
    <div ref={ref} className="relative">
      <Button size="sm" variant="outline" disabled={closing} onClick={() => setOpen((v) => !v)}>
        Resolve
        <ChevronDown className="ml-1 h-4 w-4" />
      </Button>
      {open ? (
        <div className="absolute right-0 z-20 mt-1 w-60 overflow-hidden rounded-md border bg-white shadow-lg">
          <MenuItem
            icon={<ClipboardList className="h-4 w-4 text-sky-600" />}
            title="Investigation report"
            subtitle="Lightweight record"
            onClick={() => {
              setOpen(false);
              onInvestigate();
            }}
          />
          <MenuItem
            icon={<GitBranch className="h-4 w-4 text-violet-600" />}
            title="Why-why analysis"
            subtitle="Detailed root cause"
            onClick={() => {
              setOpen(false);
              onWhyWhy();
            }}
          />
          <div className="border-t" />
          <MenuItem
            icon={<Zap className="h-4 w-4 text-emerald-600" />}
            title="Acknowledge & close"
            subtitle="Quick close, no analysis"
            onClick={() => {
              setOpen(false);
              onQuickClose();
            }}
          />
        </div>
      ) : null}
    </div>
  );
}

function MenuItem({
  icon,
  title,
  subtitle,
  onClick,
}: {
  icon: ReactNode;
  title: string;
  subtitle: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex w-full items-start gap-2 px-3 py-2 text-left hover:bg-slate-50"
    >
      <span className="mt-0.5">{icon}</span>
      <span>
        <span className="block text-sm font-medium text-slate-700">{title}</span>
        <span className="block text-xs text-muted-foreground">{subtitle}</span>
      </span>
    </button>
  );
}

function ClosedResolution({
  alarm,
  onInvestigate,
  onWhyWhy,
}: {
  alarm: AlarmEvent;
  onInvestigate: () => void;
  onWhyWhy: () => void;
}) {
  const label = alarm.resolution_type ? RESOLUTION_LABEL[alarm.resolution_type] : "Closed";
  const viewable = alarm.resolution_type === "investigation" || alarm.resolution_type === "why_why";
  return (
    <div className="flex flex-col items-end gap-1">
      <span className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700">
        <CheckCircle2 className="h-3.5 w-3.5" />
        {label}
      </span>
      {viewable ? (
        <Button
          size="sm"
          variant="ghost"
          className="h-7 px-2 text-xs"
          onClick={alarm.resolution_type === "investigation" ? onInvestigate : onWhyWhy}
        >
          <Eye className="mr-1 h-3.5 w-3.5" />
          View
        </Button>
      ) : null}
    </div>
  );
}

function AlarmLocation({ alarm }: { alarm: AlarmEvent }) {
  const machineLabel =
    alarm.machine_code && alarm.machine_name
      ? `${alarm.machine_code} · ${alarm.machine_name}`
      : alarm.machine_code ?? alarm.machine_name;

  if (machineLabel) {
    return (
      <div className="flex flex-col gap-0.5">
        <span className="flex items-center gap-1 font-medium text-slate-700">
          <Cpu className="h-3.5 w-3.5 text-slate-400" />
          {machineLabel}
        </span>
        {alarm.hpt_name ? (
          <span className="flex items-center gap-1 text-xs text-muted-foreground">
            <Users2 className="h-3 w-3" />
            {alarm.hpt_name}
          </span>
        ) : null}
      </div>
    );
  }

  if (alarm.hpt_name) {
    return (
      <span className="flex items-center gap-1 font-medium text-slate-700">
        <Users2 className="h-3.5 w-3.5 text-slate-400" />
        {alarm.hpt_name}
      </span>
    );
  }

  const fallback = alarm.mu_name ?? alarm.plant_name;
  return fallback ? (
    <span className="text-xs text-muted-foreground">{fallback}</span>
  ) : (
    <span className="text-xs text-muted-foreground">—</span>
  );
}

function formatTime(iso: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString();
}
