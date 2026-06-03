import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Activity, ChevronDown, Play, Plus, RefreshCw, Square, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";
import { fetchMasterData } from "@/features/master-data/api";
import {
  createKpi,
  deleteKpi,
  generateKpiHistory,
  getKpiData,
  KpiDefinition,
  KpiDefinitionCreate,
  listKpis,
  startLive,
  stopLive,
} from "@/features/simulator/api";

// ── helpers ──────────────────────────────────────────────────────────────────

function toLocalDatetimeValue(iso: string): string {
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function defaultHistoryStart(): string {
  const d = new Date();
  d.setDate(d.getDate() - 7);
  d.setSeconds(0, 0);
  return d.toISOString().slice(0, 16);
}

function defaultHistoryEnd(): string {
  const d = new Date();
  d.setSeconds(0, 0);
  return d.toISOString().slice(0, 16);
}

const EMPTY_FORM: Omit<KpiDefinitionCreate, "machine_id"> & { machine_id: number | null } = {
  machine_id: null,
  name: "",
  unit: "",
  min_value: 0,
  max_value: 100,
  history_start: defaultHistoryStart(),
  history_end: defaultHistoryEnd(),
  frequency_seconds: 60,
};

// ── main page ─────────────────────────────────────────────────────────────────

export function SimulatorPage() {
  const qc = useQueryClient();
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [showForm, setShowForm] = useState(false);

  const { data: kpis = [], isLoading } = useQuery({
    queryKey: ["simulator-kpis"],
    queryFn: () => listKpis(),
  });

  const selected = kpis.find((k) => k.id === selectedId) ?? null;

  function handleCreated(kpi: KpiDefinition) {
    qc.invalidateQueries({ queryKey: ["simulator-kpis"] });
    setSelectedId(kpi.id);
    setShowForm(false);
  }

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      {/* header */}
      <div className="flex items-center justify-between border-b bg-background px-6 py-3">
        <div className="flex items-center gap-2">
          <Activity className="h-5 w-5 text-muted-foreground" />
          <span className="text-base font-semibold">KPI Simulator</span>
          <span className="ml-2 rounded-full bg-slate-100 px-2 py-0.5 text-xs text-muted-foreground">
            {kpis.length} KPI{kpis.length !== 1 ? "s" : ""}
          </span>
        </div>
        <Button size="sm" onClick={() => { setShowForm(true); setSelectedId(null); }}>
          <Plus className="mr-1 h-4 w-4" />
          New KPI
        </Button>
      </div>

      <div className="flex min-h-0 flex-1 overflow-hidden">
        {/* left: kpi list */}
        <aside className="flex w-72 shrink-0 flex-col border-r bg-background">
          {isLoading ? (
            <div className="flex flex-1 items-center justify-center text-sm text-muted-foreground">Loading…</div>
          ) : kpis.length === 0 ? (
            <div className="flex flex-1 flex-col items-center justify-center gap-2 p-6 text-center text-sm text-muted-foreground">
              <Activity className="h-8 w-8 opacity-30" />
              No KPI definitions yet.
              <br />
              Click <strong>New KPI</strong> to create one.
            </div>
          ) : (
            <ul className="flex-1 overflow-y-auto p-2">
              {kpis.map((kpi) => (
                <KpiListItem
                  key={kpi.id}
                  kpi={kpi}
                  isSelected={kpi.id === selectedId}
                  onSelect={() => { setSelectedId(kpi.id); setShowForm(false); }}
                />
              ))}
            </ul>
          )}
        </aside>

        {/* right: detail / form */}
        <main className="min-h-0 flex-1 overflow-y-auto p-6">
          {showForm ? (
            <KpiForm onCreated={handleCreated} onCancel={() => setShowForm(false)} />
          ) : selected ? (
            <KpiDetail
              kpi={selected}
              onDeleted={() => { setSelectedId(null); qc.invalidateQueries({ queryKey: ["simulator-kpis"] }); }}
              onChanged={() => qc.invalidateQueries({ queryKey: ["simulator-kpis"] })}
            />
          ) : (
            <div className="flex h-full min-h-48 items-center justify-center rounded-md border border-dashed text-sm text-muted-foreground">
              Select a KPI from the list, or create a new one.
            </div>
          )}
        </main>
      </div>
    </div>
  );
}

