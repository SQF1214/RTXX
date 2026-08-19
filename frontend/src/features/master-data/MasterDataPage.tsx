import { CSSProperties, FormEvent, ReactNode, useEffect, useId, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ChevronDown, ChevronRight, Circle, Cog, Database, Factory, Hash, Layers3, MapPin, Pencil, Plus, Power, Save, Search, Trash2, Users, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";
import {
  MachineStructureEditor,
  StructureTemplateManager,
} from "@/features/master-data/MachineStructureManager";
import { EquipmentSensorPanel } from "@/features/master-data/EquipmentSensorPanel";
import {
  createHpt,
  createMachine,
  createManufacturingUnit,
  createPlant,
  deleteHpt,
  deleteMachine,
  deleteManufacturingUnit,
  deletePlant,
  fetchMasterData,
  HptItem,
  MachineItem,
  ManufacturingUnitItem,
  NamedMasterDataPayload,
  PlantItem,
  StructureEquipment,
  StructureFunctionLocation,
  updateHpt,
  updateMachine,
  updateManufacturingUnit,
  updatePlant,
} from "@/features/master-data/api";

type SelectionKind =
  | "plant"
  | "mu"
  | "hpt"
  | "machine"
  | "function_location"
  | "equipment";

type Selection = { kind: SelectionKind; id: number } | null;

type EditableSelectedEntity =
  | { kind: "plant"; item: PlantItem }
  | { kind: "mu"; item: ManufacturingUnitItem; parent: PlantItem }
  | { kind: "hpt"; item: HptItem; parent: ManufacturingUnitItem; plant: PlantItem }
  | { kind: "machine"; item: MachineItem; parent: HptItem; plant: PlantItem; mu: ManufacturingUnitItem };

type SelectedEntity =
  | EditableSelectedEntity
  | {
      kind: "function_location";
      item: StructureFunctionLocation;
      parent: MachineItem;
      hpt: HptItem;
      plant: PlantItem;
      mu: ManufacturingUnitItem;
    }
  | {
      kind: "equipment";
      item: StructureEquipment;
      parent: StructureFunctionLocation;
      machine: MachineItem;
      hpt: HptItem;
      plant: PlantItem;
      mu: ManufacturingUnitItem;
    };

interface NamedDraft {
  code: string;
  name: string;
  display_order: number;
}

interface MachineDraft {
  machine_id: string;
  name: string;
  serial_number: string;
  machine_type: string;
  display_order: number;
}

const emptyNamedDraft: NamedDraft = { code: "", name: "", display_order: 0 };
const emptyMachineDraft: MachineDraft = { machine_id: "", name: "", serial_number: "", machine_type: "", display_order: 0 };

/** 3D model variants for the Plant Digital Twin. Empty = plain block. */
const MACHINE_TYPE_OPTIONS: { value: string; label: string }[] = [
  { value: "", label: "None (plain block)" },
  { value: "mixing", label: "Mixing Machine" },
  { value: "extruder", label: "Extruder" },
  { value: "calendar", label: "Calender" },
  { value: "assembly", label: "Tire Assembly Machine" },
  { value: "curing", label: "Curing Machine" },
];

const levelLabels: Record<SelectionKind, string> = {
  plant: "Plant",
  mu: "Manufacturing Unit",
  hpt: "HPT",
  machine: "Machine ID",
  function_location: "Function Location",
  equipment: "Equipment",
};

function namedPayload(draft: NamedDraft): NamedMasterDataPayload {
  return {
    code: draft.code.trim().toUpperCase(),
    name: draft.name.trim(),
    display_order: draft.display_order,
  };
}

function findSelected(plants: PlantItem[], selection: Selection): SelectedEntity | null {
  if (!selection) return plants[0] ? { kind: "plant", item: plants[0] } : null;

  for (const plant of plants) {
    if (selection.kind === "plant" && plant.id === selection.id) return { kind: "plant", item: plant };
    for (const mu of plant.manufacturing_units) {
      if (selection.kind === "mu" && mu.id === selection.id) return { kind: "mu", item: mu, parent: plant };
      for (const hpt of mu.hpts) {
        if (selection.kind === "hpt" && hpt.id === selection.id) return { kind: "hpt", item: hpt, parent: mu, plant };
          for (const machine of hpt.machines) {
            if (selection.kind === "machine" && machine.id === selection.id) {
              return { kind: "machine", item: machine, parent: hpt, plant, mu };
            }
            for (const location of machine.structure_assignment?.function_locations ?? []) {
              if (
                selection.kind === "function_location" &&
                location.id === selection.id
              ) {
                return {
                  kind: "function_location",
                  item: location,
                  parent: machine,
                  hpt,
                  plant,
                  mu,
                };
              }
              for (const equipment of location.equipments) {
                if (selection.kind === "equipment" && equipment.id === selection.id) {
                  return {
                    kind: "equipment",
                    item: equipment,
                    parent: location,
                    machine,
                    hpt,
                    plant,
                    mu,
                  };
                }
              }
            }
        }
      }
    }
  }
  return plants[0] ? { kind: "plant", item: plants[0] } : null;
}

function buildBreadcrumb(selected: SelectedEntity | null) {
  if (!selected) return [];
  if (selected.kind === "plant") return [selected.item.name];
  if (selected.kind === "mu") return [selected.parent.name, selected.item.name];
  if (selected.kind === "hpt") return [selected.plant.name, selected.parent.name, selected.item.name];
  if (selected.kind === "machine") {
    return [selected.plant.name, selected.mu.name, selected.parent.name, selected.item.machine_id];
  }
  if (selected.kind === "function_location") {
    return [
      selected.plant.name,
      selected.mu.name,
      selected.hpt.name,
      selected.parent.machine_id,
      selected.item.name,
    ];
  }
  return [
    selected.plant.name,
    selected.mu.name,
    selected.hpt.name,
    selected.machine.machine_id,
    selected.parent.name,
    selected.item.name,
  ];
}

function selectionFromEntity(entity: SelectedEntity | null): Selection {
  if (!entity) return null;
  return { kind: entity.kind, id: entity.item.id! };
}

function selectedDisplayName(entity: SelectedEntity) {
  if (entity.kind === "machine") return entity.item.machine_id;
  return entity.item.name;
}

function textMatches(term: string, ...values: Array<string | null | undefined>) {
  return values.some((value) => value?.toLocaleLowerCase().includes(term));
}

function plantContainsSearchMatch(plant: PlantItem, term: string) {
  if (!term || textMatches(term, plant.code, plant.name)) return true;
  return plant.manufacturing_units.some((mu) => {
    if (textMatches(term, mu.code, mu.name)) return true;
    return mu.hpts.some((hpt) => {
      if (textMatches(term, hpt.code, hpt.name)) return true;
      return hpt.machines.some((machine) => {
        if (
          textMatches(
            term,
            machine.machine_id,
            machine.name,
            machine.serial_number,
          )
        ) {
          return true;
        }
        return (machine.structure_assignment?.function_locations ?? []).some(
          (location) =>
            textMatches(term, location.name) ||
            location.equipments.some((equipment) =>
              textMatches(term, equipment.name),
            ),
        );
      });
    });
  });
}

function equipmentSensorCount(equipment: StructureEquipment) {
  return equipment.sensor_count ?? 0;
}

function locationSensorCount(location: StructureFunctionLocation) {
  return location.equipments.reduce(
    (sum, equipment) => sum + equipmentSensorCount(equipment),
    0,
  );
}

function machineSensorCount(machine: MachineItem) {
  return (machine.structure_assignment?.function_locations ?? []).reduce(
    (sum, location) => sum + locationSensorCount(location),
    0,
  );
}

function hptSensorCount(hpt: HptItem) {
  return hpt.machines.reduce(
    (sum, machine) => sum + machineSensorCount(machine),
    0,
  );
}

function muSensorCount(mu: ManufacturingUnitItem) {
  return mu.hpts.reduce((sum, hpt) => sum + hptSensorCount(hpt), 0);
}

function plantSensorCount(plant: PlantItem) {
  return plant.manufacturing_units.reduce(
    (sum, mu) => sum + muSensorCount(mu),
    0,
  );
}

function sensorCountLabel(count: number) {
  return `${count} Sensor${count === 1 ? "" : "s"}`;
}

export function MasterDataPage() {
  const [search, setSearch] = useState("");
  const [selection, setSelection] = useState<Selection>(null);
  const [error, setError] = useState<string | null>(null);
  const [treePanelWidth, setTreePanelWidth] = useState(380);
  const [detailsOpen, setDetailsOpen] = useState(false);
  const queryClient = useQueryClient();
  const query = useQuery({ queryKey: ["master-data"], queryFn: () => fetchMasterData("") });
  const plants = query.data?.items ?? [];
  const searchTerm = search.trim().toLocaleLowerCase();
  const visiblePlants = useMemo(
    () => plants.filter((plant) => plantContainsSearchMatch(plant, searchTerm)),
    [plants, searchTerm],
  );
  const selected = useMemo(() => findSelected(plants, selection), [plants, selection]);

  useEffect(() => {
    if (!selection && plants.length > 0) setSelection({ kind: "plant", id: plants[0].id });
  }, [plants, selection]);
  useEffect(() => {
    setDetailsOpen(false);
  }, [selection?.kind, selection?.id]);

  function refresh() {
    return queryClient.invalidateQueries({ queryKey: ["master-data"] });
  }

  function mutationError(err: unknown) {
    setError(err instanceof Error ? err.message : "Request failed");
  }

  const addPlant = useMutation({
    mutationFn: createPlant,
    onSuccess: async (item) => {
      setError(null);
      setSelection({ kind: "plant", id: item.id });
      await refresh();
    },
    onError: mutationError,
  });

  const addMu = useMutation({
    mutationFn: ({ plantId, payload }: { plantId: number; payload: NamedMasterDataPayload }) =>
      createManufacturingUnit(plantId, payload),
    onSuccess: async (item) => {
      setError(null);
      setSelection({ kind: "mu", id: item.id });
      await refresh();
    },
    onError: mutationError,
  });

  const addHpt = useMutation({
    mutationFn: ({ manufacturingUnitId, payload }: { manufacturingUnitId: number; payload: NamedMasterDataPayload }) =>
      createHpt(manufacturingUnitId, payload),
    onSuccess: async (item) => {
      setError(null);
      setSelection({ kind: "hpt", id: item.id });
      await refresh();
    },
    onError: mutationError,
  });

  const addMachine = useMutation({
    mutationFn: ({ hptId, payload }: { hptId: number; payload: MachineDraft }) =>
      createMachine(hptId, {
        machine_id: payload.machine_id.trim().toUpperCase(),
        name: payload.name.trim() || null,
        serial_number: payload.serial_number.trim() || null,
        machine_type: payload.machine_type || null,
      }),
    onSuccess: async (item) => {
      setError(null);
      setSelection({ kind: "machine", id: item.id });
      await refresh();
    },
    onError: mutationError,
  });

  const saveStatus = useMutation({
    mutationFn: async ({ entity, isActive }: { entity: EditableSelectedEntity; isActive: boolean }) => {
      if (entity.kind === "plant") return updatePlant(entity.item.id, { is_active: isActive });
      if (entity.kind === "mu") return updateManufacturingUnit(entity.item.id, { is_active: isActive });
      if (entity.kind === "hpt") return updateHpt(entity.item.id, { is_active: isActive });
      return updateMachine(entity.item.id, { is_active: isActive });
    },
    onSuccess: async () => {
      setError(null);
      await refresh();
    },
    onError: mutationError,
  });

  const saveDetails = useMutation({
    mutationFn: async ({ entity, draft }: { entity: EditableSelectedEntity; draft: NamedDraft | MachineDraft }) => {
      if (entity.kind === "machine") {
        const machineDraft = draft as MachineDraft;
        return updateMachine(entity.item.id, {
          machine_id: machineDraft.machine_id.trim().toUpperCase(),
          name: machineDraft.name.trim() || null,
          serial_number: machineDraft.serial_number.trim() || null,
          machine_type: machineDraft.machine_type || null,
        });
      }
      const namedDraft = draft as NamedDraft;
      const payload = namedPayload(namedDraft);
      if (entity.kind === "plant") return updatePlant(entity.item.id, payload);
      if (entity.kind === "mu") return updateManufacturingUnit(entity.item.id, payload);
      return updateHpt(entity.item.id, payload);
    },
    onSuccess: async () => {
      setError(null);
      await refresh();
    },
    onError: mutationError,
  });

  const deleteEntity = useMutation({
    mutationFn: async (entity: EditableSelectedEntity) => {
      if (entity.kind === "plant") return deletePlant(entity.item.id);
      if (entity.kind === "mu") return deleteManufacturingUnit(entity.item.id);
      if (entity.kind === "hpt") return deleteHpt(entity.item.id);
      return deleteMachine(entity.item.id);
    },
    onSuccess: async () => {
      setError(null);
      setSelection(null);
      await refresh();
    },
    onError: mutationError,
  });

  const busy = addPlant.isPending || addMu.isPending || addHpt.isPending || addMachine.isPending;
  const detailBusy = saveStatus.isPending || saveDetails.isPending || deleteEntity.isPending;
  const breadcrumb = buildBreadcrumb(selected);
  const editableSelected =
    selected &&
    selected.kind !== "function_location" &&
    selected.kind !== "equipment"
      ? selected
      : null;
  const gridStyle = {
    "--master-data-columns": detailsOpen
      ? `${treePanelWidth}px 8px minmax(0,1fr) 320px`
      : `${treePanelWidth}px 8px minmax(0,1fr)`,
  } as CSSProperties;

  function startTreeResize(event: React.PointerEvent<HTMLDivElement>) {
    event.preventDefault();
    const startX = event.clientX;
    const startWidth = treePanelWidth;
    document.body.style.cursor = "col-resize";
    document.body.style.userSelect = "none";

    function onPointerMove(moveEvent: PointerEvent) {
      const nextWidth = Math.min(640, Math.max(280, startWidth + moveEvent.clientX - startX));
      setTreePanelWidth(nextWidth);
    }

    function stopResize() {
      document.body.style.cursor = "";
      document.body.style.userSelect = "";
      document.removeEventListener("pointermove", onPointerMove);
      document.removeEventListener("pointerup", stopResize);
      document.removeEventListener("pointercancel", stopResize);
    }

    document.addEventListener("pointermove", onPointerMove);
    document.addEventListener("pointerup", stopResize);
    document.addEventListener("pointercancel", stopResize);
  }

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="flex min-h-16 shrink-0 flex-wrap items-center justify-between gap-3 border-b bg-background px-4 py-3 lg:px-6">
        <div className="min-w-0">
          <div className="flex items-center gap-2 text-sm text-muted-foreground">
            <Database className="h-4 w-4" />
            Master Data
          </div>
          <h1 className="mt-1 truncate text-xl font-semibold tracking-tight">Production Unit Master Data</h1>
        </div>
        <div className="grid grid-cols-2 gap-2 text-xs sm:grid-cols-5">
          <Metric label="Plants" value={query.data?.summary.plants ?? 0} />
          <Metric label="MU" value={query.data?.summary.manufacturing_units ?? 0} />
          <Metric label="HPT" value={query.data?.summary.hpts ?? 0} />
          <Metric label="Machines" value={query.data?.summary.machines ?? 0} />
        </div>
      </header>

      <main className="grid min-h-0 flex-1 grid-cols-[var(--master-data-columns)] overflow-hidden" style={gridStyle}>
        <aside className="min-h-0 overflow-auto border-r bg-background p-3">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
            <Input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search hierarchy" className="pl-9" />
          </div>

          <div className="mt-3 space-y-2">
            <NamedCreateForm
              title="Plant"
              buttonLabel="Add Plant"
              codePlaceholder="PLT-A"
              namePlaceholder="Truck Tire Plant"
              disabled={busy}
              onSubmit={(draft) => addPlant.mutate(namedPayload(draft))}
            />
            {query.isLoading ? <div className="rounded-md border bg-card p-3 text-sm text-muted-foreground">Loading...</div> : null}
            {visiblePlants.length === 0 && !query.isLoading ? (
              <div className="rounded-md border border-dashed bg-card p-4 text-sm text-muted-foreground">
                {searchTerm ? "No hierarchy records match this search." : "No plant master data."}
              </div>
            ) : null}
            {visiblePlants.map((plant) => (
              <PlantTree
                key={plant.id}
                plant={plant}
                searchTerm={searchTerm}
                selected={selectionFromEntity(selected)}
                onSelect={setSelection}
              />
            ))}
          </div>
        </aside>

        <div
          role="separator"
          aria-label="Resize master data tree"
          aria-orientation="vertical"
          aria-valuemin={280}
          aria-valuemax={640}
          aria-valuenow={treePanelWidth}
          tabIndex={0}
          onPointerDown={startTreeResize}
          onKeyDown={(event) => {
            if (event.key === "ArrowLeft") setTreePanelWidth((current) => Math.max(280, current - 24));
            if (event.key === "ArrowRight") setTreePanelWidth((current) => Math.min(640, current + 24));
          }}
          className="block cursor-col-resize bg-slate-100 transition-colors hover:bg-slate-300 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        />

        <section className="min-h-0 overflow-auto p-4 lg:p-6">
          {error ? <div className="mb-4 rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-700">{error}</div> : null}
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="flex flex-wrap items-center gap-1 text-sm text-muted-foreground">
                {breadcrumb.map((item, index) => (
                  <span key={`${item}-${index}`} className="inline-flex items-center gap-1">
                    {index > 0 ? <span>/</span> : null}
                    <span>{item}</span>
                  </span>
                ))}
              </div>
              <h2 className="mt-1 truncate text-lg font-semibold">{selected ? levelLabels[selected.kind] : "Master Data"}</h2>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              {selected ? (
                <CreateChildAction
                  selected={selected}
                  busy={busy}
                  onCreateMu={(plantId, draft) => addMu.mutate({ plantId, payload: namedPayload(draft) })}
                  onCreateHpt={(manufacturingUnitId, draft) => addHpt.mutate({ manufacturingUnitId, payload: namedPayload(draft) })}
                  onCreateMachine={(hptId, draft) => addMachine.mutate({ hptId, payload: draft })}
                />
              ) : null}
              {editableSelected ? (
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => setDetailsOpen(true)}
                >
                  <Pencil className="mr-2 h-4 w-4" />
                  Edit {levelLabels[editableSelected.kind]}
                </Button>
              ) : null}
            </div>
          </div>

          {selected ? (
            <ChildPanel selected={selected} onSelect={setSelection} />
          ) : (
            <div className="rounded-md border border-dashed bg-background p-6 text-sm text-muted-foreground">Create a plant to start.</div>
          )}
        </section>

        {detailsOpen && editableSelected ? (
          <aside className="min-h-0 overflow-auto border-l bg-background p-4">
            <div className="mb-3 flex justify-end">
              <Button
                size="sm"
                variant="ghost"
                aria-label="Close edit panel"
                onClick={() => setDetailsOpen(false)}
              >
                <X className="h-4 w-4" />
              </Button>
            </div>
            <DetailsPanel
              selected={editableSelected}
              busy={detailBusy}
              onSave={(entity, draft) => saveDetails.mutate({ entity, draft })}
              onToggleActive={(entity) => saveStatus.mutate({ entity, isActive: !entity.item.is_active })}
              onDelete={(entity) => {
                const label = selectedDisplayName(entity);
                if (confirm(`Delete ${levelLabels[entity.kind]} "${label}" and all child records?`)) {
                  deleteEntity.mutate(entity);
                }
              }}
            />
          </aside>
        ) : null}
      </main>
    </div>
  );
}

