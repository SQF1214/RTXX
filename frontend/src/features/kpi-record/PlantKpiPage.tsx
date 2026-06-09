import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { fetchMasterData } from "@/features/master-data/api";
import { KpiHeader } from "./components/KpiHeader";
import { MuHptKpiTable } from "./components/MuHptKpiTable";

const MONTH_OPTIONS = [
  { value: 1, label: "Jan" },
  { value: 2, label: "Feb" },
  { value: 3, label: "Mar" },
  { value: 4, label: "Apr" },
  { value: 5, label: "May" },
  { value: 6, label: "Jun" },
  { value: 7, label: "Jul" },
  { value: 8, label: "Aug" },
  { value: 9, label: "Sep" },
  { value: 10, label: "Oct" },
  { value: 11, label: "Nov" },
  { value: 12, label: "Dec" },
];

export function PlantKpiPage() {
  const currentYear = new Date().getFullYear();
  const [year, setYear] = useState<number>(currentYear);
  const [dayMonth, setDayMonth] = useState<number>(() => {
    const m = new Date().getMonth() + 1;
    return m >= 1 && m <= 12 ? m : 1;
  });
  const [plantId, setPlantId] = useState<number | null>(null);

  const masterQuery = useQuery({ queryKey: ["master-data-min"], queryFn: () => fetchMasterData("") });
  const plants = masterQuery.data?.items ?? [];

  useEffect(() => {
    if (plantId === null && plants.length > 0) setPlantId(plants[0].id);
  }, [plants, plantId]);

  return (
    <div className="flex h-full min-h-0 min-w-0 flex-col gap-2 overflow-hidden p-6">
      <KpiHeader
        level="plant"
        plants={plants}
        selectedPlantId={plantId}
        onSelectPlant={setPlantId}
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
              {MONTH_OPTIONS.map((month) => (
                <option key={month.value} value={month.value}>
                  {month.label}
                </option>
              ))}
            </select>
          </div>
        }
      />

      <div className="min-h-0 min-w-0 flex-1 overflow-hidden">
        {plantId === null ? (
          <EmptyState text="Pick a plant to view KPIs." />
        ) : (
          <MuHptKpiTable scope="plant" targetId={plantId} year={year} dayMonth={dayMonth} />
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
