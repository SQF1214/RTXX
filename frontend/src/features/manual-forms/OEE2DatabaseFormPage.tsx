import { useEffect, useMemo, useRef, useState } from "react";
import type React from "react";
import { useNavigate } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Database, Loader2, Save } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { TriggerAlertsButton } from "@/features/manual-forms/TriggerAlertsButton";
import { FormEntryItem, getFormAreaGrid, submitFormInputEntries, RowThreshold } from "@/features/manual-forms/api";
import { listBusinessAreas } from "@/features/simulator/api";

const AREA_NAME = "Production";

const cellKey = (kpiId: number, day: number) => `${kpiId}:${day}`;

/**
 * Alarm band of a value against its row threshold, mirroring the backend
 * evaluation (`services/simulator.py`): strictly beyond crit → "crit",
 * strictly beyond warn → "warn", otherwise "ok".
 */
function cellBand(raw: string, t?: RowThreshold | null): "crit" | "warn" | "ok" {
  if (!t) return "ok";
  const v = Number(raw);
  if (raw.trim() === "" || !Number.isFinite(v)) return "ok";
  if ((t.crit_high != null && v > t.crit_high) || (t.crit_low != null && v < t.crit_low)) return "crit";
  if ((t.warn_high != null && v > t.warn_high) || (t.warn_low != null && v < t.warn_low)) return "warn";
  return "ok";
}

function currentYearMonth(): { year: number; month: number } {
  const now = new Date();
  return { year: now.getFullYear(), month: now.getMonth() + 1 };
}

/**
 * Daily entry grid for the OEE2 Database area, scoped to a KPI owner level: one
 * row per manual input KPI (owned by `ownerKind`), one column per day of the
 * selected month. Backs the split machine-level and HPT-level OEE2 forms.
 */
