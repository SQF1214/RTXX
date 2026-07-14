import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { GitBranch, Loader2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field } from "@/features/close-loop/AlarmShared";
import { startWhyWhyReport } from "@/features/close-loop/api";
import { getTree, listReports } from "@/features/close-loop/whyWhyReportApi";

const selectClass =
  "h-9 w-full rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-primary/30";

type Mode = "create" | "existing";

/**
 * Dialog to start / link a standalone Why-Why report from an alarm event. The user
 * drills the Why-Why master-data tree (Mixer → Category → Equipment →
 * Sub-equipment → Failure Mode) then either creates a fresh report under that failure
 * mode or links an existing one. Does not close on backdrop click (edit dialog).
 */
export function WhyWhyLinkDialog({
  alarmId,
  onClose,
  onLinked,
}: {
  alarmId: number;
  onClose: () => void;
  onLinked: (reportId: number) => void;
}) {
  const qc = useQueryClient();
  const { data: tree } = useQuery({ queryKey: ["whywhy-tree"], queryFn: getTree });

  const [mode, setMode] = useState<Mode>("create");
  const [typeId, setTypeId] = useState<number | null>(null);
  const [machineId, setMachineId] = useState<number | null>(null);
  const [componentId, setComponentId] = useState<number | null>(null);
  const [equipmentId, setEquipmentId] = useState<number | null>(null);
  const [failureModeId, setFailureModeId] = useState<number | null>(null);
  const [existingReportId, setExistingReportId] = useState<number | null>(null);
  const [title, setTitle] = useState("");

  const types = tree?.items ?? [];
  const machines = useMemo(
    () => types.find((t) => t.id === typeId)?.machines ?? [],
    [types, typeId],
  );
  const components = useMemo(
    () => machines.find((m) => m.id === machineId)?.components ?? [],
    [machines, machineId],
  );
  const equipments = useMemo(
    () => components.find((c) => c.id === componentId)?.equipments ?? [],
    [components, componentId],
  );
  const failureModes = useMemo(
    () => equipments.find((e) => e.id === equipmentId)?.failure_modes ?? [],
    [equipments, equipmentId],
  );

  const { data: reports = [], isLoading: reportsLoading } = useQuery({
    queryKey: ["whywhy-reports", failureModeId],
    queryFn: () => listReports(failureModeId!),
    enabled: mode === "existing" && failureModeId != null,
  });

  const mut = useMutation({
    mutationFn: () =>
      startWhyWhyReport(alarmId, {
        ...(mode === "existing"
          ? { report_id: existingReportId }
          : { failure_mode_id: failureModeId, title: title.trim() || null }),
      }),
    onSuccess: (alarm) => {
      qc.invalidateQueries({ queryKey: ["close-loop-alarms"] });
      qc.invalidateQueries({ queryKey: ["whywhy-tree"] });
      if (alarm.whywhy_report_id != null) onLinked(alarm.whywhy_report_id);
      else onClose();
    },
  });

  const valid =
    mode === "create" ? failureModeId != null : existingReportId != null;

  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-slate-900/40 p-4">
      <div className="w-full max-w-lg rounded-lg border bg-background shadow-xl">
        <div className="flex items-center justify-between border-b px-5 py-3">
          <h3 className="flex items-center gap-2 text-base font-semibold text-slate-800">
            <GitBranch className="h-4 w-4 text-violet-600" />
            Start Why-Why analysis
          </h3>
          <button
            type="button"
            onClick={onClose}
            className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <form
          className="space-y-4 px-5 py-4"
          onSubmit={(e) => {
            e.preventDefault();
            if (valid && !mut.isPending) mut.mutate();
          }}
        >
          <p className="rounded-md bg-slate-50 px-3 py-2 text-xs text-muted-foreground">
            The alarm will link to this report and close automatically once the report is
            completed (approved with every countermeasure task verified).
          </p>

          <div className="flex gap-2">
            {(["create", "existing"] as Mode[]).map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => setMode(m)}
                className={
                  "flex-1 rounded-md border px-3 py-1.5 text-sm font-medium transition-colors " +
                  (mode === m
                    ? "border-primary bg-primary text-primary-foreground"
                    : "border-slate-200 bg-white text-slate-600 hover:bg-slate-50")
                }
              >
                {m === "create" ? "New report" : "Link existing"}
              </button>
            ))}
          </div>

          <Field label="Machine" required>
            <select
              className={selectClass}
              value={typeId ?? ""}
              onChange={(e) => {
                const v = e.target.value ? Number(e.target.value) : null;
                setTypeId(v);
                setMachineId(null);
                setComponentId(null);
                setEquipmentId(null);
                setFailureModeId(null);
                setExistingReportId(null);
              }}
            >
              <option value="">Select…</option>
              {types.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name}
                </option>
              ))}
            </select>
          </Field>

          <Field label="Category" required>
            <select
              className={selectClass}
              value={machineId ?? ""}
              disabled={typeId == null}
              onChange={(e) => {
                const v = e.target.value ? Number(e.target.value) : null;
                setMachineId(v);
                setComponentId(null);
                setEquipmentId(null);
                setFailureModeId(null);
                setExistingReportId(null);
              }}
            >
              <option value="">Select…</option>
              {machines.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.code}
                  {m.name ? ` · ${m.name}` : ""}
                </option>
              ))}
            </select>
          </Field>

          <Field label="Equipment" required>
            <select
              className={selectClass}
              value={componentId ?? ""}
              disabled={machineId == null}
              onChange={(e) => {
                const v = e.target.value ? Number(e.target.value) : null;
                setComponentId(v);
                setEquipmentId(null);
                setFailureModeId(null);
                setExistingReportId(null);
              }}
            >
              <option value="">Select…</option>
              {components.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </Field>

          <Field label="Sub-equipment" required>
            <select
              className={selectClass}
              value={equipmentId ?? ""}
              disabled={componentId == null}
              onChange={(e) => {
                const v = e.target.value ? Number(e.target.value) : null;
                setEquipmentId(v);
                setFailureModeId(null);
                setExistingReportId(null);
              }}
            >
              <option value="">Select…</option>
              {equipments.map((eq) => (
                <option key={eq.id} value={eq.id}>
                  {eq.code}
                  {eq.name ? ` · ${eq.name}` : ""}
                </option>
              ))}
            </select>
          </Field>

          <Field label="Failure mode" required>
            <select
              className={selectClass}
              value={failureModeId ?? ""}
              disabled={equipmentId == null}
              onChange={(e) => {
                const v = e.target.value ? Number(e.target.value) : null;
                setFailureModeId(v);
                setExistingReportId(null);
              }}
            >
              <option value="">Select…</option>
              {failureModes.map((fm) => (
                <option key={fm.id} value={fm.id}>
                  {fm.failure_mode}
                </option>
              ))}
            </select>
          </Field>

          {mode === "create" ? (
            <Field label="Report title" hint="Optional — defaults to “Why-Why Report”.">
              <Input
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="Why-Why Report"
              />
            </Field>
          ) : (
            <Field label="Report" required>
              {failureModeId == null ? (
                <p className="text-xs text-muted-foreground">Select a failure mode first.</p>
              ) : reportsLoading ? (
                <p className="text-xs text-muted-foreground">Loading…</p>
              ) : reports.length === 0 ? (
                <p className="text-xs text-muted-foreground">
                  No reports on this failure mode yet — switch to “New report”.
                </p>
              ) : (
                <select
                  className={selectClass}
                  value={existingReportId ?? ""}
                  onChange={(e) =>
                    setExistingReportId(e.target.value ? Number(e.target.value) : null)
                  }
                >
                  <option value="">Select…</option>
                  {reports.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.title} · v{r.version} · {r.status_display}
                    </option>
                  ))}
                </select>
              )}
            </Field>
          )}

          {mut.isError ? (
            <p className="text-sm text-destructive">{(mut.error as Error).message}</p>
          ) : null}

          <div className="flex justify-end gap-2 border-t pt-4">
            <Button type="button" variant="outline" size="sm" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit" size="sm" disabled={!valid || mut.isPending}>
              {mut.isPending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : null}
              {mode === "create" ? "Create & link" : "Link report"}
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