function Metric({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-md border bg-card px-3 py-2 text-right">
      <div className="text-[11px] font-medium uppercase text-muted-foreground">{label}</div>
      <div className="text-base font-semibold">{value}</div>
    </div>
  );
}

function NamedCreateForm({
  title,
  buttonLabel,
  codePlaceholder,
  namePlaceholder,
  disabled,
  onSubmit,
}: {
  title: string;
  buttonLabel?: string;
  codePlaceholder: string;
  namePlaceholder: string;
  disabled: boolean;
  onSubmit: (draft: NamedDraft) => void;
}) {
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState<NamedDraft>(emptyNamedDraft);

  function submit(event: FormEvent) {
    event.preventDefault();
    onSubmit(draft);
    setDraft(emptyNamedDraft);
    setOpen(false);
  }

  return (
    <>
      <Button size="sm" type="button" disabled={disabled} onClick={() => setOpen(true)}>
        <Plus className="mr-2 h-4 w-4" />
        {buttonLabel ?? `Add ${title}`}
      </Button>
      {open ? (
        <Modal title={`New ${title}`} onClose={() => setOpen(false)}>
          <form onSubmit={submit} className="space-y-3">
            <EditableField
              label="Code"
              value={draft.code}
              onChange={(value) => setDraft((current) => ({ ...current, code: value }))}
              placeholder={codePlaceholder}
              required
            />
            <EditableField
              label="Name"
              value={draft.name}
              onChange={(value) => setDraft((current) => ({ ...current, name: value }))}
              placeholder={namePlaceholder}
              required
            />
            <ModalActions disabled={disabled} onCancel={() => setOpen(false)} />
          </form>
        </Modal>
      ) : null}
    </>
  );
}