function Oee2AreaFormPage({
  ownerKind,
  title,
  subtitle,
  footnote,
}: {
  ownerKind: "machine" | "hpt";
  title: string;
  subtitle: string;
  footnote: string;
}) {
  const navigate = useNavigate();
  const qc = useQueryClient();
  const [{ year, month }, setPeriod] = useState(currentYearMonth);

  const { data: areas = [], isLoading: areasLoading } = useQuery({
    queryKey: ["simulator-business-areas-all"],
    queryFn: () => listBusinessAreas(true),
  });
  const area = areas.find((a) => a.name.toLowerCase() === AREA_NAME.toLowerCase());

  const gridQuery = useQuery({
    queryKey: ["form-area-grid", area?.id, ownerKind, year, month],
    queryFn: () => getFormAreaGrid(area!.id, year, month, ownerKind),
    enabled: area != null,
  });
  const grid = gridQuery.data;

  const [draft, setDraft] = useState<Record<string, string>>({});
  const [original, setOriginal] = useState<Record<string, string>>({});

  // Rectangular cell selection for mass copy / paste (spreadsheet-style).
  const [anchor, setAnchor] = useState<{ r: number; c: number } | null>(null);
  const [focusCell, setFocusCell] = useState<{ r: number; c: number } | null>(null);
  const selecting = useRef(false);

  useEffect(() => {
    const up = () => {
      selecting.current = false;
    };
    window.addEventListener("mouseup", up);
    return () => window.removeEventListener("mouseup", up);
  }, []);

  const rect = useMemo(() => {
    if (!anchor) return null;
    const f = focusCell ?? anchor;
    return {
      r1: Math.min(anchor.r, f.r),
      r2: Math.max(anchor.r, f.r),
      c1: Math.min(anchor.c, f.c),
      c2: Math.max(anchor.c, f.c),
    };
  }, [anchor, focusCell]);

  const inSel = (r: number, c: number) =>
    !!rect && r >= rect.r1 && r <= rect.r2 && c >= rect.c1 && c <= rect.c2;
  const multiSel = !!rect && (rect.r1 !== rect.r2 || rect.c1 !== rect.c2);

  useEffect(() => {
    if (!grid) return;
    const next: Record<string, string> = {};
    for (const r of grid.rows) {
      for (const [day, value] of Object.entries(r.values)) {
        next[cellKey(r.kpi_definition_id, Number(day))] = String(value);
      }
    }
    setDraft(next);
    setOriginal(next);
  }, [grid]);

  const today = new Date();
  const todayDay =
    today.getFullYear() === year && today.getMonth() + 1 === month ? today.getDate() : null;
  const days = useMemo(
    () => (grid ? Array.from({ length: grid.days_in_month }, (_, i) => i + 1) : []),
    [grid],
  );

  const dirty = useMemo(() => {
    const keys = new Set([...Object.keys(draft), ...Object.keys(original)]);
    for (const k of keys) if ((draft[k] ?? "").trim() !== (original[k] ?? "").trim()) return true;
    return false;
  }, [draft, original]);

  const invalidCells = useMemo(() => {
    const bad = new Set<string>();
    for (const [k, v] of Object.entries(draft)) {
      const t = v.trim();
      if (t !== "" && !Number.isFinite(Number(t))) bad.add(k);
    }
    return bad;
  }, [draft]);

  // Cmd/Ctrl+C: copy the selected rectangle as TSV (tab between columns, newline
  // between rows). Single-cell selections fall through to the normal input copy.
  const handleGridKeyDown = (e: React.KeyboardEvent<HTMLDivElement>) => {
    if (!(e.metaKey || e.ctrlKey) || e.key.toLowerCase() !== "c" || !rect || !grid || !multiSel) return;
    const lines: string[] = [];
    for (let r = rect.r1; r <= rect.r2; r++) {
      const row = grid.rows[r];
      const cols: string[] = [];
      for (let c = rect.c1; c <= rect.c2; c++) cols.push(draft[cellKey(row.kpi_definition_id, days[c])] ?? "");
      lines.push(cols.join("\t"));
    }
    void navigator.clipboard.writeText(lines.join("\n"));
    e.preventDefault();
  };

  // Cmd/Ctrl+V: mass-paste TSV (e.g. from Excel or a copied selection) starting at
  // the active cell, spanning down rows and right across days. A single value with
  // no tab/newline falls through to the normal input paste.
  const handleGridPaste = (e: React.ClipboardEvent<HTMLDivElement>) => {
    if (!anchor || !grid) return;
    const text = e.clipboardData.getData("text");
    if (!/[\t\n]/.test(text)) return;
    e.preventDefault();
    const matrix = text
      .replace(/\r/g, "")
      .replace(/\n$/, "")
      .split("\n")
      .map((ln) => ln.split("\t"));
    setDraft((prev) => {
      const next = { ...prev };
      for (let i = 0; i < matrix.length; i++) {
        const rIdx = anchor.r + i;
        if (rIdx >= grid.rows.length) break;
        for (let j = 0; j < matrix[i].length; j++) {
          const cIdx = anchor.c + j;
          if (cIdx >= days.length) break;
          next[cellKey(grid.rows[rIdx].kpi_definition_id, days[cIdx])] = matrix[i][j].trim();
        }
      }
      return next;
    });
  };

  const saveMut = useMutation({
    mutationFn: () => {
      const items: FormEntryItem[] = [];
      const keys = new Set([...Object.keys(draft), ...Object.keys(original)]);
      for (const key of keys) {
        const cur = (draft[key] ?? "").trim();
        const prev = (original[key] ?? "").trim();
        if (cur === prev) continue;
        const [kpiId, day] = key.split(":").map(Number);
        items.push({ kpi_definition_id: kpiId, day, value: cur === "" ? null : Number(cur) });
      }
      return submitFormInputEntries(year, month, items);
    },
    onSuccess: () => qc.invalidateQueries({ queryKey: ["form-area-grid", area?.id, ownerKind, year, month] }),
  });

  const monthValue = `${year}-${String(month).padStart(2, "0")}`;
  const nodeName = (kind: string) => (kind === "hpt" ? "HPT" : kind === "machine" ? "Machine" : kind);

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="flex flex-wrap items-center gap-3 border-b bg-background px-6 py-4">
        <div className="min-w-0">
          <button
            type="button"
            onClick={() => navigate("/forms")}
            className="mb-1 inline-flex items-center gap-1 text-xs text-muted-foreground hover:text-foreground"
          >
            <ArrowLeft className="h-3.5 w-3.5" /> Back to Form Center
          </button>
          <div className="flex items-center gap-2">
            <Database className="h-5 w-5 text-slate-500" />
            <h1 className="text-xl font-semibold">{title}</h1>
            <span className="text-xs text-muted-foreground">{subtitle}</span>
          </div>
        </div>
        <div className="ml-auto flex items-center gap-2">
          <input
            type="month"
            className="h-9 rounded-md border border-input bg-background px-2 text-sm"
            value={monthValue}
            onChange={(e) => {
              const [y, m] = e.target.value.split("-").map(Number);
              if (y && m) setPeriod({ year: y, month: m });
            }}
          />
          <Button
            size="sm"
            disabled={!dirty || invalidCells.size > 0 || saveMut.isPending}
            onClick={() => saveMut.mutate()}
          >
            {saveMut.isPending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : <Save className="mr-1 h-4 w-4" />}
            Save
          </Button>
          <TriggerAlertsButton kpiIds={grid?.rows.map((r) => r.kpi_definition_id) ?? []} />
        </div>
      </header>

      <div className="min-h-0 flex-1 overflow-auto p-6">
        {areasLoading || gridQuery.isLoading ? (
          <p className="text-sm text-muted-foreground">Loading…</p>
        ) : !area ? (
          <div className="rounded-md border border-dashed p-6 text-center text-sm text-muted-foreground">
            The “{AREA_NAME}” data business area does not exist yet. Create it and tag data points to
            it in{" "}
            <button className="text-primary hover:underline" onClick={() => navigate("/simulator")}>
              Data Connection
            </button>
            .
          </div>
        ) : grid && grid.rows.length === 0 ? (
          <div className="rounded-md border border-dashed p-6 text-center text-sm text-muted-foreground">
            No manual data points are tagged to the “{AREA_NAME}” area yet.
          </div>
        ) : grid ? (
          <div
            className="inline-block overflow-auto rounded-md border bg-white"
            onKeyDown={handleGridKeyDown}
            onPaste={handleGridPaste}
          >
            <table className="border-collapse text-sm">
              <thead>
                <tr className="bg-slate-50">
                  <th className="sticky left-0 z-20 min-w-64 border-b border-r bg-slate-50 px-3 py-2 text-left font-medium text-slate-600">
                    KPI
                  </th>
                  {days.map((d) => (
                    <th
                      key={d}
                      className={cn(
                        "border-b border-r px-1 py-2 text-center font-medium text-slate-500",
                        d === todayDay && "bg-amber-100 text-amber-800",
                      )}
                      style={{ minWidth: 44 }}
                    >
                      {d}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {grid.rows.map((r, ri) => (
                  <tr key={r.kpi_definition_id} className="odd:bg-white even:bg-slate-50/40">
                    <td className="sticky left-0 z-10 border-b border-r bg-inherit px-3 py-1.5">
                      <span className="font-medium text-slate-700">{r.name}</span>
                      <span className="ml-2 text-[11px] text-muted-foreground">
                        {nodeName(r.node_kind)} · {r.node_label}
                        {r.unit ? ` · ${r.unit}` : ""}
                      </span>
                    </td>
                    {days.map((d, ci) => {
                      const key = cellKey(r.kpi_definition_id, d);
                      const invalid = invalidCells.has(key);
                      const selected = inSel(ri, ci);
                      const band = invalid ? "ok" : cellBand(draft[key] ?? "", r.threshold);
                      return (
                        <td
                          key={d}
                          onMouseDown={(e) => {
                            if (e.shiftKey && anchor) {
                              e.preventDefault();
                              setFocusCell({ r: ri, c: ci });
                            } else {
                              setAnchor({ r: ri, c: ci });
                              setFocusCell({ r: ri, c: ci });
                            }
                            selecting.current = true;
                          }}
                          onMouseEnter={(e) => {
                            if (selecting.current && e.buttons === 1) setFocusCell({ r: ri, c: ci });
                          }}
                          className={cn(
                            "border-b border-r p-0",
                            d === todayDay && "bg-amber-50",
                            band === "warn" && "bg-amber-200/70",
                            band === "crit" && "bg-red-200/70",
                            selected && "bg-primary/10 ring-1 ring-inset ring-primary/40",
                          )}
                        >
                          <input
                            inputMode="decimal"
                            value={draft[key] ?? ""}
                            onChange={(e) => setDraft((prev) => ({ ...prev, [key]: e.target.value }))}
                            className={cn(
                              "h-9 w-full min-w-[44px] bg-transparent px-1 text-center text-sm outline-none focus:bg-primary/5",
                              band === "warn" && "font-semibold text-amber-900",
                              band === "crit" && "font-semibold text-red-900",
                              invalid && "bg-red-50 text-red-600",
                            )}
                          />
                        </td>
                      );
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}

        {invalidCells.size > 0 ? (
          <p className="mt-2 text-xs text-destructive">Some cells contain non-numeric values.</p>
        ) : null}
        {saveMut.isError ? <p className="mt-2 text-sm text-destructive">{(saveMut.error as Error).message}</p> : null}
        <p className="mt-3 text-xs text-muted-foreground">
          {footnote} Empty cells stay blank; clearing a saved value removes it. Values are stored on each
          data point and appear in Data Connection. Tip: click-drag or shift-click to select a block of
          cells, then <kbd>⌘/Ctrl+C</kbd> to copy and <kbd>⌘/Ctrl+V</kbd> to paste (works with Excel).
        </p>
      </div>
    </div>
  );
}

/** Daily entry for the 6 mixers' machine-level OEE2 KPIs (AR / PR / QR / OEE2 / Output). */
export function Oee2MachineFormPage() {
  return (
    <Oee2AreaFormPage
      ownerKind="machine"
      title="OEE2 Machine KPIs"
      subtitle="daily · the 6 mixers' KPIs (AR / PR / QR / OEE2 / Output)"
      footnote="One row per machine KPI (AR / PR / QR / OEE2 / Output) across the 6 mixers."
    />
  );
}

/** Daily entry for the MIXING HPT's own OEE2 KPIs (OEE2, rates, losses, ...). */
export function Oee2HptFormPage() {
  return (
    <Oee2AreaFormPage
      ownerKind="hpt"
      title="OEE2 HPT KPIs"
      subtitle="daily · the MIXING HPT's own KPIs"
      footnote="One row per HPT-level KPI on the MIXING HPT (OEE2, AR / PR / QR, losses, temperature, …)."
    />
  );
}
