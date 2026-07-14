import { useEffect, useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  fetchMasterData,
  type HptItem,
  type MachineItem,
  type ManufacturingUnitItem,
} from "@/features/master-data/api";
import {
  EmptyState,
  HptView,
  MuView,
  PlantView,
} from "@/features/dashboard/hierarchy";
import { MachineWidgetDashboard } from "@/features/dashboard/machine/MachineDashboard";

type DashboardView = "plant" | "mu" | "hpt" | "machine";

export function DashboardPage() {
  const [plantId, setPlantId] = useState<number | null>(null);
  const [selectedMuId, setSelectedMuId] = useState<number | null>(null);
  const [selectedHptId, setSelectedHptId] = useState<number | null>(null);
  const [selectedMachineId, setSelectedMachineId] = useState<number | null>(null);
  const [view, setView] = useState<DashboardView>("plant");
  const [productionV2, setProductionV2] = useState(false);

  const query = useQuery({ queryKey: ["master-data", "dashboard"], queryFn: () => fetchMasterData("") });
  const plants = query.data?.items ?? [];

  useEffect(() => {
    if (plantId === null && plants.length > 0) setPlantId(plants[0].id);
  }, [plantId, plants]);

  const plant = useMemo(
    () => plants.find((item) => item.id === plantId) ?? plants[0] ?? null,
    [plantId, plants],
  );
  const selectedMu = useMemo(
    () => plant?.manufacturing_units.find((item) => item.id === selectedMuId) ?? null,
    [plant, selectedMuId],
  );
  const selectedHpt = useMemo(
    () => selectedMu?.hpts.find((item) => item.id === selectedHptId) ?? null,
    [selectedHptId, selectedMu],
  );
  const selectedMachine = useMemo(
    () => selectedHpt?.machines.find((item) => item.id === selectedMachineId) ?? null,
    [selectedHpt, selectedMachineId],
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
      <main className="min-h-0 flex-1 overflow-auto p-3">
        {query.isLoading ? <EmptyState text="Loading master data..." /> : null}
        {!query.isLoading && !plant ? <EmptyState text="No plant master data." /> : null}
        {plant && view === "plant" ? (
          <PlantView
            plant={plant}
            plants={plants}
            loading={query.isLoading}
            productionV2={productionV2}
            onSelectView={setProductionV2}
            onSelectPlant={selectPlant}
            onOpenMu={openMu}
          />
        ) : null}
        {plant && view === "mu" ? (
          <MuView
            selectedMu={selectedMu}
            productionV2={productionV2}
            onSelectView={setProductionV2}
            onBack={() => setView("plant")}
            onOpenHpt={openHpt}
          />
        ) : null}
        {plant && view === "hpt" ? (
          <HptView
            selectedMu={selectedMu}
            selectedHpt={selectedHpt}
            onBack={() => setView("mu")}
            onOpenMachine={openMachine}
          />
        ) : null}
        {plant && view === "machine" && selectedMu && selectedHpt && selectedMachine ? (
          <MachineWidgetDashboard
            plant={plant}
            selectedMu={selectedMu}
            selectedHpt={selectedHpt}
            machine={selectedMachine}
            onBack={() => setView("hpt")}
          />
        ) : null}
      </main>
    </div>
  );
}
