import { useEffect, useMemo, useRef, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  KpiCommonFields,
  KpiType,
  MONTH_KEYS,
  MONTH_LABELS,
  PLANT_CATEGORY_OPTIONS,
  MU_HPT_CATEGORY_OPTIONS,
  MuHptKpiCategory,
  PlantKpiCategory,
  actualKey,
  goalKey,
} from "../constants";
import { plantKpiApi, muHptKpiApi, muKpiApi, KpiDailyValue } from "../api";
import { cn } from "@/lib/utils";
import { Check, Pencil, Plus, Trash2, X } from "lucide-react";

type KpiTableScope = "plant" | "mu" | "hpt";
type KpiCategory = PlantKpiCategory | MuHptKpiCategory;
type InlineKpiRecord = KpiCommonFields & {
  id: number;
  category: KpiCategory;
};
type KpiMetaPatch = Pick<InlineKpiRecord, "category" | "name" | "owner" | "kpi_type">;

interface Props {
  scope?: KpiTableScope;
  targetId: number;
  year: number;
  dayMonth?: number;
  toolbarRight?: React.ReactNode;
}

const MU_HPT_CATEGORY_LABEL: Record<MuHptKpiCategory, string> = Object.fromEntries(
  MU_HPT_CATEGORY_OPTIONS.map((o) => [o.value, o.label]),
) as Record<MuHptKpiCategory, string>;

const PLANT_CATEGORY_LABEL: Record<PlantKpiCategory, string> = Object.fromEntries(
  PLANT_CATEGORY_OPTIONS.map((o) => [o.value, o.label]),
) as Record<PlantKpiCategory, string>;

const MU_HPT_CATEGORY_ORDER: MuHptKpiCategory[] = ["safety", "quality", "delivery", "cost_waste", "people"];
const PLANT_CATEGORY_ORDER: PlantKpiCategory[] = ["safety", "quality", "delivery", "cost_waste", "people"];

const DAYS = Array.from({ length: 31 }, (_, i) => i + 1);

