import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, CheckCircle2, ClipboardList, Loader2, Save } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  getAlarm,
  getInvestigation,
  InvestigationReportInput,
  saveInvestigation,
} from "@/features/close-loop/api";
import { AlarmContextCard, Field, formatTime, TextArea } from "@/features/close-loop/AlarmShared";

type FormState = {
  problem_description: string;
  immediate_action: string;
  suspected_cause: string;
  corrective_action: string;
  responsible_person: string;
  target_date: string;
};

const EMPTY: FormState = {
  problem_description: "",
  immediate_action: "",
  suspected_cause: "",
  corrective_action: "",
  responsible_person: "",
  target_date: "",
};

export function InvestigationReportPage() {
  const { alarmId } = useParams();
  const id = Number(alarmId);
  const navigate = useNavigate();
  const qc = useQueryClient();
  const [form, setForm] = useState<FormState>(EMPTY);
  const [hydrated, setHydrated] = useState(false);

  const { data: alarm, isLoading: alarmLoading } = useQuery({
    queryKey: ["close-loop-alarm", id],
    queryFn: () => getAlarm(id),
    enabled: Number.isFinite(id),
  });

  const { data: report, isLoading: reportLoading } = useQuery({
    queryKey: ["close-loop-investigation", id],
    queryFn: () => getInvestigation(id),
    enabled: Number.isFinite(id),
  });

  useEffect(() => {
    if (!hydrated && !reportLoading) {
      if (report) {
        setForm({
          problem_description: report.problem_description,
          immediate_action: report.immediate_action,
          suspected_cause: report.suspected_cause,
          corrective_action: report.corrective_action,
          responsible_person: report.responsible_person,
          target_date: report.target_date ? report.target_date.slice(0, 10) : "",
        });
      }
      setHydrated(true);
    }
  }, [report, reportLoading, hydrated]);

  const isClosed = report?.status === "submitted" || alarm?.status === "closed";

  const saveMut = useMutation({
    mutationFn: (submit: boolean) => {
      const body: InvestigationReportInput = {
        problem_description: form.problem_description,
        immediate_action: form.immediate_action,
        suspected_cause: form.suspected_cause,
        corrective_action: form.corrective_action,
        responsible_person: form.responsible_person,
        target_date: form.target_date ? form.target_date : null,
        submit,
      };
      return saveInvestigation(id, body);
    },
    onSuccess: (_data, submit) => {
      qc.invalidateQueries({ queryKey: ["close-loop-alarms"] });
      qc.invalidateQueries({ queryKey: ["close-loop-investigation", id] });
      qc.invalidateQueries({ queryKey: ["close-loop-alarm", id] });
      if (submit) navigate("/close-loop");
    },
  });

  const canSubmit = useMemo(() => form.problem_description.trim().length > 0, [form.problem_description]);

  const update = (patch: Partial<FormState>) => setForm((f) => ({ ...f, ...patch }));

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <div className="border-b bg-background px-6 py-4">
        <button
          type="button"
          onClick={() => navigate("/close-loop")}
          className="mb-2 inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground"
        >
          <ArrowLeft className="h-4 w-4" />
          Back to alarms
        </button>
        <h1 className="flex items-center gap-2 text-xl font-semibold text-slate-800">
          <ClipboardList className="h-5 w-5 text-sky-600" />
          Investigation Report
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          A lightweight record of the problem, the immediate action taken, and the corrective action.
        </p>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto p-6">
        {alarmLoading || reportLoading ? (
          <div className="text-sm text-muted-foreground">Loading...</div>
        ) : !alarm ? (
          <div className="rounded-md border border-dashed bg-white p-10 text-center text-sm text-muted-foreground">
            Alarm not found.
          </div>
        ) : (
          <div className="mx-auto flex max-w-3xl flex-col gap-5">
            <AlarmContextCard alarm={alarm} />

            {isClosed ? (
              <div className="flex items-center gap-2 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-2 text-sm text-emerald-700">
                <CheckCircle2 className="h-4 w-4" />
                This report was submitted{report?.submitted_at ? ` on ${formatTime(report.submitted_at)}` : ""} and the
                alarm is closed.
              </div>
            ) : null}

            <div className="space-y-4 rounded-md border bg-white p-5">
              <Field label="Problem description" required hint="What was observed when the alarm triggered?">
                <TextArea
                  value={form.problem_description}
                  onChange={(v) => update({ problem_description: v })}
                  disabled={isClosed}
                  rows={3}
                />
              </Field>
              <Field label="Immediate action taken" hint="Containment / what was done right away.">
                <TextArea
                  value={form.immediate_action}
                  onChange={(v) => update({ immediate_action: v })}
                  disabled={isClosed}
                />
              </Field>
              <Field label="Suspected cause">
                <TextArea
                  value={form.suspected_cause}
                  onChange={(v) => update({ suspected_cause: v })}
                  disabled={isClosed}
                />
              </Field>
              <Field label="Corrective action">
                <TextArea
                  value={form.corrective_action}
                  onChange={(v) => update({ corrective_action: v })}
                  disabled={isClosed}
                />
              </Field>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <Field label="Responsible person">
                  <Input
                    value={form.responsible_person}
                    onChange={(e) => update({ responsible_person: e.target.value })}
                    disabled={isClosed}
                    placeholder="Name"
                  />
                </Field>
                <Field label="Target date">
                  <Input
                    type="date"
                    value={form.target_date}
                    onChange={(e) => update({ target_date: e.target.value })}
                    disabled={isClosed}
                  />
                </Field>
              </div>
            </div>

            {saveMut.isError ? (
              <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p>
            ) : null}

            {!isClosed ? (
              <div className="flex items-center justify-end gap-2">
                <Button variant="outline" onClick={() => navigate("/close-loop")}>
                  Cancel
                </Button>
                <Button
                  variant="outline"
                  disabled={saveMut.isPending}
                  onClick={() => saveMut.mutate(false)}
                >
                  {saveMut.isPending && saveMut.variables === false ? (
                    <Loader2 className="mr-1 h-4 w-4 animate-spin" />
                  ) : (
                    <Save className="mr-1 h-4 w-4" />
                  )}
                  Save draft
                </Button>
                <Button disabled={saveMut.isPending || !canSubmit} onClick={() => saveMut.mutate(true)}>
                  {saveMut.isPending && saveMut.variables === true ? (
                    <Loader2 className="mr-1 h-4 w-4 animate-spin" />
                  ) : (
                    <CheckCircle2 className="mr-1 h-4 w-4" />
                  )}
                  Submit &amp; close
                </Button>
              </div>
            ) : (
              <div className="flex justify-end">
                <Button variant="outline" onClick={() => navigate("/close-loop")}>
                  Back to alarms
                </Button>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
