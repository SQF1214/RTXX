import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { FileSearch, Loader2, Search } from "lucide-react";
import { cn } from "@/lib/utils";
import { InvestigationListItem, listInvestigations } from "@/features/close-loop/api";
import {
  DEFAULT_HIERARCHY,
  HierarchyFilter,
  HierarchySelection,
  applyHierarchyFilter,
} from "@/features/close-loop/HierarchyFilter";

type StatusFilter = "all" | "draft" | "submitted";

const STATUS_TABS: { key: StatusFilter; label: string }[] = [
  { key: "all", label: "All" },
  { key: "submitted", label: "Submitted" },
  { key: "draft", label: "Draft" },
];

function fmtDate(iso: string | null): string {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "—";
  return d.toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
}

function locationLabel(r: InvestigationListItem): string {
  const parts = [r.plant_name, r.mu_name, r.hpt_name, r.machine_code ?? r.machine_name].filter(Boolean);
  return parts.length ? parts.join(" / ") : "—";
}

/** Value with unit: no space before "%", a space before other units (e.g. min). */
function withUnit(value: number, unit: string): string {
  if (!unit) return String(value);
  return unit === "%" ? `${value}${unit}` : `${value} ${unit}`;
}

/**
 * Query list of the investigation reports generated from triggered alarms.
 * Each row links to the per-alarm Investigation Report editor.
 */
export function InvestigationReportListPage() {
  const navigate = useNavigate();
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("all");
  const [hierarchy, setHierarchy] = useState<HierarchySelection>(DEFAULT_HIERARCHY);
  const [search, setSearch] = useState("");

  const query = useQuery({
    queryKey: ["close-loop-investigations", statusFilter],
    queryFn: () => listInvestigations(statusFilter === "all" ? undefined : statusFilter),
  });
  const items = query.data ?? [];

  const filtered = useMemo(() => {
    const scoped = applyHierarchyFilter(items, hierarchy);
    const q = search.trim().toLowerCase();
    if (!q) return scoped;
    return scoped.filter((r) =>
      [r.kpi_name, r.responsible_person, locationLabel(r), r.problem_description]
        .filter(Boolean)
        .some((s) => s!.toLowerCase().includes(q)),
    );
  }, [items, hierarchy, search]);

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="flex flex-wrap items-center gap-3 border-b bg-background px-6 py-4">
        <div className="flex items-center gap-2">
          <FileSearch className="h-5 w-5 text-slate-500" />
          <h1 className="text-xl font-semibold">Investigation Reports</h1>
          <span className="text-xs text-muted-foreground">
            reports created from triggered alarms
          </span>
        </div>
        <div className="ml-auto flex items-center gap-2">
          <div className="flex items-center rounded-md border bg-background p-0.5">
            {STATUS_TABS.map((t) => (
              <button
                key={t.key}
                type="button"
                onClick={() => setStatusFilter(t.key)}
                className={cn(
                  "rounded px-2.5 py-1 text-xs font-medium transition-colors",
                  statusFilter === t.key ? "bg-slate-800 text-white" : "text-muted-foreground hover:bg-slate-100",
                )}
              >
                {t.label}
              </button>
            ))}
          </div>
          <div className="relative">
            <Search className="pointer-events-none absolute left-2 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-muted-foreground" />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search KPI, owner, location…"
              className="h-9 w-64 rounded-md border border-input bg-background pl-7 pr-2 text-sm outline-none focus:ring-2 focus:ring-ring"
            />
          </div>
        </div>
      </header>

      <div className="border-b bg-background px-6 py-3">
        <HierarchyFilter rows={items} value={hierarchy} onChange={setHierarchy} />
      </div>

      <div className="min-h-0 flex-1 overflow-auto p-6">
        {query.isLoading ? (
          <p className="flex items-center gap-2 text-sm text-muted-foreground">
            <Loader2 className="h-4 w-4 animate-spin" /> Loading…
          </p>
        ) : query.isError ? (
          <p className="text-sm text-destructive">{(query.error as Error).message}</p>
        ) : filtered.length === 0 ? (
          <div className="rounded-md border border-dashed p-8 text-center text-sm text-muted-foreground">
            {items.length === 0
              ? "No investigation reports yet. They are created when a triggered alarm is resolved with an Investigation Report."
              : "No reports match your search."}
          </div>
        ) : (
          <div className="overflow-hidden rounded-md border bg-white">
            <table className="w-full border-collapse text-sm">
              <thead>
                <tr className="bg-slate-50 text-left text-xs font-medium text-slate-500">
                  <th className="border-b px-3 py-2">KPI</th>
                  <th className="border-b px-3 py-2">Location</th>
                  <th className="border-b px-3 py-2">Severity</th>
                  <th className="border-b px-3 py-2 text-right">Reading</th>
                  <th className="border-b px-3 py-2">Triggered</th>
                  <th className="border-b px-3 py-2">Status</th>
                  <th className="border-b px-3 py-2">Responsible</th>
                  <th className="border-b px-3 py-2">Target</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((r) => (
                  <tr
                    key={r.id}
                    onClick={() => navigate(`/close-loop/alarms/${r.alarm_event_id}/investigation`)}
                    className="cursor-pointer border-b last:border-b-0 hover:bg-slate-50"
                  >
                    <td className="px-3 py-2">
                      <div className="font-medium text-slate-800">{r.kpi_name}</div>
                      {r.problem_description ? (
                        <div className="max-w-[22rem] truncate text-xs text-muted-foreground" title={r.problem_description}>
                          {r.problem_description}
                        </div>
                      ) : null}
                    </td>
                    <td className="px-3 py-2 text-xs text-muted-foreground">{locationLabel(r)}</td>
                    <td className="px-3 py-2">
                      <span
                        className={cn(
                          "rounded-full px-2 py-0.5 text-[11px] font-semibold",
                          r.severity === "critical" ? "bg-rose-50 text-rose-700" : "bg-amber-50 text-amber-700",
                        )}
                      >
                        {r.severity === "critical" ? "Critical" : "Warning"}
                      </span>
                    </td>
                    <td className="px-3 py-2 text-right tabular-nums">
                      <span className="font-semibold text-slate-800">{withUnit(r.value, r.unit)}</span>
                      <span className="text-xs text-muted-foreground"> vs {withUnit(r.threshold_value, r.unit)}</span>
                    </td>
                    <td className="px-3 py-2 text-xs text-muted-foreground">{fmtDate(r.triggered_at)}</td>
                    <td className="px-3 py-2">
                      <span
                        className={cn(
                          "rounded-full px-2 py-0.5 text-[11px] font-semibold",
                          r.status === "submitted" ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-600",
                        )}
                      >
                        {r.status === "submitted" ? "Submitted" : "Draft"}
                      </span>
                    </td>
                    <td className="px-3 py-2 text-xs text-slate-700">{r.responsible_person || "—"}</td>
                    <td className="px-3 py-2 text-xs text-muted-foreground">{fmtDate(r.target_date)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