function MachineCreateForm({ disabled, onSubmit }: { disabled: boolean; onSubmit: (draft: MachineDraft) => void }) {
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState<MachineDraft>(emptyMachineDraft);

  function submit(event: FormEvent) {
    event.preventDefault();
    onSubmit(draft);
    setDraft(emptyMachineDraft);
    setOpen(false);
  }

  return (
    <>
      <Button size="sm" type="button" disabled={disabled} onClick={() => setOpen(true)}>
        <Plus className="mr-2 h-4 w-4" />
        Add Machine ID
      </Button>
      {open ? (
        <Modal title="New Machine ID" onClose={() => setOpen(false)}>
          <form onSubmit={submit} className="space-y-3">
            <EditableField
              label="Machine ID"
              value={draft.machine_id}
              onChange={(value) => setDraft((current) => ({ ...current, machine_id: value }))}
              placeholder="TBM-001"
              required
            />
            <EditableField
              label="Name"
              value={draft.name}
              onChange={(value) => setDraft((current) => ({ ...current, name: value }))}
              placeholder="Machine name"
            />
            <EditableField
              label="Serial"
              value={draft.serial_number}
              onChange={(value) => setDraft((current) => ({ ...current, serial_number: value }))}
              placeholder="Serial number"
            />
            <SelectField
              label="3D Model Type"
              value={draft.machine_type}
              options={MACHINE_TYPE_OPTIONS}
              onChange={(value) => setDraft((current) => ({ ...current, machine_type: value }))}
            />
            <ModalActions disabled={disabled} onCancel={() => setOpen(false)} />
          </form>
        </Modal>
      ) : null}
    </>
  );
}

