import { useEffect, useMemo, useState, type ReactNode } from "react";
import { useQuery } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight, Factory, Layers3, MonitorCog, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { fetchMasterData, HptItem, MachineItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";

type DashboardView = "plant" | "mu" | "hpt" | "machine";

export function DashboardPage() {
  const [plantId, setPlantId] = useState<number | null>(null);
  const [selectedMuId, setSelectedMuId] = useState<number | null>(null);
  const [selectedHptId, setSelectedHptId] = useState<number | null>(null);
  const [selectedMachineId, setSelectedMachineId] = useState<number | null>(null);
  const [view, setView] = useState<DashboardView>("plant");
  const query = useQuery({ queryKey: ["master-data", "dashboard"], queryFn: () => fetchMasterData("") });
  const plants = query.data?.items ?? [];

  useEffect(() => {
    if (plantId === null && plants.length > 0) setPlantId(plants[0].id);
  }, [plantId, plants]);

  const plant = useMemo(() => plants.find((item) => item.id === plantId) ?? plants[0] ?? null, [plantId, plants]);
  const selectedMu = useMemo(
    () => plant?.manufacturing_units.find((item) => item.id === selectedMuId) ?? null,
    [plant, selectedMuId]
  );
  const selectedHpt = useMemo(() => selectedMu?.hpts.find((item) => item.id === selectedHptId) ?? null, [selectedHptId, selectedMu]);
  const selectedMachine = useMemo(
    () => selectedHpt?.machines.find((item) => item.id === selectedMachineId) ?? null,
    [selectedHpt, selectedMachineId]
  );

  function selectPlant(nextPlantId: number) {
    setPlantId(nextPlantId);
    setSelectedMuId(null);
    setSelectedHptId(null);
    setSelectedMachineId(null);
    setView("plant");
  }

  function openMu(mu: ManufacturingUnitItem) {
    setSelectedMuId(mu.id);
    setSelectedHptId(null);
    setSelectedMachineId(null);
    setView("mu");
  }

  function openHpt(hpt: HptItem) {
    setSelectedHptId(hpt.id);
    setSelectedMachineId(null);
    setView("hpt");
  }

  function openMachine(machine: MachineItem) {
    setSelectedMachineId(machine.id);
    setView("machine");
  }

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <main className="min-h-0 flex-1 overflow-auto p-4 lg:p-6">
        {query.isLoading ? <EmptyState text="Loading master data..." /> : null}
        {!query.isLoading && !plant ? <EmptyState text="No plant master data." /> : null}
        {plant && view === "plant" ? (
          <PlantView
            plant={plant}
            plants={plants}
            loading={query.isLoading}
            onSelectPlant={selectPlant}
            onOpenMu={openMu}
          />
        ) : null}
        {plant && view === "mu" ? <MuView plant={plant} selectedMu={selectedMu} onBack={() => setView("plant")} onOpenHpt={openHpt} /> : null}
        {plant && view === "hpt" ? (
          <HptView
            plant={plant}
            selectedMu={selectedMu}
            selectedHpt={selectedHpt}
            onBack={() => setView("mu")}
            onOpenMachine={openMachine}
          />
        ) : null}
        {plant && view === "machine" ? (
          <MachineView
            plant={plant}
            selectedMu={selectedMu}
            selectedHpt={selectedHpt}
            selectedMachine={selectedMachine}
            onBack={() => setView("hpt")}
          />
        ) : null}
      </main>
    </div>
  );
}

