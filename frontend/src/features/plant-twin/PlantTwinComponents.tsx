/**
 * Shared UI building blocks for PlantTwinPage and PlantTwinPageV2.
 * Extracted so the two page variants (JPG site-plan vs PDF CAD) can share
 * the inspector, machine picker, and sizing helpers without duplication.
 */
import { useEffect, useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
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
  Tag,
  Trash2,
  ZoomIn,
  ZoomOut,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";
import { MACHINE_SPECS, asMachineType } from "@/features/plant-twin/machineCatalog";
import {
  fetchV3MachineOptions,
  type V3MachineOption,
  type V3MachinePlacement,
} from "./api";
import { DEFAULT_MODEL_SCALE, usePlantTwinStore } from "./store";

// ── Toolbar icon button ──────────────────────────────────────────────────────

export function IconBtn({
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

// ── Re-export toolbar icons so page files don't need to import them again ────
export {
  Building2,
  ClipboardPaste,
  Copy,
  Edit3,
  Grid3x3,
  ImageIcon,
  Loader2,
  Lock,
  Minus,
  Plus,
  RotateCcw,
  RotateCw,
  Save,
  Tag,
  Trash2,
  ZoomIn,
  ZoomOut,
};

// ── Inspector sidebar ────────────────────────────────────────────────────────

export function Inspector() {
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
                <><Lock className="h-4 w-4" /> Locked — click to lock</>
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

// ── Machine picker ───────────────────────────────────────────────────────────

function MachinePicker({ plantId }: { plantId: number | null }) {
  const machines = usePlantTwinStore((s) => s.machines);
  const selection = usePlantTwinStore((s) => s.selection);
  const addMachinePlacement = usePlantTwinStore((s) => s.addMachinePlacement);
  const rebindMachine = usePlantTwinStore((s) => s.rebindMachine);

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

  const placedIds = useMemo(
    () => new Set(machines.filter((m) => m.master_machine_id > 0).map((m) => m.master_machine_id)),
    [machines]
  );

  const activeGroup = groups.find((g) => g.hpt_id === hptId) ?? null;
  const availableMachines: V3MachineOption[] = (activeGroup?.machines ?? []).filter(
    (m) => !placedIds.has(m.id)
  );

  useEffect(() => {
    if (hptId == null && groups.length > 0) {
      setHptId(groups[0].hpt_id);
    }
  }, [hptId, groups]);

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

// ── Machine size editor ──────────────────────────────────────────────────────

export function MachineSizeEditor({
  machine,
  onUpdate,
}: {
  machine: V3MachinePlacement;
  onUpdate: (patch: Partial<Pick<V3MachinePlacement, "width" | "depth" | "height">>) => void;
}) {
  const modelType = asMachineType(machine.machine_type);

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

// ── Generic form helpers ─────────────────────────────────────────────────────

export function SizeInput({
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

export function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="space-y-1.5">
      <label className="text-xs font-medium text-slate-500">{label}</label>
      {children}
    </div>
  );
}

export function Row({ label, value }: { label: string; value: string }) {
  return (
    <div className={cn("flex items-center justify-between rounded-md bg-slate-50 px-3 py-2 text-sm")}>
      <span className="text-slate-500">{label}</span>
      <span className="font-medium text-slate-800">{value}</span>
    </div>
  );
}
