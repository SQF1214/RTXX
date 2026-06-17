import { apiFetch } from "@/lib/api";

// ── Layout types (mirror backend schemas/plant_twin.py) ──────────────────────

export interface V3Site {
  width: number;
  depth: number;
}

export interface V3Underlay {
  visible: boolean;
  opacity: number;
}

export interface V3Building {
  id: string;
  name: string;
  x: number;
  z: number;
  width: number;
  depth: number;
  color: string;
  locked: boolean;
}

export type V3ModelType = "mixing" | "extruder" | "calendar" | "assembly" | "curing";

export interface V3Model {
  id: string;
  type: V3ModelType;
  name: string;
  x: number;
  z: number;
  rotation: number;
  scale: number;
  locked: boolean;
}

/** A machine placement bound to a master-data machine. */
export interface V3MachinePlacement {
  id: string;
  master_machine_id: number;
  x: number;
  z: number;
  width: number;
  depth: number;
  height: number;
  rotation: number;
  color: string;
  locked: boolean;
  // Resolved from master data (read-only, present on GET/PUT responses).
  machine_id: string;
  name: string;
  hpt_id: number;
  hpt_name: string;
  mu_name: string;
  /** 3D model variant resolved from master data; null -> plain block. */
  machine_type: string | null;
}

export interface V3Layout {
  plant_id: number;
  site: V3Site;
  underlay: V3Underlay;
  buildings: V3Building[];
  models: V3Model[];
  machines: V3MachinePlacement[];
}

/** Payload machine shape (no resolved master-data fields). */
export interface V3MachinePlacementInput {
  id: string;
  master_machine_id: number;
  x: number;
  z: number;
  width: number;
  depth: number;
  height: number;
  rotation: number;
  color: string;
  locked: boolean;
}

export interface V3LayoutUpdate {
  site: V3Site;
  underlay: V3Underlay;
  buildings: V3Building[];
  models: V3Model[];
  machines: V3MachinePlacementInput[];
}

// ── Machine catalog (HPT-grouped) ────────────────────────────────────────────

export interface V3MachineOption {
  id: number;
  machine_id: string;
  name: string | null;
  machine_type: string | null;
}

export interface V3HptGroup {
  hpt_id: number;
  hpt_name: string;
  mu_name: string;
  machines: V3MachineOption[];
}

export interface V3MachineOptions {
  plant_id: number;
  groups: V3HptGroup[];
}

// ── API calls ────────────────────────────────────────────────────────────────

export function fetchV3Layout(plantId: number): Promise<V3Layout> {
  return apiFetch<V3Layout>(`/plant-twin/layout?plant_id=${plantId}`);
}

export function saveV3Layout(plantId: number, body: V3LayoutUpdate): Promise<V3Layout> {
  return apiFetch<V3Layout>(`/plant-twin/layout?plant_id=${plantId}`, {
    method: "PUT",
    body,
  });
}

export function fetchV3MachineOptions(plantId: number): Promise<V3MachineOptions> {
  return apiFetch<V3MachineOptions>(`/plant-twin/machine-options?plant_id=${plantId}`);
}