export function MuHptKpiTable({ scope = "hpt", targetId, year, dayMonth: dayMonthProp, toolbarRight }: Props) {
  const queryClient = useQueryClient();
  const defaultMonth = useMemo(() => {
    const m = new Date().getMonth() + 1;
    return m >= 1 && m <= 12 ? m : 1;
  }, []);
  const dayMonth = dayMonthProp ?? defaultMonth;
  const [showYearSummary, setShowYearSummary] = useState(true);
  const [showMonthSummary, setShowMonthSummary] = useState(true);
  const [showDailyColumns, setShowDailyColumns] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [editingKpis, setEditingKpis] = useState(false);
  const [addDraft, setAddDraft] = useState<{
    category: KpiCategory;
    name: string;
    owner: string;
    kpi_type: KpiType;
  } | null>(null);
  const today = useMemo(() => new Date(), []);
  const todayDay = today.getFullYear() === year && today.getMonth() + 1 === dayMonth ? today.getDate() : null;
  const categoryOrder: KpiCategory[] = scope === "plant" ? PLANT_CATEGORY_ORDER : MU_HPT_CATEGORY_ORDER;
  const categoryLabel: Record<string, string> = scope === "plant" ? PLANT_CATEGORY_LABEL : MU_HPT_CATEGORY_LABEL;
  const categoryOptions = scope === "plant" ? PLANT_CATEGORY_OPTIONS : MU_HPT_CATEGORY_OPTIONS;
  const queryKey = [scope === "plant" ? "plant-kpi" : scope === "mu" ? "mu-kpi" : "mu-hpt-kpi", targetId, year] as const;
  const dailyBatchKey = [
    scope === "plant" ? "plant-kpi-daily-batch" : scope === "mu" ? "mu-kpi-daily-batch" : "mu-hpt-kpi-daily-batch",
    targetId,
    year,
  ] as const;

  const listQuery = useQuery<{ items: InlineKpiRecord[] }>({
    queryKey,
    queryFn: async () => {
      const list =
        scope === "plant"
          ? await plantKpiApi.list(targetId, year)
          : scope === "mu"
            ? await muKpiApi.list(targetId, year)
            : await muHptKpiApi.list(targetId, year);
      return { items: list.items };
    },
  });
  const records: InlineKpiRecord[] = listQuery.data?.items ?? [];

  // For the day block we need daily values across all KPIs for the selected month.
  // We fetch in parallel via a single combined query (sequential per row) — fine for ~20 KPIs.
  const dailyQueries = useQuery({
    queryKey: [...dailyBatchKey, records.map((r) => r.id).join(",")],
    queryFn: async () => {
      const out: Record<number, KpiDailyValue[]> = {};
      await Promise.all(
        records.map(async (r) => {
          const list =
            scope === "plant"
              ? await plantKpiApi.listDaily(r.id, year)
              : scope === "mu"
                ? await muKpiApi.listDaily(r.id, year)
                : await muHptKpiApi.listDaily(r.id, year);
          out[r.id] = list.items;
        }),
      );
      return out;
    },
    enabled: showDailyColumns && records.length > 0,
  });
  const dailyByKpi = dailyQueries.data ?? {};
  const bodyColSpan = 3
    + (showYearSummary ? 3 : 0)
    + (showMonthSummary ? MONTH_KEYS.length : 0)
    + (showDailyColumns ? DAYS.length : 0)
    + 1;

  const grouped = useMemo(() => {
    const g = new Map<KpiCategory, InlineKpiRecord[]>();
    for (const c of categoryOrder) g.set(c, []);
    for (const r of records) g.get(r.category)?.push(r);
    return g;
  }, [categoryOrder, records]);

  const refresh = () => queryClient.invalidateQueries({ queryKey });
  const refreshDaily = () =>
    queryClient.invalidateQueries({ queryKey: dailyBatchKey });

  const updateMut = useMutation<unknown, Error, { id: number; patch: Partial<KpiCommonFields> | Partial<KpiMetaPatch> }>({
    mutationFn: ({ id, patch }) =>
      scope === "plant"
        ? plantKpiApi.update(id, patch)
        : scope === "mu"
          ? muKpiApi.update(id, patch)
          : muHptKpiApi.update(id, patch),
    onSuccess: refresh,
    onError: (err) => setError(err instanceof Error ? err.message : "Update failed"),
  });

  const dailyMut = useMutation({
    mutationFn: ({ kpiId, month, day, actual, goal }: {
      kpiId: number; month: number; day: number; actual: number | null; goal: number | null;
    }) => {
      const existing = dailyByKpi[kpiId] ?? [];
      const sameMonth = existing.filter((d) => d.month === month && d.day !== day);
      const values = [
        ...sameMonth.map((d) => ({ day: d.day, actual: d.actual, goal: d.goal })),
        { day, actual, goal },
      ];
      if (scope === "plant") return plantKpiApi.upsertDaily(kpiId, { year, month, values });
      return (scope === "mu" ? muKpiApi : muHptKpiApi).upsertDaily(kpiId, { year, month, values });
    },
    onSuccess: refreshDaily,
    onError: (err) => setError(err instanceof Error ? err.message : "Save failed"),
  });

  const createMut = useMutation<unknown, Error, {
    year: number;
    category: KpiCategory;
    name: string;
    kpi_type: KpiType;
    owner?: string | null;
  }>({
    mutationFn: (payload: {
      year: number;
      category: KpiCategory;
      name: string;
      kpi_type: KpiType;
      owner?: string | null;
    }) => {
      if (scope === "plant") {
        if (!isPlantCategory(payload.category)) throw new Error("Invalid Plant KPI category");
        return plantKpiApi.create({ ...payload, category: payload.category, plant_id: targetId });
      }
      if (!isMuHptCategory(payload.category)) throw new Error("Invalid MU/HPT KPI category");
      return scope === "mu"
        ? muKpiApi.create({ ...payload, category: payload.category, mu_id: targetId })
        : muHptKpiApi.create({ ...payload, category: payload.category, hpt_id: targetId });
    },
    onSuccess: () => {
      setAddDraft(null);
      refresh();
    },
    onError: (err) => setError(err instanceof Error ? err.message : "Create failed"),
  });
  const deleteMut = useMutation({
    mutationFn: (id: number) =>
      scope === "plant"
        ? plantKpiApi.delete(id)
        : scope === "mu"
          ? muKpiApi.delete(id)
          : muHptKpiApi.delete(id),
    onSuccess: refresh,
    onError: (err) => setError(err instanceof Error ? err.message : "Delete failed"),
  });

  function handleCellBlur(rec: InlineKpiRecord, field: keyof InlineKpiRecord, raw: string) {
    const num = raw.trim() === "" ? null : Number(raw);
    if (raw.trim() !== "" && Number.isNaN(num as number)) return;
    if ((rec as unknown as Record<string, unknown>)[field as string] === num) return;
    updateMut.mutate({ id: rec.id, patch: { [field]: num } as Partial<InlineKpiRecord> });
  }

  function handleTextBlur(rec: InlineKpiRecord, field: "name" | "owner", raw: string) {
    const value = raw.trim() === "" ? null : raw;
    if ((rec as unknown as Record<string, unknown>)[field as string] === value) return;
    if (field === "name" && !value) return; // name required
    updateMut.mutate({ id: rec.id, patch: { [field]: value } as Partial<InlineKpiRecord> });
  }

  function handleCategoryChange(rec: InlineKpiRecord, category: KpiCategory) {
    if (rec.category === category) return;
    updateMut.mutate({ id: rec.id, patch: { category } });
  }

  function handleTypeChange(rec: InlineKpiRecord, kpiType: KpiType) {
    if (rec.kpi_type === kpiType) return;
    updateMut.mutate({ id: rec.id, patch: { kpi_type: kpiType } });
  }

  function dailyCell(rec: InlineKpiRecord, day: number): KpiDailyValue | undefined {
    return (dailyByKpi[rec.id] ?? []).find((d) => d.month === dayMonth && d.day === day);
  }

  function handleDailyBlur(rec: InlineKpiRecord, day: number, which: "actual" | "goal", raw: string) {
    const num = raw.trim() === "" ? null : Number(raw);
    if (raw.trim() !== "" && Number.isNaN(num as number)) return;
    const existing = dailyCell(rec, day);
    const currentActual = existing?.actual ?? null;
    const currentGoal = existing?.goal ?? null;
    const nextActual = which === "actual" ? num : currentActual;
    const nextGoal = which === "goal" ? num : currentGoal;
    if (nextActual === currentActual && nextGoal === currentGoal) return;
    dailyMut.mutate({ kpiId: rec.id, month: dayMonth, day, actual: nextActual, goal: nextGoal });
  }

  function addRow(category: KpiCategory) {
    setAddDraft({ category, name: "", owner: "", kpi_type: "daily" });
  }

  function submitAddDraft() {
    if (!addDraft) return;
    const name = addDraft.name.trim();
    if (!name) return;
    createMut.mutate({
      year,
      category: addDraft.category,
      name,
      owner: addDraft.owner.trim() || null,
      kpi_type: addDraft.kpi_type,
    });
  }
  function deleteRow(rec: InlineKpiRecord) {
    if (!window.confirm(`Delete "${rec.name}"?`)) return;
    deleteMut.mutate(rec.id);
  }

  // Track horizontal scroll just to know users have engaged (no-op for now).
  const scrollRef = useRef<HTMLDivElement>(null);
  useEffect(() => { scrollRef.current?.scrollTo({ left: 0 }); }, [targetId, year]);

  return (
    <div className="flex h-full min-h-0 min-w-0 flex-col gap-1">
      <div className="flex items-center gap-3 overflow-x-auto px-1 pb-0.5 whitespace-nowrap">
        <div className="flex min-w-0 flex-1 items-center justify-start gap-3">
          {toolbarRight ? <div className="flex shrink-0 items-center gap-2">{toolbarRight}</div> : null}
          <div className="flex shrink-0 items-center gap-2 text-xs">
            <span className="text-muted-foreground">Columns:</span>
            <ToggleButton active={showYearSummary} onClick={() => setShowYearSummary((v) => !v)}>
              {year - 2}-{year} YTD
            </ToggleButton>
            <ToggleButton active={showMonthSummary} onClick={() => setShowMonthSummary((v) => !v)}>
              12 Months
            </ToggleButton>
            <ToggleButton active={showDailyColumns} onClick={() => setShowDailyColumns((v) => !v)}>
              Daily Days
            </ToggleButton>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setEditingKpis((value) => !value)}
          className={cn(
            "ml-auto inline-flex shrink-0 items-center gap-1 rounded-md border px-2.5 py-1 text-xs font-medium transition-colors",
            editingKpis
              ? "border-primary bg-primary text-primary-foreground"
              : "border-border bg-background text-muted-foreground hover:bg-accent",
          )}
        >
          {editingKpis ? <Check className="h-3.5 w-3.5" /> : <Pencil className="h-3.5 w-3.5" />}
          {editingKpis ? "Done" : "Edit KPI"}
        </button>
      </div>

      {error ? (
        <div className="rounded-md border border-destructive/40 bg-destructive/10 px-3 py-1.5 text-xs text-destructive">
          {error}
        </div>
      ) : null}

      <div ref={scrollRef} className="min-h-0 min-w-0 w-full flex-1 overflow-auto rounded-md border bg-card">
        {listQuery.isLoading ? (
          <div className="px-4 py-8 text-center text-sm text-muted-foreground">Loading…</div>
        ) : (
          <table className="min-w-max border-separate border-spacing-0 text-[11px]">
            <colgroup>
              <col style={{ width: 90 }} />
              <col style={{ width: 60 }} />
              <col style={{ width: 252 }} />
              <col style={{ width: 70 }} />
              {showYearSummary ? (
                <>
                  <col style={{ width: 56 }} />
                  <col style={{ width: 56 }} />
                  <col style={{ width: 64 }} />
                </>
              ) : null}
              {showMonthSummary ? MONTH_KEYS.map((m) => <col key={`m-${m}`} style={{ width: 52 }} />) : null}
              {showDailyColumns ? DAYS.map((d) => <col key={`d-${d}`} style={{ width: 48 }} />) : null}
              <col style={{ width: 32 }} />
            </colgroup>
            <thead className="sticky top-0 z-20 bg-[#13284a] text-white">
              <tr>
                <Th stickyLeft={0} z={40}>Categories</Th>
                <Th stickyLeft={90} z={40}>Owner</Th>
                <Th stickyLeft={150} z={40} className="text-left">Key Performance Indicators</Th>
                <Th stickyLeft={402} z={40} withShadow>KPI Type</Th>
                {showYearSummary ? (
                  <>
                    <Th>{year - 2}</Th>
                    <Th>{year - 1}</Th>
                    <Th>{year} YTD</Th>
                  </>
                ) : null}
                {showMonthSummary ? MONTH_KEYS.map((m) => <Th key={m}>{MONTH_LABELS[m]}</Th>) : null}
                {showDailyColumns ? DAYS.map((d) => (
                  <Th key={d} highlighted={todayDay === d}>{d}</Th>
                )) : null}
                <Th />
              </tr>
            </thead>
            <tbody>
              {categoryOrder.flatMap((cat) => {
                const rows = grouped.get(cat) ?? [];
                return [
                  ...rows.map((rec, idxInCat) => (
                    <KpiRowPair
                      key={`r-${rec.id}`}
                      rec={rec}
                      isFirstInCategory={idxInCat === 0}
                      categoryLabel={categoryLabel[rec.category]}
                      rowsInCategory={rows.length}
                      onTextBlur={handleTextBlur}
                      onCategoryChange={handleCategoryChange}
                      onTypeChange={handleTypeChange}
                      onCellBlur={handleCellBlur}
                      onDailyBlur={handleDailyBlur}
                      editingKpis={editingKpis}
                      categoryOptions={categoryOptions}
                      dayMonth={dayMonth}
                      dailyCell={dailyCell}
                      showYearSummary={showYearSummary}
                      showMonthSummary={showMonthSummary}
                      showDailyColumns={showDailyColumns}
                      todayDay={todayDay}
                      onDelete={() => deleteRow(rec)}
                    />
                  )),
                  editingKpis ? <tr key={`add-${cat}`}>
                    <td
                      className="sticky left-0 z-10 border-b border-r bg-[#13284a]/90 px-2 py-1"
                      style={{ left: 0 }}
                    />
                    <td className="border-b border-r" colSpan={bodyColSpan}>
                      <button
                        type="button"
                        onClick={() => addRow(cat)}
                        className="my-1 ml-2 inline-flex items-center gap-1 rounded border border-dashed border-muted-foreground/40 px-2 py-0.5 text-[11px] text-muted-foreground hover:bg-accent"
                      >
                         <Plus className="h-3 w-3" /> Add KPI in {categoryLabel[cat]}
                      </button>
                    </td>
                  </tr> : null,
                ];
              })}
            </tbody>
          </table>
        )}
      </div>
      {addDraft ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
          onClick={(event) => { if (event.target === event.currentTarget) setAddDraft(null); }}
        >
          <div className="w-full max-w-xl rounded-md border bg-background shadow-xl">
            <div className="flex items-center justify-between border-b px-4 py-3">
              <div className="text-sm font-semibold">Add KPI</div>
              <button type="button" onClick={() => setAddDraft(null)} className="text-muted-foreground hover:text-foreground">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="grid gap-3 p-4 md:grid-cols-2">
              <label className="grid gap-1 text-xs text-muted-foreground">
                Category
                <select
                  className="h-9 rounded-md border bg-background px-2 text-sm text-foreground"
                  value={addDraft.category}
                  onChange={(event) => setAddDraft((draft) => draft ? { ...draft, category: event.target.value as KpiCategory } : draft)}
                >
                  {categoryOptions.map((option) => (
                    <option key={option.value} value={option.value}>{option.label}</option>
                  ))}
                </select>
              </label>
              <label className="grid gap-1 text-xs text-muted-foreground">
                KPI Type
                <select
                  className="h-9 rounded-md border bg-background px-2 text-sm text-foreground"
                  value={addDraft.kpi_type}
                  onChange={(event) => setAddDraft((draft) => draft ? { ...draft, kpi_type: event.target.value as KpiType } : draft)}
                >
                  <option value="daily">Daily</option>
                  <option value="weekly">Weekly</option>
                  <option value="monthly">Monthly</option>
                </select>
              </label>
              <label className="grid gap-1 text-xs text-muted-foreground md:col-span-2">
                KPI
                <input
                  className="h-9 rounded-md border bg-background px-2 text-sm text-foreground outline-none focus:ring-2 focus:ring-ring"
                  value={addDraft.name}
                  onChange={(event) => setAddDraft((draft) => draft ? { ...draft, name: event.target.value } : draft)}
                  maxLength={160}
                  autoFocus
                />
              </label>
              <label className="grid gap-1 text-xs text-muted-foreground md:col-span-2">
                Owner
                <input
                  className="h-9 rounded-md border bg-background px-2 text-sm text-foreground outline-none focus:ring-2 focus:ring-ring"
                  value={addDraft.owner}
                  onChange={(event) => setAddDraft((draft) => draft ? { ...draft, owner: event.target.value } : draft)}
                  maxLength={120}
                />
              </label>
            </div>
            <div className="flex justify-end gap-2 border-t px-4 py-3">
              <button type="button" onClick={() => setAddDraft(null)} className="rounded-md border px-3 py-1.5 text-sm hover:bg-accent">
                Cancel
              </button>
              <button
                type="button"
                onClick={submitAddDraft}
                disabled={!addDraft.name.trim() || createMut.isPending}
                className="rounded-md bg-primary px-3 py-1.5 text-sm font-medium text-primary-foreground disabled:opacity-50"
              >
                Add KPI
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}

function isPlantCategory(category: KpiCategory): category is PlantKpiCategory {
  return PLANT_CATEGORY_OPTIONS.some((option) => option.value === category);
}

function isMuHptCategory(category: KpiCategory): category is MuHptKpiCategory {
  return MU_HPT_CATEGORY_OPTIONS.some((option) => option.value === category);
}

function Th({
  children, className, stickyLeft, z, withShadow, highlighted,
}: {
  children?: React.ReactNode;
  className?: string;
  stickyLeft?: number;
  z?: number;
  withShadow?: boolean;
  highlighted?: boolean;
}) {
  const isSticky = stickyLeft !== undefined;
  return (
    <th
      style={isSticky ? { left: stickyLeft, zIndex: z ?? 30 } : undefined}
      className={cn(
        "sticky top-0 z-10 border-b border-r border-white/20 bg-[#13284a] px-1 py-1 text-center text-[10px] font-semibold uppercase tracking-wide",
        isSticky && "sticky",
        withShadow && "shadow-[2px_0_0_0_rgba(255,255,255,0.25)]",
        highlighted && "bg-amber-400 text-slate-950 ring-1 ring-inset ring-amber-200",
        className,
      )}
    >
      {children}
    </th>
  );
}

interface RowProps {
  rec: InlineKpiRecord;
  isFirstInCategory: boolean;
  categoryLabel: string;
  rowsInCategory: number;
  onTextBlur: (rec: InlineKpiRecord, field: "name" | "owner", value: string) => void;
  onCategoryChange: (rec: InlineKpiRecord, category: KpiCategory) => void;
  onTypeChange: (rec: InlineKpiRecord, kpiType: KpiType) => void;
  onCellBlur: (rec: InlineKpiRecord, field: keyof InlineKpiRecord, value: string) => void;
  onDailyBlur: (rec: InlineKpiRecord, day: number, which: "actual" | "goal", value: string) => void;
  editingKpis: boolean;
  categoryOptions: Array<{ value: KpiCategory; label: string }>;
  dailyCell: (rec: InlineKpiRecord, day: number) => KpiDailyValue | undefined;
  dayMonth: number;
  showYearSummary: boolean;
  showMonthSummary: boolean;
  showDailyColumns: boolean;
  todayDay: number | null;
  onDelete: () => void;
}

function KpiRowPair({
  rec, isFirstInCategory, categoryLabel, rowsInCategory,
  onTextBlur, onCategoryChange, onTypeChange, onCellBlur, onDailyBlur, dailyCell, editingKpis, categoryOptions, showYearSummary, showMonthSummary, showDailyColumns, todayDay, onDelete,
}: RowProps) {
  // Each KPI is 2 rows: actual (top) and goal (bottom italic).
  // Category cell spans 2 * rowsInCategory (only rendered on first row of first KPI).
  return (
    <>
      <tr className="hover:bg-accent/40">
        {isFirstInCategory ? (
          <td
            rowSpan={rowsInCategory * 2}
            style={{ left: 0, zIndex: 15 }}
            className="sticky border-b border-r bg-[#13284a] text-center align-middle text-[11px] font-semibold uppercase text-white"
          >
            {categoryLabel}
          </td>
        ) : null}
        <td
          rowSpan={2}
          style={{ left: 90, zIndex: 12 }}
          className="sticky border-b border-r bg-card px-1 py-0.5 text-center align-middle"
        >
          {editingKpis ? (
            <InlineText
              value={rec.owner ?? ""}
              onBlur={(v) => onTextBlur(rec, "owner", v)}
              className="w-full"
            />
          ) : (
            <span className="block truncate px-1 text-[11px]">{rec.owner ?? ""}</span>
          )}
        </td>
        <td
          style={{ left: 150, zIndex: 12 }}
          className="sticky border-b border-r bg-card px-2 py-0.5 align-middle"
        >
          {editingKpis ? (
            <div className="grid gap-1">
              <select
                value={rec.category}
                onChange={(event) => onCategoryChange(rec, event.target.value as KpiCategory)}
                className="h-6 w-full rounded border bg-background px-1 text-[10px] text-muted-foreground outline-none focus:ring-1 focus:ring-ring"
              >
                {categoryOptions.map((option) => (
                  <option key={option.value} value={option.value}>{option.label}</option>
                ))}
              </select>
              <InlineText
                value={rec.name}
                onBlur={(v) => onTextBlur(rec, "name", v)}
                className="w-full font-medium"
              />
            </div>
          ) : (
            <span className="block truncate px-1 text-[11px] font-medium">{rec.name}</span>
          )}
        </td>
        <td
          rowSpan={2}
          style={{ left: 402, zIndex: 12 }}
          className="sticky border-b border-r bg-card px-1 py-0.5 text-center align-middle text-[10px] uppercase text-muted-foreground shadow-[2px_0_0_0_rgba(0,0,0,0.08)]"
        >
          {editingKpis ? (
            <select
              value={rec.kpi_type}
              onChange={(event) => onTypeChange(rec, event.target.value as KpiType)}
              className="h-7 w-full rounded border bg-background px-1 text-[10px] uppercase outline-none focus:ring-1 focus:ring-ring"
            >
              <option value="daily">daily</option>
              <option value="weekly">weekly</option>
              <option value="monthly">monthly</option>
            </select>
          ) : rec.kpi_type}
        </td>
        {showYearSummary ? (
          <>
            <NumCell value={rec.prev_y2_actual} onBlur={(v) => onCellBlur(rec, "prev_y2_actual", v)} />
            <NumCell value={rec.prev_y1_actual} onBlur={(v) => onCellBlur(rec, "prev_y1_actual", v)} />
            <NumCell value={rec.ytd_actual} onBlur={(v) => onCellBlur(rec, "ytd_actual", v)} />
          </>
        ) : null}
        {showMonthSummary ? MONTH_KEYS.map((m) => (
          <NumCell
            key={`a-${m}`}
            value={(rec as unknown as Record<string, number | null>)[actualKey(m)]}
            onBlur={(v) => onCellBlur(rec, actualKey(m) as keyof InlineKpiRecord, v)}
          />
        )) : null}
        {showDailyColumns ? DAYS.map((d) => {
          const cell = dailyCell(rec, d);
          return (
            <NumCell
              key={`da-${d}`}
              value={cell?.actual ?? null}
              onBlur={(v) => onDailyBlur(rec, d, "actual", v)}
              tone="day"
              highlighted={todayDay === d}
            />
          );
        }) : null}
        <td rowSpan={2} className="border-b border-r px-1 text-center align-middle">
          {editingKpis ? (
            <button
              type="button"
              onClick={onDelete}
              title="Delete KPI"
              className="text-muted-foreground hover:text-destructive"
            >
              <Trash2 className="h-3 w-3" />
            </button>
          ) : null}
        </td>
      </tr>
      <tr className="hover:bg-accent/40">
        <td
          style={{ left: 150, zIndex: 12 }}
          className="sticky border-b border-r bg-muted px-2 py-0.5 align-middle text-[10px] italic text-muted-foreground"
        >
          KPI Goal -
        </td>
        {showYearSummary ? (
          <>
            <NumCell value={rec.prev_y2_goal} onBlur={(v) => onCellBlur(rec, "prev_y2_goal", v)} tone="goal" />
            <NumCell value={rec.prev_y1_goal} onBlur={(v) => onCellBlur(rec, "prev_y1_goal", v)} tone="goal" />
            <NumCell value={rec.ytd_goal} onBlur={(v) => onCellBlur(rec, "ytd_goal", v)} tone="goal" />
          </>
        ) : null}
        {showMonthSummary ? MONTH_KEYS.map((m) => (
          <NumCell
            key={`g-${m}`}
            value={(rec as unknown as Record<string, number | null>)[goalKey(m)]}
            onBlur={(v) => onCellBlur(rec, goalKey(m) as keyof InlineKpiRecord, v)}
            tone="goal"
          />
        )) : null}
        {showDailyColumns ? DAYS.map((d) => {
          const cell = dailyCell(rec, d);
          return (
            <NumCell
              key={`dg-${d}`}
              value={cell?.goal ?? null}
              onBlur={(v) => onDailyBlur(rec, d, "goal", v)}
              tone="goal"
              highlighted={todayDay === d}
            />
          );
        }) : null}
      </tr>
    </>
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

function InlineText({
  value, onBlur, className,
}: { value: string; onBlur: (v: string) => void; className?: string }) {
  const [local, setLocal] = useState(value);
  useEffect(() => { setLocal(value); }, [value]);
  return (
    <input
      type="text"
      value={local}
      onChange={(e) => setLocal(e.target.value)}
      onBlur={() => onBlur(local)}
      className={cn(
        "w-full bg-transparent px-1 py-0.5 text-[11px] outline-none focus:bg-accent/60 focus:ring-1 focus:ring-ring",
        className,
      )}
    />
  );
}

function NumCell({
  value, onBlur, tone, highlighted,
}: {
  value: number | null | undefined;
  onBlur: (v: string) => void;
  tone?: "goal" | "day";
  highlighted?: boolean;
}) {
  const [local, setLocal] = useState(value == null ? "" : String(value));
  useEffect(() => {
    setLocal(value == null ? "" : String(value));
  }, [value]);
  return (
    <td
      className={cn(
        "border-b border-r p-0 text-right",
        tone === "goal" ? "bg-muted/30" : "",
        tone === "day" ? "bg-blue-50/40" : "",
        highlighted ? "bg-amber-100/80 ring-1 ring-inset ring-amber-300" : "",
      )}
    >
      <input
        type="text"
        inputMode="decimal"
        value={local}
        onChange={(e) => setLocal(e.target.value)}
        onBlur={() => onBlur(local)}
        className={cn(
          "w-full bg-transparent px-1 py-0.5 text-right text-[11px] outline-none focus:bg-accent/60 focus:ring-1 focus:ring-ring",
          tone === "goal" ? "italic text-muted-foreground" : "",
        )}
      />
    </td>
  );
}
