import { useEffect, useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";
import { fetchMasterData } from "@/features/master-data/api";
import { KpiHeader } from "./components/KpiHeader";
import { MuHptKpiTable } from "./components/MuHptKpiTable";

export function MuKpiPage() {
  const currentYear = new Date().getFullYear();
  const [year, setYear] = useState<number>(currentYear);
  const [dayMonth, setDayMonth] = useState<number>(() => {
    const m = new Date().getMonth() + 1;
    return m >= 1 && m <= 12 ? m : 1;
  });
  const [plantId, setPlantId] = useState<number | null>(null);
  const [muId, setMuId] = useState<number | null>(null);
  const [hptId, setHptId] = useState<number | null>(null);

  const masterQuery = useQuery({ queryKey: ["master-data-min"], queryFn: () => fetchMasterData("") });
  const plants = masterQuery.data?.items ?? [];

  useEffect(() => {
    if (plantId === null && plants.length > 0) setPlantId(plants[0].id);
  }, [plants, plantId]);
  useEffect(() => {
    const plant = plants.find((p) => p.id === plantId);
    if (!plant) return;
    const mus = plant.manufacturing_units;
    if (mus.length === 0) { setMuId(null); return; }
    if (muId === null || !mus.some((m) => m.id === muId)) setMuId(mus[0].id);
  }, [plants, plantId, muId]);

  useEffect(() => { setHptId(null); }, [muId]);

  const selectedMu = useMemo(() => {
    const plant = plants.find((p) => p.id === plantId);
    return plant?.manufacturing_units.find((m) => m.id === muId) ?? null;
  }, [plants, plantId, muId]);
  const muHpts = selectedMu?.hpts ?? [];
  const selectedHpt = muHpts.find((h) => h.id === hptId) ?? null;
  const hptViewControls = muHpts.length > 0 ? (
    <>
      <Label className="text-xs uppercase tracking-wide text-muted-foreground">HPT View</Label>
      <button
        type="button"
        onClick={() => setHptId(null)}
        className={cn(
          "rounded-full border px-3 py-1 text-xs font-medium transition-colors",
          hptId === null
            ? "border-primary bg-primary text-primary-foreground"
            : "border-border bg-background text-muted-foreground hover:bg-accent",
        )}
      >
        MU Overview
      </button>
      {muHpts.map((h) => (
        <button
          key={h.id}
          type="button"
          onClick={() => setHptId(h.id)}
          className={cn(
            "rounded-full border px-3 py-1 text-xs font-medium transition-colors",
            hptId === h.id
              ? "border-primary bg-primary text-primary-foreground"
              : "border-border bg-background text-muted-foreground hover:bg-accent",
          )}
        >
          {h.name}
        </button>
      ))}
    </>
  ) : null;

  return (
    <div className="flex h-full min-h-0 min-w-0 flex-col gap-2 overflow-hidden p-6">
      <KpiHeader
        level="mu"
        plants={plants}
        selectedPlantId={plantId}
        onSelectPlant={(id) => { setPlantId(id); setMuId(null); }}
        selectedMuId={muId}
        onSelectMu={setMuId}
        year={year}
        onSelectYear={setYear}
        loading={masterQuery.isLoading}
        right={
          <div className="flex items-center gap-1">
            <label className="text-xs text-muted-foreground">Month</label>
            <select
              className="h-9 rounded-md border border-input bg-background px-2 text-sm font-semibold leading-tight outline-none focus:ring-2 focus:ring-ring"
              value={dayMonth}
              onChange={(e) => setDayMonth(Number(e.target.value))}
            >
              {[
                { value: 1, label: "Jan" }, { value: 2, label: "Feb" }, { value: 3, label: "Mar" },
                { value: 4, label: "Apr" }, { value: 5, label: "May" }, { value: 6, label: "Jun" },
                { value: 7, label: "Jul" }, { value: 8, label: "Aug" }, { value: 9, label: "Sep" },
                { value: 10, label: "Oct" }, { value: 11, label: "Nov" }, { value: 12, label: "Dec" },
              ].map((m) => (
                <option key={m.value} value={m.value}>{m.label}</option>
              ))}
            </select>
          </div>
        }
      />

      <div className="flex-1 min-h-0 min-w-0 overflow-hidden">
        {muId === null ? (
          <EmptyState text="Pick a plant and manufacturing unit to view KPIs." />
        ) : hptId === null ? (
          <MuHptKpiTable scope="mu" targetId={muId} year={year} dayMonth={dayMonth} toolbarRight={hptViewControls} />
        ) : selectedHpt ? (
          <MuHptKpiTable scope="hpt" targetId={selectedHpt.id} year={year} dayMonth={dayMonth} toolbarRight={hptViewControls} />
        ) : (
          <EmptyState text="Select an HPT to view its daily KPI input." />
        )}
      </div>
    </div>
  );
}

function EmptyState({ text }: { text: string }) {
  return (
    <div className="rounded-md border bg-card px-6 py-10 text-center text-sm text-muted-foreground">
      {text}
    </div>
  );
}
