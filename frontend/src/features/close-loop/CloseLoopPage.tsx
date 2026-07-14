import { ReactNode, useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  CheckCircle2,
  ChevronDown,
  ClipboardList,
  Cpu,
  Eye,
  RefreshCw,
  Trash2,
  Users2,
  Zap,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import {
  AlarmEvent,
  AlarmAction,
  AlarmResolutionType,
  AlarmStatus,
  deleteAlarm,
  listAlarms,
  quickCloseAlarm,
  unlinkWhyWhyReport,
} from "@/features/close-loop/api";
import { WhyWhyLinkDialog } from "@/features/close-loop/WhyWhyLinkDialog";
import {
  DEFAULT_HIERARCHY,
  HierarchyFilter,
  HierarchySelection,
  applyHierarchyFilter,
} from "@/features/close-loop/HierarchyFilter";

type StatusFilter = AlarmStatus | "all";

const FILTERS: { value: StatusFilter; label: string }[] = [
  { value: "open", label: "Open" },
  { value: "acknowledged", label: "In Progress" },
  { value: "closed", label: "Closed" },
  { value: "all", label: "All" },
];

/** Human-facing status label; the "acknowledged" backend state reads as "in progress". */
const STATUS_LABEL: Record<AlarmStatus, string> = {
  open: "open",
  acknowledged: "in progress",
  closed: "closed",
};

const RESOLUTION_LABEL: Record<AlarmResolutionType, string> = {
  quick_close: "Closed",
  investigation: "Investigation report",
  why_why: "Why-why analysis",
  whywhy_report: "Why-Why report",
};

export function CloseLoopPage() {
  const qc = useQueryClient();
  const navigate = useNavigate();
  const [filter, setFilter] = useState<StatusFilter>("open");
  const [hierarchy, setHierarchy] = useState<HierarchySelection>(DEFAULT_HIERARCHY);
  const [whyWhyAlarmId, setWhyWhyAlarmId] = useState<number | null>(null);

  const { data: allAlarms = [], isLoading, isFetching, refetch } = useQuery({
    queryKey: ["close-loop-alarms"],
    queryFn: () => listAlarms(undefined),
    refetchInterval: 10_000,
  });

  const scoped = applyHierarchyFilter(allAlarms, hierarchy);
  const statusCounts: Record<StatusFilter, number> = {
    open: scoped.filter((a) => a.status === "open").length,
    acknowledged: scoped.filter((a) => a.status === "acknowledged").length,
    closed: scoped.filter((a) => a.status === "closed").length,
    all: scoped.length,
  };
  const alarms = filter === "all" ? scoped : scoped.filter((a) => a.status === filter);

  const closeMut = useMutation({
    mutationFn: (id: number) => quickCloseAlarm(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["close-loop-alarms"] }),
  });

  const unlinkMut = useMutation({
    mutationFn: (id: number) => unlinkWhyWhyReport(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["close-loop-alarms"] }),
  });

  const deleteMut = useMutation({
    mutationFn: (id: number) => deleteAlarm(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["close-loop-alarms"] }),
  });

  const openReport = (reportId: number | null) =>
    navigate(reportId != null ? `/close-loop/why-why?report=${reportId}` : "/close-loop/why-why");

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
                "inline-flex items-center gap-2 rounded-lg border px-4 py-2 text-sm font-semibold transition-colors",
                filter === f.value
                  ? "border-primary bg-primary text-primary-foreground"
                  : "border-slate-200 bg-white text-slate-600 hover:bg-slate-50"
              )}
            >
              {f.label}
              <span
                className={cn(
                  "inline-flex min-w-[1.5rem] justify-center rounded-full px-1.5 py-0.5 text-xs font-bold",
                  filter === f.value ? "bg-white/25 text-primary-foreground" : "bg-slate-100 text-slate-600",
                )}
              >
                {statusCounts[f.value]}
              </span>
            </button>
          ))}
        </div>

        <div className="mt-3">
          <HierarchyFilter rows={allAlarms} value={hierarchy} onChange={setHierarchy} />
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
                  <th className="px-4 py-2 text-left">HPT / Machine</th>
                  <th className="px-4 py-2 text-left">KPI</th>
                  <th className="px-4 py-2 text-left">Date</th>
                  <th className="px-4 py-2 text-left">Severity</th>
                  <th className="px-4 py-2 text-left">Type</th>
                  <th className="px-4 py-2 text-right">Value</th>
                  <th className="px-4 py-2 text-right">Threshold</th>
                  <th className="px-4 py-2 text-left">Status</th>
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
                    onWhyWhy={() => setWhyWhyAlarmId(alarm.id)}
                    onOpenReport={() => openReport(alarm.whywhy_report_id)}
                    onUnlink={() => unlinkMut.mutate(alarm.id)}
                    onDelete={() => deleteMut.mutate(alarm.id)}
                    unlinking={unlinkMut.isPending && unlinkMut.variables === alarm.id}
                    deleting={deleteMut.isPending && deleteMut.variables === alarm.id}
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

      {whyWhyAlarmId != null ? (
        <WhyWhyLinkDialog
          alarmId={whyWhyAlarmId}
          onClose={() => setWhyWhyAlarmId(null)}
          onLinked={(reportId) => {
            setWhyWhyAlarmId(null);
            openReport(reportId);
          }}
        />
      ) : null}
    </div>
  );
}

