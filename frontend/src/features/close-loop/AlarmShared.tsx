import { ReactNode } from "react";
import { ArrowDownToLine, ArrowUpFromLine, Cpu, Users2 } from "lucide-react";
import { cn } from "@/lib/utils";
import type { AlarmEvent } from "@/features/close-loop/api";

export function formatTime(iso: string | null): string {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString();
}

export function machineLabel(alarm: AlarmEvent): string | null {
  if (alarm.machine_code && alarm.machine_name) return `${alarm.machine_code} · ${alarm.machine_name}`;
  return alarm.machine_code ?? alarm.machine_name ?? null;
}

/** Read-only summary of the alarm that an analysis is being written for. */
export function AlarmContextCard({ alarm }: { alarm: AlarmEvent }) {
  const isHigh = alarm.kind === "high";
  const machine = machineLabel(alarm);
  return (
    <div className="rounded-md border bg-white p-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="text-[11px] uppercase tracking-wide text-muted-foreground">
            {alarm.source_type === "equipment_sensor" ? "Sensor Alarm Rule" : "Alarm KPI"}
          </div>
          <div className="text-base font-semibold text-slate-800">
            {alarm.kpi_name} <span className="text-sm font-normal text-muted-foreground">({alarm.unit})</span>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-2">
        <span
          className={cn(
            "inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-medium",
            alarm.severity === "critical" ? "bg-red-50 text-red-600" : "bg-amber-50 text-amber-600"
          )}
        >
          {alarm.severity === "critical" ? "Red / critical" : "Yellow / warning"}
        </span>
        <span
          className={cn(
            "inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-medium",
            isHigh ? "bg-orange-50 text-orange-600" : "bg-blue-50 text-blue-600"
          )}
        >
          {isHigh ? <ArrowUpFromLine className="h-3.5 w-3.5" /> : <ArrowDownToLine className="h-3.5 w-3.5" />}
          {isHigh ? "High breach" : "Low breach"}
        </span>
        </div>
      </div>

      <dl className="mt-4 grid grid-cols-2 gap-x-6 gap-y-3 text-sm sm:grid-cols-3">
        <ContextItem label="Value">
          <span className="font-semibold tabular-nums text-slate-800">{alarm.value}</span>
        </ContextItem>
        <ContextItem label="Threshold">
          <span className="tabular-nums text-slate-600">{alarm.threshold_value}</span>
        </ContextItem>
        <ContextItem label="Triggered">
          <span className="text-slate-600">{formatTime(alarm.triggered_at)}</span>
        </ContextItem>
        <ContextItem label="Machine">
          {machine ? (
            <span className="flex items-center gap-1 text-slate-700">
              <Cpu className="h-3.5 w-3.5 text-slate-400" />
              {machine}
            </span>
          ) : (
            <span className="text-muted-foreground">—</span>
          )}
        </ContextItem>
        <ContextItem label="HPT">
          {alarm.hpt_name ? (
            <span className="flex items-center gap-1 text-slate-700">
              <Users2 className="h-3.5 w-3.5 text-slate-400" />
              {alarm.hpt_name}
            </span>
          ) : (
            <span className="text-muted-foreground">—</span>
          )}
        </ContextItem>
        <ContextItem label="Plant / MU">
          <span className="text-slate-600">
            {[alarm.plant_name, alarm.mu_name].filter(Boolean).join(" · ") || "—"}
          </span>
        </ContextItem>
      </dl>
    </div>
  );
}

function ContextItem({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <dt className="text-[11px] uppercase tracking-wide text-muted-foreground">{label}</dt>
      <dd className="mt-0.5">{children}</dd>
    </div>
  );
}

export function Field({
  label,
  required,
  hint,
  children,
}: {
  label: string;
  required?: boolean;
  hint?: string;
  children: ReactNode;
}) {
  return (
    <label className="block">
      <span className="flex items-center gap-1 text-sm font-medium text-slate-700">
        {label}
        {required ? <span className="text-red-500">*</span> : null}
      </span>
      {hint ? <span className="mt-0.5 block text-xs text-muted-foreground">{hint}</span> : null}
      <div className="mt-1.5">{children}</div>
    </label>
  );
}

export function TextArea({
  value,
  onChange,
  rows = 3,
  placeholder,
  disabled,
}: {
  value: string;
  onChange: (value: string) => void;
  rows?: number;
  placeholder?: string;
  disabled?: boolean;
}) {
  return (
    <textarea
      className={cn(
        "w-full rounded-md border border-input bg-background px-3 py-2 text-sm shadow-sm",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-1",
        "disabled:cursor-not-allowed disabled:opacity-60"
      )}
      rows={rows}
      value={value}
      placeholder={placeholder}
      disabled={disabled}
      onChange={(e) => onChange(e.target.value)}
    />
  );
}
