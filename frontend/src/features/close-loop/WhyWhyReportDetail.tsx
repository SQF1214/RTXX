import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  ArrowLeft,
  CheckCircle2,
  Loader2,
  Plus,
  Save,
  Send,
  Trash2,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field, TextArea, formatTime } from "@/features/close-loop/AlarmShared";
import { WhyTreeBoard } from "@/features/close-loop/WhyTreeBoard";
import {
  CountermeasureType,
  OccurrenceTrend,
  ReportDetail,
  TaskInput,
  VerificationStatus,
  WhyNode,
  deleteReport,
  getReport,
  updateReport,
} from "@/features/close-loop/whyWhyReportApi";

const TREND_OPTIONS: { value: OccurrenceTrend; label: string }[] = [
  { value: "increasing", label: "Increasing" },
  { value: "decreasing", label: "Decreasing" },
  { value: "sporadic", label: "Sporadic" },
];

const CM_TYPE_OPTIONS: { value: CountermeasureType; label: string }[] = [
  { value: "temporary", label: "Temporary" },
  { value: "preventive", label: "Preventive" },
];

const V_STATUS_OPTIONS: { value: VerificationStatus; label: string }[] = [
  { value: "open", label: "Open" },
  { value: "pending_verification", label: "Pending verification" },
  { value: "verified", label: "Verified" },
];

type MetaForm = {
  title: string;
  reporter: string;
  shift: string;
  occurred_at: string;
  downtime_minutes: string;
  occurrence_trend: OccurrenceTrend | "";
  incident_description: string;
  problem_statement: string;
  impact: string;
  yy_summary: string;
};

type TaskRow = TaskInput & { _key: string };

let taskKeySeq = 0;
const newKey = () => `t-${taskKeySeq++}`;