function AlarmRow({
  alarm,
  onQuickClose,
  onInvestigate,
  onWhyWhy,
  onOpenReport,
  onUnlink,
  onDelete,
  unlinking,
  deleting,
  closing,
}: {
  alarm: AlarmEvent;
  onQuickClose: () => void;
  onInvestigate: () => void;
  onWhyWhy: () => void;
  onOpenReport: () => void;
  onUnlink: () => void;
  onDelete: () => void;
  unlinking: boolean;
  deleting: boolean;
  closing: boolean;
}) {
  const linked = alarm.whywhy_report_id != null && alarm.status !== "closed";
  return (
    <tr className="border-t hover:bg-slate-50">
      <td className="px-4 py-2">
        <AlarmLocation alarm={alarm} />
      </td>
      <td className="px-4 py-2">
        <div className="font-medium">{alarm.kpi_name}</div>
        <div className="text-xs text-muted-foreground">{alarm.unit}</div>
      </td>      <td className="px-4 py-2 text-xs font-bold text-slate-700">{alarm.kpi_date ?? formatTime(alarm.triggered_at)}</td>      <td className="px-4 py-2">
        <span
          className={cn(
            "rounded-full px-2 py-0.5 text-[11px] font-semibold uppercase",
            alarm.severity === "critical" ? "bg-red-100 text-red-700" : "bg-amber-100 text-amber-700"
          )}
        >
          {alarm.severity === "critical" ? "Red" : "Yellow"}
        </span>
      </td>
      <td className="px-4 py-2">
        {alarm.trigger_kind === "escalation" ? (
          <span className="inline-flex items-center gap-1 text-xs font-medium text-purple-700">
            Escalation
            {alarm.escalation_count != null ? (
              <span className="text-[11px] text-muted-foreground">
                ({alarm.escalation_count}
                {alarm.escalation_window != null ? `/${alarm.escalation_window}` : ""} pts)
              </span>
            ) : null}
          </span>
        ) : (
          <span
            className={cn(
              "inline-flex items-center gap-1 text-xs font-medium",
              alarm.severity === "critical" ? "text-red-600" : "text-amber-600",
            )}
          >
            Single value
            <span className="text-[11px] text-muted-foreground">
              ({alarm.severity === "critical" ? "Red" : "Yellow"})
            </span>
          </span>
        )}
      </td>
      <td className="px-4 py-2 text-right font-semibold tabular-nums">{withUnit(alarm.value, alarm.unit)}</td>
      <td className="px-4 py-2 text-right text-xs tabular-nums">
        {alarm.red_value != null ? (
          <div className="text-red-600">R {alarm.red_value.toFixed(1)}</div>
        ) : null}
        {alarm.yellow_value != null ? (
          <div className="text-amber-600">Y {alarm.yellow_value.toFixed(1)}</div>
        ) : null}
        {alarm.red_value == null && alarm.yellow_value == null ? (
          <span className="text-muted-foreground">{alarm.threshold_value.toFixed(1)}</span>
        ) : null}
      </td>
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
          {STATUS_LABEL[alarm.status]}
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
        <div className="flex items-center justify-end gap-1">
          {alarm.status === "closed" ? (
            <ClosedResolution alarm={alarm} onInvestigate={onInvestigate} onOpenReport={onOpenReport} />
          ) : linked ? (
            <LinkedWhyWhy
              alarm={alarm}
              onOpenReport={onOpenReport}
              onUnlink={onUnlink}
              unlinking={unlinking}
            />
          ) : alarm.required_action ? (
            <RequiredActionButton
              action={alarm.required_action}
              onQuickClose={onQuickClose}
              onInvestigate={onInvestigate}
              onWhyWhy={onWhyWhy}
              closing={closing}
            />
          ) : (
            <ResolveMenu
              onQuickClose={onQuickClose}
              onInvestigate={onInvestigate}
              onWhyWhy={onWhyWhy}
              closing={closing}
            />
          )}
          <Button
            size="sm"
            variant="ghost"
            className="h-7 px-2 text-xs text-muted-foreground hover:text-destructive"
            title="Delete alarm"
            disabled={deleting}
            onClick={onDelete}
          >
            <Trash2 className="h-3.5 w-3.5" />
          </Button>
        </div>
      </td>
    </tr>
  );
}

