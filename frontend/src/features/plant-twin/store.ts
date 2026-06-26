import { create } from "zustand";
import type {
  V3Building,
  V3Layout,
  V3LayoutUpdate,
  V3MachineOption,
  V3MachinePlacement,
  V3Site,
  V3Underlay,
} from "./api";
import { MACHINE_SPECS, asMachineType } from "./machineCatalog";

export type V3SelectedKind = "machine" | "building";

export interface V3Selection {
  kind: V3SelectedKind;
  id: string;
}

/** Visual props copied from a placed machine, ready to paste as an unbound copy. */
export interface MachineClipboard {
  x: number;
  z: number;
  width: number;
  depth: number;
  height: number;
  color: string;
  rotation: number;
  machine_type: string | null;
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

  /** Copied machine visual props, available to paste as a new unbound copy. */
  clipboard: MachineClipboard | null;

  selection: V3Selection | null;
  snapEnabled: boolean;
  editMode: boolean;
  /** When false, machine name tags are hidden and only status lights render. */
  showLabels: boolean;

  setPlant: (plantId: number) => void;
  hydrate: (layout: V3Layout) => void;
  markSaved: () => void;
  toMutation: () => V3LayoutUpdate;

  select: (selection: V3Selection | null) => void;
  toggleSnap: () => void;
  toggleEditMode: () => void;
  toggleLabels: () => void;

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
  /** Re-bind a placement to a different master-data machine (changes its id/type). */
  rebindMachine: (
    id: string,
    option: V3MachineOption & { hpt_id: number; hpt_name: string; mu_name: string }
  ) => void;
  /** Copy the selected machine's visual props to the clipboard. */
  copyMachine: (id: string) => void;
  /** Paste an unbound copy of the clipboard machine; must be re-bound before saving. */
  pasteMachine: () => void;

  addBuilding: () => void;
  moveBuilding: (id: string, x: number, z: number) => void;
  updateBuilding: (id: string, patch: Partial<Omit<V3Building, "id">>) => void;
  toggleBuildingLock: (id: string) => void;
  removeBuilding: (id: string) => void;
}

function uid(prefix: string): string {
  return `${prefix}_${Math.random().toString(36).slice(2, 9)}`;
}

const BUILDING_COLORS = ["#dbeafe", "#dcfce7", "#fef3c7", "#fae8ff", "#e0f2fe"];
const MACHINE_COLORS = ["#f59e0b", "#14b8a6", "#6366f1", "#10b981", "#f43f5e", "#0ea5e9"];

/** Default uniform scale applied to a model-backed machine when first placed. */
export const DEFAULT_MODEL_SCALE = 1.5;

const DEFAULT_SITE: V3Site = { width: 1000, depth: 750 };
const DEFAULT_UNDERLAY: V3Underlay = { visible: true, opacity: 0.95 };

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

  clipboard: null,

  selection: null,
  snapEnabled: true,
  editMode: false,
  showLabels: true,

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
      clipboard: null,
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
      models: [],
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
  toggleLabels: () => set((s) => ({ showLabels: !s.showLabels })),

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
      // When the machine has a known 3D model type, default its footprint to the
      // model's native size × DEFAULT_MODEL_SCALE so the detailed model renders
      // at a readable size on the site while keeping its native proportions.
      const modelType = asMachineType(option.machine_type);
      const size = modelType
        ? {
            w: MACHINE_SPECS[modelType].size.w * DEFAULT_MODEL_SCALE,
            d: MACHINE_SPECS[modelType].size.d * DEFAULT_MODEL_SCALE,
            h: MACHINE_SPECS[modelType].size.h * DEFAULT_MODEL_SCALE,
          }
        : { w: 20, d: 20, h: 12 };
      const placement: V3MachinePlacement = {
        id,
        master_machine_id: option.id,
        x: 0,
        z: 0,
        width: size.w,
        depth: size.d,
        height: size.h,
        rotation: 0,
        color: MACHINE_COLORS[s.machines.length % MACHINE_COLORS.length],
        locked: false,
        machine_id: option.machine_id,
        name: option.name || option.machine_id,
        hpt_id: option.hpt_id,
        hpt_name: option.hpt_name,
        mu_name: option.mu_name,
        machine_type: option.machine_type ?? null,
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

  rebindMachine: (id, option) =>
    set((s) => {
      // Cannot bind to a master machine that is already placed elsewhere.
      if (s.machines.some((m) => m.id !== id && m.master_machine_id === option.id)) {
        return s;
      }
      return {
        machines: s.machines.map((m) => {
          if (m.id !== id) return m;
          // Preserve the visual scale factor across a type change so the model
          // keeps its on-site size instead of snapping back to native.
          const oldType = asMachineType(m.machine_type);
          const newType = asMachineType(option.machine_type ?? null);
          let size = { width: m.width, depth: m.depth, height: m.height };
          if (newType) {
            const native = MACHINE_SPECS[newType].size;
            const scale = oldType ? m.width / MACHINE_SPECS[oldType].size.w : DEFAULT_MODEL_SCALE;
            size = { width: native.w * scale, depth: native.d * scale, height: native.h * scale };
          }
          return {
            ...m,
            ...size,
            master_machine_id: option.id,
            machine_id: option.machine_id,
            name: option.name || option.machine_id,
            hpt_id: option.hpt_id,
            hpt_name: option.hpt_name,
            mu_name: option.mu_name,
            machine_type: option.machine_type ?? null,
          };
        }),
        dirty: true,
      };
    }),

  copyMachine: (id) =>
    set((s) => {
      const m = s.machines.find((x) => x.id === id);
      if (!m) return s;
      return {
        clipboard: {
          x: m.x,
          z: m.z,
          width: m.width,
          depth: m.depth,
          height: m.height,
          color: m.color,
          rotation: m.rotation,
          machine_type: m.machine_type,
        },
      };
    }),

  pasteMachine: () =>
    set((s) => {
      const c = s.clipboard;
      if (!c) return s;
      const id = uid("mac");
      // An unbound copy (master_machine_id 0). It renders from the copied type
      // but must be re-bound to a real master-data machine before it can be saved.
      const placement: V3MachinePlacement = {
        id,
        master_machine_id: 0,
        x: c.x + 15,
        z: c.z + 15,
        width: c.width,
        depth: c.depth,
        height: c.height,
        rotation: c.rotation,
        color: c.color,
        locked: false,
        machine_id: "",
        name: "Unassigned copy",
        hpt_id: 0,
        hpt_name: "",
        mu_name: "",
        machine_type: c.machine_type,
      };
      return {
        machines: [...s.machines, placement],
        selection: { kind: "machine", id },
        dirty: true,
      };
    }),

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
}));
