import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Loader2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { TextArea } from "@/features/close-loop/AlarmShared";
import { PhotoGallery } from "@/features/close-loop/WhyWhyPhotos";
import {
  CmLevel,
  CountermeasureType,
  MdMachineOption,
  Photo,
  TaskKpiRef,
  VerificationStatus,
  WhyNode,
  deleteTaskPhoto,
  getResponsibleContext,
  listMachineKpis,
  listResponsibleUsers,
  uploadTaskPhoto,
} from "@/features/close-loop/whyWhyReportApi";

const CM_TYPE_OPTIONS: { value: CountermeasureType; label: string }[] = [
  { value: "temporary", label: "Temporary" },
  { value: "preventive", label: "Preventive" },
];

const V_STATUS: { value: VerificationStatus; label: string }[] = [
  { value: "open", label: "Open" },
  { value: "pending_verification", label: "Pending verification" },
  { value: "verified", label: "Verified" },
];

export type EditableTask = {
  id?: number | null;
  why_node_id?: number | null;
  corrective_action?: string | null;
  countermeasure_type?: CountermeasureType | null;
  countermeasure_level_id?: number | null;
  responsible?: string | null;
  verifier?: string | null;
  due_date?: string | null;
  completion_date?: string | null;
  verification_date?: string | null;
  completion_summary?: string | null;
  verification?: string | null;
  verification_status?: VerificationStatus;
  machine_ids?: number[];
  kpi_ids?: number[];
  kpis?: TaskKpiRef[];
  photos?: Photo[];
};

/** Person picker modal for responsible / verifier (job title → user). */
function PersonPicker({
  mdMachineId,
  onPick,
  onClose,
}: {
  mdMachineId?: number | null;
  onPick: (name: string) => void;
  onClose: () => void;
}) {
  const { data: ctx } = useQuery({
    queryKey: ["whywhy-responsible-context", mdMachineId ?? null],
    queryFn: () => getResponsibleContext(mdMachineId ?? null),
  });
  const [jobTitleId, setJobTitleId] = useState<number | "">("");
  const { data: users, isLoading } = useQuery({
    queryKey: ["whywhy-responsible-users", jobTitleId || null, mdMachineId ?? null],
    queryFn: () => listResponsibleUsers(jobTitleId || null, mdMachineId ?? null),
  });

  return (
    <div className="fixed inset-0 z-[70] flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-md rounded-lg bg-white p-4 shadow-xl">
        <div className="mb-3 flex items-center justify-between">
          <h4 className="text-sm font-semibold text-slate-800">Select a person</h4>
          <button type="button" onClick={onClose} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
            <X className="h-4 w-4" />
          </button>
        </div>
        <select
          value={jobTitleId}
          onChange={(e) => setJobTitleId(e.target.value ? Number(e.target.value) : "")}
          className="mb-3 h-9 w-full rounded-md border border-input bg-background px-2 text-sm"
        >
          <option value="">All job titles</option>
          {(ctx?.job_titles ?? []).map((t) => (
            <option key={t.id} value={t.id}>
              {t.title}
            </option>
          ))}
        </select>
        <div className="max-h-72 space-y-1 overflow-y-auto">
          {isLoading ? (
            <div className="flex items-center gap-2 p-3 text-sm text-muted-foreground">
              <Loader2 className="h-4 w-4 animate-spin" /> Loading…
            </div>
          ) : (users ?? []).length === 0 ? (
            <p className="p-3 text-center text-sm text-muted-foreground">No users.</p>
          ) : (
            (users ?? []).map((u) => (
              <button
                key={u.id}
                type="button"
                onClick={() => {
                  onPick(u.name);
                  onClose();
                }}
                className="flex w-full flex-col rounded-md border px-3 py-2 text-left hover:border-violet-300 hover:bg-violet-50/40"
              >
                <span className="text-sm font-medium text-slate-800">{u.name}</span>
                {u.email ? <span className="text-xs text-muted-foreground">{u.email}</span> : null}
              </button>
            ))
          )}
        </div>
      </div>
    </div>
  );
}

