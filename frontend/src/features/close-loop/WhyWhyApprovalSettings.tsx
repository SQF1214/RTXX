import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Loader2, Pencil, Plus, Trash2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field } from "@/features/close-loop/AlarmShared";
import { listJobTitles } from "@/features/user-roles/api";
import {
  CmLevel,
  ScopeLevel,
  YyLevel,
  createCmLevel,
  createYyLevel,
  deleteCmLevel,
  deleteYyLevel,
  getApprovalFlow,
  listCmLevels,
  listYyLevels,
  updateApprovalFlow,
  updateCmLevel,
  updateYyLevel,
} from "@/features/close-loop/whyWhyReportApi";

const SCOPE_OPTIONS: { value: ScopeLevel; label: string }[] = [
  { value: "plant", label: "Plant" },
  { value: "mu", label: "MU" },
  { value: "hpt", label: "HPT" },
];

/** Modal to maintain YY levels + approval flows and countermeasure levels. */
export function WhyWhyApprovalSettings({ onClose }: { onClose: () => void }) {
  const [tab, setTab] = useState<"flows" | "cm">("flows");
  const [activeLevelId, setActiveLevelId] = useState<number | null>(null);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
      <div
        className="flex h-[80vh] w-full max-w-4xl flex-col overflow-hidden rounded-lg border bg-background shadow-xl"
      >
        <div className="flex items-center justify-between border-b px-5 py-3">
          <div className="flex items-center gap-1">
            <TabButton active={tab === "flows"} onClick={() => setTab("flows")}>
              YY levels & flows
            </TabButton>
            <TabButton active={tab === "cm"} onClick={() => setTab("cm")}>
              Countermeasure levels
            </TabButton>
          </div>
          <button type="button" onClick={onClose} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
            <X className="h-4 w-4" />
          </button>
        </div>
        {tab === "flows" ? (
          <div className="flex min-h-0 flex-1">
            <div className="w-64 shrink-0 border-r">
              <YyLevelList activeLevelId={activeLevelId} onSelect={setActiveLevelId} />
            </div>
            <div className="min-w-0 flex-1 overflow-y-auto p-5">
              {activeLevelId != null ? (
                <ApprovalFlowEditor yyLevelId={activeLevelId} />
              ) : (
                <div className="grid h-full place-items-center text-center text-sm text-muted-foreground">
                  Select a YY level to configure its approval flow.
                </div>
              )}
            </div>
          </div>
        ) : (
          <div className="min-h-0 flex-1 overflow-y-auto p-5">
            <CmLevelsTab />
          </div>
        )}
      </div>
    </div>
  );
}

function TabButton({ active, onClick, children }: { active: boolean; onClick: () => void; children: React.ReactNode }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={
        "rounded-md px-3 py-1.5 text-sm font-medium " +
        (active ? "bg-[#e0f2fe] text-[#004ea8]" : "text-slate-600 hover:bg-slate-100")
      }
    >
      {children}
    </button>
  );
}