export function WhyWhyReportDetail({ reportId, onBack }: { reportId: number; onBack: () => void }) {
  const qc = useQueryClient();
  const { data: report, isLoading } = useQuery({
    queryKey: ["whywhy-report", reportId],
    queryFn: () => getReport(reportId),
  });

  const [meta, setMeta] = useState<MetaForm | null>(null);
  const [tasks, setTasks] = useState<TaskRow[]>([]);
  const [hydrated, setHydrated] = useState(false);

  useEffect(() => {
    setHydrated(false);
  }, [reportId]);

  useEffect(() => {
    if (report && !hydrated) {
      setMeta({
        title: report.title,
        reporter: report.reporter ?? "",
        shift: report.shift ?? "",
        occurred_at: report.occurred_at ?? "",
        downtime_minutes: report.downtime_minutes != null ? String(report.downtime_minutes) : "",
        occurrence_trend: report.occurrence_trend ?? "",
        incident_description: report.incident_description ?? "",
        problem_statement: report.problem_statement ?? "",
        impact: report.impact ?? "",
        yy_summary: report.yy_summary ?? "",
      });
      setTasks(report.tasks.map((t) => ({ ...t, _key: newKey() })));
      setHydrated(true);
    }
  }, [report, hydrated]);

  const invalidateAll = () => {
    qc.invalidateQueries({ queryKey: ["whywhy-report", reportId] });
    qc.invalidateQueries({ queryKey: ["whywhy-tree"] });
    if (report) qc.invalidateQueries({ queryKey: ["whywhy-reports", report.failure_mode_id] });
  };

  const saveMut = useMutation({
    mutationFn: (submit: boolean) => {
      if (!meta) throw new Error("not ready");
      return updateReport(reportId, {
        title: meta.title.trim() || "Why-Why Report",
        reporter: meta.reporter || null,
        shift: meta.shift || null,
        occurred_at: meta.occurred_at || null,
        downtime_minutes: meta.downtime_minutes ? Number(meta.downtime_minutes) : null,
        occurrence_trend: meta.occurrence_trend || null,
        incident_description: meta.incident_description || null,
        problem_statement: meta.problem_statement || null,
        impact: meta.impact || null,
        yy_summary: meta.yy_summary || null,
        status: submit ? "submitted" : "draft",
        tasks: tasks.map(({ _key, ...t }) => t),
      });
    },
    onSuccess: () => invalidateAll(),
  });

  const delReportMut = useMutation({
    mutationFn: () => deleteReport(reportId),
    onSuccess: () => {
      invalidateAll();
      onBack();
    },
  });

  if (isLoading || !report || !meta) {
    return (
      <div className="flex items-center gap-2 p-6 text-sm text-muted-foreground">
        <Loader2 className="h-4 w-4 animate-spin" /> Loading report…
      </div>
    );
  }

  const isSubmitted = report.status === "submitted";
  const setMetaField = (patch: Partial<MetaForm>) => setMeta((m) => (m ? { ...m, ...patch } : m));

  return (
    <div className="flex h-full min-h-0 flex-col">
      <div className="flex items-center justify-between gap-3 border-b bg-background px-5 py-3">
        <div className="min-w-0">
          <button
            type="button"
            onClick={onBack}
            className="mb-1 inline-flex items-center gap-1 text-xs text-muted-foreground hover:text-foreground"
          >
            <ArrowLeft className="h-3.5 w-3.5" /> Back to reports
          </button>
          <h2 className="truncate text-base font-semibold text-slate-800">
            {report.title} <span className="text-sm font-normal text-muted-foreground">v{report.version}</span>
          </h2>
          <p className="truncate text-xs text-muted-foreground">
            {[report.machine_type_name, report.machine_name, report.component_name, report.equipment_name, report.failure_mode_name]
              .filter(Boolean)
              .join(" › ")}
          </p>
        </div>
        <div className="flex shrink-0 items-center gap-2">
          <StatusBadge status={report.status} />
          {!isSubmitted ? (
            <>
              <Button variant="outline" size="sm" disabled={saveMut.isPending} onClick={() => saveMut.mutate(false)}>
                {saveMut.isPending && saveMut.variables === false ? (
                  <Loader2 className="mr-1 h-4 w-4 animate-spin" />
                ) : (
                  <Save className="mr-1 h-4 w-4" />
                )}
                Save
              </Button>
              <Button size="sm" disabled={saveMut.isPending} onClick={() => saveMut.mutate(true)}>
                {saveMut.isPending && saveMut.variables === true ? (
                  <Loader2 className="mr-1 h-4 w-4 animate-spin" />
                ) : (
                  <Send className="mr-1 h-4 w-4" />
                )}
                Submit
              </Button>
            </>
          ) : null}
          <Button
            variant="outline"
            size="sm"
            className="text-red-600 hover:bg-red-50"
            disabled={delReportMut.isPending}
            onClick={() => {
              if (window.confirm(`Delete report v${report.version}? This cannot be undone.`)) delReportMut.mutate();
            }}
          >
            <Trash2 className="h-4 w-4" />
          </Button>
        </div>
      </div>

      <div className="min-h-0 flex-1 space-y-5 overflow-y-auto p-5">
        {isSubmitted ? (
          <div className="flex items-center gap-2 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-2 text-sm text-emerald-700">
            <CheckCircle2 className="h-4 w-4" />
            Submitted{report.submitted_at ? ` on ${formatTime(report.submitted_at)}` : ""}. Editing is locked.
          </div>
        ) : null}

        {/* Metadata */}
        <Section title="Incident">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Field label="Title">
              <Input value={meta.title} disabled={isSubmitted} onChange={(e) => setMetaField({ title: e.target.value })} />
            </Field>
            <Field label="Reporter">
              <Input value={meta.reporter} disabled={isSubmitted} onChange={(e) => setMetaField({ reporter: e.target.value })} />
            </Field>
            <Field label="Occurred at">
              <Input
                type="datetime-local"
                value={meta.occurred_at}
                disabled={isSubmitted}
                onChange={(e) => setMetaField({ occurred_at: e.target.value })}
              />
            </Field>
            <Field label="Downtime (minutes)">
              <Input
                type="number"
                min={0}
                value={meta.downtime_minutes}
                disabled={isSubmitted}
                onChange={(e) => setMetaField({ downtime_minutes: e.target.value })}
              />
            </Field>
            <Field label="Shift">
              <Input value={meta.shift} disabled={isSubmitted} onChange={(e) => setMetaField({ shift: e.target.value })} />
            </Field>
            <Field label="Occurrence trend">
              <Select
                value={meta.occurrence_trend}
                disabled={isSubmitted}
                onChange={(v) => setMetaField({ occurrence_trend: v as OccurrenceTrend | "" })}
                options={TREND_OPTIONS}
                placeholder="—"
              />
            </Field>
          </div>
          <div className="mt-4 space-y-4">
            <Field label="Phenomenon / incident description">
              <TextArea value={meta.incident_description} disabled={isSubmitted} onChange={(v) => setMetaField({ incident_description: v })} rows={2} />
            </Field>
            <Field label="Problem statement">
              <TextArea value={meta.problem_statement} disabled={isSubmitted} onChange={(v) => setMetaField({ problem_statement: v })} rows={2} />
            </Field>
            <Field label="Impact (materials, components, etc.)">
              <TextArea value={meta.impact} disabled={isSubmitted} onChange={(v) => setMetaField({ impact: v })} rows={2} />
            </Field>
          </div>
        </Section>

        {/* 5-Why tree */}
        <Section title="5-Why Analysis">
          <WhyTreeBoard
            reportId={reportId}
            nodes={report.why_nodes}
            tasks={tasks}
            disabled={isSubmitted}
            onChanged={invalidateAll}
          />
        </Section>

        {/* Summary */}
        <Section title="Summary">
          <Field label="Why-Why summary">
            <TextArea value={meta.yy_summary} disabled={isSubmitted} onChange={(v) => setMetaField({ yy_summary: v })} rows={3} />
          </Field>
        </Section>

        {/* Tasks */}
        <Section title="Countermeasures">
          <TaskTable
            tasks={tasks}
            setTasks={setTasks}
            rootCauses={report.why_nodes.filter((n) => n.is_root_cause)}
            disabled={isSubmitted}
          />
          <p className="mt-2 text-xs text-muted-foreground">
            Tasks are persisted when you click <span className="font-medium">Save</span> or <span className="font-medium">Submit</span>.
          </p>
        </Section>

        {saveMut.isError ? <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p> : null}
      </div>
    </div>
  );
}

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="rounded-md border bg-white p-5">
      <h3 className="mb-3 text-sm font-semibold uppercase tracking-wide text-slate-500">{title}</h3>
      {children}
    </section>
  );
}

