import { FormEvent, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Briefcase, ChevronDown, ChevronRight, Pencil, Plus, Shield, Trash2, Users, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";
import { fetchMasterData, PlantItem } from "@/features/master-data/api";
import {
  createJobTitle,
  createRole,
  createUser,
  deleteJobTitle,
  deleteRole,
  deleteUser,
  JobTitleItem,
  listJobTitles,
  listRoles,
  listUsers,
  listUserScopes,
  OrgScopeGrant,
  PERMISSION_ACTIONS,
  PERMISSION_MODULES,
  replaceUserScopes,
  RoleItem,
  updateJobTitle,
  updateRole,
  updateUser,
  UserItem,
} from "@/features/user-roles/api";

type Tab = "users" | "roles" | "job-titles";

const TABS: { key: Tab; label: string; icon: typeof Users }[] = [
  { key: "users", label: "Users", icon: Users },
  { key: "roles", label: "Roles", icon: Shield },
  { key: "job-titles", label: "Job Titles", icon: Briefcase },
];

export function UserRolesPage() {
  const [tab, setTab] = useState<Tab>("users");
  const [error, setError] = useState<string | null>(null);

  return (
    <div className="flex h-full flex-col gap-4 p-6">
      <div>
        <h1 className="text-xl font-semibold text-slate-900">User & Roles</h1>
        <p className="text-sm text-slate-500">Maintain users, roles and job titles.</p>
      </div>

      <div className="flex gap-1 border-b border-slate-200">
        {TABS.map(({ key, label, icon: Icon }) => (
          <button
            key={key}
            type="button"
            onClick={() => {
              setTab(key);
              setError(null);
            }}
            className={cn(
              "flex items-center gap-2 border-b-2 px-4 py-2 text-sm font-medium transition-colors",
              tab === key
                ? "border-[#004ea8] text-[#004ea8]"
                : "border-transparent text-slate-500 hover:text-slate-800"
            )}
          >
            <Icon className="h-4 w-4" />
            {label}
          </button>
        ))}
      </div>

      {error ? (
        <div className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{error}</div>
      ) : null}

      <div className="min-h-0 flex-1 overflow-auto">
        {tab === "users" ? <UsersTab onError={setError} /> : null}
        {tab === "roles" ? <RolesTab onError={setError} /> : null}
        {tab === "job-titles" ? <JobTitlesTab onError={setError} /> : null}
      </div>
    </div>
  );
}

function errMessage(err: unknown) {
  return err instanceof Error ? err.message : "Request failed";
}

// ── Users ─────────────────────────────────────────────────────────────────────

interface UserDraft {
  email: string;
  full_name: string;
  password: string;
  role_id: string;
  job_title_id: string;
  is_active: boolean;
}

const emptyUserDraft: UserDraft = {
  email: "",
  full_name: "",
  password: "",
  role_id: "",
  job_title_id: "",
  is_active: true,
};

// Scope selection model: a user's grants split by granularity.
interface ScopeSelection {
  plants: Set<number>;
  mus: Set<number>;
  hpts: Set<number>;
}

function emptyScopeSelection(): ScopeSelection {
  return { plants: new Set(), mus: new Set(), hpts: new Set() };
}

function cloneSelection(sel: ScopeSelection): ScopeSelection {
  return { plants: new Set(sel.plants), mus: new Set(sel.mus), hpts: new Set(sel.hpts) };
}

function selectionToGrants(sel: ScopeSelection, plants: PlantItem[]): OrgScopeGrant[] {
  const muToPlant = new Map<number, number>();
  const hptToMu = new Map<number, number>();
  const hptToPlant = new Map<number, number>();
  for (const p of plants) {
    for (const mu of p.manufacturing_units) {
      muToPlant.set(mu.id, p.id);
      for (const h of mu.hpts) {
        hptToMu.set(h.id, mu.id);
        hptToPlant.set(h.id, p.id);
      }
    }
  }
  const grants: OrgScopeGrant[] = [];
  for (const plantId of sel.plants) grants.push({ plant_id: plantId, mu_id: null, hpt_id: null });
  for (const muId of sel.mus) {
    const plantId = muToPlant.get(muId);
    if (plantId === undefined || sel.plants.has(plantId)) continue;
    grants.push({ plant_id: plantId, mu_id: muId, hpt_id: null });
  }
  for (const hptId of sel.hpts) {
    const muId = hptToMu.get(hptId);
    const plantId = hptToPlant.get(hptId);
    if (muId === undefined || plantId === undefined) continue;
    if (sel.plants.has(plantId) || sel.mus.has(muId)) continue;
    grants.push({ plant_id: plantId, mu_id: muId, hpt_id: hptId });
  }
  return grants;
}

function UsersTab({ onError }: { onError: (msg: string | null) => void }) {
  const queryClient = useQueryClient();
  const usersQuery = useQuery({ queryKey: ["user-roles", "users"], queryFn: listUsers });
  const rolesQuery = useQuery({ queryKey: ["user-roles", "roles"], queryFn: listRoles });
  const titlesQuery = useQuery({ queryKey: ["user-roles", "job-titles"], queryFn: listJobTitles });
  const masterQuery = useQuery({
    queryKey: ["user-roles", "master-data"],
    queryFn: () => fetchMasterData(""),
  });
  const [editing, setEditing] = useState<UserItem | null>(null);
  const [draft, setDraft] = useState<UserDraft | null>(null);
  const [scope, setScope] = useState<ScopeSelection>(emptyScopeSelection());

  const roles = rolesQuery.data ?? [];
  const titles = titlesQuery.data ?? [];
  const plants = masterQuery.data?.items ?? [];

  function refresh() {
    return queryClient.invalidateQueries({ queryKey: ["user-roles", "users"] });
  }

  const saveMutation = useMutation({
    mutationFn: async () => {
      if (!draft) return;
      const base = {
        email: draft.email.trim(),
        full_name: draft.full_name.trim() || null,
        role_id: draft.role_id ? Number(draft.role_id) : null,
        job_title_id: draft.job_title_id ? Number(draft.job_title_id) : null,
        is_active: draft.is_active,
      };
      let userId: number;
      if (editing) {
        const payload = draft.password.trim() ? { ...base, password: draft.password.trim() } : base;
        const updated = await updateUser(editing.id, payload);
        userId = updated.id;
      } else {
        const created = await createUser({ ...base, password: draft.password.trim() });
        userId = created.id;
      }
      await replaceUserScopes(userId, selectionToGrants(scope, plants));
    },
    onSuccess: async () => {
      onError(null);
      setDraft(null);
      setEditing(null);
      setScope(emptyScopeSelection());
      await refresh();
    },
    onError: (err) => onError(errMessage(err)),
  });

  const removeMutation = useMutation({
    mutationFn: (id: number) => deleteUser(id),
    onSuccess: async () => {
      onError(null);
      await refresh();
    },
    onError: (err) => onError(errMessage(err)),
  });

  function openCreate() {
    setEditing(null);
    setScope(emptyScopeSelection());
    setDraft({ ...emptyUserDraft });
  }

  async function openEdit(item: UserItem) {
    setEditing(item);
    setDraft({
      email: item.email,
      full_name: item.full_name ?? "",
      password: "",
      role_id: item.role_id ? String(item.role_id) : "",
      job_title_id: item.job_title_id ? String(item.job_title_id) : "",
      is_active: item.is_active,
    });
    setScope(emptyScopeSelection());
    try {
      const grants = await listUserScopes(item.id);
      const next = emptyScopeSelection();
      for (const g of grants) {
        if (g.hpt_id != null) next.hpts.add(g.hpt_id);
        else if (g.mu_id != null) next.mus.add(g.mu_id);
        else next.plants.add(g.plant_id);
      }
      setScope(next);
    } catch (err) {
      onError(errMessage(err));
    }
  }

  function submit(e: FormEvent) {
    e.preventDefault();
    saveMutation.mutate();
  }

  return (
    <div className="space-y-3">
      <div className="flex justify-end">
        <Button size="sm" onClick={openCreate}>
          <Plus className="mr-1 h-4 w-4" /> Add User
        </Button>
      </div>
      <DataTable
        columns={["Name", "Email", "Role", "Job Title", "Org Scope", "Status", ""]}
        rows={(usersQuery.data ?? []).map((item) => [
          item.full_name || "-",
          item.email,
          item.role_name || "-",
          item.job_title || "-",
          item.org_scope_count > 0 ? `${item.org_scope_count} grant(s)` : "-",
          <StatusBadge key="s" active={item.is_active} />,
          <RowActions
            key="a"
            onEdit={() => openEdit(item)}
            onDelete={() => {
              if (confirm(`Delete user ${item.full_name || item.email}?`)) removeMutation.mutate(item.id);
            }}
          />,
        ])}
        loading={usersQuery.isLoading}
        empty="No users yet."
      />

      {draft ? (
        <Modal
          title={editing ? "Edit User" : "Add User"}
          onClose={() => setDraft(null)}
          wide
        >
          <form onSubmit={submit} className="space-y-4">
            <div className="grid grid-cols-2 gap-3">
              <Field label="Name">
                <Input
                  value={draft.full_name}
                  onChange={(e) => setDraft({ ...draft, full_name: e.target.value })}
                />
              </Field>
              <Field label="Email">
                <Input
                  type="email"
                  required
                  value={draft.email}
                  onChange={(e) => setDraft({ ...draft, email: e.target.value })}
                />
              </Field>
              <Field label={editing ? "Password (leave blank to keep)" : "Password"}>
                <Input
                  type="password"
                  required={!editing}
                  value={draft.password}
                  onChange={(e) => setDraft({ ...draft, password: e.target.value })}
                />
              </Field>
              <Field label="Role">
                <Select
                  value={draft.role_id}
                  onChange={(v) => setDraft({ ...draft, role_id: v })}
                  options={roles.map((r) => ({ value: String(r.id), label: r.name }))}
                />
              </Field>
              <Field label="Job Title">
                <Select
                  value={draft.job_title_id}
                  onChange={(v) => setDraft({ ...draft, job_title_id: v })}
                  options={titles.map((t) => ({ value: String(t.id), label: t.title }))}
                />
              </Field>
              <label className="flex items-end gap-2 pb-2 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={draft.is_active}
                  onChange={(e) => setDraft({ ...draft, is_active: e.target.checked })}
                />
                Active
              </label>
            </div>

            <div>
              <Label className="mb-1 block">Organization Scope</Label>
              <p className="mb-2 text-xs text-slate-500">
                Grant access by checking a Plant (whole plant), an MU (whole unit), or individual HPTs.
                Multiple plants are allowed for cross-plant users.
              </p>
              <ScopeTree plants={plants} loading={masterQuery.isLoading} scope={scope} onChange={setScope} />
            </div>

            <ModalActions onCancel={() => setDraft(null)} submitting={saveMutation.isPending} />
          </form>
        </Modal>
      ) : null}
    </div>
  );
}

// ── Roles ─────────────────────────────────────────────────────────────────────

interface RoleDraft {
  name: string;
  permissions: Record<string, string[]>;
}

function RolesTab({ onError }: { onError: (msg: string | null) => void }) {
  const queryClient = useQueryClient();
  const rolesQuery = useQuery({ queryKey: ["user-roles", "roles"], queryFn: listRoles });
  const [editing, setEditing] = useState<RoleItem | null>(null);
  const [draft, setDraft] = useState<RoleDraft | null>(null);

  function refresh() {
    return queryClient.invalidateQueries({ queryKey: ["user-roles", "roles"] });
  }

  const saveMutation = useMutation({
    mutationFn: async () => {
      if (!draft) return;
      const payload = { name: draft.name.trim(), permissions: draft.permissions };
      if (editing) await updateRole(editing.id, payload);
      else await createRole(payload);
    },
    onSuccess: async () => {
      onError(null);
      setDraft(null);
      setEditing(null);
      await refresh();
    },
    onError: (err) => onError(errMessage(err)),
  });

  const removeMutation = useMutation({
    mutationFn: (id: number) => deleteRole(id),
    onSuccess: async () => {
      onError(null);
      await refresh();
    },
    onError: (err) => onError(errMessage(err)),
  });

  function openCreate() {
    setEditing(null);
    setDraft({ name: "", permissions: {} });
  }

  function openEdit(item: RoleItem) {
    setEditing(item);
    const perms = (item.permissions || {}) as Record<string, string[]>;
    const normalized: Record<string, string[]> = {};
    for (const mod of PERMISSION_MODULES) {
      normalized[mod.key] = Array.isArray(perms[mod.key]) ? perms[mod.key] : [];
    }
    setDraft({ name: item.name, permissions: normalized });
  }

  function toggle(moduleKey: string, action: string, checked: boolean) {
    if (!draft) return;
    const current = new Set(draft.permissions[moduleKey] ?? []);
    if (checked) current.add(action);
    else current.delete(action);
    setDraft({ ...draft, permissions: { ...draft.permissions, [moduleKey]: Array.from(current) } });
  }

  function submit(e: FormEvent) {
    e.preventDefault();
    saveMutation.mutate();
  }

  return (
    <div className="space-y-3">
      <div className="flex justify-end">
        <Button size="sm" onClick={openCreate}>
          <Plus className="mr-1 h-4 w-4" /> Add Role
        </Button>
      </div>
      <DataTable
        columns={["Role", "Permission Summary", ""]}
        rows={(rolesQuery.data ?? []).map((item) => [
          item.name,
          <PermissionSummary key="p" permissions={item.permissions as Record<string, string[]>} />,
          <RowActions
            key="a"
            onEdit={() => openEdit(item)}
            onDelete={() => {
              if (confirm(`Delete role ${item.name}?`)) removeMutation.mutate(item.id);
            }}
          />,
        ])}
        loading={rolesQuery.isLoading}
        empty="No roles yet."
      />

      {draft ? (
        <Modal title={editing ? "Edit Role" : "Add Role"} onClose={() => setDraft(null)} wide>
          <form onSubmit={submit} className="space-y-4">
            <Field label="Role Name">
              <Input
                required
                value={draft.name}
                onChange={(e) => setDraft({ ...draft, name: e.target.value })}
              />
            </Field>
            <div>
              <Label className="mb-2 block">Permissions</Label>
              <div className="overflow-hidden rounded-md border border-slate-200">
                <table className="w-full text-sm">
                  <thead className="bg-slate-50 text-slate-500">
                    <tr>
                      <th className="px-3 py-2 text-left font-medium">Module</th>
                      {PERMISSION_ACTIONS.map((a) => (
                        <th key={a.key} className="px-3 py-2 text-center font-medium">
                          {a.label}
                        </th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {PERMISSION_MODULES.map((mod) => (
                      <tr key={mod.key} className="border-t border-slate-100">
                        <td className="px-3 py-2 text-slate-700">{mod.label}</td>
                        {PERMISSION_ACTIONS.map((a) => (
                          <td key={a.key} className="px-3 py-2 text-center">
                            <input
                              type="checkbox"
                              checked={(draft.permissions[mod.key] ?? []).includes(a.key)}
                              onChange={(e) => toggle(mod.key, a.key, e.target.checked)}
                            />
                          </td>
                        ))}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
            <ModalActions onCancel={() => setDraft(null)} submitting={saveMutation.isPending} />
          </form>
        </Modal>
      ) : null}
    </div>
  );
}

// ── Job Titles ────────────────────────────────────────────────────────────────

function JobTitlesTab({ onError }: { onError: (msg: string | null) => void }) {
  const queryClient = useQueryClient();
  const titlesQuery = useQuery({ queryKey: ["user-roles", "job-titles"], queryFn: listJobTitles });
  const [editing, setEditing] = useState<JobTitleItem | null>(null);
  const [draftTitle, setDraftTitle] = useState<string | null>(null);

  function refresh() {
    return queryClient.invalidateQueries({ queryKey: ["user-roles", "job-titles"] });
  }

  const saveMutation = useMutation({
    mutationFn: async () => {
      const title = (draftTitle ?? "").trim();
      if (editing) await updateJobTitle(editing.id, title);
      else await createJobTitle(title);
    },
    onSuccess: async () => {
      onError(null);
      setDraftTitle(null);
      setEditing(null);
      await refresh();
    },
    onError: (err) => onError(errMessage(err)),
  });

  const removeMutation = useMutation({
    mutationFn: (id: number) => deleteJobTitle(id),
    onSuccess: async () => {
      onError(null);
      await refresh();
    },
    onError: (err) => onError(errMessage(err)),
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    saveMutation.mutate();
  }

  return (
    <div className="space-y-3">
      <div className="flex justify-end">
        <Button
          size="sm"
          onClick={() => {
            setEditing(null);
            setDraftTitle("");
          }}
        >
          <Plus className="mr-1 h-4 w-4" /> Add Job Title
        </Button>
      </div>
      <DataTable
        columns={["Job Title", ""]}
        rows={(titlesQuery.data ?? []).map((item) => [
          item.title,
          <RowActions
            key="a"
            onEdit={() => {
              setEditing(item);
              setDraftTitle(item.title);
            }}
            onDelete={() => {
              if (confirm(`Delete job title ${item.title}?`)) removeMutation.mutate(item.id);
            }}
          />,
        ])}
        loading={titlesQuery.isLoading}
        empty="No job titles yet."
      />

      {draftTitle !== null ? (
        <Modal title={editing ? "Edit Job Title" : "Add Job Title"} onClose={() => setDraftTitle(null)}>
          <form onSubmit={submit} className="space-y-3">
            <Field label="Job Title">
              <Input required value={draftTitle} onChange={(e) => setDraftTitle(e.target.value)} />
            </Field>
            <ModalActions onCancel={() => setDraftTitle(null)} submitting={saveMutation.isPending} />
          </form>
        </Modal>
      ) : null}
    </div>
  );
}

// ── Shared UI ─────────────────────────────────────────────────────────────────

function ScopeTree({
  plants,
  loading,
  scope,
  onChange,
}: {
  plants: PlantItem[];
  loading: boolean;
  scope: ScopeSelection;
  onChange: (sel: ScopeSelection) => void;
}) {
  const [expanded, setExpanded] = useState<{ plants: Set<number>; mus: Set<number> }>({
    plants: new Set(),
    mus: new Set(),
  });

  function toggleExpand(kind: "plants" | "mus", id: number) {
    const next = { plants: new Set(expanded.plants), mus: new Set(expanded.mus) };
    if (next[kind].has(id)) next[kind].delete(id);
    else next[kind].add(id);
    setExpanded(next);
  }

  function togglePlant(plant: PlantItem) {
    const next = cloneSelection(scope);
    if (next.plants.has(plant.id)) {
      next.plants.delete(plant.id);
    } else {
      next.plants.add(plant.id);
      // whole-plant grant supersedes finer grants
      for (const mu of plant.manufacturing_units) {
        next.mus.delete(mu.id);
        for (const h of mu.hpts) next.hpts.delete(h.id);
      }
    }
    onChange(next);
  }

  function toggleMu(mu: PlantItem["manufacturing_units"][number]) {
    const next = cloneSelection(scope);
    if (next.mus.has(mu.id)) {
      next.mus.delete(mu.id);
    } else {
      next.mus.add(mu.id);
      for (const h of mu.hpts) next.hpts.delete(h.id);
    }
    onChange(next);
  }

  function toggleHpt(hptId: number) {
    const next = cloneSelection(scope);
    if (next.hpts.has(hptId)) next.hpts.delete(hptId);
    else next.hpts.add(hptId);
    onChange(next);
  }

  if (loading) {
    return <div className="rounded-md border border-slate-200 p-4 text-sm text-slate-400">Loading…</div>;
  }
  if (plants.length === 0) {
    return (
      <div className="rounded-md border border-slate-200 p-4 text-sm text-slate-400">
        No plants configured in Master Data yet.
      </div>
    );
  }

  return (
    <div className="max-h-72 space-y-1 overflow-y-auto rounded-md border border-slate-200 p-2">
      {plants.map((plant) => {
        const plantChecked = scope.plants.has(plant.id);
        const plantOpen = expanded.plants.has(plant.id);
        return (
          <div key={plant.id}>
            <div className="flex items-center gap-1.5 rounded px-1 py-1 hover:bg-slate-50">
              <button
                type="button"
                className="text-slate-400"
                onClick={() => toggleExpand("plants", plant.id)}
                aria-label={plantOpen ? "Collapse" : "Expand"}
              >
                {plant.manufacturing_units.length > 0 ? (
                  plantOpen ? <ChevronDown className="h-4 w-4" /> : <ChevronRight className="h-4 w-4" />
                ) : (
                  <span className="inline-block h-4 w-4" />
                )}
              </button>
              <label className="flex cursor-pointer items-center gap-2 text-sm font-medium text-slate-800">
                <input type="checkbox" checked={plantChecked} onChange={() => togglePlant(plant)} />
                {plant.name}
              </label>
            </div>
            {plantOpen
              ? plant.manufacturing_units.map((mu) => {
                  const muChecked = plantChecked || scope.mus.has(mu.id);
                  const muOpen = expanded.mus.has(mu.id);
                  return (
                    <div key={mu.id} className="ml-6">
                      <div className="flex items-center gap-1.5 rounded px-1 py-1 hover:bg-slate-50">
                        <button
                          type="button"
                          className="text-slate-400"
                          onClick={() => toggleExpand("mus", mu.id)}
                          aria-label={muOpen ? "Collapse" : "Expand"}
                        >
                          {mu.hpts.length > 0 ? (
                            muOpen ? <ChevronDown className="h-4 w-4" /> : <ChevronRight className="h-4 w-4" />
                          ) : (
                            <span className="inline-block h-4 w-4" />
                          )}
                        </button>
                        <label className="flex cursor-pointer items-center gap-2 text-sm text-slate-700">
                          <input
                            type="checkbox"
                            checked={muChecked}
                            disabled={plantChecked}
                            onChange={() => toggleMu(mu)}
                          />
                          {mu.name}
                        </label>
                      </div>
                      {muOpen
                        ? mu.hpts.map((hpt) => {
                            const hptChecked = plantChecked || scope.mus.has(mu.id) || scope.hpts.has(hpt.id);
                            return (
                              <div key={hpt.id} className="ml-12 px-1 py-1">
                                <label className="flex cursor-pointer items-center gap-2 text-sm text-slate-600">
                                  <input
                                    type="checkbox"
                                    checked={hptChecked}
                                    disabled={plantChecked || scope.mus.has(mu.id)}
                                    onChange={() => toggleHpt(hpt.id)}
                                  />
                                  {hpt.name}
                                </label>
                              </div>
                            );
                          })
                        : null}
                    </div>
                  );
                })
              : null}
          </div>
        );
      })}
    </div>
  );
}

function DataTable({
  columns,
  rows,
  loading,
  empty,
}: {
  columns: string[];
  rows: React.ReactNode[][];
  loading: boolean;
  empty: string;
}) {
  return (
    <div className="overflow-hidden rounded-lg border border-slate-200 bg-white">
      <table className="w-full text-sm">
        <thead className="bg-slate-50 text-slate-500">
          <tr>
            {columns.map((c, i) => (
              <th key={i} className="px-4 py-2.5 text-left font-medium">
                {c}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {loading ? (
            <tr>
              <td colSpan={columns.length} className="px-4 py-6 text-center text-slate-400">
                Loading…
              </td>
            </tr>
          ) : rows.length === 0 ? (
            <tr>
              <td colSpan={columns.length} className="px-4 py-6 text-center text-slate-400">
                {empty}
              </td>
            </tr>
          ) : (
            rows.map((row, ri) => (
              <tr key={ri} className="border-t border-slate-100 hover:bg-slate-50/60">
                {row.map((cell, ci) => (
                  <td key={ci} className="px-4 py-2.5 text-slate-700">
                    {cell}
                  </td>
                ))}
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}

function StatusBadge({ active }: { active: boolean }) {
  return (
    <span
      className={cn(
        "inline-flex rounded-full px-2 py-0.5 text-xs font-medium",
        active ? "bg-green-100 text-green-700" : "bg-slate-100 text-slate-500"
      )}
    >
      {active ? "Active" : "Disabled"}
    </span>
  );
}

function RowActions({ onEdit, onDelete }: { onEdit: () => void; onDelete: () => void }) {
  return (
    <div className="flex justify-end gap-1">
      <Button variant="ghost" size="icon" className="h-8 w-8" onClick={onEdit} aria-label="Edit">
        <Pencil className="h-4 w-4" />
      </Button>
      <Button
        variant="ghost"
        size="icon"
        className="h-8 w-8 text-red-600 hover:text-red-700"
        onClick={onDelete}
        aria-label="Delete"
      >
        <Trash2 className="h-4 w-4" />
      </Button>
    </div>
  );
}

function PermissionSummary({ permissions }: { permissions: Record<string, string[]> }) {
  const summary = useMemo(() => {
    const parts: string[] = [];
    for (const mod of PERMISSION_MODULES) {
      const actions = permissions?.[mod.key];
      if (Array.isArray(actions) && actions.length) parts.push(`${mod.label}(${actions.length})`);
    }
    return parts;
  }, [permissions]);
  if (!summary.length) return <span className="text-slate-400">—</span>;
  return <span className="text-slate-500">{summary.join(", ")}</span>;
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="space-y-1">
      <Label>{label}</Label>
      {children}
    </div>
  );
}

function Select({
  value,
  onChange,
  options,
}: {
  value: string;
  onChange: (v: string) => void;
  options: { value: string; label: string }[];
}) {
  return (
    <select
      value={value}
      onChange={(e) => onChange(e.target.value)}
      className="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
    >
      <option value="">—</option>
      {options.map((o) => (
        <option key={o.value} value={o.value}>
          {o.label}
        </option>
      ))}
    </select>
  );
}

function Modal({
  title,
  children,
  onClose,
  wide,
}: {
  title: string;
  children: React.ReactNode;
  onClose: () => void;
  wide?: boolean;
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div
        className={cn("w-full rounded-lg bg-white p-5 shadow-xl max-h-[85vh] overflow-y-auto", wide ? "max-w-2xl" : "max-w-md")}
      >
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-base font-semibold text-slate-900">{title}</h2>
          <button
            type="button"
            onClick={onClose}
            className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

function ModalActions({ onCancel, submitting }: { onCancel: () => void; submitting: boolean }) {
  return (
    <div className="flex justify-end gap-2 pt-2">
      <Button type="button" variant="outline" size="sm" onClick={onCancel}>
        Cancel
      </Button>
      <Button type="submit" size="sm" disabled={submitting}>
        {submitting ? "Saving…" : "Save"}
      </Button>
    </div>
  );
}
