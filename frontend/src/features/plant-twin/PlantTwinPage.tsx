import { useEffect, useMemo, useRef, useState } from "react";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  Building2,
  ClipboardPaste,
  Copy,
  Edit3,
  Grid3x3,
  Image as ImageIcon,
  Loader2,
  Lock,
  Minus,
  Plus,
  RotateCcw,
  RotateCw,
  Save,
  Trash2,
  ZoomIn,
  ZoomOut,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";
import { MACHINE_SPECS, asMachineType } from "@/features/plant-twin/machineCatalog";
import { fetchMasterData } from "@/features/master-data/api";
import {
  fetchV3Layout,
  fetchV3MachineOptions,
  saveV3Layout,
  type V3MachineOption,
  type V3MachinePlacement,
} from "./api";
import { PlantSceneV3, V3_DEFAULT_CAM } from "./scene/PlantSceneV3";
import { DEFAULT_MODEL_SCALE, usePlantTwinStore } from "./store";

export function PlantTwinPage() {
  const controlsRef = useRef<OrbitControlsImpl | null>(null);
  const queryClient = useQueryClient();

  const plantId = usePlantTwinStore((s) => s.plantId);
  const setPlant = usePlantTwinStore((s) => s.setPlant);
  const hydrate = usePlantTwinStore((s) => s.hydrate);
  const markSaved = usePlantTwinStore((s) => s.markSaved);
  const toMutation = usePlantTwinStore((s) => s.toMutation);
  const dirty = usePlantTwinStore((s) => s.dirty);
  const loaded = usePlantTwinStore((s) => s.loaded);

  const editMode = usePlantTwinStore((s) => s.editMode);
  const toggleEditMode = usePlantTwinStore((s) => s.toggleEditMode);
  const addBuilding = usePlantTwinStore((s) => s.addBuilding);
  const snapEnabled = usePlantTwinStore((s) => s.snapEnabled);
  const toggleSnap = usePlantTwinStore((s) => s.toggleSnap);
  const underlay = usePlantTwinStore((s) => s.underlay);
  const setUnderlayVisible = usePlantTwinStore((s) => s.setUnderlayVisible);
  const setUnderlayOpacity = usePlantTwinStore((s) => s.setUnderlayOpacity);

  // Copy/paste of placed machines (clipboard lives in the store).
  const selection = usePlantTwinStore((s) => s.selection);
  const copyMachine = usePlantTwinStore((s) => s.copyMachine);
  const pasteMachine = usePlantTwinStore((s) => s.pasteMachine);
  // Pasted copies are unbound (master_machine_id 0) until re-bound; they cannot
  // be saved, so block Save and warn the user while any exist.
  const hasUnbound = usePlantTwinStore((s) =>
    s.machines.some((m) => m.master_machine_id <= 0)
  );

  // Cmd/Ctrl+C copies the selected machine, Cmd/Ctrl+V pastes a copy.
  useEffect(() => {
    if (!editMode) return;
    function onKey(e: KeyboardEvent) {
      if (!(e.metaKey || e.ctrlKey)) return;
      const el = document.activeElement as HTMLElement | null;
      if (el && /^(INPUT|TEXTAREA|SELECT)$/.test(el.tagName)) return;
      const key = e.key.toLowerCase();
      if (key === "c" && selection?.kind === "machine") {
        e.preventDefault();
        copyMachine(selection.id);
      } else if (key === "v") {
        e.preventDefault();
        pasteMachine();
      }
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [editMode, selection, copyMachine, pasteMachine]);

  // Plant list (layout is shared per plant).
  const plantsQuery = useQuery({
    queryKey: ["master-data", ""],
    queryFn: () => fetchMasterData(""),
  });
  const plants = plantsQuery.data?.items ?? [];

  // Pick the first plant once the list arrives.
  useEffect(() => {
    if (plantId == null && plants.length > 0) {
      setPlant(plants[0].id);
    }
  }, [plantId, plants, setPlant]);

  // Shared layout for the active plant. Focus/reconnect refetches are disabled so
  // a background refresh can never silently wipe unsaved edits mid-session.
  const layoutQuery = useQuery({
    queryKey: ["v3-layout", plantId],
    queryFn: () => fetchV3Layout(plantId as number),
    enabled: plantId != null,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });

  // Hydrate from the server only when there are no unsaved local edits, so a
  // late-arriving refetch cannot clobber a pasted/edited-but-unsaved layout.
  useEffect(() => {
    if (layoutQuery.data && !dirty) {
      hydrate(layoutQuery.data);
    }
  }, [layoutQuery.data, dirty, hydrate]);

  const saveMutation = useMutation({
    mutationFn: () => saveV3Layout(plantId as number, toMutation()),
    onSuccess: (layout) => {
      // Keep the query cache in sync with what we just persisted so a later
      // remount/refetch shows the saved layout instead of a stale copy.
      queryClient.setQueryData(["v3-layout", plantId], layout);
      hydrate(layout);
      markSaved();
    },
  });

  function handlePlantChange(next: number) {
    if (next === plantId) return;
    if (dirty && !window.confirm("Discard unsaved layout changes for this plant?")) return;
    setPlant(next);
  }

  function dolly(factor: number) {
    const c = controlsRef.current;
    if (!c) return;
    const cam = c.object as THREE.PerspectiveCamera;
    const dir = new THREE.Vector3().subVectors(cam.position, c.target).multiplyScalar(factor);
    const dist = dir.length();
    if (dist < 20 || dist > 2400) return;
    cam.position.copy(c.target.clone().add(dir));
    c.update();
  }

  function resetView() {
    const c = controlsRef.current;
    if (!c) return;
    c.target.set(0, 0, 0);
    c.object.position.copy(V3_DEFAULT_CAM);
    c.update();
  }

  const isLoading = plantId != null && (layoutQuery.isLoading || !loaded);

  return (
    <div className="flex h-full w-full flex-col overflow-hidden">
      {/* Toolbar */}
      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 bg-white px-4 py-2.5">
        {/* Plant selector — layout is shared per plant. */}
        <label className="flex items-center gap-2 text-xs text-slate-500">
          <span className="font-medium text-slate-600">Plant</span>
          <select
            value={plantId ?? ""}
            onChange={(e) => handlePlantChange(Number(e.target.value))}
            disabled={plants.length === 0}
            className="h-9 rounded-md border border-slate-200 bg-white px-2 text-sm text-slate-700 disabled:opacity-50"
          >
            {plants.length === 0 ? <option value="">No plants</option> : null}
            {plants.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </select>
        </label>

        <div className="mx-2 h-6 w-px bg-slate-200" />

        <Button
          variant={editMode ? "default" : "outline"}
          size="sm"
          className="gap-1.5"
          onClick={toggleEditMode}
        >
          {editMode ? (
            <>
              <Lock className="h-4 w-4" /> Exit Edit
            </>
          ) : (
            <>
              <Edit3 className="h-4 w-4" /> Edit Layout
            </>
          )}
        </Button>

        {/* CAD PDF underlay controls — always available. */}
        <div className="mx-2 h-6 w-px bg-slate-200" />
        <Button
          variant={underlay.visible ? "default" : "outline"}
          size="sm"
          className="gap-1.5"
          onClick={() => setUnderlayVisible(!underlay.visible)}
          title="Show or hide the CAD PDF backdrop"
        >
          <ImageIcon className="h-4 w-4" /> CAD PDF
        </Button>
        <label className="flex items-center gap-2 text-xs text-slate-500" title="CAD backdrop opacity">
          <span>Opacity</span>
          <input
            type="range"
            min={0}
            max={100}
            value={Math.round(underlay.opacity * 100)}
            onChange={(e) => setUnderlayOpacity(Number(e.target.value) / 100)}
            className="h-1.5 w-24 cursor-pointer accent-slate-700"
          />
        </label>

        {editMode ? (
          <>
            <div className="mx-2 h-6 w-px bg-slate-200" />

            <Button variant="outline" size="sm" className="gap-1.5" onClick={addBuilding}>
              <Building2 className="h-4 w-4" /> Add Building
            </Button>

            <Button
              variant={snapEnabled ? "default" : "outline"}
              size="sm"
              className="gap-1.5"
              onClick={toggleSnap}
              title="Snap to a 5m grid"
            >
              <Grid3x3 className="h-4 w-4" /> Snap
            </Button>

            <div className="ml-auto flex items-center gap-2">
              {hasUnbound ? (
                <span className="text-xs font-medium text-amber-600">
                  Bind pasted copies before saving
                </span>
              ) : dirty ? (
                <span className="text-xs font-medium text-amber-600">Unsaved changes</span>
              ) : null}
              <Button
                variant="default"
                size="sm"
                className="gap-1.5"
                disabled={!dirty || hasUnbound || saveMutation.isPending || plantId == null}
                onClick={() => saveMutation.mutate()}
              >
                {saveMutation.isPending ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <Save className="h-4 w-4" />
                )}
                Save Layout
              </Button>
              <Button variant="outline" size="sm" className="gap-1.5" onClick={resetView}>
                Reset View
              </Button>
            </div>
          </>
        ) : (
          <div className="ml-auto flex items-center gap-2">
            <Button variant="outline" size="sm" className="gap-1.5" onClick={resetView}>
              Reset View
            </Button>
          </div>
        )}
      </div>

      {/* Canvas + inspector */}
      <div className="relative flex min-h-0 flex-1">
        <div className="relative min-w-0 flex-1">
          <PlantSceneV3 controlsRef={controlsRef} />

          {isLoading ? (
            <div className="pointer-events-none absolute inset-0 flex items-center justify-center bg-white/40">
              <span className="flex items-center gap-2 rounded-md bg-white/90 px-3 py-2 text-sm text-slate-600 shadow">
                <Loader2 className="h-4 w-4 animate-spin" /> Loading layout…
              </span>
            </div>
          ) : null}

          {saveMutation.isError ? (
            <div className="absolute left-3 top-3 rounded-md bg-rose-50 px-3 py-2 text-xs text-rose-700 shadow">
              Failed to save layout. Please try again.
            </div>
          ) : null}

          {/* Help hint */}
          <div className="pointer-events-none absolute bottom-3 left-3 rounded-md bg-white/85 px-3 py-2 text-[11px] leading-relaxed text-slate-600 shadow-sm backdrop-blur">
            {editMode ? (
              <>
                <div><b>Left-drag</b> a block to move it</div>
                <div><b>Left-drag</b> empty space to pan · <b>Right-drag</b> to orbit</div>
                <div><b>Scroll</b> or the buttons to zoom — the PDF sharpens as you zoom in</div>
              </>
            ) : (
              <>
                <div><b>Left-drag</b> to pan · <b>Right-drag</b> to orbit</div>
                <div><b>Scroll</b> or the buttons to zoom — the PDF sharpens as you zoom in</div>
              </>
            )}
          </div>

          {/* Zoom controls */}
          <div className="absolute bottom-3 right-3 flex flex-col gap-1.5">
            <IconBtn title="Zoom in" onClick={() => dolly(0.82)}>
              <ZoomIn className="h-4 w-4" />
            </IconBtn>
            <IconBtn title="Zoom out" onClick={() => dolly(1.22)}>
              <ZoomOut className="h-4 w-4" />
            </IconBtn>
          </div>
        </div>

        {editMode ? <Inspector /> : null}
      </div>
    </div>
  );
}

function IconBtn({
  children,
  onClick,
  title,
}: {
  children: React.ReactNode;
  onClick: () => void;
  title: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      title={title}
      className="flex h-9 w-9 items-center justify-center rounded-md border border-slate-200 bg-white text-slate-700 shadow-sm transition-colors hover:bg-slate-50"
    >
      {children}
    </button>
  );
}

function Inspector() {
  const plantId = usePlantTwinStore((s) => s.plantId);
  const selection = usePlantTwinStore((s) => s.selection);
  const machines = usePlantTwinStore((s) => s.machines);
  const buildings = usePlantTwinStore((s) => s.buildings);
  const site = usePlantTwinStore((s) => s.site);
  const setSite = usePlantTwinStore((s) => s.setSite);

  const updateMachine = usePlantTwinStore((s) => s.updateMachine);
  const rotateMachine = usePlantTwinStore((s) => s.rotateMachine);
  const toggleMachineLock = usePlantTwinStore((s) => s.toggleMachineLock);
  const removeMachine = usePlantTwinStore((s) => s.removeMachine);
  const copyMachine = usePlantTwinStore((s) => s.copyMachine);
  const pasteMachine = usePlantTwinStore((s) => s.pasteMachine);
  const clipboard = usePlantTwinStore((s) => s.clipboard);
  const updateBuilding = usePlantTwinStore((s) => s.updateBuilding);
  const toggleBuildingLock = usePlantTwinStore((s) => s.toggleBuildingLock);
  const removeBuilding = usePlantTwinStore((s) => s.removeBuilding);

  const machine = selection?.kind === "machine" ? machines.find((m) => m.id === selection.id) : null;
  const building = selection?.kind === "building" ? buildings.find((b) => b.id === selection.id) : null;

  return (
    <aside className="flex w-72 shrink-0 flex-col border-l border-slate-200 bg-white">
      <div className="border-b border-slate-100 px-4 py-3">
        <h2 className="text-sm font-semibold text-slate-800">Inspector</h2>
        <p className="text-xs text-slate-400">
          {machines.length} machines · {buildings.length} areas
        </p>
      </div>

      <div className="flex-1 space-y-4 overflow-y-auto p-4">
        {/* ── Add a master-data machine ── */}
        <MachinePicker plantId={plantId} />

        {clipboard ? (
          <Button
            variant="outline"
            size="sm"
            className="w-full gap-1.5"
            onClick={() => pasteMachine()}
          >
            <ClipboardPaste className="h-4 w-4" /> Paste copied machine
          </Button>
        ) : null}

        <div className="border-t border-slate-100" />

        {/* ── Site footprint ── */}
        <div className="space-y-2">
          <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-400">Site (meters)</h3>
          <div className="grid grid-cols-2 gap-2">
            <Field label="Width (X)">
              <SizeInput value={site.width} step={50} min={50} onChange={(v) => setSite({ width: v })} />
            </Field>
            <Field label="Depth (Z)">
              <SizeInput value={site.depth} step={50} min={50} onChange={(v) => setSite({ depth: v })} />
            </Field>
          </div>
        </div>

        <div className="border-t border-slate-100" />

        {/* ── Selected element editor ── */}
        {!machine && !building ? (
          <p className="text-sm text-slate-400">
            Add a machine or building, then select it in the scene to edit it.
          </p>
        ) : null}

        {machine ? (
          <div className="space-y-3">
            <div className="flex items-center gap-2">
              <span className="h-3 w-3 shrink-0 rounded-sm" style={{ backgroundColor: machine.color }} />
              <h3 className="truncate text-sm font-semibold text-slate-800">{machine.name}</h3>
            </div>

            {machine.master_machine_id <= 0 ? (
              <p className="rounded-md bg-amber-50 px-3 py-2 text-xs text-amber-700">
                Unbound copy — pick a master-data machine in <b>Add Machine</b> above
                to assign its id before saving.
              </p>
            ) : null}

            <Row label="Machine ID" value={machine.machine_id || "—"} />
            <Row label="HPT" value={machine.hpt_name || "—"} />
            <Row label="Unit" value={machine.mu_name || "—"} />

            <MachineSizeEditor machine={machine} onUpdate={(patch) => updateMachine(machine.id, patch)} />

            <Field label="Color">
              <input
                type="color"
                value={machine.color}
                disabled={machine.locked}
                onChange={(e) => updateMachine(machine.id, { color: e.target.value })}
                className="h-9 w-full cursor-pointer rounded-md border border-slate-200 disabled:cursor-not-allowed disabled:opacity-50"
              />
            </Field>

            <Row label="Position" value={`X ${machine.x.toFixed(0)} · Z ${machine.z.toFixed(0)}`} />

            <Field label="Rotate">
              <div className="flex gap-2">
                <Button variant="outline" size="sm" className="flex-1 gap-1" disabled={machine.locked} onClick={() => rotateMachine(machine.id, -Math.PI / 12)}>
                  <RotateCcw className="h-4 w-4" /> 15°
                </Button>
                <Button variant="outline" size="sm" className="flex-1 gap-1" disabled={machine.locked} onClick={() => rotateMachine(machine.id, Math.PI / 12)}>
                  <RotateCw className="h-4 w-4" /> 15°
                </Button>
              </div>
            </Field>

            <Field label="Copy / Paste">
              <div className="flex gap-2">
                <Button variant="outline" size="sm" className="flex-1 gap-1" onClick={() => copyMachine(machine.id)}>
                  <Copy className="h-4 w-4" /> Copy
                </Button>
                <Button variant="outline" size="sm" className="flex-1 gap-1" disabled={!clipboard} onClick={() => pasteMachine()}>
                  <ClipboardPaste className="h-4 w-4" /> Paste
                </Button>
              </div>
            </Field>

            <Button
              variant={machine.locked ? "default" : "outline"}
              size="sm"
              className="w-full gap-1.5"
              onClick={() => toggleMachineLock(machine.id)}
            >
              {machine.locked ? (
                <><Lock className="h-4 w-4" /> Locked — click to unlock</>
              ) : (
                <><Lock className="h-4 w-4" /> Unlocked — click to lock</>
              )}
            </Button>

            <Button variant="outline" size="sm" className="w-full gap-1.5 text-rose-600 hover:bg-rose-50 hover:text-rose-700" onClick={() => removeMachine(machine.id)}>
              <Trash2 className="h-4 w-4" /> Remove from layout
            </Button>
          </div>
        ) : null}

        {building ? (
          <div className="space-y-3">
            <h3 className="text-sm font-semibold text-slate-800">{building.name}</h3>

            <Field label="Name">
              <Input
                value={building.name}
                disabled={building.locked}
                onChange={(e) => updateBuilding(building.id, { name: e.target.value })}
                className="h-9"
              />
            </Field>
            <div className="grid grid-cols-2 gap-2">
              <Field label="Width (m)">
                <SizeInput value={building.width} disabled={building.locked} onChange={(v) => updateBuilding(building.id, { width: v })} />
              </Field>
              <Field label="Depth (m)">
                <SizeInput value={building.depth} disabled={building.locked} onChange={(v) => updateBuilding(building.id, { depth: v })} />
              </Field>
            </div>
            <Field label="Color">
              <input
                type="color"
                value={building.color}
                disabled={building.locked}
                onChange={(e) => updateBuilding(building.id, { color: e.target.value })}
                className="h-9 w-full cursor-pointer rounded-md border border-slate-200 disabled:cursor-not-allowed disabled:opacity-50"
              />
            </Field>
            <Row label="Position" value={`X ${building.x.toFixed(0)} · Z ${building.z.toFixed(0)}`} />

            <Button
              variant={building.locked ? "default" : "outline"}
              size="sm"
              className="w-full gap-1.5"
              onClick={() => toggleBuildingLock(building.id)}
            >
              {building.locked ? (
                <><Lock className="h-4 w-4" /> Locked — click to unlock</>
              ) : (
                <><Lock className="h-4 w-4" /> Unlocked — click to lock</>
              )}
            </Button>

            <Button variant="outline" size="sm" className="w-full gap-1.5 text-rose-600 hover:bg-rose-50 hover:text-rose-700" onClick={() => removeBuilding(building.id)}>
              <Trash2 className="h-4 w-4" /> Delete area
            </Button>
          </div>
        ) : null}
      </div>
    </aside>
  );
}

/** Picks a master-data machine (HPT grouped) and adds it to the layout. When an
 *  unbound copy is selected, the same picker re-binds it instead of placing new. */
function MachinePicker({ plantId }: { plantId: number | null }) {
  const machines = usePlantTwinStore((s) => s.machines);
  const selection = usePlantTwinStore((s) => s.selection);
  const addMachinePlacement = usePlantTwinStore((s) => s.addMachinePlacement);
  const rebindMachine = usePlantTwinStore((s) => s.rebindMachine);

  // If the selected machine is an unbound copy, this picker binds it.
  const selectedMachine =
    selection?.kind === "machine" ? machines.find((m) => m.id === selection.id) : null;
  const bindingTarget =
    selectedMachine && selectedMachine.master_machine_id <= 0 ? selectedMachine : null;

  const [hptId, setHptId] = useState<number | null>(null);
  const [machineId, setMachineId] = useState<number | null>(null);

  const optionsQuery = useQuery({
    queryKey: ["v3-machine-options", plantId],
    queryFn: () => fetchV3MachineOptions(plantId as number),
    enabled: plantId != null,
  });
  const groups = optionsQuery.data?.groups ?? [];

  // Machines already placed (and bound) cannot be added/bound again.
  const placedIds = useMemo(
    () => new Set(machines.filter((m) => m.master_machine_id > 0).map((m) => m.master_machine_id)),
    [machines]
  );

  const activeGroup = groups.find((g) => g.hpt_id === hptId) ?? null;
  const availableMachines: V3MachineOption[] = (activeGroup?.machines ?? []).filter(
    (m) => !placedIds.has(m.id)
  );

  // Keep the selected HPT valid as data loads.
  useEffect(() => {
    if (hptId == null && groups.length > 0) {
      setHptId(groups[0].hpt_id);
    }
  }, [hptId, groups]);

  // Reset the machine choice when the HPT or availability changes.
  useEffect(() => {
    if (machineId != null && !availableMachines.some((m) => m.id === machineId)) {
      setMachineId(null);
    }
  }, [machineId, availableMachines]);

  function handleAdd() {
    if (machineId == null || activeGroup == null) return;
    const option = activeGroup.machines.find((m) => m.id === machineId);
    if (!option) return;
    const withGroup = {
      ...option,
      hpt_id: activeGroup.hpt_id,
      hpt_name: activeGroup.hpt_name,
      mu_name: activeGroup.mu_name,
    };
    if (bindingTarget) {
      // Assign the chosen master machine to the selected unbound copy.
      rebindMachine(bindingTarget.id, withGroup);
    } else {
      addMachinePlacement(withGroup);
    }
    setMachineId(null);
  }

  return (
    <div className="space-y-2">
      <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-400">
        {bindingTarget ? "Assign Machine ID" : "Add Machine"}
      </h3>

      {bindingTarget ? (
        <p className="text-xs text-amber-600">
          Pick a machine to bind the selected copy.
        </p>
      ) : null}

      {optionsQuery.isLoading ? (
        <p className="text-xs text-slate-400">Loading machines…</p>
      ) : groups.length === 0 ? (
        <p className="text-xs text-slate-400">No machines in master data for this plant.</p>
      ) : (
        <>
          <Field label="HPT">
            <select
              value={hptId ?? ""}
              onChange={(e) => setHptId(Number(e.target.value))}
              className="h-9 w-full rounded-md border border-slate-200 bg-white px-2 text-sm text-slate-700"
            >
              {groups.map((g) => (
                <option key={g.hpt_id} value={g.hpt_id}>
                  {g.mu_name} · {g.hpt_name}
                </option>
              ))}
            </select>
          </Field>

          <Field label="Machine">
            <select
              value={machineId ?? ""}
              onChange={(e) => setMachineId(e.target.value ? Number(e.target.value) : null)}
              disabled={availableMachines.length === 0}
              className="h-9 w-full rounded-md border border-slate-200 bg-white px-2 text-sm text-slate-700 disabled:opacity-50"
            >
              <option value="">
                {availableMachines.length === 0 ? "All machines placed" : "Select a machine…"}
              </option>
              {availableMachines.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.machine_id}
                  {m.name ? ` — ${m.name}` : ""}
                </option>
              ))}
            </select>
          </Field>

          <Button
            variant="outline"
            size="sm"
            className="w-full gap-1.5"
            disabled={machineId == null}
            onClick={handleAdd}
          >
            <Plus className="h-4 w-4" /> {bindingTarget ? "Bind machine id" : "Place machine"}
          </Button>
        </>
      )}
    </div>
  );
}