function PlantTree({
  plant,
  searchTerm,
  selected,
  onSelect,
}: {
  plant: PlantItem;
  searchTerm: string;
  selected: Selection;
  onSelect: (selection: Selection) => void;
}) {
  const [collapsedNodes, setCollapsedNodes] = useState<Record<string, boolean>>({});

  function expandedFrom(
    state: Record<string, boolean>,
    key: string,
  ) {
    if (state[key] === undefined) {
      return searchTerm ? true : !key.startsWith("machine:");
    }
    return !state[key];
  }

  function isExpanded(key: string) {
    return expandedFrom(collapsedNodes, key);
  }

  function toggleNode(key: string) {
    setCollapsedNodes((current) => {
      const currentExpanded = current[key] === undefined ? !key.startsWith("machine:") : !current[key];
      return { ...current, [key]: currentExpanded };
    });
  }

  function toggleSubtree(keys: string[]) {
    setCollapsedNodes((current) => {
      const allExpanded = keys.every((key) => expandedFrom(current, key));
      const next = { ...current };
      for (const key of keys) {
        next[key] = allExpanded;
      }
      return next;
    });
  }

  function locationSubtreeKeys(location: StructureFunctionLocation) {
    return [`function-location:${location.id}`];
  }

  function machineSubtreeKeys(machine: MachineItem) {
    return [
      `machine:${machine.id}`,
      ...(machine.structure_assignment?.function_locations ?? []).flatMap(
        locationSubtreeKeys,
      ),
    ];
  }

  function hptSubtreeKeys(hpt: HptItem) {
    return [
      `hpt:${hpt.id}`,
      ...hpt.machines.flatMap(machineSubtreeKeys),
    ];
  }

  function muSubtreeKeys(mu: ManufacturingUnitItem) {
    return [
      `mu:${mu.id}`,
      ...mu.hpts.flatMap(hptSubtreeKeys),
    ];
  }

  function plantSubtreeKeys() {
    return [
      plantKey,
      ...plant.manufacturing_units.flatMap(muSubtreeKeys),
    ];
  }

  const plantKey = `plant:${plant.id}`;

  function renderEquipment(equipment: StructureEquipment) {
    return (
      <TreeButton
        key={equipment.id}
        icon={<Cog className="h-4 w-4" />}
        label={equipment.name}
        meta={sensorCountLabel(equipmentSensorCount(equipment))}
        active={selected?.kind === "equipment" && selected.id === equipment.id}
        inactive={false}
        onClick={() => onSelect({ kind: "equipment", id: equipment.id! })}
      />
    );
  }

  function renderFunctionLocation(location: StructureFunctionLocation) {
    const locationKey = `function-location:${location.id}`;
    return (
      <div key={location.id}>
        <TreeButton
          icon={<MapPin className="h-4 w-4" />}
          label={location.name}
          meta={sensorCountLabel(locationSensorCount(location))}
          active={
            selected?.kind === "function_location" && selected.id === location.id
          }
          inactive={false}
          expanded={isExpanded(locationKey)}
          onToggle={() => toggleNode(locationKey)}
          onDoubleClick={() => toggleSubtree(locationSubtreeKeys(location))}
          onClick={() =>
            onSelect({ kind: "function_location", id: location.id! })
          }
        />
        {isExpanded(locationKey) ? (
          <div className="ml-4 mt-1 space-y-1 border-l pl-2">
            {location.equipments.map(renderEquipment)}
          </div>
        ) : null}
      </div>
    );
  }

  function renderMachine(machine: MachineItem) {
    const machineKey = `machine:${machine.id}`;
    const locations = machine.structure_assignment?.function_locations ?? [];

    return (
      <div key={machine.id}>
        <TreeButton
          icon={<Hash className="h-4 w-4" />}
          label={machine.machine_id}
          meta={sensorCountLabel(machineSensorCount(machine))}
          active={selected?.kind === "machine" && selected.id === machine.id}
          inactive={!machine.is_active}
          expanded={isExpanded(machineKey)}
          onToggle={() => toggleNode(machineKey)}
          onDoubleClick={() => toggleSubtree(machineSubtreeKeys(machine))}
          onClick={() => onSelect({ kind: "machine", id: machine.id })}
        />
        {isExpanded(machineKey) ? (
          <div className="ml-4 mt-1 space-y-1 border-l pl-2">
            {locations.length > 0 ? (
              locations.map(renderFunctionLocation)
            ) : (
              <div className="px-2 py-1 text-[11px] text-muted-foreground">
                No structure assigned
              </div>
            )}
          </div>
        ) : null}
      </div>
    );
  }

  function renderHpt(hpt: HptItem) {
    const hptKey = `hpt:${hpt.id}`;

    return (
      <div key={hpt.id}>
        <TreeButton
          icon={<Users className="h-4 w-4" />}
          label={hpt.name}
          meta={sensorCountLabel(hptSensorCount(hpt))}
          active={selected?.kind === "hpt" && selected.id === hpt.id}
          inactive={!hpt.is_active}
          expanded={isExpanded(hptKey)}
          onToggle={() => toggleNode(hptKey)}
          onDoubleClick={() => toggleSubtree(hptSubtreeKeys(hpt))}
          onClick={() => onSelect({ kind: "hpt", id: hpt.id })}
        />
        {isExpanded(hptKey) ? <div className="ml-4 mt-1 space-y-1 border-l pl-2">{hpt.machines.map(renderMachine)}</div> : null}
      </div>
    );
  }

  function renderManufacturingUnit(mu: ManufacturingUnitItem) {
    const muKey = `mu:${mu.id}`;

    return (
      <div key={mu.id}>
        <TreeButton
          icon={<Layers3 className="h-4 w-4" />}
          label={mu.name}
          meta={sensorCountLabel(muSensorCount(mu))}
          active={selected?.kind === "mu" && selected.id === mu.id}
          inactive={!mu.is_active}
          expanded={isExpanded(muKey)}
          onToggle={() => toggleNode(muKey)}
          onDoubleClick={() => toggleSubtree(muSubtreeKeys(mu))}
          onClick={() => onSelect({ kind: "mu", id: mu.id })}
        />
        {isExpanded(muKey) ? <div className="ml-4 mt-1 space-y-1 border-l pl-2">{mu.hpts.map(renderHpt)}</div> : null}
      </div>
    );
  }

  function renderPlant() {
    return (
      <div className="rounded-md border bg-card p-2">
      <TreeButton
        icon={<Factory className="h-4 w-4" />}
        label={plant.name}
        meta={sensorCountLabel(plantSensorCount(plant))}
        active={selected?.kind === "plant" && selected.id === plant.id}
        inactive={!plant.is_active}
        expanded={isExpanded(plantKey)}
        onToggle={() => toggleNode(plantKey)}
        onDoubleClick={() => toggleSubtree(plantSubtreeKeys())}
        onClick={() => onSelect({ kind: "plant", id: plant.id })}
      />
      {isExpanded(plantKey) ? <div className="ml-4 mt-1 space-y-1 border-l pl-2">{plant.manufacturing_units.map(renderManufacturingUnit)}</div> : null}
      </div>
    );
  }

  if (!searchTerm || textMatches(searchTerm, plant.code, plant.name)) {
    return renderPlant();
  }

  const matchedRoots: ReactNode[] = [];
  for (const mu of plant.manufacturing_units) {
    if (textMatches(searchTerm, mu.code, mu.name)) {
      matchedRoots.push(renderManufacturingUnit(mu));
      continue;
    }
    for (const hpt of mu.hpts) {
      if (textMatches(searchTerm, hpt.code, hpt.name)) {
        matchedRoots.push(renderHpt(hpt));
        continue;
      }
      for (const machine of hpt.machines) {
        if (
          textMatches(
            searchTerm,
            machine.machine_id,
            machine.name,
            machine.serial_number,
          )
        ) {
          matchedRoots.push(renderMachine(machine));
          continue;
        }
        for (const location of machine.structure_assignment?.function_locations ?? []) {
          if (textMatches(searchTerm, location.name)) {
            matchedRoots.push(renderFunctionLocation(location));
            continue;
          }
          for (const equipment of location.equipments) {
            if (textMatches(searchTerm, equipment.name)) {
              matchedRoots.push(renderEquipment(equipment));
            }
          }
        }
      }
    }
  }

  return matchedRoots.length > 0 ? (
    <div className="space-y-1 rounded-md border bg-card p-2">{matchedRoots}</div>
  ) : null;
}

