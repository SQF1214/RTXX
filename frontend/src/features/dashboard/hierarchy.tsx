import type { ReactNode } from "react";
import { ChevronLeft, ChevronRight, Factory, Layers3, MonitorCog, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import type { HptItem, MachineItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";

/** Sort items: explicit display_order (>0) first in ascending order, then 0-order items alphabetically by name. */
function sortByDisplayOrder<T extends { display_order: number; name?: string | null; machine_id?: string }>(items: T[]): T[] {
  return [...items].sort((a, b) => {
    const aZero = a.display_order === 0;
    const bZero = b.display_order === 0;
    if (!aZero && !bZero) return a.display_order - b.display_order;
    if (!aZero && bZero) return -1;
    if (aZero && !bZero) return 1;
    const aName = a.name ?? a.machine_id ?? "";
    const bName = b.name ?? b.machine_id ?? "";
    return aName.localeCompare(bName);
  });
}

export function PlantView({
  plant,
  plants,
  loading,
  onSelectPlant,
  onOpenMu,
}: {
  plant: PlantItem;
  plants: PlantItem[];
  loading: boolean;
  onSelectPlant: (plantId: number) => void;
  onOpenMu: (mu: ManufacturingUnitItem) => void;
}) {
  const items = plant.manufacturing_units;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      {/* Merged: Plant selector + Overall block */}
      <div className="flex flex-col rounded-md border bg-background" style={{ flex: "0 0 40%" }}>
        <div className="flex flex-wrap items-center justify-between gap-2 border-b px-3 py-1.5">
          <div className="flex min-w-0 items-center gap-1.5 text-xs text-muted-foreground">
            <Factory className="h-3.5 w-3.5" />
            Plant View
          </div>
          <label className="block">
            <span className="sr-only">Plant</span>
            <select
              className="h-9 max-w-[18rem] truncate rounded-md border border-input bg-background px-2 text-sm font-semibold leading-tight outline-none focus:ring-2 focus:ring-ring"
              value={plant.id}
              onChange={(event) => onSelectPlant(Number(event.target.value))}
              disabled={loading || plants.length === 0}
            >
              {plants.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.name}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="flex flex-1 items-center justify-center text-xs text-muted-foreground">
          — Plant-level KPI summary coming soon —
        </div>
      </div>

      {/* MU columns */}
      {items.length === 0 ? <EmptyState text="No manufacturing units under this plant." /> : null}
      {items.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 gap-3"
          style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}
        >
          {sortByDisplayOrder(items).map((mu) => (
            <AreaColumn
              key={mu.id}
              title={mu.name}
              code={mu.code}
              icon={<Layers3 className="h-4 w-4" />}
              onClick={() => onOpenMu(mu)}
            />
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function MuView({
  plant,
  selectedMu,
  onBack,
  onOpenHpt,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  onBack: () => void;
  onOpenHpt: (hpt: HptItem) => void;
}) {
  if (!selectedMu) return <EmptyState text="Select a manufacturing unit from Plant View." />;
  const items = selectedMu.hpts;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      {/* Merged: MU title/back + Overall block */}
      <div className="flex flex-col rounded-md border bg-background" style={{ flex: "0 0 40%" }}>
        <div className="flex flex-wrap items-center justify-between gap-2 border-b px-3 py-1.5">
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
              <Layers3 className="h-3.5 w-3.5" />
              {plant.name} / MU View
            </div>
            <h2 className="truncate text-base font-semibold leading-tight">{selectedMu.name}</h2>
          </div>
          <BackButton label="Plant View" onClick={onBack} />
        </div>
        <div className="flex flex-1 items-center justify-center text-xs text-muted-foreground">
          — MU-level KPI summary coming soon —
        </div>
      </div>

      {/* HPT columns */}
      {items.length === 0 ? <EmptyState text="No HPT under this manufacturing unit." /> : null}
      {items.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 gap-3"
          style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}
        >
          {sortByDisplayOrder(items).map((hpt) => (
            <AreaColumn
              key={hpt.id}
              title={hpt.name}
              code={hpt.code}
              icon={<Users className="h-4 w-4" />}
              onClick={() => onOpenHpt(hpt)}
            />
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function HptView({
  plant,
  selectedMu,
  selectedHpt,
  onBack,
  onOpenMachine,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  selectedHpt: HptItem | null;
  onBack: () => void;
  onOpenMachine: (machine: MachineItem) => void;
}) {
  if (!selectedMu || !selectedHpt) return <EmptyState text="Select an HPT from MU View." />;
  const machines = selectedHpt.machines;
  const blockCount = machines.length % 2 === 0 ? machines.length : machines.length + 1;
  const blankBlockCount = blockCount - machines.length;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <ViewTitle
        icon={<Users className="h-3.5 w-3.5" />}
        title={selectedHpt.name}
        subtitle={`${plant.name} / ${selectedMu.name} / HPT View`}
      >
        <BackButton label="MU View" onClick={onBack} />
      </ViewTitle>
      {machines.length === 0 ? <EmptyState text="No machine IDs under this HPT." /> : null}
      {machines.length > 0 ? (
        <div
          className="grid min-h-0 flex-1 grid-cols-2 gap-3"
          style={{ gridTemplateRows: `repeat(${Math.ceil(blockCount / 2)}, minmax(0, 1fr))` }}
        >
          {sortByDisplayOrder(machines).map((machine) => (
            <MachineBand key={machine.id} machine={machine} onClick={() => onOpenMachine(machine)} />
          ))}
          {Array.from({ length: blankBlockCount }, (_, index) => (
            <EmptyMachineBlock key={`empty-machine-block-${index}`} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

export function ViewTitle({
  icon,
  title,
  subtitle,
  children,
}: {
  icon: ReactNode;
  title: string;
  subtitle: string;
  children?: ReactNode;
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 rounded-md border bg-background px-3 py-1.5">
      <div className="min-w-0">
        <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
          {icon}
          {subtitle}
        </div>
        <h2 className="truncate text-base font-semibold leading-tight">{title}</h2>
      </div>
      {children}
    </div>
  );
}

export function BackButton({ label, onClick }: { label: string; onClick: () => void }) {
  return (
    <Button type="button" variant="outline" size="sm" onClick={onClick}>
      <ChevronLeft className="mr-2 h-4 w-4" />
      {label}
    </Button>
  );
}

export function AreaColumn({
  code,
  icon,
  onClick,
}: {
  title?: string;
  code: string;
  icon: ReactNode;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-full flex-col rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      <div className="flex items-center gap-2 px-3 py-2">
        <div className="flex items-center gap-1.5 text-xs uppercase text-muted-foreground">
          {icon}
          {code}
        </div>
        <ChevronRight className="ml-auto h-3.5 w-3.5 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
      </div>
      <div className="flex flex-1 items-center justify-center p-4 text-xs text-muted-foreground" />
    </button>
  );
}

function MachineBand({ machine, onClick }: { machine: MachineItem; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-0 rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      <div className="flex flex-1 flex-col">
        <div className="flex items-center gap-2 border-b px-4 py-3 text-sm font-semibold">
          <MonitorCog className="h-4 w-4 text-muted-foreground" />
          <span className="truncate">{machine.machine_id}</span>
          <ChevronRight className="ml-auto h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
        </div>
        <div className="flex flex-1 items-center justify-center p-4 text-xs text-muted-foreground">
          {machine.name ?? "Machine"}
        </div>
      </div>
    </button>
  );
}

function EmptyMachineBlock() {
  return (
    <div className="min-h-0 rounded-md border border-dashed bg-background/60" aria-hidden="true" />
  );
}

export function EmptyState({ text }: { text: string }) {
  return (
    <div className="flex min-h-48 items-center justify-center rounded-md border border-dashed bg-background text-sm text-muted-foreground">
      {text}
    </div>
  );
}