function MachineSizeEditor({
  machine,
  onUpdate,
}: {
  machine: V3MachinePlacement;
  onUpdate: (patch: Partial<Pick<V3MachinePlacement, "width" | "depth" | "height">>) => void;
}) {
  const modelType = asMachineType(machine.machine_type);

  // Machines mapped to a 3D model are resized with a single uniform Scale that
  // preserves the catalog's native proportions; plain blocks keep free W/D/H.
  if (modelType) {
    const native = MACHINE_SPECS[modelType].size;
    const scale = machine.width / native.w || DEFAULT_MODEL_SCALE;
    const apply = (s: number) => {
      const next = Math.min(20, Math.max(0.2, s));
      onUpdate({ width: native.w * next, depth: native.d * next, height: native.h * next });
    };
    return (
      <Field label={`Scale — ${scale.toFixed(1)}×`}>
        <div className="flex items-center gap-2">
          <input
            type="range"
            min={0.2}
            max={20}
            step={0.1}
            value={scale}
            disabled={machine.locked}
            onChange={(e) => apply(Number(e.target.value))}
            className="h-1.5 flex-1 cursor-pointer accent-slate-700 disabled:cursor-not-allowed disabled:opacity-50"
          />
          <Input
            type="number"
            value={Number(scale.toFixed(1))}
            min={0.2}
            max={20}
            step={0.1}
            disabled={machine.locked}
            onChange={(e) => apply(Number(e.target.value) || 0.2)}
            className="h-9 w-16 px-1 text-center"
          />
        </div>
      </Field>
    );
  }

  return (
    <div className="grid grid-cols-3 gap-2">
      <Field label="Width">
        <SizeInput value={machine.width} disabled={machine.locked} onChange={(v) => onUpdate({ width: v })} />
      </Field>
      <Field label="Depth">
        <SizeInput value={machine.depth} disabled={machine.locked} onChange={(v) => onUpdate({ depth: v })} />
      </Field>
      <Field label="Height">
        <SizeInput value={machine.height} disabled={machine.locked} onChange={(v) => onUpdate({ height: v })} />
      </Field>
    </div>
  );
}

