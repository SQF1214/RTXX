import { useEffect, useMemo, useState } from "react";
import { Loader2, Save } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { MONTH_INDEX, MONTH_KEYS, MONTH_LABELS } from "../constants";
import { KpiDailyValue } from "../api";
import { parseNumberInput } from "../form-helpers";

const DAYS = Array.from({ length: 31 }, (_, i) => i + 1);

export interface DailyEditorValue {
  month: number; // 1-12
  values: { day: number; actual: number | null; goal: number | null }[];
}

export function DailyValuesEditor({
  year,
  initial,
  loading,
  onSave,
  saving,
}: {
  year: number;
  initial: KpiDailyValue[];
  loading: boolean;
  onSave: (payload: DailyEditorValue) => Promise<void> | void;
  saving: boolean;
}) {
  const currentMonth = new Date().getMonth() + 1; // 1-12
  const [activeMonth, setActiveMonth] = useState<number>(currentMonth);
  const [actuals, setActuals] = useState<Record<number, string>>({});
  const [goals, setGoals] = useState<Record<number, string>>({});
  const [dirty, setDirty] = useState(false);

  // Index initial values by (month, day)
  const indexed = useMemo(() => {
    const map = new Map<string, KpiDailyValue>();
    for (const v of initial) map.set(`${v.month}-${v.day}`, v);
    return map;
  }, [initial]);

  useEffect(() => {
    const a: Record<number, string> = {};
    const g: Record<number, string> = {};
    for (const day of DAYS) {
      const found = indexed.get(`${activeMonth}-${day}`);
      a[day] = found?.actual !== null && found?.actual !== undefined ? String(found.actual) : "";
      g[day] = found?.goal !== null && found?.goal !== undefined ? String(found.goal) : "";
    }
    setActuals(a);
    setGoals(g);
    setDirty(false);
  }, [activeMonth, indexed]);

  function setActual(day: number, value: string) {
    setActuals((prev) => ({ ...prev, [day]: value }));
    setDirty(true);
  }
  function setGoal(day: number, value: string) {
    setGoals((prev) => ({ ...prev, [day]: value }));
    setDirty(true);
  }

  async function handleSave() {
    const values = DAYS.map((day) => ({
      day,
      actual: parseNumberInput(actuals[day] ?? ""),
      goal: parseNumberInput(goals[day] ?? ""),
    }));
    await onSave({ month: activeMonth, values });
    setDirty(false);
  }

  return (
    <div className="rounded-md border bg-card">
      <div className="flex flex-wrap items-center gap-2 border-b px-3 py-2">
        <Label className="text-xs">Month</Label>
        <select
          className="h-8 rounded-md border bg-background px-2 text-sm"
          value={activeMonth}
          onChange={(e) => setActiveMonth(Number(e.target.value))}
        >
          {MONTH_KEYS.map((m) => (
            <option key={m} value={MONTH_INDEX[m]}>{MONTH_LABELS[m]} {year}</option>
          ))}
        </select>
        <span className="ml-auto flex items-center gap-2 text-xs text-muted-foreground">
          {loading ? <span className="inline-flex items-center gap-1"><Loader2 className="h-3 w-3 animate-spin" /> Loading…</span> : null}
          {dirty ? <span className="text-amber-600">Unsaved changes</span> : null}
          <Button
            size="sm"
            onClick={handleSave}
            disabled={!dirty || saving || loading}
          >
            {saving ? <Loader2 className="mr-1 h-3.5 w-3.5 animate-spin" /> : <Save className="mr-1 h-3.5 w-3.5" />}
            Save daily
          </Button>
        </span>
      </div>
      <div className="grid grid-cols-[auto_1fr_1fr] gap-y-1 px-3 py-2 text-xs">
        <div className="px-1 font-semibold text-muted-foreground">Day</div>
        <div className="px-1 font-semibold text-muted-foreground">Actual</div>
        <div className="px-1 font-semibold text-muted-foreground">Goal</div>
        {DAYS.map((day) => (
          <DayRow
            key={day}
            day={day}
            actual={actuals[day] ?? ""}
            goal={goals[day] ?? ""}
            onActual={(v) => setActual(day, v)}
            onGoal={(v) => setGoal(day, v)}
          />
        ))}
      </div>
    </div>
  );
}

function DayRow({
  day,
  actual,
  goal,
  onActual,
  onGoal,
}: {
  day: number;
  actual: string;
  goal: string;
  onActual: (v: string) => void;
  onGoal: (v: string) => void;
}) {
  return (
    <>
      <div className="px-1 py-0.5 text-right tabular-nums text-muted-foreground">{day}</div>
      <div className="px-1 py-0.5">
        <Input
          className="h-7 text-xs"
          type="number"
          step="any"
          value={actual}
          onChange={(e) => onActual(e.target.value)}
        />
      </div>
      <div className="px-1 py-0.5">
        <Input
          className="h-7 text-xs"
          type="number"
          step="any"
          value={goal}
          onChange={(e) => onGoal(e.target.value)}
        />
      </div>
    </>
  );
}
