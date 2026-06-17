import { CSSProperties, FormEvent, ReactNode, useEffect, useId, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ChevronDown, ChevronRight, Circle, Database, Factory, Hash, Layers3, Plus, Power, Save, Search, Trash2, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";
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
  updateHpt,
  updateMachine,
  updateManufacturingUnit,
  updatePlant,
} from "@/features/master-data/api";
import { KpiForm } from "@/features/simulator/SimulatorPage";
import { KpiDefinition, KpiOwnerKind, listKpis } from "@/features/simulator/api";

type SelectionKind = "plant" | "mu" | "hpt" | "machine";

type Selection = { kind: SelectionKind; id: number } | null;

type SelectedEntity =
  | { kind: "plant"; item: PlantItem }
  | { kind: "mu"; item: ManufacturingUnitItem; parent: PlantItem }
  | { kind: "hpt"; item: HptItem; parent: ManufacturingUnitItem; plant: PlantItem }
  | { kind: "machine"; item: MachineItem; parent: HptItem; plant: PlantItem; mu: ManufacturingUnitItem };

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
  return [selected.plant.name, selected.mu.name, selected.parent.name, selected.item.machine_id];
}

function selectionFromEntity(entity: SelectedEntity | null): Selection {
  if (!entity) return null;
  return { kind: entity.kind, id: entity.item.id };
}

function selectedDisplayName(entity: SelectedEntity) {
  if (entity.kind === "machine") return entity.item.machine_id;
  return entity.item.name;
}

function dataOwner(entity: SelectedEntity): { kind: KpiOwnerKind; id: number; label: string } {
  if (entity.kind === "plant") return { kind: "plant", id: entity.item.id, label: `Plant · ${entity.item.name}` };
  if (entity.kind === "mu") return { kind: "mu", id: entity.item.id, label: `MU · ${entity.item.name}` };
  if (entity.kind === "hpt") return { kind: "hpt", id: entity.item.id, label: `HPT · ${entity.item.name}` };
  return { kind: "machine", id: entity.item.id, label: `Machine · ${entity.item.machine_id}` };
}

