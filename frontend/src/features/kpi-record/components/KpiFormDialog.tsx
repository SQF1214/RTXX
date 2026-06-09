import { FormEvent, useEffect } from "react";
import { X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { KPI_TYPE_OPTIONS, MONTH_KEYS, MONTH_LABELS, MonthKey } from "../constants";
import { KpiFormState } from "../form-helpers";
import { DailyValuesEditor, DailyEditorValue } from "./DailyValuesEditor";
import { KpiDailyValue } from "../api";

interface CategoryOption<C extends string> {
  value: C;
  label: string;
}

export function KpiFormDialog<C extends string>({
  title,
  year,
  category,
  onCategoryChange,
  categoryOptions,
  form,
  setForm,
  onClose,
  onSubmit,
  submitting,
  // Daily editor — only used when editing an existing record AND kpi_type === 'daily'
  dailyEnabled,
  dailyLoading,
  dailyInitial,
  dailySaving,
  onDailySave,
}: {
  title: string;
  year: number;
  category: C;
  onCategoryChange: (next: C) => void;
  categoryOptions: CategoryOption<C>[];
  form: KpiFormState;
  setForm: (updater: (prev: KpiFormState) => KpiFormState) => void;
  onClose: () => void;
  onSubmit: (e: FormEvent) => void;
  submitting: boolean;
  dailyEnabled: boolean;
  dailyLoading?: boolean;
  dailyInitial?: KpiDailyValue[];
  dailySaving?: boolean;
  onDailySave?: (payload: DailyEditorValue) => Promise<void> | void;
}) {
  useEffect(() => {
    function onKey(e: KeyboardEvent) {
      if (e.key === "Escape") onClose();
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  function setField<K extends keyof KpiFormState>(key: K, value: KpiFormState[K]) {
    setForm((prev) => ({ ...prev, [key]: value }));
  }

  function setMonthly(field: "monthly_actuals" | "monthly_goals", m: MonthKey, value: string) {
    setForm((prev) => ({ ...prev, [field]: { ...prev[field], [m]: value } }));
  }

  const showDaily = dailyEnabled && form.kpi_type === "daily";

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      onClick={(e) => { if (e.target === e.currentTarget) onClose(); }}
    >
      <form
        onSubmit={onSubmit}
        className="flex w-full max-w-5xl max-h-[92vh] flex-col rounded-lg border bg-background shadow-xl"
      >
        <header className="flex items-center justify-between border-b px-5 py-3">
          <h2 className="text-base font-semibold">{title}</h2>
          <Button type="button" size="sm" variant="ghost" onClick={onClose}>
            <X className="h-4 w-4" />
          </Button>
        </header>

        <div className="flex-1 overflow-auto">
          {/* Meta section */}
          <div className="grid grid-cols-12 gap-3 p-5">
            <div className="col-span-3">
              <Label className="text-xs">Category</Label>
              <select
                className="mt-1 h-9 w-full rounded-md border bg-background px-2 text-sm"
                value={category}
                onChange={(e) => onCategoryChange(e.target.value as C)}
              >
                {categoryOptions.map((opt) => (
                  <option key={opt.value} value={opt.value}>{opt.label}</option>
                ))}
              </select>
            </div>
            <div className="col-span-5">
              <Label className="text-xs">Name *</Label>
              <Input
                className="mt-1"
                value={form.name}
                onChange={(e) => setField("name", e.target.value)}
                placeholder="e.g. SIP - Near Miss"
                required
                maxLength={160}
              />
            </div>
            <div className="col-span-2">
              <Label className="text-xs">KPI Type</Label>
              <select
                className="mt-1 h-9 w-full rounded-md border bg-background px-2 text-sm"
                value={form.kpi_type}
                onChange={(e) => setField("kpi_type", e.target.value as KpiFormState["kpi_type"])}
              >
                {KPI_TYPE_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>{opt.label}</option>
                ))}
              </select>
            </div>
            <div className="col-span-2">
              <Label className="text-xs">Unit</Label>
              <Input
                className="mt-1"
                value={form.unit}
                onChange={(e) => setField("unit", e.target.value)}
                placeholder="%, $, #"
                maxLength={32}
              />
            </div>

            <div className="col-span-4">
              <Label className="text-xs">Owner</Label>
              <Input
                className="mt-1"
                value={form.owner}
                onChange={(e) => setField("owner", e.target.value)}
                placeholder="e.g. MUM / TTL / PL"
                maxLength={120}
              />
            </div>
            <div className="col-span-2">
              <Label className="text-xs">Display order</Label>
              <Input
                className="mt-1"
                type="number"
                value={form.display_order}
                onChange={(e) => setField("display_order", e.target.value)}
                min={0}
              />
            </div>
          </div>

          {/* Prior years + YTD */}
          <div className="border-t bg-muted/30 px-5 py-4">
            <div className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Prior years & YTD ({year})
            </div>
            <div className="grid grid-cols-6 gap-3">
              <PairInput label={`${year - 2} Actual`} value={form.prev_y2_actual} onChange={(v) => setField("prev_y2_actual", v)} />
              <PairInput label={`${year - 2} Goal`} value={form.prev_y2_goal} onChange={(v) => setField("prev_y2_goal", v)} />
              <PairInput label={`${year - 1} Actual`} value={form.prev_y1_actual} onChange={(v) => setField("prev_y1_actual", v)} />
              <PairInput label={`${year - 1} Goal`} value={form.prev_y1_goal} onChange={(v) => setField("prev_y1_goal", v)} />
              <PairInput label={`${year} YTD Actual`} value={form.ytd_actual} onChange={(v) => setField("ytd_actual", v)} />
              <PairInput label={`${year} YTD Goal`} value={form.ytd_goal} onChange={(v) => setField("ytd_goal", v)} />
            </div>
          </div>

          {/* Monthly grid */}
          <div className="border-t px-5 py-4">
            <div className="mb-2 flex items-center justify-between">
              <div className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                {year} Monthly Values (Actual / Goal)
              </div>
              {form.kpi_type === "daily" ? (
                <span className="text-[11px] text-muted-foreground">
                  Daily KPI · monthly cells are auto-aggregated summaries; you can still override them.
                </span>
              ) : null}
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-xs">
                <thead>
                  <tr>
                    <th className="w-16 px-2 py-1 text-left text-muted-foreground"></th>
                    {MONTH_KEYS.map((m) => (
                      <th key={m} className="px-1 py-1 text-center text-muted-foreground">{MONTH_LABELS[m]}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <td className="px-2 py-1 text-xs font-medium text-muted-foreground">Actual</td>
                    {MONTH_KEYS.map((m) => (
                      <td key={m} className="px-1 py-1">
                        <Input
                          className="h-7 text-xs"
                          type="number"
                          step="any"
                          value={form.monthly_actuals[m]}
                          onChange={(e) => setMonthly("monthly_actuals", m, e.target.value)}
                        />
                      </td>
                    ))}
                  </tr>
                  <tr>
                    <td className="px-2 py-1 text-xs font-medium text-muted-foreground">Goal</td>
                    {MONTH_KEYS.map((m) => (
                      <td key={m} className="px-1 py-1">
                        <Input
                          className="h-7 text-xs"
                          type="number"
                          step="any"
                          value={form.monthly_goals[m]}
                          onChange={(e) => setMonthly("monthly_goals", m, e.target.value)}
                        />
                      </td>
                    ))}
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          {/* Daily editor */}
          {showDaily ? (
            <div className="border-t px-5 py-4">
              <div className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                Daily Values
              </div>
              {onDailySave ? (
                <DailyValuesEditor
                  year={year}
                  initial={dailyInitial ?? []}
                  loading={!!dailyLoading}
                  saving={!!dailySaving}
                  onSave={onDailySave}
                />
              ) : (
                <div className="rounded-md border bg-muted/30 px-3 py-3 text-xs text-muted-foreground">
                  Save the KPI first to start entering daily values.
                </div>
              )}
            </div>
          ) : null}

          {/* Comments */}
          <div className="border-t px-5 py-4">
            <Label className="text-xs">Comments</Label>
            <textarea
              className="mt-1 w-full min-h-[80px] rounded-md border bg-background p-2 text-sm"
              value={form.comments}
              onChange={(e) => setField("comments", e.target.value)}
              maxLength={2000}
              placeholder="Action plan, status, escalations…"
            />
          </div>
        </div>

        <footer className="sticky bottom-0 flex items-center justify-end gap-2 border-t bg-background px-5 py-3">
          <Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
          <Button type="submit" disabled={submitting}>
            {submitting ? "Saving…" : "Save"}
          </Button>
        </footer>
      </form>
    </div>
  );
}

function PairInput({ label, value, onChange }: { label: string; value: string; onChange: (v: string) => void }) {
  return (
    <div>
      <Label className="text-xs">{label}</Label>
      <Input
        className="mt-1"
        type="number"
        step="any"
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
    </div>
  );
}
