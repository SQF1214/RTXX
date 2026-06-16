export type MachineType =
  | "mixing"
  | "extruder"
  | "calendar"
  | "assembly"
  | "curing";

export interface PlantMachine {
  id: string;
  type: MachineType;
  name: string;
  /** Position on the ground plane, in meters. */
  x: number;
  z: number;
  /** Rotation around the vertical axis, in radians. */
  rotation: number;
  /** When locked the machine cannot be moved or rotated. */
  locked: boolean;
}

export interface PlantBuilding {
  id: string;
  name: string;
  /** Center position on the ground plane, in meters. */
  x: number;
  z: number;
  /** Footprint dimensions, in meters. */
  width: number;
  depth: number;
  color: string;
  /** When locked the building cannot be moved or resized. */
  locked: boolean;
}

export interface PlantSite {
  width: number;
  depth: number;
}

export type SelectedKind = "machine" | "building";

export interface Selection {
  kind: SelectedKind;
  id: string;
}

// ── 2.5D layout block types (master-data machines, areas, detailed models) ────

export interface V2Machine {
  id: string;
  name: string;
  /** Center position on the ground plane, in meters. */
  x: number;
  z: number;
  /** Footprint + height in meters (width = X, depth = Z, height = Y). */
  width: number;
  depth: number;
  height: number;
  /** Rotation around the vertical axis, in radians. */
  rotation: number;
  color: string;
  /** When locked the block cannot be moved, rotated or resized. */
  locked: boolean;
}

export interface V2Building {
  id: string;
  name: string;
  /** Center position on the ground plane, in meters. */
  x: number;
  z: number;
  /** Footprint dimensions, in meters. */
  width: number;
  depth: number;
  color: string;
  /** When locked the area cannot be moved or resized. */
  locked: boolean;
}

/** A detailed parametric machine model. */
export interface V2Model {
  id: string;
  /** Which parametric model to render. */
  type: V2ModelType;
  name: string;
  /** Center position on the ground plane, in meters. */
  x: number;
  z: number;
  /** Rotation around the vertical axis, in radians. */
  rotation: number;
  /** Uniform scale factor applied to the model (1 = native size). */
  scale: number;
  /** When locked the model cannot be moved, rotated or scaled. */
  locked: boolean;
}

/** Model variants available, mirroring the machine catalog. */
export type V2ModelType =
  | "mixing"
  | "extruder"
  | "calendar"
  | "assembly"
  | "curing";

/** The factory site footprint, in meters. The CAD underlay is stretched to fill it. */
export interface V2Site {
  width: number;
  depth: number;
}

/** The CAD layout backdrop rendered flat on the ground as a tracing reference. */
export interface V2Underlay {
  visible: boolean;
  /** 0..1 opacity of the backdrop image. */
  opacity: number;
}

export type V2SelectedKind = "machine" | "building" | "model";

export interface V2Selection {
  kind: V2SelectedKind;
  id: string;
}
