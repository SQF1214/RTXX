import { create } from "zustand";
import type {
  V3Building,
  V3Layout,
  V3LayoutUpdate,
  V3MachineOption,
  V3MachinePlacement,
  V3Model,
  V3ModelType,
  V3Site,
  V3Underlay,
} from "./api";

export type V3SelectedKind = "machine" | "building" | "model";

export interface V3Selection {
  kind: V3SelectedKind;
  id: string;
}

interface PlantTwinState {
  /** Currently active plant; layout is shared per plant. */
  plantId: number | null;
  loaded: boolean;
  dirty: boolean;

  site: V3Site;
  underlay: V3Underlay;
  buildings: V3Building[];
  /** Machine placements bound to master-data machines. */
  machines: V3MachinePlacement[];
  models: V3Model[];

  selection: V3Selection | null;
  snapEnabled: boolean;
  editMode: boolean;

  setPlant: (plantId: number) => void;
  hydrate: (layout: V3Layout) => void;
  markSaved: () => void;
  toMutation: () => V3LayoutUpdate;

  select: (selection: V3Selection | null) => void;
  toggleSnap: () => void;
  toggleEditMode: () => void;

  setUnderlayVisible: (visible: boolean) => void;
  setUnderlayOpacity: (opacity: number) => void;
  setSite: (patch: Partial<V3Site>) => void;

  /** Add a machine block bound to a master-data machine. */
  addMachinePlacement: (
    option: V3MachineOption & { hpt_id: number; hpt_name: string; mu_name: string }
  ) => void;
  moveMachine: (id: string, x: number, z: number) => void;
  rotateMachine: (id: string, delta: number) => void;
  /** Edit visual props only (size / color); identity comes from master data. */
  updateMachine: (
    id: string,
    patch: Partial<Pick<V3MachinePlacement, "width" | "depth" | "height" | "color">>
  ) => void;
  toggleMachineLock: (id: string) => void;
  removeMachine: (id: string) => void;

  addBuilding: () => void;
  moveBuilding: (id: string, x: number, z: number) => void;
  updateBuilding: (id: string, patch: Partial<Omit<V3Building, "id">>) => void;
  toggleBuildingLock: (id: string) => void;
  removeBuilding: (id: string) => void;

  addModel: (type: V3ModelType) => void;
  moveModel: (id: string, x: number, z: number) => void;
  rotateModel: (id: string, delta: number) => void;
  updateModel: (id: string, patch: Partial<Omit<V3Model, "id">>) => void;
  toggleModelLock: (id: string) => void;
  removeModel: (id: string) => void;
}

function uid(prefix: string): string {
  return `${prefix}_${Math.random().toString(36).slice(2, 9)}`;
}

const BUILDING_COLORS = ["#dbeafe", "#dcfce7", "#fef3c7", "#fae8ff", "#e0f2fe"];
const MACHINE_COLORS = ["#f59e0b", "#14b8a6", "#6366f1", "#10b981", "#f43f5e", "#0ea5e9"];

const DEFAULT_SITE: V3Site = { width: 1000, depth: 750 };
const DEFAULT_UNDERLAY: V3Underlay = { visible: true, opacity: 0.95 };

const MODEL_LABELS: Record<V3ModelType, string> = {
  mixing: "Mixing",
  extruder: "Extruder",
  calendar: "Calender",
  assembly: "Assembly",
  curing: "Curing",
};

function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value));
}

