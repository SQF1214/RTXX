import { useEffect, useRef, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  ArrowLeft,
  CheckCircle2,
  ChevronDown,
  ChevronRight,
  FileDown,
  Loader2,
  Save,
  Send,
  ThumbsDown,
  ThumbsUp,
  Trash2,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field, TextArea, formatTime } from "@/features/close-loop/AlarmShared";
import { WhyTreeBoard } from "@/features/close-loop/WhyTreeBoard";
import { PhotoGallery } from "@/features/close-loop/WhyWhyPhotos";
import { TaskTable, TaskRow, newTaskKey } from "@/features/close-loop/WhyWhyTaskTable";
import {
  OccurrenceTrend,
  ReportDetail,
  ReportLog,
  MdMachineOption,
  approveReport,
  confirmCloseReport,
  deleteReport,
  deleteReportPhoto,
  downloadReportPdf,
  getReport,
  listCmLevels,
  listReportLogs,
  listYyLevels,
  rejectReport,
  updateReport,
  uploadReportPhoto,
} from "@/features/close-loop/whyWhyReportApi";

const TREND_OPTIONS: { value: OccurrenceTrend; label: string }[] = [
  { value: "increasing", label: "Increasing" },
  { value: "decreasing", label: "Decreasing" },
  { value: "sporadic", label: "Sporadic" },
];

const SHIFT_OPTIONS = [
  { value: "morning", label: "Morning" },
  { value: "afternoon", label: "Afternoon" },
  { value: "night", label: "Night" },
];

const SCOPE_LABEL: Record<string, string> = { plant: "Plant", mu: "MU", hpt: "HPT" };

const STATUS_META: Record<string, { label: string; className: string }> = {
  draft: { label: "Draft", className: "bg-slate-100 text-slate-600" },
  pending_approval: { label: "Pending approval", className: "bg-amber-100 text-amber-700" },
  approved: { label: "Approved", className: "bg-emerald-100 text-emerald-700" },
  completed: { label: "Completed", className: "bg-emerald-100 text-emerald-700" },
  revision_required: { label: "Revision required", className: "bg-red-100 text-red-700" },
};

type MetaForm = {
  title: string;
  yy_level_id: string;
  machine_ids: number[];
  reporter: string;
  shift: string;
  occurred_at: string;
  downtime_minutes: string;
  occurrence_trend: OccurrenceTrend | "";
  incident_description: string;
  problem_statement: string;
  impact: string;
  trigger_note: string;
  yy_summary: string;
};