function PlantView({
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
      <PlantViewHeader plant={plant} plants={plants} loading={loading} onSelectPlant={onSelectPlant} />
      {items.length === 0 ? <EmptyState text="No manufacturing units under this plant." /> : null}
      {items.length > 0 ? (
        <div className="grid min-h-0 flex-1 gap-3" style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}>
          {items.map((mu) => (
            <AreaColumn key={mu.id} title={mu.name} code={mu.code} icon={<Layers3 className="h-4 w-4" />} onClick={() => onOpenMu(mu)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function PlantViewHeader({
  plant,
  plants,
  loading,
  onSelectPlant,
}: {
  plant: PlantItem;
  plants: PlantItem[];
  loading: boolean;
  onSelectPlant: (plantId: number) => void;
}) {
  return (
    <div className="flex min-h-32 flex-col justify-between rounded-md border bg-background px-4 py-4">
      <div className="flex items-center gap-2 text-sm text-muted-foreground">
        <Factory className="h-4 w-4" />
        Plant View
      </div>
      <label className="mt-3 block w-40 text-sm font-medium">
        <span className="sr-only">Plant</span>
        <select
          className="h-11 w-full rounded-md border border-input bg-background px-3 text-lg font-semibold outline-none focus:ring-2 focus:ring-ring"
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
  );
}

function MuView({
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
      <ViewTitle icon={<Layers3 className="h-4 w-4" />} title={selectedMu.name} subtitle={`${plant.name} / MU View`}>
        <BackButton label="Plant View" onClick={onBack} />
      </ViewTitle>
      {items.length === 0 ? <EmptyState text="No HPT under this manufacturing unit." /> : null}
      {items.length > 0 ? (
        <div className="grid min-h-0 flex-1 gap-3" style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}>
          {items.map((hpt) => (
            <AreaColumn key={hpt.id} title={hpt.name} code={hpt.code} icon={<Users className="h-4 w-4" />} onClick={() => onOpenHpt(hpt)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function HptView({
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

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <ViewTitle icon={<Users className="h-4 w-4" />} title={selectedHpt.name} subtitle={`${plant.name} / ${selectedMu.name} / HPT View`}>
        <BackButton label="MU View" onClick={onBack} />
      </ViewTitle>
      {machines.length === 0 ? <EmptyState text="No machine IDs under this HPT." /> : null}
      {machines.length > 0 ? (
        <div className="flex min-h-0 flex-1 flex-col gap-3">
          {machines.map((machine) => (
            <MachineBand key={machine.id} machine={machine} onClick={() => onOpenMachine(machine)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function MachineView({
  plant,
  selectedMu,
  selectedHpt,
  selectedMachine,
  onBack,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  selectedHpt: HptItem | null;
  selectedMachine: MachineItem | null;
  onBack: () => void;
}) {
  if (!selectedMu || !selectedHpt || !selectedMachine) return <EmptyState text="Select a machine from HPT View." />;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <ViewTitle
        icon={<MonitorCog className="h-4 w-4" />}
        title={selectedMachine.machine_id}
        subtitle={`${plant.name} / ${selectedMu.name} / ${selectedHpt.name} / Machine View`}
      >
        <BackButton label="HPT View" onClick={onBack} />
      </ViewTitle>
      <div className="flex min-h-0 flex-1 rounded-md border border-dashed bg-background" />
    </div>
  );
}

function ViewTitle({ icon, title, subtitle, children }: { icon: ReactNode; title: string; subtitle: string; children?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 rounded-md border bg-background px-4 py-3">
      <div className="min-w-0">
        <div className="flex items-center gap-2 text-sm text-muted-foreground">
          {icon}
          {subtitle}
        </div>
        <h2 className="mt-1 truncate text-lg font-semibold">{title}</h2>
      </div>
      {children}
    </div>
  );
}

function BackButton({ label, onClick }: { label: string; onClick: () => void }) {
  return (
    <Button type="button" variant="outline" size="sm" onClick={onClick}>
      <ChevronLeft className="mr-2 h-4 w-4" />
      {label}
    </Button>
  );
}

function AreaColumn({ title, code, icon, onClick }: { title: string; code: string; icon: ReactNode; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-full flex-col rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      )}
    >
      <div className="flex items-center justify-between gap-3 border-b px-4 py-3">
        <div className="min-w-0">
          <div className="flex items-center gap-2 text-xs uppercase text-muted-foreground">
            {icon}
            {code}
          </div>
          <div className="mt-1 truncate text-sm font-semibold">{title}</div>
        </div>
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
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
        "group flex min-h-28 flex-1 rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      )}
    >
      <div className="flex w-56 shrink-0 items-center gap-2 border-r px-4 text-sm font-semibold">
        <MonitorCog className="h-4 w-4 text-muted-foreground" />
        <span className="truncate">{machine.machine_id}</span>
      </div>
      <div className="flex flex-1 items-center justify-end px-4">
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
      </div>
    </button>
  );
}

function EmptyState({ text }: { text: string }) {
  return <div className="flex min-h-48 items-center justify-center rounded-md border border-dashed bg-background text-sm text-muted-foreground">{text}</div>;
}
