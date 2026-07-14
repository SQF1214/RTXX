import { AlarmAction, AlarmPolicy } from "@/features/simulator/api";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";

const ACTION_OPTIONS: { value: AlarmAction; label: string }[] = [
  { value: "ack_close", label: "Acknowledge & close" },
  { value: "investigation", label: "Investigation report" },
  { value: "why_why", label: "Why-Why analysis" },
];

const selectClass =
  "h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-primary/30";

export const DEFAULT_ALARM_POLICY: AlarmPolicy = {
  red_action: "why_why",
  yellow_action: "ack_close",
  red_escalation_action: null,
  red_escalation_window: null,
  red_escalation_count: null,
  yellow_escalation_action: null,
  yellow_escalation_window: null,
  yellow_escalation_count: null,
};

export function policyFromThreshold(t: Partial<AlarmPolicy> | null | undefined): AlarmPolicy {
  return {
    red_action: t?.red_action ?? "why_why",
    yellow_action: t?.yellow_action ?? "ack_close",
    red_escalation_action: t?.red_escalation_action ?? null,
    red_escalation_window: t?.red_escalation_window ?? null,
    red_escalation_count: t?.red_escalation_count ?? null,
    yellow_escalation_action: t?.yellow_escalation_action ?? null,
    yellow_escalation_window: t?.yellow_escalation_window ?? null,
    yellow_escalation_count: t?.yellow_escalation_count ?? null,
  };
}

export function policyIsValid(p: AlarmPolicy): boolean {
  for (const sev of ["red", "yellow"] as const) {
    const action = p[`${sev}_escalation_action`];
    if (action) {
      const w = p[`${sev}_escalation_window`];
      const c = p[`${sev}_escalation_count`];
      if (!w || w < 1 || !c || c < 1 || c > w) return false;
    }
  }
  return true;
}

function parseNum(v: string): number | null {
  const t = v.trim();
  if (t === "") return null;
  const n = Number(t);
  return Number.isFinite(n) ? n : null;
}

function SeverityRow({
  severity,
  policy,
  onChange,
}: {
  severity: "red" | "yellow";
  policy: AlarmPolicy;
  onChange: (p: AlarmPolicy) => void;
}) {
  const isRed = severity === "red";
  const dot = isRed ? "bg-red-500" : "bg-amber-400";
  const label = isRed ? "Red (critical)" : "Yellow (warning)";
  const action = policy[`${severity}_action`];
  const escAction = policy[`${severity}_escalation_action`];
  const escWindow = policy[`${severity}_escalation_window`];
  const escCount = policy[`${severity}_escalation_count`];

  const set = (patch: Partial<AlarmPolicy>) => onChange({ ...policy, ...patch });
  const countLabel = isRed ? "red" : "yellow";

  return (
    <div className="rounded-md border bg-slate-50/50 p-3">
      <div className="flex flex-wrap items-center gap-2">
        <span className="flex min-w-32 items-center gap-1.5 text-xs font-medium text-slate-700">
          <span className={cn("inline-block h-2 w-2 rounded-full", dot)} />
          {label}
        </span>
        <Label className="text-xs text-muted-foreground">Required</Label>
        <select
          className={selectClass}
          value={action}
          onChange={(e) => set({ [`${severity}_action`]: e.target.value as AlarmAction })}
        >
          {ACTION_OPTIONS.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
      </div>

      <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
        <span>Escalate: if ≥</span>
        <Input
          className="h-8 w-16"
          type="number"
          min={1}
          disabled={!escAction}
          value={escCount ?? ""}
          placeholder="N"
          onChange={(e) => set({ [`${severity}_escalation_count`]: parseNum(e.target.value) })}
        />
        <span>of the last</span>
        <Input
          className="h-8 w-16"
          type="number"
          min={1}
          disabled={!escAction}
          value={escWindow ?? ""}
          placeholder="N"
          onChange={(e) => set({ [`${severity}_escalation_window`]: parseNum(e.target.value) })}
        />
        <span>data points are {countLabel}, require</span>
        <select
          className={selectClass}
          value={escAction ?? ""}
          onChange={(e) => {
            const v = (e.target.value || null) as AlarmAction | null;
            set({
              [`${severity}_escalation_action`]: v,
              ...(v == null
                ? { [`${severity}_escalation_window`]: null, [`${severity}_escalation_count`]: null }
                : {}),
            });
          }}
        >
          <option value="">No escalation</option>
          {ACTION_OPTIONS.filter((o) => o.value !== "ack_close").map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
      </div>
    </div>
  );
}

/**
 * Handling-workflow policy editor: per-severity required resolution action plus an
 * optional point-count escalation. Shared by the automatic and manual/computed
 * alarm threshold editors.
 */
export function AlarmPolicySection({
  policy,
  onChange,
}: {
  policy: AlarmPolicy;
  onChange: (p: AlarmPolicy) => void;
}) {
  return (
    <div className="flex flex-col gap-2">
      <p className="text-xs font-medium text-slate-600">Handling workflow</p>
      <SeverityRow severity="red" policy={policy} onChange={onChange} />
      <SeverityRow severity="yellow" policy={policy} onChange={onChange} />
    </div>
  );
}