function CmLevelsTab() {
  const qc = useQueryClient();
  const { data: levels } = useQuery({ queryKey: ["whywhy-cm-levels-all"], queryFn: () => listCmLevels(true) });
  const [levelNo, setLevelNo] = useState("1");
  const [desc, setDesc] = useState("");
  const [editing, setEditing] = useState<CmLevel | null>(null);

  const invalidate = () => {
    qc.invalidateQueries({ queryKey: ["whywhy-cm-levels-all"] });
    qc.invalidateQueries({ queryKey: ["whywhy-cm-levels"] });
  };
  const createMut = useMutation({
    mutationFn: () => createCmLevel({ level_no: Number(levelNo) || 0, description: desc.trim() }),
    onSuccess: () => {
      setDesc("");
      invalidate();
    },
  });
  const updateMut = useMutation({
    mutationFn: (l: CmLevel) => updateCmLevel(l.id, { level_no: l.level_no, description: l.description, is_active: l.is_active }),
    onSuccess: () => {
      setEditing(null);
      invalidate();
    },
  });
  const deleteMut = useMutation({ mutationFn: (id: number) => deleteCmLevel(id), onSuccess: invalidate });

  return (
    <div className="space-y-4">
      <form
        className="flex items-end gap-2"
        onSubmit={(e) => {
          e.preventDefault();
          if (desc.trim() && !createMut.isPending) createMut.mutate();
        }}
      >
        <label className="block">
          <span className="text-xs font-medium text-slate-600">Level #</span>
          <Input value={levelNo} onChange={(e) => setLevelNo(e.target.value)} type="number" min={0} className="mt-1 h-8 w-20" />
        </label>
        <label className="block flex-1">
          <span className="text-xs font-medium text-slate-600">Description</span>
          <Input value={desc} onChange={(e) => setDesc(e.target.value)} className="mt-1 h-8" placeholder="e.g. Immediate containment" />
        </label>
        <Button type="submit" size="sm" disabled={!desc.trim() || createMut.isPending}>
          <Plus className="mr-1 h-4 w-4" /> Add
        </Button>
      </form>
      {createMut.isError ? <p className="text-xs text-destructive">{(createMut.error as Error).message}</p> : null}

      <div className="overflow-hidden rounded-md border">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-3 py-2 font-medium">Level</th>
              <th className="px-3 py-2 font-medium">Description</th>
              <th className="px-3 py-2 font-medium">Active</th>
              <th className="px-3 py-2" />
            </tr>
          </thead>
          <tbody className="divide-y">
            {(levels ?? []).map((l) =>
              editing?.id === l.id ? (
                <tr key={l.id}>
                  <td className="px-3 py-2">
                    <Input
                      type="number"
                      value={String(editing.level_no)}
                      onChange={(e) => setEditing({ ...editing, level_no: Number(e.target.value) || 0 })}
                      className="h-8 w-16"
                    />
                  </td>
                  <td className="px-3 py-2">
                    <Input value={editing.description} onChange={(e) => setEditing({ ...editing, description: e.target.value })} className="h-8" />
                  </td>
                  <td className="px-3 py-2">
                    <input type="checkbox" checked={editing.is_active} onChange={(e) => setEditing({ ...editing, is_active: e.target.checked })} />
                  </td>
                  <td className="px-3 py-2 text-right">
                    <Button size="sm" onClick={() => updateMut.mutate(editing)} disabled={updateMut.isPending}>
                      Save
                    </Button>
                    <Button size="sm" variant="outline" className="ml-1" onClick={() => setEditing(null)}>
                      ✕
                    </Button>
                  </td>
                </tr>
              ) : (
                <tr key={l.id}>
                  <td className="px-3 py-2 font-medium">L{l.level_no}</td>
                  <td className="px-3 py-2">
                    {l.description}
                    {!l.is_active ? <span className="ml-1 text-xs text-slate-400">(inactive)</span> : null}
                  </td>
                  <td className="px-3 py-2">{l.is_active ? "Yes" : "No"}</td>
                  <td className="px-3 py-2 text-right">
                    <button type="button" className="rounded p-1 text-slate-400 hover:text-slate-700" onClick={() => setEditing(l)}>
                      <Pencil className="h-3.5 w-3.5" />
                    </button>
                    <button
                      type="button"
                      className="rounded p-1 text-slate-400 hover:text-red-600"
                      onClick={() => {
                        if (window.confirm(`Delete level "L${l.level_no} ${l.description}"?`)) deleteMut.mutate(l.id);
                      }}
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </td>
                </tr>
              ),
            )}
            {(levels ?? []).length === 0 ? (
              <tr>
                <td colSpan={4} className="px-3 py-6 text-center text-sm text-muted-foreground">
                  No countermeasure levels yet.
                </td>
              </tr>
            ) : null}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function YyLevelList({
  activeLevelId,
  onSelect,
}: {
  activeLevelId: number | null;
  onSelect: (id: number) => void;
}) {
  const qc = useQueryClient();
  const { data: levels } = useQuery({ queryKey: ["whywhy-yy-levels-all"], queryFn: () => listYyLevels(true) });
  const [newName, setNewName] = useState("");
  const [editing, setEditing] = useState<YyLevel | null>(null);

  const invalidate = () => {
    qc.invalidateQueries({ queryKey: ["whywhy-yy-levels-all"] });
    qc.invalidateQueries({ queryKey: ["whywhy-yy-levels"] });
    qc.invalidateQueries({ queryKey: ["whywhy-approval-flows"] });
  };

  const createMut = useMutation({
    mutationFn: () => createYyLevel({ name: newName.trim() }),
    onSuccess: () => {
      setNewName("");
      invalidate();
    },
  });
  const updateMut = useMutation({
    mutationFn: (l: YyLevel) => updateYyLevel(l.id, { name: l.name, is_active: l.is_active }),
    onSuccess: () => {
      setEditing(null);
      invalidate();
    },
  });
  const deleteMut = useMutation({
    mutationFn: (id: number) => deleteYyLevel(id),
    onSuccess: invalidate,
  });

  return (
    <div className="flex h-full flex-col">
      <div className="border-b p-3">
        <form
          className="flex gap-1"
          onSubmit={(e) => {
            e.preventDefault();
            if (newName.trim() && !createMut.isPending) createMut.mutate();
          }}
        >
          <Input value={newName} onChange={(e) => setNewName(e.target.value)} placeholder="New YY level" className="h-8" />
          <Button type="submit" size="sm" disabled={!newName.trim() || createMut.isPending}>
            <Plus className="h-4 w-4" />
          </Button>
        </form>
        {createMut.isError ? <p className="mt-1 text-xs text-destructive">{(createMut.error as Error).message}</p> : null}
      </div>
      <ul className="min-h-0 flex-1 overflow-y-auto p-2">
        {(levels ?? []).map((l) => (
          <li key={l.id}>
            {editing?.id === l.id ? (
              <div className="flex items-center gap-1 p-1">
                <Input
                  value={editing.name}
                  onChange={(e) => setEditing({ ...editing, name: e.target.value })}
                  className="h-8"
                />
                <Button size="sm" onClick={() => updateMut.mutate(editing)} disabled={updateMut.isPending}>
                  Save
                </Button>
                <Button size="sm" variant="outline" onClick={() => setEditing(null)}>
                  ✕
                </Button>
              </div>
            ) : (
              <div
                className={
                  "group flex items-center justify-between rounded-md px-2 py-1.5 text-sm " +
                  (activeLevelId === l.id ? "bg-[#eff6ff] text-[#004ea8]" : "hover:bg-slate-50")
                }
              >
                <button type="button" className="min-w-0 flex-1 truncate text-left" onClick={() => onSelect(l.id)}>
                  {l.name}
                  {!l.is_active ? <span className="ml-1 text-xs text-slate-400">(inactive)</span> : null}
                </button>
                <span className="flex shrink-0 items-center gap-0.5 opacity-0 group-hover:opacity-100">
                  <button type="button" className="rounded p-1 text-slate-400 hover:text-slate-700" onClick={() => setEditing(l)}>
                    <Pencil className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    className="rounded p-1 text-slate-400 hover:text-red-600"
                    onClick={() => {
                      if (window.confirm(`Delete YY level "${l.name}"?`)) deleteMut.mutate(l.id);
                    }}
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </span>
              </div>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}

type ApproverDraft = { _key: string; scope_level: ScopeLevel; job_title_id: number };
type StepGroup = { _key: string; approvers: ApproverDraft[] };
let stepKeySeq = 0;
const newKey = () => `k-${stepKeySeq++}`;

function ApprovalFlowEditor({ yyLevelId }: { yyLevelId: number }) {
  const qc = useQueryClient();
  const { data: flow, isLoading } = useQuery({
    queryKey: ["whywhy-approval-flow", yyLevelId],
    queryFn: () => getApprovalFlow(yyLevelId),
  });
  const { data: jobTitles } = useQuery({ queryKey: ["job-titles"], queryFn: listJobTitles });

  const [groups, setGroups] = useState<StepGroup[]>([]);
  const [isActive, setIsActive] = useState(true);
  const [hydratedFor, setHydratedFor] = useState<number | null>(null);

  useEffect(() => {
    if (flow && hydratedFor !== yyLevelId) {
      // Group the flat step rows by step_order so one step can list several approvers.
      const byOrder = new Map<number, ApproverDraft[]>();
      const order: number[] = [];
      for (const s of [...flow.steps].sort((a, b) => a.step_order - b.step_order)) {
        if (!byOrder.has(s.step_order)) {
          byOrder.set(s.step_order, []);
          order.push(s.step_order);
        }
        byOrder.get(s.step_order)!.push({
          _key: newKey(),
          scope_level: s.scope_level,
          job_title_id: s.job_title_id,
        });
      }
      setGroups(order.map((o) => ({ _key: newKey(), approvers: byOrder.get(o)! })));
      setIsActive(flow.is_active);
      setHydratedFor(yyLevelId);
    }
  }, [flow, yyLevelId, hydratedFor]);

  const defaultJobTitle = jobTitles?.[0]?.id ?? 0;

  const saveMut = useMutation({
    mutationFn: () =>
      updateApprovalFlow(yyLevelId, {
        is_active: isActive,
        // All approvers within a group share the same step number (approve = any of).
        steps: groups.flatMap((g, gi) =>
          g.approvers.map((a) => ({
            step_order: gi + 1,
            scope_level: a.scope_level,
            job_title_id: a.job_title_id,
          })),
        ),
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["whywhy-approval-flow", yyLevelId] });
      qc.invalidateQueries({ queryKey: ["whywhy-approval-flows"] });
    },
  });

  const addStep = () =>
    setGroups((g) => [
      ...g,
      { _key: newKey(), approvers: [{ _key: newKey(), scope_level: "hpt", job_title_id: defaultJobTitle }] },
    ]);
  const addApprover = (gKey: string) =>
    setGroups((g) =>
      g.map((x) =>
        x._key === gKey
          ? { ...x, approvers: [...x.approvers, { _key: newKey(), scope_level: "hpt", job_title_id: defaultJobTitle }] }
          : x,
      ),
    );
  const patchApprover = (gKey: string, aKey: string, p: Partial<ApproverDraft>) =>
    setGroups((g) =>
      g.map((x) =>
        x._key === gKey
          ? { ...x, approvers: x.approvers.map((a) => (a._key === aKey ? { ...a, ...p } : a)) }
          : x,
      ),
    );
  const removeApprover = (gKey: string, aKey: string) =>
    setGroups((g) =>
      g
        .map((x) => (x._key === gKey ? { ...x, approvers: x.approvers.filter((a) => a._key !== aKey) } : x))
        .filter((x) => x.approvers.length > 0),
    );
  const removeStep = (gKey: string) => setGroups((g) => g.filter((x) => x._key !== gKey));
  const moveStep = (gKey: string, dir: -1 | 1) =>
    setGroups((g) => {
      const i = g.findIndex((x) => x._key === gKey);
      const j = i + dir;
      if (i < 0 || j < 0 || j >= g.length) return g;
      const next = [...g];
      [next[i], next[j]] = [next[j], next[i]];
      return next;
    });

  const jtName = useMemo(() => {
    const m = new Map<number, string>();
    (jobTitles ?? []).forEach((j) => m.set(j.id, j.title));
    return m;
  }, [jobTitles]);

  if (isLoading || !flow) {
    return (
      <div className="flex items-center gap-2 text-sm text-muted-foreground">
        <Loader2 className="h-4 w-4 animate-spin" /> Loading…
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h4 className="text-sm font-semibold text-slate-700">{flow.yy_level_name} — approval steps</h4>
        <label className="flex items-center gap-1.5 text-xs text-slate-600">
          <input type="checkbox" checked={isActive} onChange={(e) => setIsActive(e.target.checked)} />
          Flow active
        </label>
      </div>

      {groups.length === 0 ? (
        <p className="rounded-md border border-dashed bg-slate-50 px-4 py-6 text-center text-sm text-muted-foreground">
          No steps. A report with this YY level and no steps is auto-approved on submit.
        </p>
      ) : (
        <div className="space-y-3">
          {groups.map((g, gi) => (
            <div key={g._key} className="rounded-md border bg-white p-3">
              <div className="mb-2 flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className="flex h-6 w-6 items-center justify-center rounded-full bg-[#004ea8] text-xs font-bold text-white">
                    {gi + 1}
                  </span>
                  <span className="text-xs font-medium text-slate-600">
                    Step {gi + 1} — approved by <span className="font-semibold">any</span> of:
                  </span>
                </div>
                <div className="flex shrink-0 items-center gap-0.5">
                  <button
                    type="button"
                    className="rounded p-1 text-slate-400 hover:text-slate-700 disabled:opacity-30"
                    disabled={gi === 0}
                    onClick={() => moveStep(g._key, -1)}
                  >
                    ↑
                  </button>
                  <button
                    type="button"
                    className="rounded p-1 text-slate-400 hover:text-slate-700 disabled:opacity-30"
                    disabled={gi === groups.length - 1}
                    onClick={() => moveStep(g._key, 1)}
                  >
                    ↓
                  </button>
                  <button
                    type="button"
                    className="rounded p-1 text-slate-400 hover:text-red-600"
                    title="Remove step"
                    onClick={() => removeStep(g._key)}
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
              <div className="space-y-2">
                {g.approvers.map((a) => (
                  <div key={a._key} className="flex items-center gap-2">
                    <select
                      value={a.scope_level}
                      onChange={(e) => patchApprover(g._key, a._key, { scope_level: e.target.value as ScopeLevel })}
                      className="h-8 w-28 rounded-md border border-input bg-background px-2 text-sm"
                    >
                      {SCOPE_OPTIONS.map((o) => (
                        <option key={o.value} value={o.value}>
                          {o.label}
                        </option>
                      ))}
                    </select>
                    <select
                      value={a.job_title_id}
                      onChange={(e) => patchApprover(g._key, a._key, { job_title_id: Number(e.target.value) })}
                      className="h-8 min-w-0 flex-1 rounded-md border border-input bg-background px-2 text-sm"
                    >
                      {!jtName.has(a.job_title_id) ? <option value={a.job_title_id}>(unknown)</option> : null}
                      {(jobTitles ?? []).map((j) => (
                        <option key={j.id} value={j.id}>
                          {j.title}
                        </option>
                      ))}
                    </select>
                    <button
                      type="button"
                      className="rounded p-1 text-slate-400 hover:text-red-600 disabled:opacity-30"
                      title="Remove approver"
                      disabled={g.approvers.length === 1}
                      onClick={() => removeApprover(g._key, a._key)}
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
              <button
                type="button"
                onClick={() => addApprover(g._key)}
                disabled={!jobTitles?.length}
                className="mt-2 text-xs font-medium text-[#004ea8] hover:underline disabled:opacity-40"
              >
                + Add approver
              </button>
            </div>
          ))}
        </div>
      )}

      <div className="flex items-center justify-between">
        <Button variant="outline" size="sm" onClick={addStep} disabled={!jobTitles?.length}>
          <Plus className="mr-1 h-4 w-4" /> Add step
        </Button>
        <Button size="sm" onClick={() => saveMut.mutate()} disabled={saveMut.isPending}>
          {saveMut.isPending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : null}
          Save flow
        </Button>
      </div>
      {!jobTitles?.length ? (
        <p className="text-xs text-amber-600">Create job titles in User &amp; Roles first.</p>
      ) : null}
      {saveMut.isError ? <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p> : null}
      <Field label="">
        <p className="text-xs text-muted-foreground">
          Each step requires an approver with the matching job title who holds an org scope at the selected level
          (Plant / MU / HPT) covering the report's HPT.
        </p>
      </Field>
    </div>
  );
}
