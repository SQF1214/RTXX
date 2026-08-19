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
  structure_assignment: MachineStructure | null;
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

export interface StructureEquipment {
  id?: number;
  name: string;
  display_order: number;
  sensor_count?: number;
}

export interface StructureFunctionLocation {
  id?: number;
  name: string;
  display_order: number;
  equipments: StructureEquipment[];
}

export interface MachineStructureTemplate {
  id: number;
  hpt_id: number;
  name: string;
  description: string | null;
  created_at: string;
  updated_at: string;
  function_locations: StructureFunctionLocation[];
}

export interface MachineStructure {
  id: number;
  machine_id: number;
  source_template_id: number | null;
  source_template_name: string;
  assigned_at: string;
  updated_at: string;
  function_locations: StructureFunctionLocation[];
}

export interface MachineStructurePayload {
  name: string;
  description?: string | null;
  function_locations: StructureFunctionLocation[];
}

export interface EquipmentSensor {
  id: number;
  machine_equipment_id: number;
  sensor_id: string;
  name: string;
  sensor_type_id: number | null;
  sensor_type_name: string | null;
  unit: string | null;
  simulation_min: number;
  simulation_max: number;
  simulation_pattern: "random_walk" | "pure_random";
  decimal_places: number;
  frequency_seconds: number;
  is_live: boolean;
  notes: string | null;
  is_active: boolean;
  created_at: string;
  updated_at: string;
}

export interface EquipmentSensorPayload {
  sensor_id: string;
  name: string;
  sensor_type_id: number;
  unit?: string | null;
  simulation_min: number;
  simulation_max: number;
  simulation_pattern: "random_walk" | "pure_random";
  decimal_places: number;
  frequency_seconds: number;
  notes?: string | null;
  is_active: boolean;
}

export interface EquipmentSensorDataPoint {
  id: number;
  equipment_sensor_id: number;
  timestamp: string;
  value: number;
}

export type AlarmTriggerMode =
  | "consecutive_points"
  | "continuous_duration"
  | "exceedances_in_window";
export type AlarmRecoveryMode =
  | "immediate"
  | "consecutive_points"
  | "continuous_duration";

export interface EquipmentAlarmRulePayload {
  name: string;
  alert_type_id: number | null;
  rule_type: "single" | "difference";
  primary_sensor_id: number;
  secondary_sensor_id: number | null;
  warn_low: number | null;
  warn_high: number | null;
  crit_low: number | null;
  crit_high: number | null;
  trigger_mode: AlarmTriggerMode;
  trigger_count: number | null;
  trigger_duration_seconds: number | null;
  trigger_window_minutes: number | null;
  recovery_mode: AlarmRecoveryMode;
  recovery_count: number | null;
  recovery_duration_seconds: number | null;
  is_enabled: boolean;
}

export interface EquipmentAlarmRule extends EquipmentAlarmRulePayload {
  id: number;
  machine_equipment_id: number;
  alert_type_name: string | null;
  created_at: string;
  updated_at: string;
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

export function fetchStructureTemplates(hptId: number) {
  return apiFetch<MachineStructureTemplate[]>(
    `/machine-structures/hpts/${hptId}/templates`,
  );
}

export function createStructureTemplate(hptId: number, payload: MachineStructurePayload) {
  return apiFetch<MachineStructureTemplate>(
    `/machine-structures/hpts/${hptId}/templates`,
    { method: "POST", body: payload },
  );
}

export function updateStructureTemplate(id: number, payload: MachineStructurePayload) {
  return apiFetch<MachineStructureTemplate>(`/machine-structures/templates/${id}`, {
    method: "PUT",
    body: payload,
  });
}

export function deleteStructureTemplate(id: number) {
  return apiFetch<void>(`/machine-structures/templates/${id}`, { method: "DELETE" });
}

export function fetchMachineStructure(machineId: number) {
  return apiFetch<MachineStructure | null>(`/machine-structures/machines/${machineId}`);
}

export function assignMachineStructure(machineId: number, templateId: number) {
  return apiFetch<MachineStructure>(`/machine-structures/machines/${machineId}/assign`, {
    method: "POST",
    body: { template_id: templateId },
  });
}

export function updateMachineStructure(
  machineId: number,
  functionLocations: StructureFunctionLocation[],
) {
  return apiFetch<MachineStructure>(`/machine-structures/machines/${machineId}`, {
    method: "PUT",
    body: { function_locations: functionLocations },
  });
}

export function deleteMachineStructure(machineId: number) {
  return apiFetch<void>(`/machine-structures/machines/${machineId}`, {
    method: "DELETE",
  });
}

export function fetchEquipmentSensors(equipmentId: number) {
  return apiFetch<EquipmentSensor[]>(
    `/machine-equipments/${equipmentId}/sensors`,
  );
}

export function createEquipmentSensor(
  equipmentId: number,
  payload: EquipmentSensorPayload,
) {
  return apiFetch<EquipmentSensor>(
    `/machine-equipments/${equipmentId}/sensors`,
    { method: "POST", body: payload },
  );
}

export function updateEquipmentSensor(
  equipmentId: number,
  sensorId: number,
  payload: Partial<EquipmentSensorPayload>,
) {
  return apiFetch<EquipmentSensor>(
    `/machine-equipments/${equipmentId}/sensors/${sensorId}`,
    { method: "PATCH", body: payload },
  );
}

export function deleteEquipmentSensor(equipmentId: number, sensorId: number) {
  return apiFetch<void>(
    `/machine-equipments/${equipmentId}/sensors/${sensorId}`,
    { method: "DELETE" },
  );
}

export function fetchEquipmentSensorData(
  equipmentId: number,
  sensorId: number,
  minutes = 5,
) {
  return apiFetch<EquipmentSensorDataPoint[]>(
    `/machine-equipments/${equipmentId}/sensors/${sensorId}/data?limit=10000&minutes=${minutes}`,
  );
}

export function setEquipmentSensorLive(
  equipmentId: number,
  sensorId: number,
  live: boolean,
) {
  return apiFetch<EquipmentSensor>(
    `/machine-equipments/${equipmentId}/sensors/${sensorId}/live/${live ? "start" : "stop"}`,
    { method: "POST" },
  );
}

export function fetchEquipmentAlarmRules(equipmentId: number) {
  return apiFetch<EquipmentAlarmRule[]>(
    `/machine-equipments/${equipmentId}/alarm-rules`,
  );
}

export function createEquipmentAlarmRule(
  equipmentId: number,
  payload: EquipmentAlarmRulePayload,
) {
  return apiFetch<EquipmentAlarmRule>(
    `/machine-equipments/${equipmentId}/alarm-rules`,
    { method: "POST", body: payload },
  );
}

export function updateEquipmentAlarmRule(
  equipmentId: number,
  ruleId: number,
  payload: EquipmentAlarmRulePayload,
) {
  return apiFetch<EquipmentAlarmRule>(
    `/machine-equipments/${equipmentId}/alarm-rules/${ruleId}`,
    { method: "PUT", body: payload },
  );
}

export function deleteEquipmentAlarmRule(equipmentId: number, ruleId: number) {
  return apiFetch<void>(
    `/machine-equipments/${equipmentId}/alarm-rules/${ruleId}`,
    { method: "DELETE" },
  );
}