export function TaskEditModal({
  task,
  rootCauses,
  cmLevels,
  reportMachineIds,
  machineOptions,
  disabled,
  onPatch,
  onClose,
  onPhotosChanged,
}: {
  task: EditableTask;
  rootCauses: WhyNode[];
  cmLevels: CmLevel[];
  reportMachineIds: number[];
  machineOptions: MdMachineOption[];
  disabled: boolean;
  onPatch: (p: Partial<EditableTask>) => void;
  onClose: () => void;
  onPhotosChanged: () => void;
}) {
  const [picker, setPicker] = useState<null | "responsible" | "verifier">(null);

  const taskMachineIds = task.machine_ids ?? [];
  const machineForPicker = taskMachineIds[0] ?? reportMachineIds[0] ?? null;

  // KPI candidates come from the task's related machines only.
  const { data: kpiOptions = [], isLoading: kpiLoading } = useQuery({
    queryKey: ["whywhy-machine-kpis", [...taskMachineIds].sort().join(",")],
    queryFn: () => listMachineKpis(taskMachineIds),
  });

  const selectedKpiIds = task.kpi_ids ?? [];
  // Options restricted to the report's machines; a task machine must be a subset.
  const machineChoices = machineOptions.filter((m) => reportMachineIds.includes(m.id));

  const toggleMachine = (id: number) => {
    if (disabled) return;
    const next = taskMachineIds.includes(id)
      ? taskMachineIds.filter((x) => x !== id)
      : [...taskMachineIds, id];
    // Drop KPI links whose machine is no longer in scope.
    const allowedKpiMachines = new Set(next);
    const keptKpis = (task.kpis ?? []).filter(
      (k) => k.machine_id == null || allowedKpiMachines.has(k.machine_id),
    );
    onPatch({
      machine_ids: next,
      kpi_ids: keptKpis.map((k) => k.id),
      kpis: keptKpis,
    });
  };

  const toggleKpi = (opt: { id: number; name: string; unit: string | null; machine_id: number; machine_label: string | null }) => {
    if (disabled) return;
    if (selectedKpiIds.includes(opt.id)) {
      onPatch({
        kpi_ids: selectedKpiIds.filter((x) => x !== opt.id),
        kpis: (task.kpis ?? []).filter((k) => k.id !== opt.id),
      });
    } else {
      onPatch({
        kpi_ids: [...selectedKpiIds, opt.id],
        kpis: [
          ...(task.kpis ?? []),
          { id: opt.id, name: opt.name, unit: opt.unit, machine_id: opt.machine_id, machine_label: opt.machine_label },
        ],
      });
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div className="flex max-h-[92vh] w-full max-w-3xl flex-col overflow-hidden rounded-lg bg-white shadow-xl">
        <div className="flex items-center justify-between border-b px-5 py-3">
          <h3 className="text-base font-semibold text-slate-800">Countermeasure</h3>
          <button type="button" onClick={onClose} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
            <X className="h-4 w-4" />
          </button>
        </div>
        <div className="min-h-0 flex-1 space-y-4 overflow-y-auto p-5">
          <Mini label="Root cause">
            <select
              value={task.why_node_id ?? ""}
              disabled={disabled}
              onChange={(e) => onPatch({ why_node_id: e.target.value ? Number(e.target.value) : null })}
              className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm disabled:opacity-60"
            >
              <option value="">— unlinked —</option>
              {rootCauses.map((rc) => (
                <option key={rc.id} value={rc.id}>
                  Why {rc.level}: {rc.title}
                </option>
              ))}
            </select>
          </Mini>

          <Mini label="Corrective action">
            <TextArea value={task.corrective_action ?? ""} disabled={disabled} onChange={(v) => onPatch({ corrective_action: v })} rows={2} />
          </Mini>

          <Mini label="Related machines (defaults to the report's; editable within its scope)">
            {machineChoices.length === 0 ? (
              <p className="text-xs text-muted-foreground">Select analysis machines on the report first.</p>
            ) : (
              <div className="grid grid-cols-1 gap-1 sm:grid-cols-2">
                {machineChoices.map((m) => (
                  <label
                    key={m.id}
                    className={
                      "flex items-center gap-2 rounded-md border px-2 py-1.5 text-sm " +
                      (disabled ? "opacity-60" : "cursor-pointer hover:bg-slate-50")
                    }
                  >
                    <input
                      type="checkbox"
                      checked={taskMachineIds.includes(m.id)}
                      disabled={disabled}
                      onChange={() => toggleMachine(m.id)}
                      className="h-4 w-4"
                    />
                    <span>{m.name ? `${m.machine_id} · ${m.name}` : m.machine_id}</span>
                  </label>
                ))}
              </div>
            )}
          </Mini>

          <Mini label="Related KPIs (from the related machines)">
            {taskMachineIds.length === 0 ? (
              <p className="text-xs text-muted-foreground">Pick at least one related machine to choose KPIs.</p>
            ) : kpiLoading ? (
              <div className="flex items-center gap-2 text-sm text-muted-foreground">
                <Loader2 className="h-4 w-4 animate-spin" /> Loading KPIs…
              </div>
            ) : kpiOptions.length === 0 ? (
              <p className="text-xs text-muted-foreground">No KPIs on the selected machines.</p>
            ) : (
              <div className="max-h-48 space-y-1 overflow-y-auto rounded-md border p-1">
                {kpiOptions.map((k) => (
                  <label
                    key={k.id}
                    className={
                      "flex items-center gap-2 rounded-md px-2 py-1.5 text-sm " +
                      (disabled ? "opacity-60" : "cursor-pointer hover:bg-slate-50")
                    }
                  >
                    <input
                      type="checkbox"
                      checked={selectedKpiIds.includes(k.id)}
                      disabled={disabled}
                      onChange={() => toggleKpi(k)}
                      className="h-4 w-4"
                    />
                    <span className="flex-1">{k.name}</span>
                    <span className="text-xs text-muted-foreground">{k.machine_label}</span>
                  </label>
                ))}
              </div>
            )}
          </Mini>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <Mini label="Countermeasure type">
              <select
                value={task.countermeasure_type ?? ""}
                disabled={disabled}
                onChange={(e) => onPatch({ countermeasure_type: (e.target.value || null) as CountermeasureType | null })}
                className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm disabled:opacity-60"
              >
                <option value="">—</option>
                {CM_TYPE_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </Mini>
            <Mini label="Countermeasure level">
              <select
                value={task.countermeasure_level_id ?? ""}
                disabled={disabled}
                onChange={(e) => onPatch({ countermeasure_level_id: e.target.value ? Number(e.target.value) : null })}
                className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm disabled:opacity-60"
              >
                <option value="">—</option>
                {cmLevels.map((l) => (
                  <option key={l.id} value={l.id}>
                    L{l.level_no} · {l.description}
                  </option>
                ))}
              </select>
            </Mini>
            <Mini label="Planned close date">
              <Input type="date" value={task.due_date ?? ""} disabled={disabled} onChange={(e) => onPatch({ due_date: e.target.value })} className="h-9" />
            </Mini>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Mini label="Responsible">
              <div className="flex gap-1">
                <Input value={task.responsible ?? ""} disabled={disabled} onChange={(e) => onPatch({ responsible: e.target.value })} className="h-9" />
                {!disabled ? (
                  <Button type="button" variant="outline" size="sm" onClick={() => setPicker("responsible")}>
                    Pick
                  </Button>
                ) : null}
              </div>
            </Mini>
            <Mini label="Completion date">
              <Input type="date" value={task.completion_date ?? ""} disabled={disabled} onChange={(e) => onPatch({ completion_date: e.target.value })} className="h-9" />
            </Mini>
          </div>

          <Mini label="Completion summary">
            <TextArea value={task.completion_summary ?? ""} disabled={disabled} onChange={(v) => onPatch({ completion_summary: v })} rows={2} />
          </Mini>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Mini label="Verifier">
              <div className="flex gap-1">
                <Input value={task.verifier ?? ""} disabled={disabled} onChange={(e) => onPatch({ verifier: e.target.value })} className="h-9" />
                {!disabled ? (
                  <Button type="button" variant="outline" size="sm" onClick={() => setPicker("verifier")}>
                    Pick
                  </Button>
                ) : null}
              </div>
            </Mini>
            <Mini label="Verification date">
              <Input type="date" value={task.verification_date ?? ""} disabled={disabled} onChange={(e) => onPatch({ verification_date: e.target.value })} className="h-9" />
            </Mini>
          </div>

          <Mini label="Verification method">
            <TextArea value={task.verification ?? ""} disabled={disabled} onChange={(v) => onPatch({ verification: v })} rows={2} />
          </Mini>

          <Mini label="Action status">
            <div className="flex gap-1">
              {V_STATUS.map((s) => (
                <button
                  key={s.value}
                  type="button"
                  disabled={disabled}
                  onClick={() => onPatch({ verification_status: s.value })}
                  className={
                    "flex-1 rounded-md border px-2 py-1.5 text-xs font-medium transition disabled:opacity-60 " +
                    ((task.verification_status ?? "open") === s.value
                      ? "border-violet-400 bg-violet-50 text-violet-700"
                      : "border-input bg-background text-slate-600 hover:bg-slate-50")
                  }
                >
                  {s.label}
                </button>
              ))}
            </div>
          </Mini>

          <Mini label="Photos">
            {task.id ? (
              <PhotoGallery
                photos={task.photos ?? []}
                disabled={disabled}
                onUpload={(body) => uploadTaskPhoto(task.id as number, body)}
                onDelete={(pid) => deleteTaskPhoto(pid)}
                onChanged={onPhotosChanged}
              />
            ) : (
              <p className="text-xs text-muted-foreground">Save the report first to attach photos to this task.</p>
            )}
          </Mini>
        </div>
        <div className="flex justify-end gap-2 border-t px-5 py-3">
          <Button variant="outline" size="sm" onClick={onClose}>
            Close
          </Button>
        </div>
      </div>

      {picker ? (
        <PersonPicker
          mdMachineId={machineForPicker}
          onPick={(name) => onPatch(picker === "responsible" ? { responsible: name } : { verifier: name })}
          onClose={() => setPicker(null)}
        />
      ) : null}
    </div>
  );
}

function Mini({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <label className="block">
      <span className="text-xs font-medium text-slate-600">{label}</span>
      <div className="mt-1">{children}</div>
    </label>
  );
}