// ── KPI list item ─────────────────────────────────────────────────────────────

function KpiListItem({ kpi, isSelected, onSelect }: { kpi: KpiDefinition; isSelected: boolean; onSelect: () => void }) {
  return (
    <li>
      <button
        type="button"
        onClick={onSelect}
        className={cn(
          "w-full rounded-md px-3 py-2.5 text-left text-sm transition-colors",
          isSelected ? "bg-accent text-accent-foreground font-medium" : "hover:bg-accent/60"
        )}
      >
        <div className="flex items-center justify-between gap-2">
          <span className="truncate font-medium">{kpi.name}</span>
          {kpi.is_live && (
            <span className="shrink-0 rounded-full bg-green-100 px-1.5 py-0.5 text-[10px] font-semibold uppercase text-green-700">
              Live
            </span>
          )}
        </div>
        <div className="mt-0.5 text-xs text-muted-foreground">
          {kpi.unit} · {kpi.min_value}–{kpi.max_value} · {kpi.data_point_count} pts
        </div>
      </button>
    </li>
  );
}

// ── KPI detail ────────────────────────────────────────────────────────────────

function KpiDetail({ kpi, onDeleted, onChanged }: { kpi: KpiDefinition; onDeleted: () => void; onChanged: () => void }) {
  const qc = useQueryClient();

  const generateMut = useMutation({
    mutationFn: () => generateKpiHistory(kpi.id),
    onSuccess: () => { onChanged(); qc.invalidateQueries({ queryKey: ["kpi-data", kpi.id] }); },
  });

  const startMut = useMutation({
    mutationFn: () => startLive(kpi.id),
    onSuccess: onChanged,
  });

  const stopMut = useMutation({
    mutationFn: () => stopLive(kpi.id),
    onSuccess: onChanged,
  });

  const deleteMut = useMutation({
    mutationFn: () => deleteKpi(kpi.id),
    onSuccess: onDeleted,
  });

  const { data: dataResp } = useQuery({
    queryKey: ["kpi-data", kpi.id],
    queryFn: () => getKpiData(kpi.id, 20),
    refetchInterval: kpi.is_live ? 5000 : false,
  });

  return (
    <div className="flex flex-col gap-6 max-w-2xl">
      {/* title */}
      <div className="flex items-start justify-between gap-4">
        <div>
          <h2 className="text-xl font-semibold">{kpi.name}</h2>
          <p className="text-sm text-muted-foreground">
            Machine ID #{kpi.machine_id} · {kpi.unit}
          </p>
        </div>
        <Button
          size="sm"
          variant="destructive"
          onClick={() => { if (confirm(`Delete KPI "${kpi.name}" and all its data?`)) deleteMut.mutate(); }}
          disabled={deleteMut.isPending}
        >
          <Trash2 className="mr-1 h-4 w-4" />
          Delete
        </Button>
      </div>

      {/* config summary */}
      <div className="grid grid-cols-2 gap-3 rounded-md border bg-slate-50 p-4 text-sm sm:grid-cols-3">
        <KvRow label="Range" value={`${kpi.min_value} – ${kpi.max_value} ${kpi.unit}`} />
        <KvRow label="Frequency" value={`${kpi.frequency_seconds}s`} />
        <KvRow label="Data points" value={String(kpi.data_point_count)} />
        <KvRow label="History start" value={toLocalDatetimeValue(kpi.history_start)} />
        <KvRow label="History end" value={toLocalDatetimeValue(kpi.history_end)} />
        <KvRow label="Live" value={kpi.is_live ? "Running" : "Stopped"} />
      </div>

      {/* actions */}
      <div className="flex flex-wrap gap-2">
        <Button
          variant="outline"
          size="sm"
          onClick={() => generateMut.mutate()}
          disabled={generateMut.isPending}
        >
          <RefreshCw className={cn("mr-1 h-4 w-4", generateMut.isPending && "animate-spin")} />
          {generateMut.isPending ? "Generating…" : "Generate History"}
        </Button>

        {kpi.is_live ? (
          <Button variant="outline" size="sm" onClick={() => stopMut.mutate()} disabled={stopMut.isPending}>
            <Square className="mr-1 h-4 w-4 fill-current" />
            Stop Live
          </Button>
        ) : (
          <Button variant="outline" size="sm" onClick={() => startMut.mutate()} disabled={startMut.isPending}>
            <Play className="mr-1 h-4 w-4 fill-current text-green-600" />
            Start Live
          </Button>
        )}
      </div>

      {generateMut.isError && (
        <p className="text-sm text-destructive">{(generateMut.error as Error).message}</p>
      )}

      {/* data preview */}
      <div>
        <h3 className="mb-2 text-sm font-medium text-muted-foreground">
          Latest data points ({dataResp?.total ?? 0} total)
        </h3>
        {!dataResp || dataResp.items.length === 0 ? (
          <div className="rounded-md border border-dashed p-6 text-center text-sm text-muted-foreground">
            No data yet. Click <strong>Generate History</strong> to populate.
          </div>
        ) : (
          <div className="overflow-hidden rounded-md border text-sm">
            <table className="w-full">
              <thead className="bg-slate-50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-2 text-left">Timestamp</th>
                  <th className="px-4 py-2 text-right">Value</th>
                </tr>
              </thead>
              <tbody>
                {dataResp.items.map((pt) => (
                  <tr key={pt.id} className="border-t hover:bg-slate-50">
                    <td className="px-4 py-1.5 tabular-nums">{new Date(pt.timestamp).toLocaleString()}</td>
                    <td className="px-4 py-1.5 text-right tabular-nums font-mono">
                      {pt.value} {kpi.unit}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

function KvRow({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs text-muted-foreground">{label}</dt>
      <dd className="mt-0.5 font-medium">{value}</dd>
    </div>
  );
}

// ── KPI create form ───────────────────────────────────────────────────────────

function KpiForm({ onCreated, onCancel }: { onCreated: (kpi: KpiDefinition) => void; onCancel: () => void }) {
  const [form, setForm] = useState({ ...EMPTY_FORM });

  // machine picker state
  const [selectedPlantId, setSelectedPlantId] = useState<number | null>(null);
  const [selectedMuId, setSelectedMuId] = useState<number | null>(null);
  const [selectedHptId, setSelectedHptId] = useState<number | null>(null);

  const { data: masterData } = useQuery({
    queryKey: ["master-data", "simulator-form"],
    queryFn: () => fetchMasterData(""),
  });
  const plants = masterData?.items ?? [];

  const selectedPlant = useMemo(() => plants.find((p) => p.id === selectedPlantId) ?? null, [plants, selectedPlantId]);
  const mus = selectedPlant?.manufacturing_units ?? [];
  const selectedMu = useMemo(() => mus.find((m) => m.id === selectedMuId) ?? null, [mus, selectedMuId]);
  const hpts = selectedMu?.hpts ?? [];
  const selectedHpt = useMemo(() => hpts.find((h) => h.id === selectedHptId) ?? null, [hpts, selectedHptId]);
  const machines = selectedHpt?.machines ?? [];

  const createMut = useMutation({
    mutationFn: () => createKpi(form as KpiDefinitionCreate),
    onSuccess: onCreated,
  });

  const valid =
    form.machine_id !== null &&
    form.name.trim().length >= 2 &&
    form.unit.trim().length >= 1 &&
    form.min_value < form.max_value &&
    form.history_start < form.history_end &&
    form.frequency_seconds >= 1;

  return (
    <div className="max-w-lg">
      <h2 className="mb-4 text-lg font-semibold">New KPI Definition</h2>

      <div className="flex flex-col gap-4">
        {/* Machine selector */}
        <fieldset className="rounded-md border p-3">
          <legend className="px-1 text-xs font-medium text-muted-foreground">Select Machine</legend>
          <div className="flex flex-col gap-2">
            <CascadeSelect
              label="Plant"
              value={selectedPlantId}
              placeholder="— select plant —"
              options={plants.map((p) => ({ value: p.id, label: `${p.code} · ${p.name}` }))}
              onChange={(v) => { setSelectedPlantId(v); setSelectedMuId(null); setSelectedHptId(null); setForm((f) => ({ ...f, machine_id: null })); }}
            />
            <CascadeSelect
              label="MU"
              value={selectedMuId}
              placeholder="— select MU —"
              disabled={!selectedPlantId}
              options={mus.map((m) => ({ value: m.id, label: `${m.code} · ${m.name}` }))}
              onChange={(v) => { setSelectedMuId(v); setSelectedHptId(null); setForm((f) => ({ ...f, machine_id: null })); }}
            />
            <CascadeSelect
              label="HPT"
              value={selectedHptId}
              placeholder="— select HPT —"
              disabled={!selectedMuId}
              options={hpts.map((h) => ({ value: h.id, label: `${h.code} · ${h.name}` }))}
              onChange={(v) => { setSelectedHptId(v); setForm((f) => ({ ...f, machine_id: null })); }}
            />
            <CascadeSelect
              label="Machine"
              value={form.machine_id}
              placeholder="— select machine —"
              disabled={!selectedHptId}
              options={machines.map((m) => ({ value: m.id, label: m.machine_id + (m.name ? ` · ${m.name}` : "") }))}
              onChange={(v) => setForm((f) => ({ ...f, machine_id: v }))}
            />
          </div>
        </fieldset>

        {/* KPI config */}
        <FormField label="KPI Name">
          <Input
            placeholder="e.g. OEE"
            value={form.name}
            onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))}
          />
        </FormField>

        <FormField label="Unit">
          <Input
            placeholder="e.g. %, ms, 件/小时"
            value={form.unit}
            onChange={(e) => setForm((f) => ({ ...f, unit: e.target.value }))}
          />
        </FormField>

        <div className="grid grid-cols-2 gap-3">
          <FormField label="Min Value">
            <Input
              type="number"
              value={form.min_value}
              onChange={(e) => setForm((f) => ({ ...f, min_value: Number(e.target.value) }))}
            />
          </FormField>
          <FormField label="Max Value">
            <Input
              type="number"
              value={form.max_value}
              onChange={(e) => setForm((f) => ({ ...f, max_value: Number(e.target.value) }))}
            />
          </FormField>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <FormField label="History Start">
            <Input
              type="datetime-local"
              value={form.history_start}
              onChange={(e) => setForm((f) => ({ ...f, history_start: e.target.value }))}
            />
          </FormField>
          <FormField label="History End">
            <Input
              type="datetime-local"
              value={form.history_end}
              onChange={(e) => setForm((f) => ({ ...f, history_end: e.target.value }))}
            />
          </FormField>
        </div>

        <FormField label="Frequency (seconds)">
          <Input
            type="number"
            min={1}
            value={form.frequency_seconds}
            onChange={(e) => setForm((f) => ({ ...f, frequency_seconds: Number(e.target.value) }))}
          />
        </FormField>

        {createMut.isError && (
          <p className="text-sm text-destructive">{(createMut.error as Error).message}</p>
        )}

        <div className="flex gap-2">
          <Button disabled={!valid || createMut.isPending} onClick={() => createMut.mutate()}>
            {createMut.isPending ? "Creating…" : "Create KPI"}
          </Button>
          <Button variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        </div>
      </div>
    </div>
  );
}

// ── small shared components ───────────────────────────────────────────────────

function FormField({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="flex flex-col gap-1">
      <Label className="text-xs text-muted-foreground">{label}</Label>
      {children}
    </div>
  );
}

function CascadeSelect({
  label,
  value,
  placeholder,
  options,
  disabled,
  onChange,
}: {
  label: string;
  value: number | null;
  placeholder: string;
  options: { value: number; label: string }[];
  disabled?: boolean;
  onChange: (v: number) => void;
}) {
  return (
    <div className="flex items-center gap-2">
      <span className="w-14 shrink-0 text-xs text-muted-foreground">{label}</span>
      <div className="relative flex-1">
        <select
          className="h-9 w-full appearance-none rounded-md border border-input bg-background px-3 pr-8 text-sm focus:outline-none focus:ring-2 focus:ring-ring disabled:cursor-not-allowed disabled:opacity-50"
          value={value ?? ""}
          disabled={disabled || options.length === 0}
          onChange={(e) => onChange(Number(e.target.value))}
        >
          <option value="" disabled>
            {placeholder}
          </option>
          {options.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
        <ChevronDown className="pointer-events-none absolute right-2 top-2.5 h-4 w-4 text-muted-foreground" />
      </div>
    </div>
  );
}

// need React for JSX
import React from "react";
