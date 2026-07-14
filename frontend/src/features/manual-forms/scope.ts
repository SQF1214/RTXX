import type { MasterDataHierarchy } from "@/features/master-data/api";
import type { KpiOwnerKind } from "@/features/simulator/api";
import type { ManualForm } from "@/features/manual-forms/api";

export type ScopeKind = KpiOwnerKind;

export const SCOPE_KIND_LABEL: Record<ScopeKind, string> = {
  plant: "Plant",
  mu: "Manufacturing Unit",
  hpt: "HPT",
  machine: "Machine",
};

export interface ScopeOption {
  kind: ScopeKind;
  id: number;
  /** Full hierarchical label, e.g. "MU A / HPT 1". */
  label: string;
  /** Group heading used for <optgroup>. */
  group: string;
}

/** Stable identity for a scope node across kinds. */
export function scopeKey(kind: string, id: number): string {
  return `${kind}:${id}`;
}

/** The scope key of a form, or null when it targets no specific node. */
export function formScopeKey(form: ManualForm): string | null {
  return form.owner_kind && form.owner_id ? scopeKey(form.owner_kind, form.owner_id) : null;
}

/** Flatten the master-data hierarchy into selectable scope options (plant→mu→hpt→machine). */
export function buildScopeOptions(h?: MasterDataHierarchy): ScopeOption[] {
  if (!h) return [];
  const out: ScopeOption[] = [];
  for (const plant of h.items) {
    out.push({ kind: "plant", id: plant.id, label: plant.name, group: "Plant" });
    for (const mu of plant.manufacturing_units) {
      out.push({
        kind: "mu",
        id: mu.id,
        label: `${plant.name} / ${mu.name}`,
        group: "Manufacturing Unit",
      });
      for (const hpt of mu.hpts) {
        out.push({ kind: "hpt", id: hpt.id, label: `${mu.name} / ${hpt.name}`, group: "HPT" });
        for (const machine of hpt.machines) {
          out.push({
            kind: "machine",
            id: machine.id,
            label: `${hpt.name} / ${machine.machine_id}${machine.name ? ` · ${machine.name}` : ""}`,
            group: "Machine",
          });
        }
      }
    }
  }
  return out;
}

export interface ScopePath {
  plantId: number | null;
  muId: number | null;
  hptId: number | null;
  machineId: number | null;
}

/**
 * Resolve the cascade path (plant → mu → hpt → machine) that leads to a given
 * scope node, so cascading selects can be pre-filled from a form's owner.
 */
export function resolveScopePath(
  h: MasterDataHierarchy | undefined,
  kind: ScopeKind | null | undefined,
  id: number | null | undefined
): ScopePath {
  const empty: ScopePath = { plantId: null, muId: null, hptId: null, machineId: null };
  if (!h || !kind || id == null) return empty;
  for (const plant of h.items) {
    if (kind === "plant") {
      if (plant.id === id) return { ...empty, plantId: plant.id };
      continue;
    }
    for (const mu of plant.manufacturing_units) {
      if (kind === "mu") {
        if (mu.id === id) return { ...empty, plantId: plant.id, muId: mu.id };
        continue;
      }
      for (const hpt of mu.hpts) {
        if (kind === "hpt") {
          if (hpt.id === id) return { ...empty, plantId: plant.id, muId: mu.id, hptId: hpt.id };
          continue;
        }
        for (const machine of hpt.machines) {
          if (machine.id === id)
            return { plantId: plant.id, muId: mu.id, hptId: hpt.id, machineId: machine.id };
        }
      }
    }
  }
  return empty;
}

/**
 * Set of scope keys covering the selected node and all its descendants, so that
 * filtering by an MU also matches forms scoped to its HPTs and machines.
 */
export function subtreeScopeKeys(
  h: MasterDataHierarchy | undefined,
  kind: ScopeKind,
  id: number
): Set<string> {
  const keys = new Set<string>();
  if (!h) return keys;
  for (const plant of h.items) {
    if (kind === "plant" && plant.id !== id) continue;
    const plantMatch = kind === "plant" && plant.id === id;
    if (plantMatch) keys.add(scopeKey("plant", plant.id));
    for (const mu of plant.manufacturing_units) {
      const muMatch = plantMatch || (kind === "mu" && mu.id === id);
      if (muMatch) keys.add(scopeKey("mu", mu.id));
      for (const hpt of mu.hpts) {
        const hptMatch = muMatch || (kind === "hpt" && hpt.id === id);
        if (hptMatch) keys.add(scopeKey("hpt", hpt.id));
        for (const machine of hpt.machines) {
          const machineMatch = hptMatch || (kind === "machine" && machine.id === id);
          if (machineMatch) keys.add(scopeKey("machine", machine.id));
        }
      }
    }
  }
  return keys;
}
