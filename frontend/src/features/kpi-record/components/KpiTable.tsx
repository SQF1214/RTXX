import { Pencil, Trash2 } from "lucide-react";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { KpiCommonFields, MONTH_KEYS, MONTH_LABELS, KPI_TYPE_OPTIONS, actualKey, goalKey } from "../constants";
import { formatCellNumber } from "../form-helpers";

interface RowItem extends KpiCommonFields {
  id: number;
}

export function KpiTable<T extends RowItem>({
  rows,
  year,
  emptyText,
  onEdit,
  onDelete,
}: {
  rows: T[];
  year: number;
  emptyText: string;
  onEdit: (rec: T) => void;
  onDelete: (rec: T) => void;
}) {
  const [showYearSummary, setShowYearSummary] = useState(true);
  const [showMonthSummary, setShowMonthSummary] = useState(true);

  if (rows.length === 0) {
    return (
      <div className="rounded-md border bg-card px-6 py-10 text-center text-sm text-muted-foreground">
        {emptyText}
      </div>
    );
  }
  return (
    <div className="flex min-h-0 flex-col gap-2">
      <div className="flex flex-wrap items-center gap-2 text-xs">
        <span className="text-muted-foreground">Columns:</span>
        <ToggleButton active={showYearSummary} onClick={() => setShowYearSummary((v) => !v)}>
          {year - 2}-{year} YTD
        </ToggleButton>
        <ToggleButton active={showMonthSummary} onClick={() => setShowMonthSummary((v) => !v)}>
          12 Months
        </ToggleButton>
      </div>
      <div className="overflow-auto rounded-md border bg-card">
      <table className="w-full border-collapse text-sm">
        <thead className="sticky top-0 z-10 bg-muted/80 backdrop-blur">
          <tr className="text-left text-xs uppercase tracking-wide text-muted-foreground">
            <th className="px-3 py-2 w-56">KPI</th>
            <th className="px-2 py-2 w-20">Type</th>
            <th className="px-2 py-2 w-20">Owner</th>
            <th className="px-2 py-2 w-16">Unit</th>
            {showYearSummary ? (
              <>
                <th className="px-2 py-2 w-20 text-right">{year - 2}</th>
                <th className="px-2 py-2 w-20 text-right">{year - 1}</th>
                <th className="px-2 py-2 w-24 text-right">{year} YTD</th>
              </>
            ) : null}
            {showMonthSummary ? MONTH_KEYS.map((m) => (
              <th key={m} className="px-2 py-2 w-20 text-right">{MONTH_LABELS[m]}</th>
            )) : null}
            <th className="px-2 py-2 w-20 text-right">Actions</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((rec) => {
            const ytdActual = rec.ytd_actual;
            const ytdGoal = rec.ytd_goal;
            return (
              <tr key={rec.id} className="border-t align-top hover:bg-accent/40">
                <td className="px-3 py-2">
                  <div className="font-medium leading-tight">{rec.name}</div>
                  {rec.comments ? (
                    <div className="mt-0.5 line-clamp-1 text-xs text-muted-foreground">{rec.comments}</div>
                  ) : null}
                </td>
                <td className="px-2 py-2">
                  <span className={cn(
                    "rounded-sm px-1.5 py-0.5 text-[10px] font-medium uppercase tracking-wide",
                    rec.kpi_type === "daily" ? "bg-blue-500/15 text-blue-600 dark:text-blue-300" :
                    rec.kpi_type === "weekly" ? "bg-amber-500/15 text-amber-600 dark:text-amber-300" :
                    "bg-muted text-muted-foreground"
                  )}>
                    {KPI_TYPE_OPTIONS.find((o) => o.value === rec.kpi_type)?.label ?? rec.kpi_type}
                  </span>
                </td>
                <td className="px-2 py-2 text-xs text-muted-foreground">{rec.owner ?? ""}</td>
                <td className="px-2 py-2 text-xs text-muted-foreground">{rec.unit ?? ""}</td>
                {showYearSummary ? (
                  <>
                    <PrevYearCell actual={rec.prev_y2_actual} goal={rec.prev_y2_goal} />
                    <PrevYearCell actual={rec.prev_y1_actual} goal={rec.prev_y1_goal} />
                    <td className="px-2 py-2 text-right tabular-nums">
                      <div className="text-sm font-semibold">{formatCellNumber(ytdActual)}</div>
                      {ytdGoal !== null && ytdGoal !== undefined ? (
                        <div className="text-[10px] text-muted-foreground">/ {formatCellNumber(ytdGoal)}</div>
                      ) : null}
                    </td>
                  </>
                ) : null}
                {showMonthSummary ? MONTH_KEYS.map((m) => {
                  const actual = rec[actualKey(m)];
                  const goal = rec[goalKey(m)];
                  const offTrack = isOffTrack(actual, goal);
                  return (
                    <td key={m} className="px-2 py-2 text-right tabular-nums">
                      <div className={cn(
                        "text-sm",
                        actual === null || actual === undefined ? "text-muted-foreground/50" : "",
                        offTrack ? "text-destructive font-semibold" : ""
                      )}>
                        {formatCellNumber(actual ?? null)}
                      </div>
                      {goal !== null && goal !== undefined ? (
                        <div className="text-[10px] text-muted-foreground">/ {formatCellNumber(goal)}</div>
                      ) : null}
                    </td>
                  );
                }) : null}
                <td className="px-2 py-2 text-right">
                  <div className="inline-flex gap-1">
                    <Button size="sm" variant="ghost" onClick={() => onEdit(rec)} title="Edit">
                      <Pencil className="h-4 w-4" />
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => onDelete(rec)} title="Delete">
                      <Trash2 className="h-4 w-4 text-destructive" />
                    </Button>
                  </div>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
      </div>
    </div>
  );
}

function ToggleButton({
  active,
  onClick,
  children,
}: {
  active: boolean;
  onClick: () => void;
  children: React.ReactNode;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "rounded-full border px-2.5 py-1 text-xs font-medium transition-colors",
        active
          ? "border-primary bg-primary text-primary-foreground"
          : "border-border bg-background text-muted-foreground hover:bg-accent",
      )}
    >
      {active ? "Hide " : "Show "}
      {children}
    </button>
  );
}

function PrevYearCell({ actual, goal }: { actual: number | null; goal: number | null }) {
  return (
    <td className="px-2 py-2 text-right tabular-nums">
      <div className="text-sm">{formatCellNumber(actual)}</div>
      {goal !== null && goal !== undefined ? (
        <div className="text-[10px] text-muted-foreground">/ {formatCellNumber(goal)}</div>
      ) : null}
    </td>
  );
}

/** Heuristic: an actual is off-track when both actual and goal are set and the actual is worse than the goal.
 * Without knowing if higher-is-better or lower-is-better, we don't colorize directionally; we only mark
 * when actual is greater than goal AND value is a small "incident count" style metric. Keep it simple:
 * mark when actual >= 2 × goal (clearly out of bounds) so we don't false-flag everything.
 */
function isOffTrack(actual: number | null | undefined, goal: number | null | undefined): boolean {
  if (actual === null || actual === undefined || goal === null || goal === undefined) return false;
  if (goal === 0) return actual > 0;
  return actual >= goal * 2;
}
