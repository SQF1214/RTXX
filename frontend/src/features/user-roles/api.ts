import { apiFetch } from "@/lib/api";

// ── Users ─────────────────────────────────────────────────────────────────────

export interface UserItem {
  id: number;
  email: string;
  full_name: string | null;
  role: string;
  role_id: number | null;
  role_name: string | null;
  job_title_id: number | null;
  job_title: string | null;
  is_active: boolean;
  org_scope_count: number;
}

export interface UserCreatePayload {
  email: string;
  full_name?: string | null;
  password: string;
  role_id?: number | null;
  job_title_id?: number | null;
  is_active?: boolean;
}

export interface UserUpdatePayload {
  email?: string;
  full_name?: string | null;
  password?: string;
  role_id?: number | null;
  job_title_id?: number | null;
  is_active?: boolean;
}

export function listUsers() {
  return apiFetch<UserItem[]>("/users");
}

export function createUser(payload: UserCreatePayload) {
  return apiFetch<UserItem>("/users", { method: "POST", body: payload });
}

export function updateUser(id: number, payload: UserUpdatePayload) {
  return apiFetch<UserItem>(`/users/${id}`, { method: "PATCH", body: payload });
}

export function deleteUser(id: number) {
  return apiFetch<void>(`/users/${id}`, { method: "DELETE" });
}

// ── User org scopes ───────────────────────────────────────────────────────────

export interface OrgScopeGrant {
  plant_id: number;
  mu_id: number | null;
  hpt_id: number | null;
}

export interface OrgScopeItem extends OrgScopeGrant {
  id: number;
}

export function listUserScopes(userId: number) {
  return apiFetch<OrgScopeItem[]>(`/users/${userId}/scopes`);
}

export function replaceUserScopes(userId: number, scopes: OrgScopeGrant[]) {
  return apiFetch<OrgScopeItem[]>(`/users/${userId}/scopes`, { method: "PUT", body: { scopes } });
}

// ── Roles ─────────────────────────────────────────────────────────────────────

export interface RoleItem {
  id: number;
  name: string;
  permissions: Record<string, unknown>;
  created_at: string;
  updated_at: string;
}

export interface RoleCreatePayload {
  name: string;
  permissions?: Record<string, unknown>;
}

export interface RoleUpdatePayload {
  name?: string;
  permissions?: Record<string, unknown>;
}

export function listRoles() {
  return apiFetch<RoleItem[]>("/roles");
}

export function createRole(payload: RoleCreatePayload) {
  return apiFetch<RoleItem>("/roles", { method: "POST", body: payload });
}

export function updateRole(id: number, payload: RoleUpdatePayload) {
  return apiFetch<RoleItem>(`/roles/${id}`, { method: "PATCH", body: payload });
}

export function deleteRole(id: number) {
  return apiFetch<void>(`/roles/${id}`, { method: "DELETE" });
}

// ── Job Titles ────────────────────────────────────────────────────────────────

export interface JobTitleItem {
  id: number;
  title: string;
  created_at: string;
  updated_at: string;
}

export function listJobTitles() {
  return apiFetch<JobTitleItem[]>("/job-titles");
}

export function createJobTitle(title: string) {
  return apiFetch<JobTitleItem>("/job-titles", { method: "POST", body: { title } });
}

export function updateJobTitle(id: number, title: string) {
  return apiFetch<JobTitleItem>(`/job-titles/${id}`, { method: "PATCH", body: { title } });
}

export function deleteJobTitle(id: number) {
  return apiFetch<void>(`/job-titles/${id}`, { method: "DELETE" });
}

// ── Permission module catalog (config only; enforcement added later) ──────────

export const PERMISSION_MODULES: { key: string; label: string }[] = [
  { key: "dashboard", label: "Dashboard" },
  { key: "plant-twin", label: "Plant Machine Status Overview" },
  { key: "master-data", label: "Master Data" },
  { key: "kpi-record", label: "KPI Record" },
  { key: "simulator", label: "Data Connection" },
  { key: "close-loop", label: "Close Loop" },
  { key: "user-roles", label: "User & Roles" },
];

export const PERMISSION_ACTIONS: { key: string; label: string }[] = [
  { key: "read", label: "Read" },
  { key: "create", label: "Create" },
  { key: "update", label: "Update" },
  { key: "delete", label: "Delete" },
];