function TreeButton({
  icon,
  label,
  meta,
  active,
  inactive,
  expanded,
  onToggle,
  onDoubleClick,
  onClick,
}: {
  icon: ReactNode;
  label: string;
  meta: string;
  active: boolean;
  inactive: boolean;
  expanded?: boolean;
  onToggle?: () => void;
  onDoubleClick?: () => void;
  onClick: () => void;
}) {
  return (
    <div
      className={cn(
        "flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-left text-sm transition-colors hover:bg-accent",
        active && "bg-accent font-medium text-accent-foreground",
        inactive && "opacity-60"
      )}
    >
      {onToggle ? (
        <button
          type="button"
          aria-label={`${expanded ? "Collapse" : "Expand"} ${label}`}
          aria-expanded={expanded}
          onClick={(event) => {
            event.stopPropagation();
            onToggle();
          }}
          className="shrink-0 rounded-sm text-muted-foreground hover:bg-background/80 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          {expanded ? <ChevronDown className="h-3.5 w-3.5" /> : <ChevronRight className="h-3.5 w-3.5" />}
        </button>
      ) : (
        <span className="h-3.5 w-3.5 shrink-0" />
      )}
      <button
        type="button"
        onClick={onClick}
        onDoubleClick={(event) => {
          event.stopPropagation();
          onDoubleClick?.();
        }}
        title={`${label} ${meta}`}
        className="flex min-w-0 flex-1 items-center gap-2 text-left"
      >
        <span className="shrink-0 text-muted-foreground">{icon}</span>
        <span className="min-w-0 flex-1 truncate">{label}</span>
        <span className="shrink-0 rounded-sm bg-slate-100 px-1.5 py-0.5 text-[11px] text-slate-600">{meta}</span>
      </button>
    </div>
  );
}

