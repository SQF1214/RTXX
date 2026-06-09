import { apiFetch } from "@/lib/api";
import type {
  KpiCommonFields,
  MuHptKpiCategory,
  PlantKpiCategory,
} from "./constants";

// ------------------------- record types -------------------------

export interface PlantKpiRecord extends KpiCommonFields {
  id: number;
  plant_id: number;
  category: PlantKpiCategory;
  updated_at: string;
}

export interface MuKpiRecord extends KpiCommonFields {
  id: number;
  mu_id: number;
  category: MuHptKpiCategory;
  updated_at: string;
}

export interface HptKpiRecord extends KpiCommonFields {
  id: number;
  hpt_id: number;
  category: MuHptKpiCategory;
  updated_at: string;
}

// MU-HPT: HPT-scoped rows accessed via the MU page (separate table).
export interface MuHptKpiRecord extends KpiCommonFields {
  id: number;
  hpt_id: number;
  category: MuHptKpiCategory;
  updated_at: string;
}

export interface PlantKpiList { items: PlantKpiRecord[]; total: number; year: number; plant_id: number; }
export interface MuKpiList    { items: MuKpiRecord[];    total: number; year: number; mu_id: number; }
export interface HptKpiList   { items: HptKpiRecord[];   total: number; year: number; hpt_id: number; }
export interface MuHptKpiList { items: MuHptKpiRecord[]; total: number; year: number; hpt_id: number; }

// ------------------------- payload types -------------------------

export type KpiCommonPayload = Partial<KpiCommonFields>;

export type PlantKpiCreate = KpiCommonPayload & { plant_id: number; year: number; category: PlantKpiCategory; name: string };
export type MuKpiCreate    = KpiCommonPayload & { mu_id: number;    year: number; category: MuHptKpiCategory; name: string };
export type HptKpiCreate   = KpiCommonPayload & { hpt_id: number;   year: number; category: MuHptKpiCategory; name: string };
export type MuHptKpiCreate = KpiCommonPayload & { hpt_id: number;   year: number; category: MuHptKpiCategory; name: string };

export type PlantKpiUpdate = KpiCommonPayload & { category?: PlantKpiCategory };
export type MuKpiUpdate    = KpiCommonPayload & { category?: MuHptKpiCategory };
export type HptKpiUpdate   = KpiCommonPayload & { category?: MuHptKpiCategory };
export type MuHptKpiUpdate = KpiCommonPayload & { category?: MuHptKpiCategory };

// ------------------------- daily types -------------------------

export interface KpiDailyValue {
  id: number;
  year: number;
  month: number;
  day: number;
  actual: number | null;
  goal: number | null;
}

export interface KpiDailyValueList { items: KpiDailyValue[]; year: number; kpi_id: number; }

export interface KpiDailyUpsertPayload {
  year: number;
  month: number;
  values: { day: number; actual: number | null; goal: number | null }[];
}

// ------------------------- Plant API -------------------------

export const plantKpiApi = {
  list(plantId: number, year: number) {
    const params = new URLSearchParams({ plant_id: String(plantId), year: String(year), limit: "100" });
    return apiFetch<PlantKpiList>(`/kpi/plant?${params.toString()}`);
  },
  create(payload: PlantKpiCreate) {
    return apiFetch<PlantKpiRecord>(`/kpi/plant`, { method: "POST", body: payload });
  },
  update(id: number, payload: PlantKpiUpdate) {
    return apiFetch<PlantKpiRecord>(`/kpi/plant/${id}`, { method: "PATCH", body: payload });
  },
  delete(id: number) {
    return apiFetch<void>(`/kpi/plant/${id}`, { method: "DELETE" });
  },
  listDaily(id: number, year: number) {
    return apiFetch<KpiDailyValueList>(`/kpi/plant/${id}/daily?year=${year}`);
  },
  upsertDaily(id: number, payload: KpiDailyUpsertPayload) {
    return apiFetch<KpiDailyValueList>(`/kpi/plant/${id}/daily`, { method: "PUT", body: payload });
  },
};

// ------------------------- MU API -------------------------

export const muKpiApi = {
  list(muId: number, year: number) {
    const params = new URLSearchParams({ mu_id: String(muId), year: String(year), limit: "100" });
    return apiFetch<MuKpiList>(`/kpi/mu?${params.toString()}`);
  },
  create(payload: MuKpiCreate) {
    return apiFetch<MuKpiRecord>(`/kpi/mu`, { method: "POST", body: payload });
  },
  update(id: number, payload: MuKpiUpdate) {
    return apiFetch<MuKpiRecord>(`/kpi/mu/${id}`, { method: "PATCH", body: payload });
  },
  delete(id: number) {
    return apiFetch<void>(`/kpi/mu/${id}`, { method: "DELETE" });
  },
  listDaily(id: number, year: number) {
    return apiFetch<KpiDailyValueList>(`/kpi/mu/${id}/daily?year=${year}`);
  },
  upsertDaily(id: number, payload: KpiDailyUpsertPayload) {
    return apiFetch<KpiDailyValueList>(`/kpi/mu/${id}/daily`, { method: "PUT", body: payload });
  },
};

// ------------------------- HPT API -------------------------

export const hptKpiApi = {
  list(hptId: number, year: number) {
    const params = new URLSearchParams({ hpt_id: String(hptId), year: String(year), limit: "100" });
    return apiFetch<HptKpiList>(`/kpi/hpt?${params.toString()}`);
  },
  create(payload: HptKpiCreate) {
    return apiFetch<HptKpiRecord>(`/kpi/hpt`, { method: "POST", body: payload });
  },
  update(id: number, payload: HptKpiUpdate) {
    return apiFetch<HptKpiRecord>(`/kpi/hpt/${id}`, { method: "PATCH", body: payload });
  },
  delete(id: number) {
    return apiFetch<void>(`/kpi/hpt/${id}`, { method: "DELETE" });
  },
  listDaily(id: number, year: number) {
    return apiFetch<KpiDailyValueList>(`/kpi/hpt/${id}/daily?year=${year}`);
  },
  upsertDaily(id: number, payload: KpiDailyUpsertPayload) {
    return apiFetch<KpiDailyValueList>(`/kpi/hpt/${id}/daily`, { method: "PUT", body: payload });
  },
};

// ------------------------- MU-HPT API (HPT data under MU page) -------------------------

export const muHptKpiApi = {
  list(hptId: number, year: number) {
    const params = new URLSearchParams({ hpt_id: String(hptId), year: String(year), limit: "100" });
    return apiFetch<MuHptKpiList>(`/kpi/mu-hpt?${params.toString()}`);
  },
  create(payload: MuHptKpiCreate) {
    return apiFetch<MuHptKpiRecord>(`/kpi/mu-hpt`, { method: "POST", body: payload });
  },
  update(id: number, payload: MuHptKpiUpdate) {
    return apiFetch<MuHptKpiRecord>(`/kpi/mu-hpt/${id}`, { method: "PATCH", body: payload });
  },
  delete(id: number) {
    return apiFetch<void>(`/kpi/mu-hpt/${id}`, { method: "DELETE" });
  },
  listDaily(id: number, year: number) {
    return apiFetch<KpiDailyValueList>(`/kpi/mu-hpt/${id}/daily?year=${year}`);
  },
  upsertDaily(id: number, payload: KpiDailyUpsertPayload) {
    return apiFetch<KpiDailyValueList>(`/kpi/mu-hpt/${id}/daily`, { method: "PUT", body: payload });
  },
};
