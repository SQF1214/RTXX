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

/** Human-facing status label; the "acknowledged" backend state reads as "in progress". */
const STATUS_LABEL: Record<AlarmStatus, string> = {
  open: "open",
  acknowledged: "in progress",
  to_be_closed: "to be closed",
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
  const [showClosed, setShowClosed] = useState(false);
  const [hierarchy, setHierarchy] = useState<HierarchySelection>(DEFAULT_HIERARCHY);
  const [whyWhyAlarmId, setWhyWhyAlarmId] = useState<number | null>(null);

  const { data: allAlarms = [], isLoading, isFetching, refetch } = useQuery({
    queryKey: ["close-loop-alarms"],
    queryFn: () => listAlarms(undefined),
    refetchInterval: 10_000,
  });
  const scoped = applyHierarchyFilter(allAlarms, hierarchy);
  const statusCounts = {
    critical: scoped.filter(
      (alarm) =>
        alarm.severity === "critical" &&
        (alarm.status === "open" || alarm.status === "acknowledged"),
    ).length,
    warning: scoped.filter(
      (alarm) =>
        alarm.severity === "warning" &&
        (alarm.status === "open" || alarm.status === "acknowledged"),
    ).length,
    open: scoped.filter((a) => a.status === "open").length,
    acknowledged: scoped.filter((a) => a.status === "acknowledged").length,
    to_be_closed: scoped.filter((a) => a.status === "to_be_closed").length,
    closed: scoped.filter((a) => a.status === "closed").length,
  };
  const alarms = scoped.filter((alarm) =>
    showClosed
      ? alarm.status === "closed"
      : ["open", "acknowledged", "to_be_closed"].includes(alarm.status),
  );
  const displayRows = [...alarms].sort(
    (left, right) =>
      new Date(right.triggered_at).getTime() - new Date(left.triggered_at).getTime(),
  );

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
              KPI and Equipment Sensor alarms requiring operational attention.
            </p>
          </div>
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              void refetch();
            }}
            disabled={isFetching}
          >
            <RefreshCw className={cn("mr-1 h-4 w-4", isFetching && "animate-spin")} />
            Refresh
          </Button>
        </div>

        <div className="mt-4 grid grid-cols-3 gap-2 lg:grid-cols-6">
          <AlarmSummaryCard
            label="Red"
            value={statusCounts.critical}
            className="border-red-200 bg-red-50 text-red-700"
          />
          <AlarmSummaryCard
            label="Yellow"
            value={statusCounts.warning}
            className="border-amber-200 bg-amber-50 text-amber-700"
          />
          <AlarmSummaryCard
            label="Open"
            value={statusCounts.open}
            className="border-red-200 bg-red-50 text-red-700"
          />
          <AlarmSummaryCard
            label="In Progress"
            value={statusCounts.acknowledged}
            className="border-orange-200 bg-orange-50 text-orange-700"
          />
          <AlarmSummaryCard
            label="To Be Closed"
            value={statusCounts.to_be_closed}
            className="border-blue-200 bg-blue-50 text-blue-700"
          />
          <button
            type="button"
            onClick={() => setShowClosed((current) => !current)}
            aria-pressed={showClosed}
            title={
              showClosed
                ? "Return to Open, In Progress, and To Be Closed alarms"
                : "View Closed alarms"
            }
            className={cn(
              "rounded-lg border px-3 py-2 text-center transition hover:border-slate-400",
              showClosed
                ? "border-slate-600 bg-slate-700 text-white shadow-sm"
                : "border-slate-200 bg-slate-50 text-slate-700",
            )}
          >
            <div className="text-lg font-bold leading-none">
              {statusCounts.closed}
            </div>
            <div className="mt-1 text-[10px] font-semibold uppercase tracking-wide">
              Closed
            </div>
          </button>
        </div>

        <div className="mt-3">
          <HierarchyFilter
            rows={allAlarms}
            value={hierarchy}
            onChange={setHierarchy}
            leafLabel="Alarm"
            allLeafLabel="All Alarms"
          />
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto p-6">
        <div className="mb-3">
          <h2 className="text-sm font-semibold text-slate-700">
            {showClosed ? "Closed Alarm History" : "Active Alarm Queue"}
          </h2>
          {!showClosed ? (
            <p className="mt-0.5 text-xs text-muted-foreground">
              Open, In Progress, and To Be Closed alarms
            </p>
          ) : null}
        </div>
        {isLoading ? (
          <div className="text-sm text-muted-foreground">Loading...</div>
        ) : displayRows.length === 0 ? (
          <div className="rounded-md border border-dashed bg-white p-10 text-center text-sm text-muted-foreground">
            No alarm events.
          </div>
        ) : (
          <div className="overflow-visible rounded-md border bg-white">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-2 text-left">HPT / Machine</th>
                  <th className="px-4 py-2 text-left">Category</th>
                  <th className="px-4 py-2 text-left">KPI / Production Run</th>
                  <th className="px-4 py-2 text-left">Date</th>
                  <th className="px-4 py-2 text-left">Type</th>
                  <th className="px-4 py-2 text-left">Status</th>
                </tr>
              </thead>
              <tbody>
                {displayRows.map((alarm) => (
                    <AlarmRow
                      key={`kpi-${alarm.id}`}
                      alarm={alarm}
                      onOpen={() => navigate(`/close-loop/alarms/${alarm.id}`)}
                      onQuickClose={() => closeMut.mutate(alarm.id)}
                      onInvestigate={() =>
                        navigate(`/close-loop/alarms/${alarm.id}/investigation`)
                      }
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

function AlarmSummaryCard({
  label,
  value,
  className,
}: {
  label: string;
  value: number;
  className: string;
}) {
  return (
    <div className={cn("rounded-lg border px-3 py-2 text-center", className)}>
      <div className="text-lg font-bold leading-none">{value}</div>
      <div className="mt-1 truncate text-[10px] font-semibold uppercase tracking-wide">
        {label}
      </div>
    </div>
  );
}

function AlarmRow({
  alarm,
  onOpen,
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
  onOpen: () => void;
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
  void [
    linked,
    onQuickClose,
    onInvestigate,
    onWhyWhy,
    onOpenReport,
    onUnlink,
    onDelete,
    unlinking,
    deleting,
    closing,
    LinkedWhyWhy,
    RequiredActionButton,
    ResolveMenu,
    ClosedResolution,
    withUnit,
  ];
  return (
    <tr
      className="cursor-pointer border-t hover:bg-slate-50"
      onClick={onOpen}
      title="Open alarm details"
    >
      <td className="px-4 py-2">
        <AlarmLocation alarm={alarm} />
      </td>
      <td className="px-4 py-2">
        <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-700">
                  {alarm.source_type === "equipment_sensor" ? "Sensor Alarm" : "KPI Threshold"}
        </span>
      </td>
      <td className="px-4 py-2">
        <div className="font-medium">{alarm.kpi_name}</div>
        <div className="text-xs text-muted-foreground">{alarm.unit}</div>
        {alarm.source_type === "equipment_sensor" ? (
          <div className="mt-1 text-[11px] text-muted-foreground">
            {[alarm.function_location_name, alarm.equipment_name].filter(Boolean).join(" / ")}
            {alarm.primary_sensor_name
              ? ` · ${alarm.primary_sensor_name}${alarm.secondary_sensor_name ? ` vs ${alarm.secondary_sensor_name}` : ""}`
              : ""}
          </div>
        ) : null}
      </td>
      <td className="px-4 py-2 text-xs font-bold text-slate-700">
        {alarm.kpi_date ?? formatTime(alarm.triggered_at)}
      </td>
      <td className="px-4 py-2">
        {alarm.trigger_kind !== "single" ? (
          <span className="inline-flex items-center gap-1 text-xs font-medium text-purple-700">
            {alarm.trigger_kind === "consecutive_points"
              ? "Consecutive points"
              : alarm.trigger_kind === "continuous_duration"
                ? "Continuous duration"
                : alarm.trigger_kind === "exceedances_in_window"
                  ? "Window exceedances"
                  : "Escalation"}
            {alarm.escalation_count != null ? (
              <span className="text-[11px] text-muted-foreground">
                ({alarm.escalation_count}
                {alarm.escalation_window != null ? `/${alarm.escalation_window}` : ""} pts)
              </span>
            ) : null}
          </span>
        ) : (
          <span className="inline-flex items-center gap-1 text-xs font-medium text-slate-600">
            Single value
          </span>
        )}
      </td>
      <td className="px-4 py-2">
        <span
          className={cn(
            "rounded-full px-2 py-0.5 text-[11px] font-semibold uppercase",
            alarm.status === "open"
              ? "bg-red-100 text-red-700"
              : alarm.status === "closed"
                ? "bg-emerald-100 text-emerald-700"
                : alarm.status === "to_be_closed"
                  ? "bg-blue-100 text-blue-700"
                  : "bg-amber-100 text-amber-700"
          )}
        >
          {STATUS_LABEL[alarm.status]}
        </span>
        <div className="mt-1 text-[11px] text-muted-foreground">
          Duration: {formatAlarmDuration(alarm.triggered_at, alarm.recovered_at)}
        </div>
      </td>
    </tr>
  );
}

function formatAlarmDuration(startIso: string, endIso: string | null) {
  const seconds = Math.max(
    0,
    Math.floor(
      ((endIso ? new Date(endIso) : new Date()).getTime() -
        new Date(startIso).getTime()) /
        1000,
    ),
  );
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);
  const remainder = seconds % 60;
  return `${hours ? `${hours}h ` : ""}${minutes ? `${minutes}m ` : ""}${remainder}s`;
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