function StatusBadge({ status }: { status: ReportDetail["status"] }) {
  const submitted = status === "submitted";
  return (
    <span
      className={
        "rounded-full px-2.5 py-1 text-xs font-semibold " +
        (submitted ? "bg-emerald-100 text-emerald-700" : "bg-slate-100 text-slate-600")
      }
    >
      {submitted ? "Submitted" : "Draft"}
    </span>
  );
}

function Select<T extends string>({
  value,
  onChange,
  options,
  disabled,
  placeholder,
}: {
  value: T | "";
  onChange: (v: string) => void;
  options: { value: T; label: string }[];
  disabled?: boolean;
  placeholder?: string;
}) {
  return (
    <select
      value={value}
      disabled={disabled}
      onChange={(e) => onChange(e.target.value)}
      className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm outline-none focus:border-violet-400 disabled:cursor-not-allowed disabled:opacity-60"
    >
      <option value="">{placeholder ?? "—"}</option>
      {options.map((o) => (
        <option key={o.value} value={o.value}>
          {o.label}
        </option>
      ))}
    </select>
  );
}

// --------------------------------------------------------------------------- //
// Tasks
// --------------------------------------------------------------------------- //
function TaskTable({
  tasks,
  setTasks,
  rootCauses,
  disabled,
}: {
  tasks: TaskRow[];
  setTasks: React.Dispatch<React.SetStateAction<TaskRow[]>>;
  rootCauses: WhyNode[];
  disabled: boolean;
}) {
  const patch = (key: string, p: Partial<TaskRow>) =>
    setTasks((rows) => rows.map((r) => (r._key === key ? { ...r, ...p } : r)));
  const remove = (key: string) => setTasks((rows) => rows.filter((r) => r._key !== key));
  const add = () =>
    setTasks((rows) => [
      ...rows,
      {
        _key: newKey(),
        id: null,
        why_node_id: rootCauses[0]?.id ?? null,
        corrective_action: "",
        countermeasure_type: null,
        countermeasure_level: null,
        responsible: "",
        verifier: "",
        due_date: "",
        completion_date: "",
        verification_date: "",
        completion_summary: "",
        verification: "",
        verification_status: "open",
      },
    ]);

  if (tasks.length === 0) {
    return (
      <div>
        <p className="rounded-md border border-dashed bg-slate-50 px-4 py-6 text-center text-sm text-muted-foreground">
          No countermeasures yet.
        </p>
        {!disabled ? (
          <Button variant="outline" size="sm" className="mt-3" onClick={add}>
            <Plus className="mr-1 h-4 w-4" /> Add task
          </Button>
        ) : null}
      </div>
    );
  }

  return (
    <div className="space-y-3">
      {tasks.map((t, i) => (
        <div key={t._key} className="rounded-md border border-slate-200 bg-white p-3">
          <div className="mb-2 flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Task #{i + 1}</span>
            {!disabled ? (
              <button type="button" onClick={() => remove(t._key)} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-red-600">
                <Trash2 className="h-4 w-4" />
              </button>
            ) : null}
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <MiniField label="Root cause">
              <select
                value={t.why_node_id ?? ""}
                disabled={disabled}
                onChange={(e) => patch(t._key, { why_node_id: e.target.value ? Number(e.target.value) : null })}
                className="h-8 w-full rounded-md border border-input bg-background px-2 text-sm disabled:opacity-60"
              >
                <option value="">— unlinked —</option>
                {rootCauses.map((rc) => (
                  <option key={rc.id} value={rc.id}>
                    Why {rc.level}: {rc.title}
                  </option>
                ))}
              </select>
            </MiniField>
            <MiniField label="Countermeasure type">
              <select
                value={t.countermeasure_type ?? ""}
                disabled={disabled}
                onChange={(e) => patch(t._key, { countermeasure_type: (e.target.value || null) as CountermeasureType | null })}
                className="h-8 w-full rounded-md border border-input bg-background px-2 text-sm disabled:opacity-60"
              >
                <option value="">—</option>
                {CM_TYPE_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </MiniField>
            <MiniField label="Corrective action" full>
              <TextArea
                value={t.corrective_action ?? ""}
                disabled={disabled}
                onChange={(v) => patch(t._key, { corrective_action: v })}
                rows={2}
              />
            </MiniField>
            <MiniField label="Responsible">
              <Input value={t.responsible ?? ""} disabled={disabled} onChange={(e) => patch(t._key, { responsible: e.target.value })} className="h-8" />
            </MiniField>
            <MiniField label="Verifier">
              <Input value={t.verifier ?? ""} disabled={disabled} onChange={(e) => patch(t._key, { verifier: e.target.value })} className="h-8" />
            </MiniField>
            <MiniField label="Due date">
              <Input type="date" value={t.due_date ?? ""} disabled={disabled} onChange={(e) => patch(t._key, { due_date: e.target.value })} className="h-8" />
            </MiniField>
            <MiniField label="Completion date">
              <Input type="date" value={t.completion_date ?? ""} disabled={disabled} onChange={(e) => patch(t._key, { completion_date: e.target.value })} className="h-8" />
            </MiniField>
            <MiniField label="Verification status">
              <select
                value={t.verification_status ?? "open"}
                disabled={disabled}
                onChange={(e) => patch(t._key, { verification_status: e.target.value as VerificationStatus })}
                className="h-8 w-full rounded-md border border-input bg-background px-2 text-sm disabled:opacity-60"
              >
                {V_STATUS_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </MiniField>
            <MiniField label="Verification date">
              <Input type="date" value={t.verification_date ?? ""} disabled={disabled} onChange={(e) => patch(t._key, { verification_date: e.target.value })} className="h-8" />
            </MiniField>
          </div>
        </div>
      ))}
      {!disabled ? (
        <Button variant="outline" size="sm" onClick={add}>
          <Plus className="mr-1 h-4 w-4" /> Add task
        </Button>
      ) : null}
    </div>
  );
}

function MiniField({ label, children, full }: { label: string; children: React.ReactNode; full?: boolean }) {
  return (
    <label className={"block" + (full ? " sm:col-span-2" : "")}>
      <span className="text-xs font-medium text-slate-600">{label}</span>
      <div className="mt-1">{children}</div>
    </label>
  );
}