function SizeInput({
  value,
  onChange,
  disabled,
  step = 1,
  min = 1,
}: {
  value: number;
  onChange: (v: number) => void;
  disabled?: boolean;
  step?: number;
  min?: number;
}) {
  return (
    <div className="flex items-center gap-1">
      <button
        type="button"
        disabled={disabled}
        className="flex h-9 w-7 shrink-0 items-center justify-center rounded-md border border-slate-200 text-slate-600 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        onClick={() => onChange(Math.max(min, value - step))}
      >
        <Minus className="h-3.5 w-3.5" />
      </button>
      <Input
        type="number"
        value={value}
        min={min}
        step={step}
        disabled={disabled}
        onChange={(e) => onChange(Math.max(min, Number(e.target.value) || min))}
        className="h-9 px-1 text-center"
      />
      <button
        type="button"
        disabled={disabled}
        className="flex h-9 w-7 shrink-0 items-center justify-center rounded-md border border-slate-200 text-slate-600 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        onClick={() => onChange(value + step)}
      >
        <Plus className="h-3.5 w-3.5" />
      </button>
    </div>
  );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="space-y-1.5">
      <label className="text-xs font-medium text-slate-500">{label}</label>
      {children}
    </div>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <div className={cn("flex items-center justify-between rounded-md bg-slate-50 px-3 py-2 text-sm")}>
      <span className="text-slate-500">{label}</span>
      <span className="font-medium text-slate-800">{value}</span>
    </div>
  );
}