function ChildPanel({ selected, onSelect }: { selected: SelectedEntity; onSelect: (selection: Selection) => void }) {
  if (selected.kind === "plant") {
    return (
      <div className="space-y-4">
        <EntityList title="Manufacturing Units" items={selected.item.manufacturing_units} kind="mu" onSelect={onSelect} />
      </div>
    );
  }
  if (selected.kind === "mu") {
    return (
      <div className="space-y-4">
        <EntityList title="High Performance Teams" items={selected.item.hpts} kind="hpt" onSelect={onSelect} />
      </div>
    );
  }
  if (selected.kind === "hpt") {
    return (
      <div className="space-y-4">
        <StructureTemplateManager hpt={selected.item} />
      </div>
    );
  }
  if (selected.kind === "function_location") {
    return (
      <div className="rounded-md border bg-background">
        <div className="flex items-center justify-between border-b px-4 py-3">
          <div>
            <h3 className="text-sm font-semibold">Equipment</h3>
            <p className="mt-1 text-xs text-muted-foreground">
              {selected.parent.machine_id} / {selected.item.name}
            </p>
          </div>
          <span className="text-xs text-muted-foreground">
            {selected.item.equipments.length}
          </span>
        </div>
        <div className="divide-y">
          {selected.item.equipments.map((equipment) => (
            <button
              key={equipment.id}
              type="button"
              onClick={() => onSelect({ kind: "equipment", id: equipment.id! })}
              className="flex w-full items-center gap-3 px-4 py-3 text-left hover:bg-accent/60"
            >
              <Cog className="h-4 w-4 text-muted-foreground" />
              <span className="text-sm font-medium">{equipment.name}</span>
            </button>
          ))}
        </div>
      </div>
    );
  }
  if (selected.kind === "equipment") {
    return <EquipmentSensorPanel equipment={selected.item} />;
  }
  return (
    <div className="space-y-4">
      <MachineStructureEditor machine={selected.item} hpt={selected.parent} />
    </div>
  );
}