export const usePlantTwinStore = create<PlantTwinState>()((set, get) => ({
  plantId: null,
  loaded: false,
  dirty: false,

  site: DEFAULT_SITE,
  underlay: DEFAULT_UNDERLAY,
  buildings: [],
  machines: [],
  models: [],

  selection: null,
  snapEnabled: true,
  editMode: false,

  setPlant: (plantId) =>
    set((s) =>
      s.plantId === plantId ? s : { plantId, loaded: false, dirty: false, selection: null }
    ),

  hydrate: (layout) =>
    set({
      plantId: layout.plant_id,
      site: layout.site,
      underlay: layout.underlay,
      buildings: layout.buildings,
      machines: layout.machines,
      models: layout.models,
      loaded: true,
      dirty: false,
      selection: null,
    }),

  markSaved: () => set({ dirty: false }),

  toMutation: () => {
    const s = get();
    return {
      site: s.site,
      underlay: s.underlay,
      buildings: s.buildings,
      models: s.models,
      machines: s.machines.map((m) => ({
        id: m.id,
        master_machine_id: m.master_machine_id,
        x: m.x,
        z: m.z,
        width: m.width,
        depth: m.depth,
        height: m.height,
        rotation: m.rotation,
        color: m.color,
        locked: m.locked,
      })),
    };
  },

  select: (selection) => set({ selection }),
  toggleSnap: () => set((s) => ({ snapEnabled: !s.snapEnabled })),
  toggleEditMode: () => set((s) => ({ editMode: !s.editMode })),

  setUnderlayVisible: (visible) =>
    set((s) => ({ underlay: { ...s.underlay, visible }, dirty: true })),
  setUnderlayOpacity: (opacity) =>
    set((s) => ({ underlay: { ...s.underlay, opacity: clamp(opacity, 0, 1) }, dirty: true })),
  setSite: (patch) =>
    set((s) => ({
      site: {
        width: clamp(patch.width ?? s.site.width, 50, 5000),
        depth: clamp(patch.depth ?? s.site.depth, 50, 5000),
      },
      dirty: true,
    })),

  addMachinePlacement: (option) =>
    set((s) => {
      // Prevent placing the same master-data machine twice.
      if (s.machines.some((m) => m.master_machine_id === option.id)) {
        return s;
      }
      const id = uid("mac");
      const placement: V3MachinePlacement = {
        id,
        master_machine_id: option.id,
        x: 0,
        z: 0,
        width: 20,
        depth: 20,
        height: 12,
        rotation: 0,
        color: MACHINE_COLORS[s.machines.length % MACHINE_COLORS.length],
        locked: false,
        machine_id: option.machine_id,
        name: option.name || option.machine_id,
        hpt_id: option.hpt_id,
        hpt_name: option.hpt_name,
        mu_name: option.mu_name,
      };
      return {
        machines: [...s.machines, placement],
        selection: { kind: "machine", id },
        dirty: true,
      };
    }),

  moveMachine: (id, x, z) =>
    set((s) => ({
      machines: s.machines.map((m) => (m.id === id ? { ...m, x, z } : m)),
      dirty: true,
    })),

  rotateMachine: (id, delta) =>
    set((s) => ({
      machines: s.machines.map((m) =>
        m.id === id ? { ...m, rotation: m.rotation + delta } : m
      ),
      dirty: true,
    })),

  updateMachine: (id, patch) =>
    set((s) => ({
      machines: s.machines.map((m) => (m.id === id ? { ...m, ...patch } : m)),
      dirty: true,
    })),

  toggleMachineLock: (id) =>
    set((s) => ({
      machines: s.machines.map((m) => (m.id === id ? { ...m, locked: !m.locked } : m)),
      dirty: true,
    })),

  removeMachine: (id) =>
    set((s) => ({
      machines: s.machines.filter((m) => m.id !== id),
      selection: s.selection?.id === id ? null : s.selection,
      dirty: true,
    })),

  addBuilding: () =>
    set((s) => {
      const id = uid("bld");
      const building: V3Building = {
        id,
        name: `Area ${s.buildings.length + 1}`,
        x: 0,
        z: 0,
        width: 120,
        depth: 90,
        color: BUILDING_COLORS[s.buildings.length % BUILDING_COLORS.length],
        locked: false,
      };
      return {
        buildings: [...s.buildings, building],
        selection: { kind: "building", id },
        dirty: true,
      };
    }),

  moveBuilding: (id, x, z) =>
    set((s) => ({
      buildings: s.buildings.map((b) => (b.id === id ? { ...b, x, z } : b)),
      dirty: true,
    })),

  updateBuilding: (id, patch) =>
    set((s) => ({
      buildings: s.buildings.map((b) => (b.id === id ? { ...b, ...patch } : b)),
      dirty: true,
    })),

  toggleBuildingLock: (id) =>
    set((s) => ({
      buildings: s.buildings.map((b) => (b.id === id ? { ...b, locked: !b.locked } : b)),
      dirty: true,
    })),

  removeBuilding: (id) =>
    set((s) => ({
      buildings: s.buildings.filter((b) => b.id !== id),
      selection: s.selection?.id === id ? null : s.selection,
      dirty: true,
    })),

  addModel: (type) =>
    set((s) => {
      const id = uid("mdl");
      const count = s.models.filter((m) => m.type === type).length + 1;
      const model: V3Model = {
        id,
        type,
        name: `${MODEL_LABELS[type]} ${count}`,
        x: 0,
        z: 0,
        rotation: 0,
        scale: 3,
        locked: false,
      };
      return { models: [...s.models, model], selection: { kind: "model", id }, dirty: true };
    }),

  moveModel: (id, x, z) =>
    set((s) => ({
      models: s.models.map((m) => (m.id === id ? { ...m, x, z } : m)),
      dirty: true,
    })),

  rotateModel: (id, delta) =>
    set((s) => ({
      models: s.models.map((m) =>
        m.id === id ? { ...m, rotation: m.rotation + delta } : m
      ),
      dirty: true,
    })),

  updateModel: (id, patch) =>
    set((s) => ({
      models: s.models.map((m) =>
        m.id === id
          ? { ...m, ...patch, scale: patch.scale != null ? clamp(patch.scale, 0.2, 20) : m.scale }
          : m
      ),
      dirty: true,
    })),

  toggleModelLock: (id) =>
    set((s) => ({
      models: s.models.map((m) => (m.id === id ? { ...m, locked: !m.locked } : m)),
      dirty: true,
    })),

  removeModel: (id) =>
    set((s) => ({
      models: s.models.filter((m) => m.id !== id),
      selection: s.selection?.id === id ? null : s.selection,
      dirty: true,
    })),
}));
