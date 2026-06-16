import { ClipboardList, ChevronRight } from "lucide-react";
import { Label } from "@/components/ui/label";
import type { HptItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";

export type KpiLevel = "plant" | "mu" | "hpt";

const LEVEL_LABEL: Record<KpiLevel, string> = {
  plant: "Plant KPI",
  mu: "MU & HPT KPI",
  hpt: "HPT KPI",
};

export function KpiHeader({
  level,
  plants,
  selectedPlantId,
  onSelectPlant,
  selectedMuId,
  onSelectMu,
  selectedHptId,
  onSelectHpt,
  year,
  onSelectYear,
  loading,
  disabled,
  right,
}: {
  level: KpiLevel;
  plants: PlantItem[];
  selectedPlantId: number | null;
  onSelectPlant: (id: number) => void;
  selectedMuId?: number | null;
  onSelectMu?: (id: number) => void;
  selectedHptId?: number | null;
  onSelectHpt?: (id: number) => void;
  year: number;
  onSelectYear: (year: number) => void;
  loading: boolean;
  disabled?: boolean;
  right?: React.ReactNode;
}) {
  const selectedPlant: PlantItem | null =
    plants.find((p) => p.id === selectedPlantId) ?? null;

  const muList: ManufacturingUnitItem[] = selectedPlant?.manufacturing_units ?? [];
  const selectedMu: ManufacturingUnitItem | null =
    muList.find((m) => m.id === selectedMuId) ?? null;

  const hptList: HptItem[] = selectedMu?.hpts ?? [];

  return (
    <div className="flex flex-wrap items-center justify-between gap-2 rounded-md border bg-background px-3 py-1.5">
      <div className="flex min-w-0 flex-wrap items-center gap-1.5 text-xs text-muted-foreground">
        <ClipboardList className="h-3.5 w-3.5" />
        <span>KPI Record</span>
        <ChevronRight className="h-3 w-3" />
        <span className="font-medium text-foreground">{LEVEL_LABEL[level]}</span>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        {/* Plant selector */}
        <div className="flex items-center gap-1">
          <Label className="text-xs text-muted-foreground">Plant</Label>
          <select
            className="h-9 max-w-[14rem] truncate rounded-md border border-input bg-background px-2 text-sm font-semibold leading-tight outline-none focus:ring-2 focus:ring-ring"
            value={selectedPlantId ?? ""}
            onChange={(e) => onSelectPlant(Number(e.target.value))}
            disabled={loading || disabled || plants.length === 0}
          >
            {plants.length === 0 ? <option value="">No plants</option> : null}
            {plants.map((p) => (
              <option key={p.id} value={p.id}>{p.name}</option>
            ))}
          </select>
        </div>

        {/* MU selector */}
        {(level === "mu" || level === "hpt") && onSelectMu ? (
          <div className="flex items-center gap-1">
            <Label className="text-xs text-muted-foreground">MU</Label>
            <select
              className="h-9 max-w-[14rem] truncate rounded-md border border-input bg-background px-2 text-sm font-semibold leading-tight outline-none focus:ring-2 focus:ring-ring"
              value={selectedMuId ?? ""}
              onChange={(e) => onSelectMu(Number(e.target.value))}
              disabled={loading || disabled || muList.length === 0}
            >
              {muList.length === 0 ? <option value="">No MU</option> : null}
              {muList.map((m) => (
                <option key={m.id} value={m.id}>{m.name}</option>
              ))}
            </select>
          </div>
        ) : null}

        {/* HPT selector */}
        {level === "hpt" && onSelectHpt ? (
          <div className="flex items-center gap-1">
            <Label className="text-xs text-muted-foreground">HPT</Label>
            <select
              className="h-9 max-w-[14rem] truncate rounded-md border border-input bg-background px-2 text-sm font-semibold leading-tight outline-none focus:ring-2 focus:ring-ring"
              value={selectedHptId ?? ""}
              onChange={(e) => onSelectHpt(Number(e.target.value))}
              disabled={loading || disabled || hptList.length === 0}
            >
              {hptList.length === 0 ? <option value="">No HPT</option> : null}
              {hptList.map((h) => (
                <option key={h.id} value={h.id}>{h.name}</option>
              ))}
            </select>
          </div>
        ) : null}

        {/* Year selector */}
        <div className="flex items-center gap-1">
          <Label className="text-xs text-muted-foreground">Year</Label>
          <input
            type="number"
            className="h-9 w-20 rounded-md border border-input bg-background px-2 text-sm leading-tight outline-none focus:ring-2 focus:ring-ring"
            min={2000}
            max={2100}
            value={year}
            onChange={(e) => {
              const v = Number(e.target.value);
              if (Number.isFinite(v)) onSelectYear(v);
            }}
          />
        </div>

        {right}
      </div>
    </div>
  );
}