function EntityList({
  title,
  items,
  kind,
  onSelect,
}: {
  title: string;
  items: Array<ManufacturingUnitItem | HptItem>;
  kind: "mu" | "hpt";
  onSelect: (selection: Selection) => void;
}) {
  return (
    <div className="rounded-md border bg-background">
      <div className="flex items-center justify-between border-b px-4 py-3">
        <h3 className="text-sm font-semibold">{title}</h3>
        <span className="text-xs text-muted-foreground">{items.length}</span>
      </div>
      <div className="divide-y">
        {items.length === 0 ? <div className="p-4 text-sm text-muted-foreground">No records.</div> : null}
        {items.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => onSelect({ kind, id: item.id })}
            className="flex w-full items-center justify-between gap-3 px-4 py-3 text-left hover:bg-accent/60"
          >
            <div className="min-w-0">
              <div className="truncate text-sm font-medium">{item.name}</div>
              <div className="mt-1 text-xs text-muted-foreground">{item.code}</div>
            </div>
            <StatusBadge active={item.is_active} />
          </button>
        ))}
      </div>
    </div>
  );
}

function CreateChildAction({
  selected,
  busy,
  onCreateMu,
  onCreateHpt,
  onCreateMachine,
}: {
  selected: SelectedEntity;
  busy: boolean;
  onCreateMu: (plantId: number, draft: NamedDraft) => void;
  onCreateHpt: (manufacturingUnitId: number, draft: NamedDraft) => void;
  onCreateMachine: (hptId: number, draft: MachineDraft) => void;
}) {
  if (selected.kind === "plant") {
    return (
      <NamedCreateForm
        title="Manufacturing Unit"
        buttonLabel="Add MU"
        codePlaceholder="MU-MIX"
        namePlaceholder="Mixing"
        disabled={busy}
        onSubmit={(draft) => onCreateMu(selected.item.id, draft)}
      />
    );
  }
  if (selected.kind === "mu") {
    return (
      <NamedCreateForm
        title="HPT"
        buttonLabel="Add HPT"
        codePlaceholder="HPT-A"
        namePlaceholder="Building Team A"
        disabled={busy}
        onSubmit={(draft) => onCreateHpt(selected.item.id, draft)}
      />
    );
  }
  if (selected.kind === "hpt") {
    return <MachineCreateForm disabled={busy} onSubmit={(draft) => onCreateMachine(selected.item.id, draft)} />;
  }
  return null;
}

function DetailsPanel({
  selected,
  busy,
  onSave,
  onToggleActive,
  onDelete,
}: {
  selected: SelectedEntity | null;
  busy: boolean;
  onSave: (entity: EditableSelectedEntity, draft: NamedDraft | MachineDraft) => void;
  onToggleActive: (entity: EditableSelectedEntity) => void;
  onDelete: (entity: EditableSelectedEntity) => void;
}) {
  const [namedDraft, setNamedDraft] = useState<NamedDraft>(emptyNamedDraft);
  const [machineDraft, setMachineDraft] = useState<MachineDraft>(emptyMachineDraft);

  useEffect(() => {
    if (!selected) return;
    if (
      selected.kind === "function_location" ||
      selected.kind === "equipment"
    ) {
      return;
    }
    if (selected.kind === "machine") {
      setMachineDraft({
        machine_id: selected.item.machine_id,
        name: selected.item.name ?? "",
        serial_number: selected.item.serial_number ?? "",
        machine_type: selected.item.machine_type ?? "",
        display_order: selected.item.display_order,
      });
      return;
    }
    setNamedDraft({
      code: selected.item.code,
      name: selected.item.name,
      display_order: (selected.item as ManufacturingUnitItem | HptItem).display_order ?? 0,
    });
  }, [selected]);

  if (!selected) {
    return <div className="text-sm text-muted-foreground">No record selected.</div>;
  }

  if (selected.kind === "function_location") {
    return (
      <div>
        <PanelHeader title="Function Location" icon={<MapPin className="h-4 w-4" />} />
        <div className="mt-4 space-y-3">
          <ReadOnlyField label="Name" value={selected.item.name} />
          <ReadOnlyField label="Machine" value={selected.parent.machine_id} />
          <ReadOnlyField label="HPT" value={selected.hpt.name} />
          <ReadOnlyField
            label="Equipment"
            value={String(selected.item.equipments.length)}
          />
        </div>
      </div>
    );
  }

  if (selected.kind === "equipment") {
    return (
      <div>
        <PanelHeader title="Equipment" icon={<Cog className="h-4 w-4" />} />
        <div className="mt-4 space-y-3">
          <ReadOnlyField label="Name" value={selected.item.name} />
          <ReadOnlyField label="Function Location" value={selected.parent.name} />
          <ReadOnlyField label="Machine" value={selected.machine.machine_id} />
          <ReadOnlyField label="HPT" value={selected.hpt.name} />
        </div>
      </div>
    );
  }

  if (selected.kind === "machine") {
    return (
      <form
        onSubmit={(event) => {
          event.preventDefault();
          onSave(selected, machineDraft);
        }}
      >
        <PanelHeader title="Edit Machine ID" icon={<Hash className="h-4 w-4" />} />
        <div className="mt-4 space-y-3">
          <EditableField
            label="Machine ID"
            value={machineDraft.machine_id}
            onChange={(value) => setMachineDraft((current) => ({ ...current, machine_id: value }))}
            required
          />
          <EditableField
            label="Name"
            value={machineDraft.name}
            onChange={(value) => setMachineDraft((current) => ({ ...current, name: value }))}
          />
          <EditableField
            label="Serial"
            value={machineDraft.serial_number}
            onChange={(value) => setMachineDraft((current) => ({ ...current, serial_number: value }))}
          />
          <SelectField
            label="3D Model Type"
            value={machineDraft.machine_type}
            options={MACHINE_TYPE_OPTIONS}
            onChange={(value) => setMachineDraft((current) => ({ ...current, machine_type: value }))}
          />
          <EditableNumberField
            label="Display Order"
            value={machineDraft.display_order}
            onChange={(value) => setMachineDraft((current) => ({ ...current, display_order: value }))}
          />
          <ReadOnlyField label="HPT" value={selected.parent.name} />
          <ReadOnlyField label="Manufacturing Unit" value={selected.mu.name} />
          <ReadOnlyField label="Plant" value={selected.plant.name} />
          <ReadOnlyField label="Updated" value={new Date(selected.item.updated_at).toLocaleString()} />
          <StatusBadge active={selected.item.is_active} />
          <div className="flex flex-wrap gap-2 pt-2">
            <Button type="submit" size="sm" disabled={busy}>
              <Save className="mr-2 h-4 w-4" />
              Save
            </Button>
            <Button type="button" size="sm" variant="outline" disabled={busy} onClick={() => onToggleActive(selected)}>
              <Power className="mr-2 h-4 w-4" />
              {selected.item.is_active ? "Deactivate" : "Activate"}
            </Button>
            <Button type="button" size="sm" variant="destructive" disabled={busy} onClick={() => onDelete(selected)}>
              <Trash2 className="mr-2 h-4 w-4" />
              Delete
            </Button>
          </div>
        </div>
      </form>
    );
  }

  const entity = selected.item as PlantItem | ManufacturingUnitItem | HptItem;
  return (
    <form
      onSubmit={(event) => {
        event.preventDefault();
        onSave(selected, namedDraft);
      }}
    >
      <PanelHeader title={`Edit ${levelLabels[selected.kind]}`} icon={<Save className="h-4 w-4" />} />
      <div className="mt-4 space-y-3">
        <EditableField label="Code" value={namedDraft.code} onChange={(value) => setNamedDraft((current) => ({ ...current, code: value }))} required />
        <EditableField label="Name" value={namedDraft.name} onChange={(value) => setNamedDraft((current) => ({ ...current, name: value }))} required />
        {selected.kind !== "plant" ? (
          <EditableNumberField
            label="Display Order"
            value={namedDraft.display_order}
            onChange={(value) => setNamedDraft((current) => ({ ...current, display_order: value }))}
          />
        ) : null}
        <ReadOnlyField label="Updated" value={new Date(entity.updated_at).toLocaleString()} />
        <StatusBadge active={entity.is_active} />
        <div className="flex flex-wrap gap-2 pt-2">
          <Button type="submit" size="sm" disabled={busy}>
            <Save className="mr-2 h-4 w-4" />
            Save
          </Button>
          <Button type="button" size="sm" variant="outline" disabled={busy} onClick={() => onToggleActive(selected)}>
            <Power className="mr-2 h-4 w-4" />
            {selected.item.is_active ? "Deactivate" : "Activate"}
          </Button>
          <Button type="button" size="sm" variant="destructive" disabled={busy} onClick={() => onDelete(selected)}>
            <Trash2 className="mr-2 h-4 w-4" />
            Delete
          </Button>
        </div>
      </div>
    </form>
  );
}

