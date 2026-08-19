import { FormEvent, useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Activity, Pencil, Play, Plus, Radio, Square, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  createEquipmentSensor,
  deleteEquipmentSensor,
  type EquipmentSensor,
  type EquipmentSensorPayload,
  fetchEquipmentSensors,
  setEquipmentSensorLive,
  type StructureEquipment,
  updateEquipmentSensor,
} from "@/features/master-data/api";
import { EquipmentAlarmRulePanel } from "@/features/master-data/EquipmentAlarmRulePanel";
import { SensorDataChartDialog } from "@/features/master-data/SensorDataChartDialog";
import { fetchMaintainedTypes } from "@/features/system-settings/api";

const emptyDraft: EquipmentSensorPayload = {
  sensor_id: "",
  name: "",
  sensor_type_id: 0,
  unit: "",
  simulation_min: 0,
  simulation_max: 100,
  simulation_pattern: "random_walk",
  decimal_places: 2,
  frequency_seconds: 1,
  notes: "",
  is_active: true,
};

export function EquipmentSensorPanel({
  equipment,
}: {
  equipment: StructureEquipment;
}) {
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState<EquipmentSensor | "new" | null>(null);
  const [tab, setTab] = useState<"sensors" | "alarms">("sensors");
  const [alarmCreateNonce, setAlarmCreateNonce] = useState(0);
  const [dataSensor, setDataSensor] = useState<EquipmentSensor | null>(null);
  const [draft, setDraft] = useState<EquipmentSensorPayload>(emptyDraft);
  const [message, setMessage] = useState("");
  const queryKey = ["equipment-sensors", equipment.id];
  const query = useQuery({
    queryKey,
    queryFn: () => fetchEquipmentSensors(equipment.id!),
    enabled: equipment.id !== undefined,
  });
  const sensorTypesQuery = useQuery({
    queryKey: ["maintained-types", "sensor-types"],
    queryFn: () => fetchMaintainedTypes("sensor-types"),
  });
  const activeSensorTypes = (sensorTypesQuery.data ?? []).filter(
    (type) => type.is_active,
  );

  useEffect(() => {
    setEditing(null);
    setDraft(emptyDraft);
    setMessage("");
    setDataSensor(null);
  }, [equipment.id]);

  const saveMutation = useMutation({
    mutationFn: () =>
      editing === "new"
        ? createEquipmentSensor(equipment.id!, draft)
        : updateEquipmentSensor(equipment.id!, editing!.id, draft),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey }),
        queryClient.invalidateQueries({ queryKey: ["master-data"] }),
      ]);
      setEditing(null);
      setDraft(emptyDraft);
      setMessage("Sensor saved.");
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Sensor save failed."),
  });
  const deleteMutation = useMutation({
    mutationFn: (sensorId: number) =>
      deleteEquipmentSensor(equipment.id!, sensorId),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey }),
        queryClient.invalidateQueries({ queryKey: ["master-data"] }),
      ]);
      setMessage("Sensor deleted.");
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Sensor delete failed."),
  });
  const liveMutation = useMutation({
    mutationFn: ({ sensorId, live }: { sensorId: number; live: boolean }) =>
      setEquipmentSensorLive(equipment.id!, sensorId, live),
    onSuccess: async (_, variables) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey }),
        queryClient.invalidateQueries({
          queryKey: ["equipment-sensor-data", equipment.id, variables.sensorId],
        }),
      ]);
      setMessage("Sensor simulation status updated.");
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Simulation update failed."),
  });
  function startEdit(sensor: EquipmentSensor) {
    setEditing(sensor);
    setDraft({
      sensor_id: sensor.sensor_id,
      name: sensor.name,
      sensor_type_id: sensor.sensor_type_id ?? 0,
      unit: sensor.unit ?? "",
      simulation_min: sensor.simulation_min,
      simulation_max: sensor.simulation_max,
      simulation_pattern: sensor.simulation_pattern,
      decimal_places: sensor.decimal_places,
      frequency_seconds: sensor.frequency_seconds,
      notes: sensor.notes ?? "",
      is_active: sensor.is_active,
    });
    setMessage("");
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    saveMutation.mutate();
  }

  return (
    <section className="rounded-md border bg-background">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b px-4 py-3">
        <div>
          <h3 className="text-sm font-semibold">Sensor Maintenance</h3>
          <p className="mt-1 text-xs text-muted-foreground">
            Equipment: {equipment.name}
          </p>
        </div>
        {tab === "sensors" ? (
          <Button
            size="sm"
            onClick={() => {
              setEditing("new");
              setDraft(emptyDraft);
              setMessage("");
            }}
          >
            <Plus className="mr-1 h-4 w-4" />
            Add Sensor
          </Button>
        ) : (
          <Button size="sm" onClick={() => setAlarmCreateNonce((value) => value + 1)}>
            <Plus className="mr-1 h-4 w-4" />
            Add Alarm Rule
          </Button>
        )}
      </div>

      <div className="flex gap-1 border-b px-4 pt-2">
        <button
          type="button"
          onClick={() => setTab("sensors")}
          className={`border-b-2 px-3 py-2 text-sm font-medium ${
            tab === "sensors" ? "border-primary text-primary" : "border-transparent text-muted-foreground"
          }`}
        >
          Sensors
        </button>
        <button
          type="button"
          onClick={() => setTab("alarms")}
          className={`border-b-2 px-3 py-2 text-sm font-medium ${
            tab === "alarms" ? "border-primary text-primary" : "border-transparent text-muted-foreground"
          }`}
        >
          Alarm Configure
        </button>
      </div>

      {tab === "alarms" ? (
        <EquipmentAlarmRulePanel
          equipment={equipment}
          sensors={query.data ?? []}
          createNonce={alarmCreateNonce}
        />
      ) : (
      <>
      <div className="divide-y">
        {query.isLoading ? (
          <div className="p-4 text-sm text-muted-foreground">Loading sensors...</div>
        ) : null}
        {!query.isLoading && (query.data?.length ?? 0) === 0 ? (
          <div className="p-6 text-center text-sm text-muted-foreground">
            No sensors are maintained for this Equipment.
          </div>
        ) : null}
        {(query.data ?? []).map((sensor) => (
          <div
            key={sensor.id}
            className="flex flex-wrap items-center justify-between gap-3 px-4 py-3"
          >
            <div className="flex min-w-0 items-start gap-3">
              <Radio className="mt-0.5 h-4 w-4 shrink-0 text-blue-600" />
              <div className="min-w-0">
                <div className="truncate text-sm font-medium">{sensor.name}</div>
                <div className="mt-1 text-xs text-muted-foreground">
                  {sensor.sensor_id} · {sensor.sensor_type_name ?? "Type not assigned"}
                  {sensor.unit ? ` · ${sensor.unit}` : ""}
                </div>
                <div className="mt-1 text-[11px] text-muted-foreground">
                  {sensor.simulation_min}–{sensor.simulation_max} ·{" "}
                  {sensor.simulation_pattern === "random_walk" ? "Random walk" : "Pure random"} ·{" "}
                  {sensor.decimal_places} decimals · every {sensor.frequency_seconds}s
                </div>
              </div>
            </div>
            <div className="flex items-center gap-2">
              <span
                className={`rounded px-2 py-1 text-[11px] ${
                  sensor.is_active
                    ? "bg-emerald-50 text-emerald-700"
                    : "bg-slate-100 text-slate-500"
                }`}
              >
                {sensor.is_active ? "Active" : "Inactive"}
              </span>
              {sensor.is_live ? (
                <span className="rounded bg-blue-50 px-2 py-1 text-[11px] text-blue-700">
                  Live
                </span>
              ) : null}
              <Button
                size="sm"
                variant="ghost"
                title="View Sensor data"
                aria-label={`View data for ${sensor.name}`}
                onClick={() => setDataSensor(sensor)}
              >
                <Activity className="h-4 w-4 text-blue-600" />
              </Button>
              <Button
                size="sm"
                variant="ghost"
                title={sensor.is_live ? "Stop live simulation" : "Start live simulation"}
                disabled={liveMutation.isPending}
                onClick={() =>
                  liveMutation.mutate({ sensorId: sensor.id, live: !sensor.is_live })
                }
              >
                {sensor.is_live ? (
                  <Square className="h-4 w-4 text-red-600" />
                ) : (
                  <Play className="h-4 w-4 text-emerald-600" />
                )}
              </Button>
              <Button size="sm" variant="ghost" onClick={() => startEdit(sensor)}>
                <Pencil className="h-4 w-4" />
              </Button>
              <Button
                size="sm"
                variant="ghost"
                disabled={deleteMutation.isPending}
                onClick={() => {
                  if (confirm(`Delete sensor "${sensor.sensor_id}"?`)) {
                    deleteMutation.mutate(sensor.id);
                  }
                }}
              >
                <Trash2 className="h-4 w-4 text-red-600" />
              </Button>
            </div>
          </div>
        ))}
      </div>

      {editing ? (
        <form onSubmit={submit} className="space-y-3 border-t bg-slate-50 p-4">
          <h4 className="text-sm font-semibold">
            {editing === "new" ? "New Sensor" : "Edit Sensor"}
          </h4>
          <div className="grid gap-3 sm:grid-cols-2">
            <SensorField
              label="Sensor ID"
              value={draft.sensor_id}
              onChange={(value) =>
                setDraft((current) => ({ ...current, sensor_id: value }))
              }
              required
            />
            <SensorField
              label="Sensor Name"
              value={draft.name}
              onChange={(value) =>
                setDraft((current) => ({ ...current, name: value }))
              }
              required
            />
            <label className="text-xs font-medium">
              Sensor Type
              <select
                value={draft.sensor_type_id || ""}
                onChange={(event) =>
                  setDraft((current) => ({
                    ...current,
                    sensor_type_id: Number(event.target.value),
                  }))
                }
                className="mt-1 block h-10 w-full rounded-md border bg-background px-3 text-sm"
                required
              >
                <option value="">
                  {activeSensorTypes.length
                    ? "Select Sensor Type"
                    : "Configure Sensor Types in System Settings"}
                </option>
                {activeSensorTypes.map((type) => (
                  <option key={type.id} value={type.id}>
                    {type.name}
                  </option>
                ))}
              </select>
            </label>
            <SensorField
              label="Unit"
              value={draft.unit ?? ""}
              onChange={(value) =>
                setDraft((current) => ({ ...current, unit: value }))
              }
              placeholder="°C, bar, mm/s..."
            />
            <SensorNumberField
              label="Simulation Minimum"
              value={draft.simulation_min}
              onChange={(value) =>
                setDraft((current) => ({ ...current, simulation_min: value }))
              }
            />
            <SensorNumberField
              label="Simulation Maximum"
              value={draft.simulation_max}
              onChange={(value) =>
                setDraft((current) => ({ ...current, simulation_max: value }))
              }
            />
            <label className="text-xs font-medium">
              Simulation Pattern
              <select
                value={draft.simulation_pattern}
                onChange={(event) =>
                  setDraft((current) => ({
                    ...current,
                    simulation_pattern: event.target.value as
                      | "random_walk"
                      | "pure_random",
                  }))
                }
                className="mt-1 block h-10 w-full rounded-md border bg-background px-3 text-sm"
              >
                <option value="random_walk">Random walk</option>
                <option value="pure_random">Pure random</option>
              </select>
            </label>
            <SensorNumberField
              label="Decimal Places"
              value={draft.decimal_places}
              min={0}
              max={8}
              step={1}
              onChange={(value) =>
                setDraft((current) => ({ ...current, decimal_places: value }))
              }
            />
            <SensorNumberField
              label="Sampling Interval (seconds)"
              value={draft.frequency_seconds}
              min={1}
              step={1}
              onChange={(value) =>
                setDraft((current) => ({ ...current, frequency_seconds: value }))
              }
            />
          </div>
          <label className="block text-xs font-medium">
            Notes
            <textarea
              value={draft.notes ?? ""}
              onChange={(event) =>
                setDraft((current) => ({ ...current, notes: event.target.value }))
              }
              className="mt-1 min-h-20 w-full rounded-md border bg-background px-3 py-2 text-sm"
            />
          </label>
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={draft.is_active}
              onChange={(event) =>
                setDraft((current) => ({
                  ...current,
                  is_active: event.target.checked,
                }))
              }
            />
            Active
          </label>
          <div className="flex gap-2">
            <Button
              type="submit"
              size="sm"
              disabled={
                saveMutation.isPending ||
                !draft.sensor_id.trim() ||
                !draft.name.trim() ||
                !draft.sensor_type_id ||
                draft.simulation_min >= draft.simulation_max
              }
            >
              Save Sensor
            </Button>
            <Button
              type="button"
              size="sm"
              variant="outline"
              onClick={() => setEditing(null)}
            >
              Cancel
            </Button>
          </div>
        </form>
      ) : null}
      {message ? (
        <div className="border-t px-4 py-2 text-xs text-muted-foreground">
          {message}
        </div>
      ) : null}
      </>
      )}
      {dataSensor && equipment.id ? (
        <SensorDataChartDialog
          equipmentId={equipment.id}
          sensor={
            (query.data ?? []).find((sensor) => sensor.id === dataSensor.id) ??
            dataSensor
          }
          onClose={() => setDataSensor(null)}
        />
      ) : null}
    </section>
  );
}

function SensorNumberField({
  label,
  value,
  onChange,
  min,
  max,
  step = "any",
}: {
  label: string;
  value: number;
  onChange: (value: number) => void;
  min?: number;
  max?: number;
  step?: number | "any";
}) {
  return (
    <div>
      <Label className="text-xs">{label}</Label>
      <Input
        type="number"
        className="mt-1"
        value={value}
        min={min}
        max={max}
        step={step}
        onChange={(event) => onChange(Number(event.target.value))}
        required
      />
    </div>
  );
}

function SensorField({
  label,
  value,
  onChange,
  placeholder,
  required,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  required?: boolean;
}) {
  return (
    <div>
      <Label className="text-xs">{label}</Label>
      <Input
        className="mt-1"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        required={required}
      />
    </div>
  );
}