export function MasterDataPage() {
  const [search, setSearch] = useState("");
  const [selection, setSelection] = useState<Selection>(null);
  const [error, setError] = useState<string | null>(null);
  const [treePanelWidth, setTreePanelWidth] = useState(380);
  const queryClient = useQueryClient();
  const query = useQuery({ queryKey: ["master-data", search], queryFn: () => fetchMasterData(search) });
  const plants = query.data?.items ?? [];
  const selected = useMemo(() => findSelected(plants, selection), [plants, selection]);

  useEffect(() => {
    if (!selection && plants.length > 0) setSelection({ kind: "plant", id: plants[0].id });
  }, [plants, selection]);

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
    mutationFn: async ({ entity, isActive }: { entity: SelectedEntity; isActive: boolean }) => {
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
    mutationFn: async ({ entity, draft }: { entity: SelectedEntity; draft: NamedDraft | MachineDraft }) => {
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
    mutationFn: async (entity: SelectedEntity) => {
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
  const gridStyle = {
    "--master-data-columns": `${treePanelWidth}px 8px minmax(0,1fr) 320px`,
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
            <Input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search plant" className="pl-9" />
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
            {plants.length === 0 && !query.isLoading ? (
              <div className="rounded-md border border-dashed bg-card p-4 text-sm text-muted-foreground">No plant master data.</div>
            ) : null}
            {plants.map((plant) => (
              <PlantTree key={plant.id} plant={plant} selected={selectionFromEntity(selected)} onSelect={setSelection} />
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
            {selected ? (
              <CreateChildAction
                selected={selected}
                busy={busy}
                onCreateMu={(plantId, draft) => addMu.mutate({ plantId, payload: namedPayload(draft) })}
                onCreateHpt={(manufacturingUnitId, draft) => addHpt.mutate({ manufacturingUnitId, payload: namedPayload(draft) })}
                onCreateMachine={(hptId, draft) => addMachine.mutate({ hptId, payload: draft })}
              />
            ) : null}
          </div>

          {selected ? (
            <ChildPanel selected={selected} onSelect={setSelection} />
          ) : (
            <div className="rounded-md border border-dashed bg-background p-6 text-sm text-muted-foreground">Create a plant to start.</div>
          )}
        </section>

        <aside className="min-h-0 overflow-auto border-l bg-background p-4">
          <DetailsPanel
            selected={selected}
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

function PlantTree({ plant, selected, onSelect }: { plant: PlantItem; selected: Selection; onSelect: (selection: Selection) => void }) {
  const [collapsedNodes, setCollapsedNodes] = useState<Record<string, boolean>>({});

  function isExpanded(key: string) {
    if (collapsedNodes[key] === undefined) return !key.startsWith("machine:");
    return !collapsedNodes[key];
  }

  function toggleNode(key: string) {
    setCollapsedNodes((current) => {
      const currentExpanded = current[key] === undefined ? !key.startsWith("machine:") : !current[key];
      return { ...current, [key]: currentExpanded };
    });
  }

  const plantKey = `plant:${plant.id}`;

  function renderMachine(machine: MachineItem) {
    const machineKey = `machine:${machine.id}`;

    return (
      <div key={machine.id}>
        <TreeButton
          icon={<Hash className="h-4 w-4" />}
          label={machine.machine_id}
          meta={machine.name ?? "Machine"}
          active={selected?.kind === "machine" && selected.id === machine.id}
          inactive={!machine.is_active}
          expanded={isExpanded(machineKey)}
          onToggle={() => toggleNode(machineKey)}
          onClick={() => onSelect({ kind: "machine", id: machine.id })}
        />
        {isExpanded(machineKey) ? (
          <div className="ml-9 mt-1 rounded-sm bg-slate-50 px-2 py-1 text-[11px] text-muted-foreground">
            <div className="truncate">Serial: {machine.serial_number ?? "No serial"}</div>
            <div>{machine.is_active ? "Active" : "Inactive"}</div>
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
          meta={hpt.code}
          active={selected?.kind === "hpt" && selected.id === hpt.id}
          inactive={!hpt.is_active}
          expanded={isExpanded(hptKey)}
          onToggle={() => toggleNode(hptKey)}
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
          meta={mu.code}
          active={selected?.kind === "mu" && selected.id === mu.id}
          inactive={!mu.is_active}
          expanded={isExpanded(muKey)}
          onToggle={() => toggleNode(muKey)}
          onClick={() => onSelect({ kind: "mu", id: mu.id })}
        />
        {isExpanded(muKey) ? <div className="ml-4 mt-1 space-y-1 border-l pl-2">{mu.hpts.map(renderHpt)}</div> : null}
      </div>
    );
  }

  return (
    <div className="rounded-md border bg-card p-2">
      <TreeButton
        icon={<Factory className="h-4 w-4" />}
        label={plant.name}
        meta={plant.code}
        active={selected?.kind === "plant" && selected.id === plant.id}
        inactive={!plant.is_active}
        expanded={isExpanded(plantKey)}
        onToggle={() => toggleNode(plantKey)}
        onClick={() => onSelect({ kind: "plant", id: plant.id })}
      />
      {isExpanded(plantKey) ? <div className="ml-4 mt-1 space-y-1 border-l pl-2">{plant.manufacturing_units.map(renderManufacturingUnit)}</div> : null}
    </div>
  );
}

function TreeButton({
  icon,
  label,
  meta,
  active,
  inactive,
  expanded,
  onToggle,
  onClick,
}: {
  icon: ReactNode;
  label: string;
  meta: string;
  active: boolean;
  inactive: boolean;
  expanded: boolean;
  onToggle: () => void;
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
      <button type="button" onClick={onClick} title={`${label} ${meta}`} className="flex min-w-0 flex-1 items-center gap-2 text-left">
        <span className="shrink-0 text-muted-foreground">{icon}</span>
        <span className="min-w-0 flex-1 truncate">{label}</span>
        <span className="shrink-0 rounded-sm bg-slate-100 px-1.5 py-0.5 text-[11px] text-slate-600">{meta}</span>
      </button>
    </div>
  );
}

function ChildPanel({ selected, onSelect }: { selected: SelectedEntity; onSelect: (selection: Selection) => void }) {
  const dataSection = <DataSection selected={selected} />;
  if (selected.kind === "plant") {
    return (
      <div className="space-y-4">
        <EntityList title="Manufacturing Units" items={selected.item.manufacturing_units} kind="mu" onSelect={onSelect} />
        {dataSection}
      </div>
    );
  }
  if (selected.kind === "mu") {
    return (
      <div className="space-y-4">
        <EntityList title="High Performance Teams" items={selected.item.hpts} kind="hpt" onSelect={onSelect} />
        {dataSection}
      </div>
    );
  }
  if (selected.kind === "hpt") {
    return (
      <div className="space-y-4">
        <MachineList items={selected.item.machines} onSelect={onSelect} />
        {dataSection}
      </div>
    );
  }
  return (
    <div className="space-y-4">
      <MachineProfile machine={selected.item} />
      {dataSection}
    </div>
  );
}

function DataSection({ selected }: { selected: SelectedEntity }) {
  const [open, setOpen] = useState(false);
  const qc = useQueryClient();
  const owner = dataOwner(selected);
  const queryKey = ["simulator-kpis", owner.kind, owner.id] as const;
  const query = useQuery({
    queryKey,
    queryFn: () => listKpis({ owner_kind: owner.kind, owner_id: owner.id }),
  });
  const items = query.data ?? [];

  function refresh() {
    qc.invalidateQueries({ queryKey });
    qc.invalidateQueries({ queryKey: ["simulator-kpis"] });
  }

  return (
    <div className="rounded-md border bg-background">
      <div className="flex items-center justify-between border-b px-4 py-3">
        <div>
          <h3 className="text-sm font-semibold">Data</h3>
          <p className="mt-0.5 text-xs text-muted-foreground">{owner.label}</p>
        </div>
        <Button size="sm" type="button" onClick={() => setOpen(true)}>
          <Plus className="mr-2 h-4 w-4" />
          Add Data
        </Button>
      </div>
      <div className="divide-y">
        {query.isLoading ? <div className="p-4 text-sm text-muted-foreground">Loading data...</div> : null}
        {!query.isLoading && items.length === 0 ? <div className="p-4 text-sm text-muted-foreground">No data records.</div> : null}
        {items.map((item) => (
          <DataListItem key={item.id} item={item} />
        ))}
      </div>

      {open ? (
        <Modal title={`Add Data · ${owner.label}`} onClose={() => setOpen(false)}>
          <KpiForm
            fixedOwner={owner}
            onSaved={() => {
              refresh();
              setOpen(false);
            }}
            onCancel={() => setOpen(false)}
          />
        </Modal>
      ) : null}
    </div>
  );
}

function DataListItem({ item }: { item: KpiDefinition }) {
  return (
    <div className="grid grid-cols-[minmax(0,1fr)_96px_96px] items-center gap-3 px-4 py-3 text-sm">
      <div className="min-w-0">
        <div className="truncate font-medium">{item.name}</div>
        <div className="mt-1 text-xs text-muted-foreground">
          {item.pattern === "pure_random" ? "Pure random" : "Random walk"} · {item.data_point_count} pts
        </div>
      </div>
      <div className="truncate text-xs text-muted-foreground">{item.unit}</div>
      <span
        className={cn(
          "justify-self-end rounded-full px-2 py-0.5 text-[11px] font-medium",
          item.is_live ? "bg-green-100 text-green-700" : "bg-slate-100 text-slate-600"
        )}
      >
        {item.is_live ? "Live" : "Stopped"}
      </span>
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

function MachineList({ items, onSelect }: { items: MachineItem[]; onSelect: (selection: Selection) => void }) {
  return (
    <div className="rounded-md border bg-background">
      <div className="flex items-center justify-between border-b px-4 py-3">
        <h3 className="text-sm font-semibold">Machine IDs</h3>
        <span className="text-xs text-muted-foreground">{items.length}</span>
      </div>
      <div className="divide-y">
        {items.length === 0 ? <div className="p-4 text-sm text-muted-foreground">No records.</div> : null}
        {items.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => onSelect({ kind: "machine", id: item.id })}
            className="grid w-full grid-cols-[minmax(0,1fr)_120px_84px] items-center gap-3 px-4 py-3 text-left hover:bg-accent/60"
          >
            <div className="min-w-0">
              <div className="truncate text-sm font-medium">{item.machine_id}</div>
              <div className="mt-1 truncate text-xs text-muted-foreground">{item.name ?? "Machine"}</div>
            </div>
            <div className="truncate text-xs text-muted-foreground">{item.serial_number ?? "No serial"}</div>
            <StatusBadge active={item.is_active} />
          </button>
        ))}
      </div>
    </div>
  );
}

function MachineProfile({ machine }: { machine: MachineItem }) {
  return (
    <div className="rounded-md border bg-background p-4">
      <h3 className="text-sm font-semibold">Machine Profile</h3>
      <div className="mt-4 grid gap-3 sm:grid-cols-2">
        <ReadOnlyField label="Machine ID" value={machine.machine_id} />
        <ReadOnlyField label="Name" value={machine.name ?? "-"} />
        <ReadOnlyField label="Serial" value={machine.serial_number ?? "-"} />
        <ReadOnlyField label="Status" value={machine.is_active ? "Active" : "Inactive"} />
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
  onSave: (entity: SelectedEntity, draft: NamedDraft | MachineDraft) => void;
  onToggleActive: (entity: SelectedEntity) => void;
  onDelete: (entity: SelectedEntity) => void;
}) {
  const [namedDraft, setNamedDraft] = useState<NamedDraft>(emptyNamedDraft);
  const [machineDraft, setMachineDraft] = useState<MachineDraft>(emptyMachineDraft);

  useEffect(() => {
    if (!selected) return;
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