function LinkedWhyWhy({
  alarm,
  onOpenReport,
  onUnlink,
  unlinking,
}: {
  alarm: AlarmEvent;
  onOpenReport: () => void;
  onUnlink: () => void;
  unlinking: boolean;
}) {
  const completed = alarm.whywhy_report_status === "completed";
  return (
    <div className="flex flex-col items-end gap-1">
      <span
        className={cn(
          "inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-semibold uppercase",
          completed ? "bg-emerald-100 text-emerald-700" : "bg-violet-100 text-violet-700"
        )}
      >
        <FiveY className="text-[11px]" />
        Why-Why · {alarm.whywhy_report_status ?? "linked"}
      </span>
      <div className="flex items-center gap-1">
        <Button size="sm" variant="ghost" className="h-7 px-2 text-xs" onClick={onOpenReport}>
          <Eye className="mr-1 h-3.5 w-3.5" />
          Open report
        </Button>
        <Button
          size="sm"
          variant="ghost"
          className="h-7 px-2 text-xs text-muted-foreground"
          disabled={unlinking}
          onClick={onUnlink}
        >
          Unlink
        </Button>
      </div>
    </div>
  );
}

function RequiredActionButton({
  action,
  onQuickClose,
  onInvestigate,
  onWhyWhy,
  closing,
}: {
  action: AlarmAction;
  onQuickClose: () => void;
  onInvestigate: () => void;
  onWhyWhy: () => void;
  closing: boolean;
}) {
  if (action === "ack_close") {
    return (
      <Button size="sm" variant="outline" disabled={closing} onClick={onQuickClose}>
        <Zap className="mr-1 h-4 w-4 text-emerald-600" />
        Acknowledge & close
      </Button>
    );
  }
  if (action === "investigation") {
    return (
      <Button size="sm" variant="outline" onClick={onInvestigate}>
        <ClipboardList className="mr-1 h-4 w-4 text-sky-600" />
        Investigation report
      </Button>
    );
  }
  return (
    <Button size="sm" variant="outline" onClick={onWhyWhy}>
      <FiveY className="mr-1 text-sm" />
      Start Why-Why
    </Button>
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
            icon={<FiveY className="text-sm" />}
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
  onOpenReport,
}: {
  alarm: AlarmEvent;
  onInvestigate: () => void;
  onOpenReport: () => void;
}) {
  const label = alarm.resolution_type ? RESOLUTION_LABEL[alarm.resolution_type] : "Closed";
  const viewable =
    alarm.resolution_type === "investigation" ||
    (alarm.resolution_type === "whywhy_report" && alarm.whywhy_report_id != null);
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
          onClick={alarm.resolution_type === "investigation" ? onInvestigate : onOpenReport}
        >
          <Eye className="mr-1 h-3.5 w-3.5" />
          View
        </Button>
      ) : null}
    </div>
  );
}

/** Red "5Y" wordmark used in place of a Why-Why icon (5 Whys). */
function FiveY({ className }: { className?: string }) {
  return <span className={cn("font-bold leading-none tracking-tight text-rose-600", className)}>5Y</span>;
}

/** Value with its unit: no space before "%", a space before other units. */
function withUnit(value: number, unit: string): string {
  if (!unit) return String(value);
  return unit === "%" ? `${value}${unit}` : `${value} ${unit}`;
}

function AlarmLocation({ alarm }: { alarm: AlarmEvent }) {
  const machineLabel = alarm.machine_name ?? alarm.machine_code;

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