function PanelHeader({ title, icon }: { title: string; icon: ReactNode }) {
  return (
    <div className="flex items-center gap-2 text-sm font-semibold">
      <span className="text-muted-foreground">{icon}</span>
      {title}
    </div>
  );
}

function ReadOnlyField({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <Label className="text-xs uppercase text-muted-foreground">{label}</Label>
      <div className="mt-1 min-h-10 rounded-md border bg-slate-50 px-3 py-2 text-sm">{value}</div>
    </div>
  );
}

function EditableField({
  label,
  value,
  onChange,
  placeholder,
  required = false,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  required?: boolean;
}) {
  const inputId = useId();

  return (
    <div>
      <Label htmlFor={inputId} className="text-xs uppercase text-muted-foreground">
        {label}
      </Label>
      <Input
        id={inputId}
        className="mt-1"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        required={required}
      />
    </div>
  );
}

function SelectField({
  label,
  value,
  options,
  onChange,
}: {
  label: string;
  value: string;
  options: { value: string; label: string }[];
  onChange: (value: string) => void;
}) {
  const inputId = useId();
  return (
    <div>
      <Label htmlFor={inputId} className="text-xs uppercase text-muted-foreground">
        {label}
      </Label>
      <select
        id={inputId}
        className="mt-1 h-10 w-full rounded-md border border-input bg-background px-3 text-sm focus:outline-none focus:ring-2 focus:ring-ring"
        value={value}
        onChange={(event) => onChange(event.target.value)}
      >
        {options.map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </select>
    </div>
  );
}

function EditableNumberField({
  label,
  value,
  onChange,
}: {
  label: string;
  value: number;
  onChange: (value: number) => void;
}) {
  const inputId = useId();
  return (
    <div>
      <Label htmlFor={inputId} className="text-xs uppercase text-muted-foreground">
        {label}
      </Label>
      <p className="mt-0.5 text-[11px] text-muted-foreground">
        0 = default (alphabetical). Set 1, 2, 3… to pin position.
      </p>
      <Input
        id={inputId}
        type="number"
        min={0}
        className="mt-1 w-28"
        value={value}
        onChange={(event) => onChange(Math.max(0, Number(event.target.value) || 0))}
      />
    </div>
  );
}

function Modal({ title, children, onClose }: { title: string; children: ReactNode; onClose: () => void }) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/35 p-4" role="dialog" aria-modal="true" aria-label={title}>
      <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-md border bg-background p-4 shadow-lg">
        <div className="mb-4 flex items-center justify-between gap-3">
          <h2 className="text-base font-semibold">{title}</h2>
          <Button type="button" variant="ghost" size="sm" onClick={onClose}>
            Close
          </Button>
        </div>
        {children}
      </div>
    </div>
  );
}

function ModalActions({ disabled, onCancel }: { disabled: boolean; onCancel: () => void }) {
  return (
    <div className="flex justify-end gap-2 pt-2">
      <Button type="button" variant="outline" disabled={disabled} onClick={onCancel}>
        Cancel
      </Button>
      <Button type="submit" disabled={disabled}>
        <Plus className="mr-2 h-4 w-4" />
        Add
      </Button>
    </div>
  );
}

function StatusBadge({ active }: { active: boolean }) {
  return (
    <span
      className={cn(
        "inline-flex w-fit items-center gap-1 rounded-sm px-2 py-1 text-xs font-medium",
        active ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-500"
      )}
    >
      <Circle className={cn("h-2.5 w-2.5 fill-current", active ? "text-emerald-500" : "text-slate-400")} />
      {active ? "Active" : "Inactive"}
    </span>
  );
}
