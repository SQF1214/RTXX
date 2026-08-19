import { apiFetch } from "@/lib/api";

export type TeamCode = "A" | "B" | "C" | "D";
export type ShiftNumber = 1 | 2 | 3;
export type AssignmentStatus = "working" | "holiday" | "stop" | "pm";
export type AssignmentInputStatus = AssignmentStatus | "unassigned";

export interface ShiftWorker {
  id: number;
  worker_code: string;
  name: string;
  created_at: string;
  updated_at: string;
}

export interface MachineTeam {
  id: number;
  code: TeamCode;
  workers: ShiftWorker[];
}

export interface ShiftAssignment {
  id: number;
  assignment_date: string;
  shift: ShiftNumber;
  status: AssignmentStatus;
  team_code: TeamCode | null;
  updated_at: string;
}

export interface MachineArrangement {
  machine_id: number;
  machine_label: string;
  year: number;
  month: number;
  teams: MachineTeam[];
  assignments: ShiftAssignment[];
}

export interface CurrentMachineTeam {
  machine_id: number;
  current_team_code: TeamCode | null;
  selected_member_ids: number[];
  teams: Array<{
    code: TeamCode;
    members: Array<{ id: number; worker_code: string; name: string }>;
  }>;
  updated_at: string | null;
}

export interface WorkerPayload {
  team_code: TeamCode;
  worker_code: string;
  name: string;
}

export interface AssignmentPayload {
  assignment_date: string;
  shift: ShiftNumber;
  status: AssignmentInputStatus;
  team_code: TeamCode | null;
}

export function fetchMachineArrangement(
  machineId: number,
  year: number,
  month: number,
) {
  return apiFetch<MachineArrangement>(
    `/team-shift-arrangement/machines/${machineId}?year=${year}&month=${month}`,
  );
}

export function createShiftWorker(
  machineId: number,
  payload: WorkerPayload,
) {
  return apiFetch<ShiftWorker>(
    `/team-shift-arrangement/machines/${machineId}/workers`,
    { method: "POST", body: payload },
  );
}

export function deleteShiftWorker(machineId: number, workerId: number) {
  return apiFetch<void>(
    `/team-shift-arrangement/machines/${machineId}/workers/${workerId}`,
    { method: "DELETE" },
  );
}

export function updateShiftAssignments(
  machineId: number,
  items: AssignmentPayload[],
) {
  return apiFetch<ShiftAssignment[]>(
    `/team-shift-arrangement/machines/${machineId}/assignments`,
    { method: "PUT", body: { items } },
  );
}

export function fetchCurrentMachineTeam(machineId: number) {
  return apiFetch<CurrentMachineTeam>(
    `/team-shift-arrangement/machines/${machineId}/current-team`,
  );
}

export function updateCurrentMachineTeam(
  machineId: number,
  teamCode: TeamCode,
  memberIds: number[],
) {
  return apiFetch<CurrentMachineTeam>(
    `/team-shift-arrangement/machines/${machineId}/current-team`,
    { method: "PUT", body: { team_code: teamCode, member_ids: memberIds } },
  );
}
