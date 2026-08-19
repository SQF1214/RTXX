import { FormEvent, ReactNode, useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Pencil, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  createEquipmentAlarmRule,
  deleteEquipmentAlarmRule,
  type EquipmentAlarmRule,
  type EquipmentAlarmRulePayload,
  type EquipmentSensor,
  fetchEquipmentAlarmRules,
  type StructureEquipment,
  updateEquipmentAlarmRule,
} from "@/features/master-data/api";
import { fetchMaintainedTypes } from "@/features/system-settings/api";

function emptyRule(sensorId = 0): EquipmentAlarmRulePayload {
  return {
    name: "",
    alert_type_id: null,
    rule_type: "single",
    primary_sensor_id: sensorId,
    secondary_sensor_id: null,
    warn_low: null,
    warn_high: null,
    crit_low: null,
    crit_high: null,
    trigger_mode: "consecutive_points",
    trigger_count: 1,
    trigger_duration_seconds: null,
    trigger_window_minutes: null,
    recovery_mode: "immediate",
    recovery_count: null,
    recovery_duration_seconds: null,
    is_enabled: true,
  };
}

export function EquipmentAlarmRulePanel({
  equipment,
  sensors,
  createNonce,
}: {
  equipment: StructureEquipment;
  sensors: EquipmentSensor[];
  createNonce: number;
}) {
  const queryClient = useQueryClient();
  const queryKey = ["equipment-alarm-rules", equipment.id];
  const query = useQuery({
    queryKey,
    queryFn: () => fetchEquipmentAlarmRules(equipment.id!),
    enabled: equipment.id !== undefined,
  });
  const alertTypesQuery = useQuery({
    queryKey: ["maintained-types", "alert-types"],
    queryFn: () => fetchMaintainedTypes("alert-types"),
  });
  const activeAlertTypes = (alertTypesQuery.data ?? []).filter(
    (type) => type.is_active,
  );
  const [editing, setEditing] = useState<EquipmentAlarmRule | "new" | null>(null);
  const [draft, setDraft] = useState<EquipmentAlarmRulePayload>(
    emptyRule(sensors[0]?.id),
  );
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!editing && sensors[0]) setDraft(emptyRule(sensors[0].id));
  }, [editing, sensors]);
  useEffect(() => {
    if (createNonce > 0 && sensors[0]) {
      setEditing("new");
      setDraft(emptyRule(sensors[0].id));
      setMessage("");
    }
  }, [createNonce, sensors]);

  const saveMutation = useMutation({
    mutationFn: () =>
      editing === "new"
        ? createEquipmentAlarmRule(equipment.id!, draft)
        : updateEquipmentAlarmRule(equipment.id!, editing!.id, draft),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey });
      setEditing(null);
      setMessage("Alarm rule saved.");
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Alarm rule save failed."),
  });
  const deleteMutation = useMutation({
    mutationFn: (ruleId: number) =>
      deleteEquipmentAlarmRule(equipment.id!, ruleId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey });
      setMessage("Alarm rule deleted.");
    },
  });

  function startEdit(rule: EquipmentAlarmRule) {
    const {
      id,
      machine_equipment_id,
      alert_type_name,
      created_at,
      updated_at,
      ...payload
    } = rule;
    void [id, machine_equipment_id, alert_type_name, created_at, updated_at];
    setEditing(rule);
    setDraft(payload);
    setMessage("");
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    saveMutation.mutate();
  }

  if (sensors.length === 0) {
    return (
      <div className="p-6 text-center text-sm text-muted-foreground">
        Create Sensors before configuring Equipment alarms.
      </div>
    );
  }

  return (
    <div>
      <div className="divide-y">
        {(query.data ?? []).map((rule) => (
          <div
            key={rule.id}
            className="flex flex-wrap items-center justify-between gap-3 px-4 py-3"
          >
            <div>
              <div className="text-sm font-medium">{rule.name}</div>
              <div className="mt-1 text-xs text-muted-foreground">
                {rule.alert_type_name ?? "Type not assigned"} ·{" "}
                {rule.rule_type === "difference" ? "Absolute difference" : "Single Sensor"} ·{" "}
                {rule.trigger_mode.replaceAll("_", " ")} · recovery{" "}
                {rule.recovery_mode.replaceAll("_", " ")}
              </div>
              <div className="mt-1 text-[11px] text-muted-foreground">
                Yellow [{rule.warn_low ?? "—"}, {rule.warn_high ?? "—"}] · Red [
                {rule.crit_low ?? "—"}, {rule.crit_high ?? "—"}]
              </div>
            </div>
            <div className="flex items-center gap-1">
              <span className={`rounded px-2 py-1 text-[11px] ${rule.is_enabled ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-500"}`}>
                {rule.is_enabled ? "Enabled" : "Disabled"}
              </span>
              <Button size="sm" variant="ghost" onClick={() => startEdit(rule)}>
                <Pencil className="h-4 w-4" />
              </Button>
              <Button
                size="sm"
                variant="ghost"
                onClick={() => {
                  if (confirm(`Delete alarm rule "${rule.name}"?`)) {
                    deleteMutation.mutate(rule.id);
                  }
                }}
              >
                <Trash2 className="h-4 w-4 text-red-600" />
              </Button>
            </div>
          </div>
        ))}
        {!query.isLoading && (query.data?.length ?? 0) === 0 ? (
          <div className="p-6 text-center text-sm text-muted-foreground">
            No alarm rules configured for this Equipment.
          </div>
        ) : null}
      </div>

      {editing ? (
        <form onSubmit={submit} className="space-y-4 border-t bg-slate-50 p-4">
          <h4 className="text-sm font-semibold">
            {editing === "new" ? "New Alarm Rule" : "Edit Alarm Rule"}
          </h4>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Rule Name">
              <Input
                value={draft.name}
                onChange={(event) => setDraft({ ...draft, name: event.target.value })}
                required
              />
            </Field>
            <Field label="Alert Type">
              <select
                className="h-10 w-full rounded-md border bg-background px-3 text-sm"
                value={draft.alert_type_id ?? ""}
                onChange={(event) =>
                  setDraft({
                    ...draft,
                    alert_type_id: event.target.value
                      ? Number(event.target.value)
                      : null,
                  })
                }
                required
              >
                <option value="">
                  {activeAlertTypes.length
                    ? "Select Alert Type"
                    : "Configure Alert Types in System Settings"}
                </option>
                {activeAlertTypes.map((type) => (
                  <option key={type.id} value={type.id}>
                    {type.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Rule Type">
              <Select
                value={draft.rule_type}
                onChange={(value) =>
                  setDraft({
                    ...draft,
                    rule_type: value as "single" | "difference",
                    secondary_sensor_id:
                      value === "single" ? null : draft.secondary_sensor_id,
                  })
                }
                options={[
                  ["single", "Single Sensor"],
                  ["difference", "Two-Sensor absolute difference |A-B|"],
                ]}
              />
            </Field>
            <Field label={draft.rule_type === "difference" ? "Sensor A" : "Sensor"}>
              <SensorSelect
                sensors={sensors}
                value={draft.primary_sensor_id}
                onChange={(value) => setDraft({ ...draft, primary_sensor_id: value })}
              />
            </Field>
            {draft.rule_type === "difference" ? (
              <Field label="Sensor B">
                <SensorSelect
                  sensors={sensors.filter((sensor) => sensor.id !== draft.primary_sensor_id)}
                  value={draft.secondary_sensor_id ?? 0}
                  onChange={(value) => setDraft({ ...draft, secondary_sensor_id: value })}
                />
              </Field>
            ) : null}
          </div>

          <div>
            <div className="mb-2 text-xs font-semibold uppercase text-muted-foreground">
              Yellow / Red Thresholds
            </div>
            <div className="grid gap-3 sm:grid-cols-4">
              <OptionalNumber label="Yellow Low" value={draft.warn_low} onChange={(value) => setDraft({ ...draft, warn_low: value })} />
              <OptionalNumber label="Yellow High" value={draft.warn_high} onChange={(value) => setDraft({ ...draft, warn_high: value })} />
              <OptionalNumber label="Red Low" value={draft.crit_low} onChange={(value) => setDraft({ ...draft, crit_low: value })} />
              <OptionalNumber label="Red High" value={draft.crit_high} onChange={(value) => setDraft({ ...draft, crit_high: value })} />
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Alarm Trigger Condition">
              <Select
                value={draft.trigger_mode}
                onChange={(value) => setDraft({ ...draft, trigger_mode: value as EquipmentAlarmRulePayload["trigger_mode"] })}
                options={[
                  ["consecutive_points", "Consecutive points"],
                  ["continuous_duration", "Continuous duration"],
                  ["exceedances_in_window", "N exceedances within M minutes"],
                ]}
              />
            </Field>
            {draft.trigger_mode === "consecutive_points" ? (
              <RequiredNumber label="Consecutive Points" value={draft.trigger_count ?? 1} onChange={(value) => setDraft({ ...draft, trigger_count: value })} />
            ) : null}
            {draft.trigger_mode === "continuous_duration" ? (
              <RequiredNumber label="Duration (seconds)" value={draft.trigger_duration_seconds ?? 1} onChange={(value) => setDraft({ ...draft, trigger_duration_seconds: value })} />
            ) : null}
            {draft.trigger_mode === "exceedances_in_window" ? (
              <>
                <RequiredNumber label="Exceedance Count" value={draft.trigger_count ?? 1} onChange={(value) => setDraft({ ...draft, trigger_count: value })} />
                <RequiredNumber label="Window (minutes)" value={draft.trigger_window_minutes ?? 1} onChange={(value) => setDraft({ ...draft, trigger_window_minutes: value })} />
              </>
            ) : null}
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Alarm Recovery Condition">
              <Select
                value={draft.recovery_mode}
                onChange={(value) => setDraft({ ...draft, recovery_mode: value as EquipmentAlarmRulePayload["recovery_mode"] })}
                options={[
                  ["immediate", "Immediate when in threshold"],
                  ["consecutive_points", "Consecutive points in threshold"],
                  ["continuous_duration", "Continuous duration in threshold"],
                ]}
              />
            </Field>
            {draft.recovery_mode === "consecutive_points" ? (
              <RequiredNumber label="In-range Points" value={draft.recovery_count ?? 1} onChange={(value) => setDraft({ ...draft, recovery_count: value })} />
            ) : null}
            {draft.recovery_mode === "continuous_duration" ? (
              <RequiredNumber label="In-range Duration (seconds)" value={draft.recovery_duration_seconds ?? 1} onChange={(value) => setDraft({ ...draft, recovery_duration_seconds: value })} />
            ) : null}
          </div>

          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={draft.is_enabled} onChange={(event) => setDraft({ ...draft, is_enabled: event.target.checked })} />
            Rule enabled
          </label>
          <div className="flex gap-2">
            <Button type="submit" size="sm" disabled={saveMutation.isPending || !draft.name.trim() || !draft.alert_type_id || !draft.primary_sensor_id || (draft.rule_type === "difference" && !draft.secondary_sensor_id)}>
              Save Alarm Rule
            </Button>
            <Button type="button" size="sm" variant="outline" onClick={() => setEditing(null)}>
              Cancel
            </Button>
          </div>
        </form>
      ) : null}
      {message ? <div className="border-t px-4 py-2 text-xs text-muted-foreground">{message}</div> : null}
    </div>
  );
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <Label className="text-xs">{label}</Label>
      <div className="mt-1">{children}</div>
    </div>
  );
}

function Select({ value, onChange, options }: { value: string; onChange: (value: string) => void; options: Array<[string, string]> }) {
  return (
    <select className="h-10 w-full rounded-md border bg-background px-3 text-sm" value={value} onChange={(event) => onChange(event.target.value)}>
      {options.map(([optionValue, label]) => <option key={optionValue} value={optionValue}>{label}</option>)}
    </select>
  );
}

function SensorSelect({ sensors, value, onChange }: { sensors: EquipmentSensor[]; value: number; onChange: (value: number) => void }) {
  return (
    <select className="h-10 w-full rounded-md border bg-background px-3 text-sm" value={value || ""} onChange={(event) => onChange(Number(event.target.value))} required>
      <option value="">Select Sensor</option>
      {sensors.map((sensor) => <option key={sensor.id} value={sensor.id}>{sensor.sensor_id} · {sensor.name}</option>)}
    </select>
  );
}

function OptionalNumber({ label, value, onChange }: { label: string; value: number | null; onChange: (value: number | null) => void }) {
  return (
    <Field label={label}>
      <Input type="number" step="any" value={value ?? ""} onChange={(event) => onChange(event.target.value === "" ? null : Number(event.target.value))} />
    </Field>
  );
}

function RequiredNumber({ label, value, onChange }: { label: string; value: number; onChange: (value: number) => void }) {
  return (
    <Field label={label}>
      <Input type="number" min={1} step={1} value={value} onChange={(event) => onChange(Math.max(1, Number(event.target.value) || 1))} required />
    </Field>
  );
}