export function WhyWhyReportDetail({ reportId, onBack }: { reportId: number; onBack: () => void }) {
  const qc = useQueryClient();
  const { data: report, isLoading } = useQuery({
    queryKey: ["whywhy-report", reportId],
    queryFn: () => getReport(reportId),
  });
  const { data: yyLevels } = useQuery({ queryKey: ["whywhy-yy-levels"], queryFn: () => listYyLevels() });
  const { data: cmLevels } = useQuery({ queryKey: ["whywhy-cm-levels"], queryFn: () => listCmLevels() });
  const { data: logs } = useQuery({ queryKey: ["whywhy-report-logs", reportId], queryFn: () => listReportLogs(reportId) });

  const [meta, setMeta] = useState<MetaForm | null>(null);
  const [tasks, setTasks] = useState<TaskRow[]>([]);
  const [hydrated, setHydrated] = useState(false);
  const [actionModal, setActionModal] = useState<null | "approve" | "reject">(null);
  const [comment, setComment] = useState("");

  useEffect(() => {
    setHydrated(false);
  }, [reportId]);

  useEffect(() => {
    if (report && !hydrated) {
      setMeta({
        title: report.title,
        yy_level_id: report.yy_level_id != null ? String(report.yy_level_id) : "",
        machine_ids: report.machine_ids ?? [],
        reporter: report.reporter ?? "",
        shift: report.shift ?? "",
        occurred_at: report.occurred_at ?? "",
        downtime_minutes: report.downtime_minutes != null ? String(report.downtime_minutes) : "",
        occurrence_trend: report.occurrence_trend ?? "",
        incident_description: report.incident_description ?? "",
        problem_statement: report.problem_statement ?? "",
        impact: report.impact ?? "",
        trigger_note: report.trigger_note ?? "",
        yy_summary: report.yy_summary ?? "",
      });
      setTasks(report.tasks.map((t) => ({ ...t, _key: newTaskKey() })));
      setHydrated(true);
    }
  }, [report, hydrated]);

  const invalidateAll = () => {
    qc.invalidateQueries({ queryKey: ["whywhy-report", reportId] });
    qc.invalidateQueries({ queryKey: ["whywhy-tree"] });
    qc.invalidateQueries({ queryKey: ["whywhy-report-logs", reportId] });
    if (report) qc.invalidateQueries({ queryKey: ["whywhy-reports", report.failure_mode_id] });
  };

  const saveMut = useMutation({
    mutationFn: (submit: boolean) => {
      if (!meta || !report) throw new Error("not ready");
      return updateReport(reportId, {
        title: meta.title.trim() || "Why-Why Report",
        yy_level_id: meta.yy_level_id ? Number(meta.yy_level_id) : null,
        machine_ids: meta.machine_ids,
        reporter: meta.reporter || null,
        shift: meta.shift || null,
        occurred_at: meta.occurred_at || null,
        downtime_minutes: meta.downtime_minutes ? Number(meta.downtime_minutes) : null,
        occurrence_trend: meta.occurrence_trend || null,
        incident_description: meta.incident_description || null,
        problem_statement: meta.problem_statement || null,
        impact: meta.impact || null,
        trigger_note: meta.trigger_note || null,
        yy_summary: meta.yy_summary || null,
        status: submit ? "pending_approval" : report.status,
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

  const actionMut = useMutation({
    mutationFn: ({ kind, note }: { kind: "approve" | "reject"; note: string }) =>
      kind === "approve" ? approveReport(reportId, note || undefined) : rejectReport(reportId, note || undefined),
    onSuccess: () => {
      setActionModal(null);
      setComment("");
      invalidateAll();
    },
  });

  const confirmCloseMut = useMutation({
    mutationFn: () => confirmCloseReport(reportId),
    onSuccess: () => invalidateAll(),
  });

  if (isLoading || !report || !meta) {
    return (
      <div className="flex items-center gap-2 p-6 text-sm text-muted-foreground">
        <Loader2 className="h-4 w-4 animate-spin" /> Loading report…
      </div>
    );
  }

  const needReeval = report.lifecycle === "need_reeval";
  const bodyEditable =
    report.status === "draft" ||
    report.status === "revision_required" ||
    report.status === "pending_approval" ||
    needReeval;
  // Body content (incident fields, 5-Why tree, tasks, photos, summary) stays
  // editable while awaiting approval; only YY level & analysis machine are fixed
  // once the report enters the approval flow (matches the backend rules). A
  // "need re-evaluation" report is re-opened for editing (no approval) so it can
  // be reviewed and confirmed closed.
  const locked = !bodyEditable;
  const scopeLocked = locked || report.status === "pending_approval" || needReeval;
  const canSubmit = report.status === "draft" || report.status === "revision_required";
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
          <StatusBadge status={report.status_display || report.status} />
          <Button variant="outline" size="sm" onClick={() => downloadReportPdf(reportId)}>
            <FileDown className="mr-1 h-4 w-4" /> PDF
          </Button>
          {bodyEditable ? (
            <Button variant="outline" size="sm" disabled={saveMut.isPending} onClick={() => saveMut.mutate(false)}>
              {saveMut.isPending && saveMut.variables === false ? (
                <Loader2 className="mr-1 h-4 w-4 animate-spin" />
              ) : (
                <Save className="mr-1 h-4 w-4" />
              )}
              Save
            </Button>
          ) : null}
          {canSubmit ? (
            <Button size="sm" disabled={saveMut.isPending} onClick={() => saveMut.mutate(true)}>
              {saveMut.isPending && saveMut.variables === true ? (
                <Loader2 className="mr-1 h-4 w-4 animate-spin" />
              ) : (
                <Send className="mr-1 h-4 w-4" />
              )}
              Submit for approval
            </Button>
          ) : null}
          {report.status === "pending_approval" && report.can_current_user_approve ? (
            <Button
              size="sm"
              className="bg-emerald-600 hover:bg-emerald-700"
              disabled={actionMut.isPending}
              onClick={() => {
                setComment("");
                setActionModal("approve");
              }}
            >
              <ThumbsUp className="mr-1 h-4 w-4" /> Approve
            </Button>
          ) : null}
          {report.status === "pending_approval" && report.can_current_user_reject ? (
            <Button
              variant="outline"
              size="sm"
              className="text-red-600 hover:bg-red-50"
              disabled={actionMut.isPending}
              onClick={() => {
                setComment("");
                setActionModal("reject");
              }}
            >
              <ThumbsDown className="mr-1 h-4 w-4" /> Reject
            </Button>
          ) : null}
          {report.can_confirm_close ? (
            <Button
              size="sm"
              className="bg-emerald-600 hover:bg-emerald-700"
              disabled={confirmCloseMut.isPending}
              onClick={() => {
                if (window.confirm("Confirm and close this report after re-evaluation? It will move to Closed.")) {
                  confirmCloseMut.mutate();
                }
              }}
            >
              {confirmCloseMut.isPending ? (
                <Loader2 className="mr-1 h-4 w-4 animate-spin" />
              ) : (
                <CheckCircle2 className="mr-1 h-4 w-4" />
              )}
              Confirm &amp; close
            </Button>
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
        {report.status === "pending_approval" ? (
          <div className="flex items-center gap-2 rounded-md border border-amber-200 bg-amber-50 px-4 py-2 text-sm text-amber-700">
            <CheckCircle2 className="h-4 w-4" />
            Awaiting approval
            {report.pending_step_job_titles.length
              ? ` — step ${report.approval_current_step}/${report.approval_total_steps}: ${
                  report.pending_step_scope_level ? SCOPE_LABEL[report.pending_step_scope_level] + " · " : ""
                }${report.pending_step_job_titles.join(", ")}${
                  report.pending_step_hpt_name ? ` (${report.pending_step_hpt_name})` : ""
                }`
              : ""}
            . You can still edit and save report content; YY level and analysis machines are locked.
          </div>
        ) : null}
        {report.status === "approved" && !needReeval ? (
          <div className="flex items-center gap-2 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-2 text-sm text-emerald-700">
            <CheckCircle2 className="h-4 w-4" />
            Approved. Editing is locked.
          </div>
        ) : null}
        {needReeval ? (
          <div className="flex items-start gap-2 rounded-md border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700">
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
            <span>
              Needs re-evaluation: one or more countermeasures had no or a negative effect on
              their associated KPIs (highlighted below). Review and edit as needed, then use
              <span className="font-medium"> Confirm &amp; close</span> to finalize (no approval required).
            </span>
          </div>
        ) : null}
        {report.status === "revision_required" ? (
          <div className="flex items-center gap-2 rounded-md border border-red-200 bg-red-50 px-4 py-2 text-sm text-red-700">
            <CheckCircle2 className="h-4 w-4" />
            Sent back for revision. Update the report and resubmit.
          </div>
        ) : null}

        {/* Metadata */}
        <Section title="Incident">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Field label="Title">
              <Input value={meta.title} disabled={locked} onChange={(e) => setMetaField({ title: e.target.value })} />
            </Field>
            <Field label="YY level (approval)">
              <Select
                value={meta.yy_level_id}
                disabled={scopeLocked}
                onChange={(v) => setMetaField({ yy_level_id: v })}
                options={(yyLevels ?? []).map((l) => ({ value: String(l.id), label: l.name }))}
                placeholder="— none —"
              />
            </Field>
            <Field label="Analysis machines">
              <MachineCheckboxList
                options={report.machine_options}
                selected={meta.machine_ids}
                disabled={scopeLocked}
                onChange={(ids) => setMetaField({ machine_ids: ids })}
              />
            </Field>
            <Field label="Reporter">
              <Input value={meta.reporter} disabled={locked} onChange={(e) => setMetaField({ reporter: e.target.value })} />
            </Field>
            <Field label="Occurred at">
              <Input
                type="datetime-local"
                value={meta.occurred_at}
                disabled={locked}
                onChange={(e) => setMetaField({ occurred_at: e.target.value })}
              />
            </Field>
            <Field label="Downtime (minutes)">
              <Input
                type="number"
                min={0}
                value={meta.downtime_minutes}
                disabled={locked}
                onChange={(e) => setMetaField({ downtime_minutes: e.target.value })}
              />
            </Field>
            <Field label="Shift">
              <Select
                value={meta.shift}
                disabled={locked}
                onChange={(v) => setMetaField({ shift: v })}
                options={SHIFT_OPTIONS}
                placeholder="—"
              />
            </Field>
            <Field label="Occurrence trend">
              <Select
                value={meta.occurrence_trend}
                disabled={locked}
                onChange={(v) => setMetaField({ occurrence_trend: v as OccurrenceTrend | "" })}
                options={TREND_OPTIONS}
                placeholder="—"
              />
            </Field>
          </div>
          <div className="mt-4 space-y-4">
            <Field label="Phenomenon / incident description">
              <TextArea value={meta.incident_description} disabled={locked} onChange={(v) => setMetaField({ incident_description: v })} rows={2} />
            </Field>
            <Field label="Problem statement">
              <TextArea value={meta.problem_statement} disabled={locked} onChange={(v) => setMetaField({ problem_statement: v })} rows={2} />
            </Field>
            <Field label="Impact (materials, components, etc.)">
              <TextArea value={meta.impact} disabled={locked} onChange={(v) => setMetaField({ impact: v })} rows={2} />
            </Field>
            <Field label="Why-Why trigger (auto-filled from alarm; free text)">
              <TextArea
                value={meta.trigger_note}
                disabled={locked}
                onChange={(v) => setMetaField({ trigger_note: v })}
                rows={2}
              />
            </Field>
            <div>
              <span className="text-xs font-medium text-slate-600">Flow chart / attachments</span>
              <div className="mt-1">
                <PhotoGallery
                  photos={report.photos}
                  disabled={locked}
                  onUpload={(body) => uploadReportPhoto(reportId, { ...body, kind: "impact" })}
                  onDelete={(pid) => deleteReportPhoto(pid)}
                  onChanged={invalidateAll}
                />
              </div>
            </div>
          </div>
        </Section>

        {/* Approval pipeline + history */}
        {report.approval_pipeline.length ? (
          <ApprovalSection report={report} />
        ) : null}

        {/* 5-Why tree */}
        <Section title="5-Why Analysis">
          <WhyTreeBoard
            reportId={reportId}
            nodes={report.why_nodes}
            tasks={tasks}
            disabled={locked}
            onChanged={invalidateAll}
          />
        </Section>

        {/* Summary */}
        <Section title="Summary">
          <Field label="Why-Why summary">
            <TextArea value={meta.yy_summary} disabled={locked} onChange={(v) => setMetaField({ yy_summary: v })} rows={3} />
          </Field>
        </Section>

        {/* Tasks */}
        <Section title="Countermeasures">
          <TaskTable
            tasks={tasks}
            setTasks={setTasks}
            rootCauses={report.why_nodes.filter((n) => n.is_root_cause)}
            cmLevels={cmLevels ?? []}
            reportMachineIds={meta.machine_ids}
            machineOptions={report.machine_options}
            badTaskIds={report.reeval_bad_task_ids}
            disabled={locked}
            onPhotosChanged={invalidateAll}
          />
          <p className="mt-2 text-xs text-muted-foreground">
            Tasks are persisted when you click <span className="font-medium">Save</span> or <span className="font-medium">Submit</span>.
          </p>
        </Section>

        {/* Activity log */}
        <Section title="Activity log" defaultOpen={false}>
          <LogList logs={logs ?? []} />
        </Section>

        {saveMut.isError ? <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p> : null}
      </div>

      {actionModal ? (
        <ActionModal
          kind={actionModal}
          comment={comment}
          setComment={setComment}
          pending={actionMut.isPending}
          error={actionMut.isError ? (actionMut.error as Error).message : null}
          onCancel={() => {
            setActionModal(null);
            actionMut.reset();
          }}
          onConfirm={() => actionMut.mutate({ kind: actionModal, note: comment })}
        />
      ) : null}
    </div>
  );
}

function ApprovalSection({ report }: { report: ReportDetail }) {
  return (
    <Section title="Approval">
      <ol className="flex flex-wrap items-center gap-2">
        {report.approval_pipeline.map((s) => {
          const done = report.status === "approved" || (report.approval_current_step != null && s.step_order < report.approval_current_step);
          const current = report.status === "pending_approval" && s.step_order === report.approval_current_step;
          return (
            <li
              key={s.step_order}
              className={
                "flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs " +
                (done
                  ? "border-emerald-200 bg-emerald-50 text-emerald-700"
                  : current
                  ? "border-amber-300 bg-amber-50 text-amber-700"
                  : "border-slate-200 bg-slate-50 text-slate-500")
              }
            >
              <span className="font-semibold">{s.step_order}.</span>
              <span>{SCOPE_LABEL[s.scope_level]}</span>
              <span>· {s.job_title_name}</span>
              {done ? <CheckCircle2 className="h-3.5 w-3.5" /> : null}
            </li>
          );
        })}
      </ol>
      {report.approvals.length ? (
        <div className="mt-4 space-y-1.5">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">History</p>
          {report.approvals.map((a) => (
            <div key={a.id} className="flex items-start gap-2 text-xs text-slate-600">
              <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-500" />
              <span>
                <span className="font-medium">Step {a.step_order}</span> ({SCOPE_LABEL[a.scope_level]} · {a.job_title_name}) approved by{" "}
                <span className="font-medium">{a.approver_name || "—"}</span> · {formatTime(a.created_at)}
                {a.comment ? <span className="text-slate-400"> — “{a.comment}”</span> : null}
              </span>
            </div>
          ))}
        </div>
      ) : null}
    </Section>
  );
}

function ActionModal({
  kind,
  comment,
  setComment,
  pending,
  error,
  onCancel,
  onConfirm,
}: {
  kind: "approve" | "reject";
  comment: string;
  setComment: (v: string) => void;
  pending: boolean;
  error: string | null;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const isReject = kind === "reject";
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-md rounded-lg bg-white p-5 shadow-xl">
        <h3 className="text-base font-semibold text-slate-800">{isReject ? "Reject report" : "Approve report"}</h3>
        <p className="mt-1 text-sm text-muted-foreground">
          {isReject
            ? "Send this report back for revision. Add an optional note."
            : "Approve the current step. Add an optional note."}
        </p>
        <TextArea value={comment} onChange={setComment} rows={3} placeholder="Comment (optional)" />
        {error ? <p className="mt-2 text-sm text-destructive">{error}</p> : null}
        <div className="mt-4 flex justify-end gap-2">
          <Button variant="outline" size="sm" onClick={onCancel} disabled={pending}>
            Cancel
          </Button>
          <Button
            size="sm"
            className={isReject ? "bg-red-600 hover:bg-red-700" : "bg-emerald-600 hover:bg-emerald-700"}
            disabled={pending}
            onClick={onConfirm}
          >
            {pending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : null}
            {isReject ? "Reject" : "Approve"}
          </Button>
        </div>
      </div>
    </div>
  );
}

function MachineCheckboxList({
  options,
  selected,
  disabled,
  onChange,
}: {
  options: MdMachineOption[];
  selected: number[];
  disabled: boolean;
  onChange: (ids: number[]) => void;
}) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    const onDocClick = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", onDocClick);
    return () => document.removeEventListener("mousedown", onDocClick);
  }, [open]);

  if (!options.length) {
    return <p className="text-xs text-muted-foreground">— map this machine to an HPT first —</p>;
  }

  const labelFor = (m: MdMachineOption) => m.name || m.machine_id;
  const toggle = (id: number) => {
    if (disabled) return;
    onChange(selected.includes(id) ? selected.filter((x) => x !== id) : [...selected, id]);
  };
  const allSelected = options.every((o) => selected.includes(o.id));
  const summary =
    selected.length === 0
      ? "— select machines —"
      : selected.length === options.length
      ? `All machines (${selected.length})`
      : options
          .filter((o) => selected.includes(o.id))
          .map(labelFor)
          .join(", ");

  return (
    <div className="relative" ref={ref}>
      <button
        type="button"
        disabled={disabled}
        onClick={() => setOpen((v) => !v)}
        className={
          "flex h-9 w-full items-center justify-between gap-2 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-[#004ea8]/30 disabled:opacity-60"
        }
      >
        <span className={"truncate " + (selected.length ? "text-slate-800" : "text-muted-foreground")}>{summary}</span>
        <ChevronDown className="h-4 w-4 shrink-0 text-slate-400" />
      </button>
      {open ? (
        <div className="absolute z-40 mt-1 w-full rounded-md border bg-white p-1 shadow-lg">
          <button
            type="button"
            onClick={() => onChange(allSelected ? [] : options.map((o) => o.id))}
            className="mb-1 w-full rounded px-2 py-1 text-left text-xs font-medium text-[#004ea8] hover:bg-slate-50"
          >
            {allSelected ? "Clear all" : "Select all"}
          </button>
          <div className="max-h-56 overflow-y-auto">
            {options.map((m) => (
              <label
                key={m.id}
                className="flex cursor-pointer items-center gap-2 rounded px-2 py-1.5 text-sm hover:bg-slate-50"
              >
                <input
                  type="checkbox"
                  checked={selected.includes(m.id)}
                  onChange={() => toggle(m.id)}
                  className="h-4 w-4"
                />
                <span>{labelFor(m)}</span>
              </label>
            ))}
          </div>
        </div>
      ) : null}
    </div>
  );
}

function Section({
  title,
  children,
  defaultOpen = true,
}: {
  title: string;
  children: React.ReactNode;
  defaultOpen?: boolean;
}) {
  const [open, setOpen] = useState(defaultOpen);
  return (
    <section className="rounded-md border bg-white p-5">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className="mb-3 flex w-full items-center gap-1 text-sm font-semibold uppercase tracking-wide text-slate-500"
      >
        {open ? <ChevronDown className="h-4 w-4" /> : <ChevronRight className="h-4 w-4" />}
        {title}
      </button>
      {open ? children : null}
    </section>
  );
}

function LogList({ logs }: { logs: ReportLog[] }) {
  const CAT_META: Record<string, { label: string; className: string }> = {
    submit: { label: "Submit", className: "bg-blue-100 text-blue-700" },
    approval: { label: "Approval", className: "bg-emerald-100 text-emerald-700" },
    task: { label: "Task", className: "bg-[#e0f2fe] text-[#004ea8]" },
    content: { label: "Content", className: "bg-slate-100 text-slate-600" },
    status: { label: "Status", className: "bg-amber-100 text-amber-700" },
    other: { label: "Log", className: "bg-slate-100 text-slate-600" },
  };
  if (!logs.length) {
    return <p className="text-sm text-muted-foreground">No activity yet.</p>;
  }
  return (
    <ul className="space-y-1.5">
      {logs.map((l) => {
        const cat = CAT_META[l.log_category] ?? CAT_META.other;
        const detail =
          l.field_name === "report_body" && l.new_value
            ? `fields: ${l.new_value}`
            : l.old_value || l.new_value
            ? [l.old_value, l.new_value].filter(Boolean).join(" → ")
            : "";
        const comment = (l.extra_json?.comment as string | undefined) || "";
        return (
          <li key={l.id} className="flex items-start gap-2 text-xs text-slate-600">
            <span className={"shrink-0 rounded px-1.5 py-0.5 font-medium " + cat.className}>{cat.label}</span>
            <span className="min-w-0 flex-1">
              <span className="font-medium text-slate-700">{l.action}</span>
              {detail ? <span className="text-slate-400"> · {detail}</span> : null}
              {comment ? <span className="text-slate-400"> — “{comment}”</span> : null}
              <span className="text-slate-400"> · {l.actor_name || "—"} · {formatTime(l.created_at)}</span>
            </span>
          </li>
        );
      })}
    </ul>
  );
}

function StatusBadge({ status }: { status: string }) {
  const meta = STATUS_META[status] ?? { label: status, className: "bg-slate-100 text-slate-600" };
  return (
    <span className={"rounded-full px-2.5 py-1 text-xs font-semibold " + meta.className}>{meta.label}</span>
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
      className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm outline-none focus:border-[#004ea8] disabled:cursor-not-allowed disabled:opacity-60"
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
