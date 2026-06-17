import type { MachineType } from "./types";

export interface MachineSpec {
  type: MachineType;
  label: string;
  /** Short code shown on the floating tag. */
  short: string;
  /** Primary accent color for the machine body. */
  color: string;
  /** Footprint + height in meters (width = X, depth = Z, height = Y). */
  size: { w: number; d: number; h: number };
  description: string;
}

export const MACHINE_SPECS: Record<MachineType, MachineSpec> = {
  mixing: {
    type: "mixing",
    label: "Mixing Machine",
    short: "MIX",
    color: "#f59e0b",
    size: { w: 34, d: 11, h: 14 },
    description: "Three-floor mixing line with bulk tanks, RAM mixer, bottom extruder, cooling and pallet stacker.",
  },
  extruder: {
    type: "extruder",
    label: "Extruder",
    short: "EXT",
    color: "#14b8a6",
    size: { w: 36, d: 12, h: 7 },
    description: "Quadruplex 4-screw tread extruder with long cooling conveyor.",
  },
  calendar: {
    type: "calendar",
    label: "Calender",
    short: "CAL",
    color: "#6366f1",
    size: { w: 30, d: 12, h: 9 },
    description: "Multi-roll calender with creel let-off and cooling take-off line.",
  },
  assembly: {
    type: "assembly",
    label: "Tire Assembly Machine",
    short: "ASM",
    color: "#10b981",
    size: { w: 8.2, d: 6.0, h: 4.6 },
    description: "Tire building machine — drum, servicers and bead setter assemble green tires.",
  },
  curing: {
    type: "curing",
    label: "Curing Machine",
    short: "CUR",
    color: "#f43f5e",
    size: { w: 8.8, d: 7.4, h: 8.4 },
    description: "Twin-cavity Bag-O-Matic curing press that vulcanizes green tires.",
  },
};

export const MACHINE_ORDER: MachineType[] = [
  "mixing",
  "extruder",
  "calendar",
  "assembly",
  "curing",
];

/** Narrow an arbitrary string (e.g. master-data ``machine_type``) to a known model type, or null. */
export function asMachineType(value: string | null | undefined): MachineType | null {
  return value && value in MACHINE_SPECS ? (value as MachineType) : null;
}
