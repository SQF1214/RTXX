import { useState } from "react";
import { Plus, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { EditableTask, TaskEditModal } from "@/features/close-loop/WhyWhyTaskModal";
import { CmLevel, MdMachineOption, TaskInput, TaskKpiRef, WhyNode } from "@/features/close-loop/whyWhyReportApi";

export type TaskRow = TaskInput & {
  _key: string;
  photos?: import("@/features/close-loop/whyWhyReportApi").Photo[];
  countermeasure_level_no?: number | null;
  countermeasure_level_description?: string | null;
  machine_ids?: number[];
  kpi_ids?: number[];
  kpis?: TaskKpiRef[];
};

let taskKeySeq = 0;
export const newTaskKey = () => `t-${taskKeySeq++}`;

const CM_TYPE_LABEL: Record<string, string> = { temporary: "Temporary", preventive: "Preventive" };
const STATUS_LABEL: Record<string, string> = {
  open: "Open",
  pending_verification: "Pending",
  verified: "Verified",
};
const STATUS_CLASS: Record<string, string> = {
  open: "bg-slate-100 text-slate-600",
  pending_verification: "bg-amber-100 text-amber-700",
  verified: "bg-emerald-100 text-emerald-700",
};

function isOverdue(t: TaskRow): boolean {
  if (t.verification_status === "verified") return false;
  const due = (t.due_date || "").trim();
  if (!due) return false;
  return due < new Date().toISOString().slice(0, 10);
}

export function TaskTable({
  tasks,
  setTasks,
  rootCauses,
  cmLevels,
  reportMachineIds,
  machineOptions,
  badTaskIds = [],
  disabled,
  onPhotosChanged,
}: {
  tasks: TaskRow[];
  setTasks: React.Dispatch<React.SetStateAction<TaskRow[]>>;
  rootCauses: WhyNode[];
  cmLevels: CmLevel[];
  reportMachineIds: number[];
  machineOptions: MdMachineOption[];
  badTaskIds?: number[];
  disabled: boolean;
  onPhotosChanged: () => void;
}) {
  const [editingKey, setEditingKey] = useState<string | null>(null);
  const badSet = new Set(badTaskIds);

  const patch = (key: string, p: Partial<TaskRow>) =>
    setTasks((rows) => rows.map((r) => (r._key === key ? { ...r, ...p } : r)));
  const remove = (key: string) => setTasks((rows) => rows.filter((r) => r._key !== key));
  const add = () => {
    const key = newTaskKey();
    setTasks((rows) => [
      ...rows,
      {
        _key: key,
        id: null,
        why_node_id: rootCauses[0]?.id ?? null,
        corrective_action: "",
        countermeasure_type: null,
        countermeasure_level_id: null,
        responsible: "",
        verifier: "",
        due_date: "",
        completion_date: "",
        verification_date: "",
        completion_summary: "",
        verification: "",
        verification_status: "open",
        // Related machines default to the report's analysis machines (editable).
        machine_ids: [...reportMachineIds],
        kpi_ids: [],
        kpis: [],
        photos: [],
      },
    ]);
    setEditingKey(key);
  };

  const rootCauseLabel = (nodeId: number | null | undefined) => {
    if (nodeId == null) return "—";
    const rc = rootCauses.find((n) => n.id === nodeId);
    return rc ? `Why ${rc.level}: ${rc.title}` : `#${nodeId}`;
  };
  const cmLevelLabel = (t: TaskRow) => {
    if (t.countermeasure_level_no != null) return `L${t.countermeasure_level_no}`;
    const lv = cmLevels.find((l) => l.id === t.countermeasure_level_id);
    return lv ? `L${lv.level_no}` : "—";
  };

  const editing = tasks.find((t) => t._key === editingKey) || null;

  return (
    <div>
      {tasks.length === 0 ? (
        <p className="rounded-md border border-dashed bg-slate-50 px-4 py-6 text-center text-sm text-muted-foreground">
          No countermeasures yet.
        </p>
      ) : (
        <div className="overflow-x-auto rounded-md border">
          <table className="w-full min-w-[820px] text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-3 py-2 font-medium">Root cause</th>
                <th className="px-3 py-2 font-medium">Corrective action</th>
                <th className="px-3 py-2 font-medium">Type</th>
                <th className="px-3 py-2 font-medium">Level</th>
                <th className="px-3 py-2 font-medium">KPIs</th>
                <th className="px-3 py-2 font-medium">Responsible</th>
                <th className="px-3 py-2 font-medium">Verifier</th>
                <th className="px-3 py-2 font-medium">Close date</th>
                <th className="px-3 py-2 font-medium">Status</th>
                <th className="px-3 py-2 font-medium">Photos</th>
                <th className="px-3 py-2" />
              </tr>
            </thead>
            <tbody className="divide-y">
              {tasks.map((t) => (
                <tr key={t._key} className={"cursor-pointer hover:bg-violet-50/40 " + (t.id != null && badSet.has(t.id) ? "bg-rose-50" : "")} onClick={() => setEditingKey(t._key)}>
                  <td className="px-3 py-2 text-xs text-slate-600">{rootCauseLabel(t.why_node_id)}</td>
                  <td className="max-w-[220px] truncate px-3 py-2">
                    {t.id != null && badSet.has(t.id) ? (
                      <span className="mr-1.5 rounded-full bg-rose-200 px-1.5 py-0.5 text-[10px] font-semibold uppercase text-rose-800" title="No or negative effect on the associated KPI">
                        re-evaluate
                      </span>
                    ) : null}
                    {t.corrective_action || "—"}
                  </td>
                  <td className="px-3 py-2 text-xs">{t.countermeasure_type ? CM_TYPE_LABEL[t.countermeasure_type] : "—"}</td>
                  <td className="px-3 py-2 text-xs">{cmLevelLabel(t)}</td>
                  <td className="px-3 py-2 text-xs text-slate-500">{t.kpi_ids?.length ? t.kpi_ids.length : "—"}</td>
                  <td className="px-3 py-2 text-xs">{t.responsible || "—"}</td>
                  <td className="px-3 py-2 text-xs">{t.verifier || "—"}</td>
                  <td className={"px-3 py-2 text-xs " + (isOverdue(t) ? "font-semibold text-red-600" : "")}>{t.due_date || "—"}</td>
                  <td className="px-3 py-2">
                    <span className={"rounded-full px-2 py-0.5 text-xs font-medium " + (STATUS_CLASS[t.verification_status ?? "open"] || "")}>
                      {STATUS_LABEL[t.verification_status ?? "open"]}
                    </span>
                  </td>
                  <td className="px-3 py-2 text-xs text-slate-500">{t.photos?.length ? `📷 ${t.photos.length}` : "—"}</td>
                  <td className="px-3 py-2 text-right">
                    {!disabled ? (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          remove(t._key);
                        }}
                        className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-red-600"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    ) : null}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {!disabled ? (
        <Button variant="outline" size="sm" className="mt-3" onClick={add}>
          <Plus className="mr-1 h-4 w-4" /> Add countermeasure
        </Button>
      ) : null}

      {editing ? (
        <TaskEditModal
          task={editing as EditableTask}
          rootCauses={rootCauses}
          cmLevels={cmLevels}
          reportMachineIds={reportMachineIds}
          machineOptions={machineOptions}
          disabled={disabled}
          onPatch={(p) => patch(editing._key, p as Partial<TaskRow>)}
          onClose={() => setEditingKey(null)}
          onPhotosChanged={onPhotosChanged}
        />
      ) : null}
    </div>
  );
}
