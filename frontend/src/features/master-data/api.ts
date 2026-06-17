import { apiFetch } from "@/lib/api";

export interface MachineItem {
  id: number;
  hpt_id: number;
  machine_id: string;
  name: string | null;
  serial_number: string | null;
  machine_type: string | null;
  display_order: number;
  is_active: boolean;
  updated_at: string;
}

export interface HptItem {
  id: number;
  manufacturing_unit_id: number;
  code: string;
  name: string;
  display_order: number;
  is_active: boolean;
  updated_at: string;
  machines: MachineItem[];
}

export interface ManufacturingUnitItem {
  id: number;
  plant_id: number;
  code: string;
  name: string;
  display_order: number;
  is_active: boolean;
  updated_at: string;
  hpts: HptItem[];
}

export interface PlantItem {
  id: number;
  code: string;
  name: string;
  is_active: boolean;
  updated_at: string;
  manufacturing_units: ManufacturingUnitItem[];
}

export interface MasterDataSummary {
  plants: number;
  manufacturing_units: number;
  hpts: number;
  machines: number;
}

export interface MasterDataHierarchy {
  items: PlantItem[];
  total: number;
  limit: number;
  offset: number;
  summary: MasterDataSummary;
}

export interface NamedMasterDataPayload {
  code: string;
  name: string;
  display_order?: number;
}

export interface NamedMasterDataUpdatePayload {
  code?: string;
  name?: string;
  display_order?: number;
  is_active?: boolean;
}

export interface MachinePayload {
  machine_id: string;
  name?: string | null;
  serial_number?: string | null;
  machine_type?: string | null;
  display_order?: number;
}

export interface MachineUpdatePayload {
  machine_id?: string;
  name?: string | null;
  serial_number?: string | null;
  machine_type?: string | null;
  display_order?: number;
  is_active?: boolean;
}

export function fetchMasterData(search: string) {
  const params = new URLSearchParams({ limit: "100" });
  if (search.trim()) params.set("search", search.trim());
  return apiFetch<MasterDataHierarchy>(`/master-data/plants?${params.toString()}`);
}

export function createPlant(payload: NamedMasterDataPayload) {
  return apiFetch<PlantItem>("/master-data/plants", { method: "POST", body: payload });
}

export function updatePlant(id: number, payload: NamedMasterDataUpdatePayload) {
  return apiFetch<PlantItem>(`/master-data/plants/${id}`, { method: "PATCH", body: payload });
}

export function deletePlant(id: number) {
  return apiFetch<void>(`/master-data/plants/${id}`, { method: "DELETE" });
}

export function createManufacturingUnit(plantId: number, payload: NamedMasterDataPayload) {
  return apiFetch<ManufacturingUnitItem>(`/master-data/plants/${plantId}/manufacturing-units`, { method: "POST", body: payload });
}

export function updateManufacturingUnit(id: number, payload: NamedMasterDataUpdatePayload) {
  return apiFetch<ManufacturingUnitItem>(`/master-data/manufacturing-units/${id}`, { method: "PATCH", body: payload });
}

export function deleteManufacturingUnit(id: number) {
  return apiFetch<void>(`/master-data/manufacturing-units/${id}`, { method: "DELETE" });
}

export function createHpt(manufacturingUnitId: number, payload: NamedMasterDataPayload) {
  return apiFetch<HptItem>(`/master-data/manufacturing-units/${manufacturingUnitId}/hpts`, { method: "POST", body: payload });
}

export function updateHpt(id: number, payload: NamedMasterDataUpdatePayload) {
  return apiFetch<HptItem>(`/master-data/hpts/${id}`, { method: "PATCH", body: payload });
}

export function deleteHpt(id: number) {
  return apiFetch<void>(`/master-data/hpts/${id}`, { method: "DELETE" });
}

export function createMachine(hptId: number, payload: MachinePayload) {
  return apiFetch<MachineItem>(`/master-data/hpts/${hptId}/machines`, { method: "POST", body: payload });
}

export function updateMachine(id: number, payload: MachineUpdatePayload) {
  return apiFetch<MachineItem>(`/master-data/machines/${id}`, { method: "PATCH", body: payload });
}

export function deleteMachine(id: number) {
  return apiFetch<void>(`/master-data/machines/${id}`, { method: "DELETE" });
}
