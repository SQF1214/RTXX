import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, CheckCircle2, GitBranch, Loader2, Plus, Save, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { getAlarm, getWhyWhy, saveWhyWhy, WhyWhyAnalysisInput } from "@/features/close-loop/api";
import { AlarmContextCard, Field, formatTime, TextArea } from "@/features/close-loop/AlarmShared";

type FormState = {
  problem_statement: string;
  whys: string[];
  root_cause: string;
  corrective_action: string;
  preventive_action: string;
  responsible_person: string;
  target_date: string;
};

const EMPTY: FormState = {
  problem_statement: "",
  whys: ["", "", "", "", ""],
  root_cause: "",
  corrective_action: "",
  preventive_action: "",
  responsible_person: "",
  target_date: "",
};

const MAX_WHYS = 7;

export function WhyWhyAnalysisPage() {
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

  const { data: analysis, isLoading: analysisLoading } = useQuery({
    queryKey: ["close-loop-why-why", id],
    queryFn: () => getWhyWhy(id),
    enabled: Number.isFinite(id),
  });

  useEffect(() => {
    if (!hydrated && !analysisLoading) {
      if (analysis) {
        const whys = analysis.whys.length > 0 ? analysis.whys : [""];
        setForm({
          problem_statement: analysis.problem_statement,
          whys: whys.length < 5 ? [...whys, ...Array(5 - whys.length).fill("")] : whys,
          root_cause: analysis.root_cause,
          corrective_action: analysis.corrective_action,
          preventive_action: analysis.preventive_action,
          responsible_person: analysis.responsible_person,
          target_date: analysis.target_date ? analysis.target_date.slice(0, 10) : "",
        });
      }
      setHydrated(true);
    }
  }, [analysis, analysisLoading, hydrated]);

  const isClosed = analysis?.status === "submitted" || alarm?.status === "closed";

  const saveMut = useMutation({
    mutationFn: (submit: boolean) => {
      const body: WhyWhyAnalysisInput = {
        problem_statement: form.problem_statement,
        whys: form.whys.map((w) => w.trim()).filter((w) => w.length > 0),
        root_cause: form.root_cause,
        corrective_action: form.corrective_action,
        preventive_action: form.preventive_action,
        responsible_person: form.responsible_person,
        target_date: form.target_date ? form.target_date : null,
        submit,
      };
      return saveWhyWhy(id, body);
    },
    onSuccess: (_data, submit) => {
      qc.invalidateQueries({ queryKey: ["close-loop-alarms"] });
      qc.invalidateQueries({ queryKey: ["close-loop-why-why", id] });
      qc.invalidateQueries({ queryKey: ["close-loop-alarm", id] });
      if (submit) navigate("/close-loop");
    },
  });

  const canSubmit = useMemo(
    () => form.problem_statement.trim().length > 0 && form.root_cause.trim().length > 0,
    [form.problem_statement, form.root_cause]
  );

  const update = (patch: Partial<FormState>) => setForm((f) => ({ ...f, ...patch }));

  const setWhy = (index: number, value: string) =>
    setForm((f) => ({ ...f, whys: f.whys.map((w, i) => (i === index ? value : w)) }));
  const addWhy = () =>
    setForm((f) => (f.whys.length >= MAX_WHYS ? f : { ...f, whys: [...f.whys, ""] }));
  const removeWhy = (index: number) =>
    setForm((f) => (f.whys.length <= 1 ? f : { ...f, whys: f.whys.filter((_, i) => i !== index) }));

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
          <GitBranch className="h-5 w-5 text-violet-600" />
          Why-Why Analysis
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Drill down from the problem through successive "why" questions to the root cause and countermeasures.
        </p>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto p-6">
        {alarmLoading || analysisLoading ? (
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
                This analysis was submitted{analysis?.submitted_at ? ` on ${formatTime(analysis.submitted_at)}` : ""} and
                the alarm is closed.
              </div>
            ) : null}

            <div className="space-y-4 rounded-md border bg-white p-5">
              <Field label="Problem statement" required hint="Clearly state the problem to analyze.">
                <TextArea
                  value={form.problem_statement}
                  onChange={(v) => update({ problem_statement: v })}
                  disabled={isClosed}
                  rows={2}
                />
              </Field>

              <div>
                <span className="text-sm font-medium text-slate-700">Why chain</span>
                <p className="mt-0.5 text-xs text-muted-foreground">
                  Ask "why" repeatedly; each answer feeds the next question.
                </p>
                <div className="mt-2 space-y-2">
                  {form.whys.map((why, index) => (
                    <div key={index} className="flex items-start gap-2">
                      <span className="mt-2 w-14 shrink-0 text-xs font-semibold uppercase text-muted-foreground">
                        Why {index + 1}
                      </span>
                      <div className="flex-1">
                        <TextArea
                          value={why}
                          onChange={(v) => setWhy(index, v)}
                          disabled={isClosed}
                          rows={2}
                          placeholder={index === 0 ? "Why did the problem happen?" : "...and why is that?"}
                        />
                      </div>
                      {!isClosed && form.whys.length > 1 ? (
                        <button
                          type="button"
                          onClick={() => removeWhy(index)}
                          className="mt-1.5 rounded-md p-1.5 text-muted-foreground hover:bg-slate-100 hover:text-red-600"
                          title="Remove"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      ) : null}
                    </div>
                  ))}
                </div>
                {!isClosed && form.whys.length < MAX_WHYS ? (
                  <Button variant="outline" size="sm" className="mt-2" onClick={addWhy}>
                    <Plus className="mr-1 h-4 w-4" />
                    Add why
                  </Button>
                ) : null}
              </div>

              <Field label="Root cause" required hint="The underlying cause reached at the end of the chain.">
                <TextArea
                  value={form.root_cause}
                  onChange={(v) => update({ root_cause: v })}
                  disabled={isClosed}
                />
              </Field>
              <Field label="Corrective action" hint="Fix the current occurrence.">
                <TextArea
                  value={form.corrective_action}
                  onChange={(v) => update({ corrective_action: v })}
                  disabled={isClosed}
                />
              </Field>
              <Field label="Preventive action" hint="Prevent recurrence.">
                <TextArea
                  value={form.preventive_action}
                  onChange={(v) => update({ preventive_action: v })}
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
                <Button variant="outline" disabled={saveMut.isPending} onClick={() => saveMut.mutate(false)}>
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
