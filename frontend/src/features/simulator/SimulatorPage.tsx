import React, { ReactNode, useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Activity, ChevronDown, ChevronRight, CopyPlus, Edit, Factory, Gauge, Hash, Layers3, Play, Plus, RefreshCw, Square, Tags, Trash2, TriangleAlert, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";
import { fetchMasterData, HptItem, MachineItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";
import {
  createBusinessArea,
  createDerivedKpi,
  createKpi,
  AlarmPolicy,
  deleteBusinessArea,
  deleteKpi,
  DerivedKind,
  generateKpiHistory,
  getKpiData,
  KpiDefinition,
  KpiDefinitionCreate,
  KpiManualFrequency,
  KpiOwnerKind,
  KpiPattern,
  KpiReplicateResult,
  KpiSourceType,
  KpiThresholdInput,
  KpiValueType,
  listAlarmThresholds,
  getEvalConfig,
  updateEvalConfig,
  listBusinessAreas,
  listKpis,
  listSubtreeCandidates,
  massCreateToChildren,
  startLive,
  stopLive,
  SubtreeCandidate,
  TemporalPeriod,
  updateBusinessArea,
  updateKpi,
  updateDerivedKpi,
  upsertAlarmThreshold,
  upsertManualThreshold,
} from "@/features/simulator/api";
import { findEntryFormForDataPoint } from "@/features/manual-forms/builtins";
import {
  AlarmPolicySection,
  policyFromThreshold,
  policyIsValid,
} from "@/features/simulator/AlarmPolicySection";

type KpiFormState = Omit<KpiDefinitionCreate, "owner_id"> & { owner_id: number | null };

const EMPTY_FORM: KpiFormState = {
  owner_kind: "machine",
  owner_id: null,
  data_business_area_id: null,
  name: "",
  unit: "",
  min_value: 0,
  max_value: 100,
  value_type: "decimal",
  higher_better: true,
  history_start: defaultHistoryStart(),
  history_end: defaultHistoryEnd(),
  frequency_seconds: 3600,
  pattern: "random_walk",
  source_type: "automatic",
  is_simulated: true,
  data_hub_topic: "",
  manual_frequency: "daily",
};

function defaultHistoryStart(): string {
  const d = new Date();
  d.setDate(d.getDate() - 7);
  d.setSeconds(0, 0);
  return toDatetimeLocalValue(d.toISOString());
}

function defaultHistoryEnd(): string {
  const d = new Date();
  d.setSeconds(0, 0);
  return toDatetimeLocalValue(d.toISOString());
}

function toDatetimeLocalValue(iso: string): string {
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function toApiDatetime(value: string): string {
  return new Date(value).toISOString();
}

function formatFrequency(seconds: number): string {
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);
  const parts = [];
  if (hours > 0) parts.push(`${hours}h`);
  if (minutes > 0) parts.push(`${minutes}m`);
  return parts.length ? parts.join(" ") : "1m";
}

function patternLabel(pattern: KpiPattern): string {
  return pattern === "pure_random" ? "Pure random" : "Random walk";
}

function valueTypeLabel(valueType: KpiValueType): string {
  return valueType === "integer" ? "Integer" : "Decimal";
}

function manualFrequencyLabel(freq: KpiManualFrequency | null): string {
  switch (freq) {
    case "shift":
      return "Per shift";
    case "weekly":
      return "Weekly";
    case "monthly":
      return "Monthly";
    case "daily":
      return "Daily";
    default:
      return "—";
  }
}

function formatKpiValue(value: number, valueType: KpiValueType): string {
  return valueType === "integer" ? String(Math.round(value)) : String(value);
}

function formatRelativeTime(iso: string): string {
  const then = new Date(iso).getTime();
  const diffSec = Math.round((Date.now() - then) / 1000);
  if (diffSec < 5) return "just now";
  if (diffSec < 60) return `${diffSec}s ago`;
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  return new Date(iso).toLocaleDateString();
}

function hasIntegerValueInRange(minValue: number, maxValue: number): boolean {
  return Math.ceil(minValue) <= Math.floor(maxValue);
}

function findOwnerDisplayName(
  plants: Awaited<ReturnType<typeof fetchMasterData>>["items"],
  kpi: Pick<KpiDefinition, "owner_kind" | "plant_id" | "manufacturing_unit_id" | "hpt_id" | "machine_id">,
): string {
  for (const plant of plants) {
    if (kpi.owner_kind === "plant" && plant.id === kpi.plant_id) return `Plant · ${plant.name}`;
    for (const mu of plant.manufacturing_units) {
      if (kpi.owner_kind === "mu" && mu.id === kpi.manufacturing_unit_id) return `MU · ${mu.name}`;
      for (const hpt of mu.hpts) {
        if (kpi.owner_kind === "hpt" && hpt.id === kpi.hpt_id) return `HPT · ${hpt.name}`;
        const machine = hpt.machines.find((item: MachineItem) => item.id === kpi.machine_id);
        if (kpi.owner_kind === "machine" && machine) return `Machine · ${machine.name || machine.machine_id}`;
      }
    }
  }
  return `${kpi.owner_kind} #${ownerId(kpi)}`;
}

function ownerId(kpi: Pick<KpiDefinition, "owner_kind" | "plant_id" | "manufacturing_unit_id" | "hpt_id" | "machine_id">): number | null {
  if (kpi.owner_kind === "plant") return kpi.plant_id;
  if (kpi.owner_kind === "mu") return kpi.manufacturing_unit_id;
  if (kpi.owner_kind === "hpt") return kpi.hpt_id;
  return kpi.machine_id;
}

export function SimulatorPage() {
  const [tab, setTab] = useState<"kpis" | "business-areas" | "eval">("kpis");

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <div className="flex items-center gap-1 border-b bg-background px-6 pt-3">
        <TabButton active={tab === "kpis"} onClick={() => setTab("kpis")} icon={Activity} label="Data Connection" />
        <TabButton
          active={tab === "business-areas"}
          onClick={() => setTab("business-areas")}
          icon={Tags}
          label="Data Business Area"
        />
        <TabButton
          active={tab === "eval"}
          onClick={() => setTab("eval")}
          icon={Gauge}
          label="CM Effectiveness"
        />
      </div>
      {tab === "kpis" ? <KpiSimulatorTab /> : tab === "business-areas" ? <BusinessAreaTab /> : <EvalConfigTab />}
    </div>
  );
}

function TabButton({
  active,
  onClick,
  icon: Icon,
  label,
}: {
  active: boolean;
  onClick: () => void;
  icon: typeof Activity;
  label: string;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "flex items-center gap-2 border-b-2 px-4 py-2 text-sm font-medium transition-colors",
        active
          ? "border-[#004ea8] text-[#004ea8]"
          : "border-transparent text-muted-foreground hover:text-foreground"
      )}
    >
      <Icon className="h-4 w-4" />
      {label}
    </button>
  );
}

type SimSelection = { kind: KpiOwnerKind; id: number };

type SelfCounts = {
  plant: Map<number, number>;
  mu: Map<number, number>;
  hpt: Map<number, number>;
  machine: Map<number, number>;
};

function buildSelfCounts(kpis: KpiDefinition[]): SelfCounts {
  const counts: SelfCounts = { plant: new Map(), mu: new Map(), hpt: new Map(), machine: new Map() };
  const bump = (map: Map<number, number>, id: number | null) => {
    if (id != null) map.set(id, (map.get(id) ?? 0) + 1);
  };
  for (const kpi of kpis) {
    if (kpi.owner_kind === "plant") bump(counts.plant, kpi.plant_id);
    else if (kpi.owner_kind === "mu") bump(counts.mu, kpi.manufacturing_unit_id);
    else if (kpi.owner_kind === "hpt") bump(counts.hpt, kpi.hpt_id);
    else if (kpi.owner_kind === "machine") bump(counts.machine, kpi.machine_id);
  }
  return counts;
}

function machineTotal(counts: SelfCounts, machine: MachineItem): number {
  return counts.machine.get(machine.id) ?? 0;
}

// Counts are per-level (self only) — a node shows just the data points defined on
// it, not those of its descendants.
function hptTotal(counts: SelfCounts, hpt: HptItem): number {
  return counts.hpt.get(hpt.id) ?? 0;
}

function muTotal(counts: SelfCounts, mu: ManufacturingUnitItem): number {
  return counts.mu.get(mu.id) ?? 0;
}

function plantTotal(counts: SelfCounts, plant: PlantItem): number {
  return counts.plant.get(plant.id) ?? 0;
}

function childKindOf(ownerKind: KpiOwnerKind): KpiOwnerKind {
  if (ownerKind === "plant") return "mu";
  if (ownerKind === "mu") return "hpt";
  return "machine";
}

function childKindLabel(kind: KpiOwnerKind): string {
  if (kind === "mu") return "MU(s)";
  if (kind === "hpt") return "HPT(s)";
  if (kind === "machine") return "machine(s)";
  return "plant(s)";
}

function ownerForSelection(
  plants: PlantItem[],
  selection: SimSelection | null,
): { kind: KpiOwnerKind; id: number; label: string } | null {
  if (!selection) return null;
  for (const plant of plants) {
    if (selection.kind === "plant" && plant.id === selection.id)
      return { kind: "plant", id: plant.id, label: `Plant · ${plant.name}` };
    for (const mu of plant.manufacturing_units) {
      if (selection.kind === "mu" && mu.id === selection.id)
        return { kind: "mu", id: mu.id, label: `MU · ${mu.name}` };
      for (const hpt of mu.hpts) {
        if (selection.kind === "hpt" && hpt.id === selection.id)
          return { kind: "hpt", id: hpt.id, label: `HPT · ${hpt.name}` };
        for (const machine of hpt.machines) {
          if (selection.kind === "machine" && machine.id === selection.id)
            return { kind: "machine", id: machine.id, label: `Machine · ${machine.machine_id}` };
        }
      }
    }
  }
  return null;
}

function KpiSimulatorTab() {
  const qc = useQueryClient();
  const [selection, setSelection] = useState<SimSelection | null>(null);
  const [selectedKpiId, setSelectedKpiId] = useState<number | null>(null);
  const [mode, setMode] = useState<"create" | "detail" | "edit" | "mass-create" | "derived">("detail");

  const { data: masterData, isLoading: treeLoading } = useQuery({
    queryKey: ["master-data", "simulator-tree"],
    queryFn: () => fetchMasterData(""),
  });
  const plants = masterData?.items ?? [];

  const { data: allKpis = [] } = useQuery({
    queryKey: ["simulator-kpis", "all-counts"],
    queryFn: () => listKpis(),
  });
  const selfCounts = useMemo(() => buildSelfCounts(allKpis), [allKpis]);

  const { data: businessAreas = [] } = useQuery({
    queryKey: ["simulator-business-areas", true],
    queryFn: () => listBusinessAreas(true),
  });
  const businessAreaNameById = useMemo(() => {
    const map = new Map<number, string>();
    for (const area of businessAreas) map.set(area.id, area.name);
    return map;
  }, [businessAreas]);

  useEffect(() => {
    if (!selection && plants.length > 0) setSelection({ kind: "plant", id: plants[0].id });
  }, [plants, selection]);

  const owner = useMemo(() => ownerForSelection(plants, selection), [plants, selection]);

  const { data: kpis = [], isLoading: kpisLoading } = useQuery({
    queryKey: owner ? ["simulator-kpis", owner.kind, owner.id] : ["simulator-kpis", "none"],
    queryFn: () => (owner ? listKpis({ owner_kind: owner.kind, owner_id: owner.id }) : Promise.resolve([])),
    enabled: !!owner,
    refetchInterval: (query) =>
      (query.state.data ?? []).some((k) => k.is_live) ? 5000 : false,
  });

  const selectedKpi = kpis.find((k) => k.id === selectedKpiId) ?? null;

  function refreshKpis() {
    qc.invalidateQueries({ queryKey: ["simulator-kpis"] });
  }

  function handleSelectNode(next: SimSelection) {
    setSelection(next);
    setSelectedKpiId(null);
    setMode("detail");
  }

  return (
    <div className="flex min-h-0 flex-1 overflow-hidden">
      <aside className="flex w-[20rem] shrink-0 flex-col border-r bg-background">
        <div className="border-b px-4 py-3 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
          Production Hierarchy
        </div>
        <div className="min-h-0 flex-1 space-y-2 overflow-y-auto p-2">
          {treeLoading ? (
            <div className="p-4 text-sm text-muted-foreground">Loading...</div>
          ) : plants.length === 0 ? (
            <div className="p-4 text-sm text-muted-foreground">
              No master data. Create the hierarchy in Master Data first.
            </div>
          ) : (
            plants.map((plant) => (
              <SimulatorTree key={plant.id} plant={plant} selection={selection} counts={selfCounts} onSelect={handleSelectNode} />
            ))
          )}
        </div>
      </aside>

      <div className="flex min-w-[18rem] flex-1 flex-col border-r bg-slate-50">
        <div className="flex items-center justify-between gap-2 border-b bg-background px-4 py-3">
          <div className="min-w-0">
            <div className="text-[11px] uppercase tracking-wide text-muted-foreground">Data on</div>
            <div className="truncate text-sm font-semibold">{owner ? owner.label : "—"}</div>
          </div>
          <div className="flex shrink-0 items-center gap-2">
            {owner && owner.kind !== "machine" ? (
              <Button
                size="sm"
                variant="outline"
                title={`Create data on every ${childKindLabel(childKindOf(owner.kind))} under this node`}
                onClick={() => {
                  setSelectedKpiId(null);
                  setMode("mass-create");
                }}
              >
                <CopyPlus className="mr-1 h-4 w-4" />
                Mass to sub-level
              </Button>
            ) : null}
            {owner ? (
              <Button
                size="sm"
                variant="outline"
                title="Create a derived data point (roll-up of sources below, or a period aggregation of a source on this node)"
                onClick={() => {
                  setSelectedKpiId(null);
                  setMode("derived");
                }}
              >
                <Layers3 className="mr-1 h-4 w-4" />
                New derived
              </Button>
            ) : null}
            <Button
              size="sm"
              disabled={!owner}
              onClick={() => {
                setSelectedKpiId(null);
                setMode("create");
              }}
            >
              <Plus className="mr-1 h-4 w-4" />
              New
            </Button>
          </div>
        </div>
        <div className="min-h-0 flex-1 overflow-y-auto p-2">
          {!owner ? (
            <div className="p-4 text-sm text-muted-foreground">Select a node from the hierarchy.</div>
          ) : kpisLoading ? (
            <div className="p-4 text-sm text-muted-foreground">Loading...</div>
          ) : kpis.length === 0 ? (
            <div className="flex flex-col items-center justify-center gap-2 p-6 text-center text-sm text-muted-foreground">
              <Activity className="h-8 w-8 opacity-30" />
              No data on this node.
              <br />
              Click <strong>New</strong> to add one.
            </div>
          ) : (
            <ul className="space-y-1">
              {kpis.map((kpi) => (
                <KpiListItem
                  key={kpi.id}
                  kpi={kpi}
                  businessAreaName={
                    kpi.data_business_area_id != null
                      ? businessAreaNameById.get(kpi.data_business_area_id) ?? null
                      : null
                  }
                  isSelected={kpi.id === selectedKpiId}
                  onSelect={() => {
                    setSelectedKpiId(kpi.id);
                    setMode("detail");
                  }}
                />
              ))}
            </ul>
          )}
        </div>
      </div>

      <main className="min-h-0 min-w-[20rem] flex-[1.4] overflow-y-auto p-6">
        {mode === "create" && owner ? (
          <KpiForm
            fixedOwner={owner}
            onSaved={(kpi) => {
              refreshKpis();
              setSelectedKpiId(kpi.id);
              setMode("detail");
            }}
            onCancel={() => setMode("detail")}
          />
        ) : mode === "mass-create" && owner ? (
          <KpiForm
            fixedOwner={owner}
            massToChildren
            onMassCreated={(result) => {
              refreshKpis();
              setMode("detail");
              const target = childKindLabel(result.child_kind);
              alert(
                result.created > 0
                  ? `Created this data point on ${result.created} ${target}.`
                  : `No ${target} to create on.`
              );
            }}
            onCancel={() => setMode("detail")}
          />
        ) : mode === "derived" && owner ? (
          <DerivedKpiForm
            owner={owner}
            onSaved={(kpi) => {
              refreshKpis();
              setSelectedKpiId(kpi.id);
              setMode("detail");
            }}
            onCancel={() => setMode("detail")}
          />
        ) : mode === "edit" && selectedKpi && owner ? (
          selectedKpi.computation_kind === "rollup" || selectedKpi.computation_kind === "temporal" ? (
            <DerivedKpiForm
              owner={owner}
              existing={selectedKpi}
              onSaved={(kpi) => {
                refreshKpis();
                setSelectedKpiId(kpi.id);
                setMode("detail");
              }}
              onCancel={() => setMode("detail")}
            />
          ) : (
            <KpiForm
              existing={selectedKpi}
              onSaved={(kpi) => {
                refreshKpis();
                setSelectedKpiId(kpi.id);
                setMode("detail");
              }}
              onCancel={() => setMode("detail")}
            />
          )
        ) : selectedKpi ? (
          <KpiDetail
            kpi={selectedKpi}
            onEdit={() => setMode("edit")}
            onChanged={refreshKpis}
            onDeleted={() => {
              setSelectedKpiId(null);
              setMode("detail");
              refreshKpis();
            }}
          />
        ) : (
          <div className="flex h-full min-h-48 items-center justify-center rounded-md border border-dashed text-sm text-muted-foreground">
            Select data from the list, or create new data on this node.
          </div>
        )}
      </main>
    </div>
  );
}

function SimulatorTree({
  plant,
  selection,
  counts,
  onSelect,
}: {
  plant: PlantItem;
  selection: SimSelection | null;
  counts: SelfCounts;
  onSelect: (selection: SimSelection) => void;
}) {
  const [collapsed, setCollapsed] = useState<Record<string, boolean>>({});

  function isExpanded(key: string) {
    return collapsed[key] === undefined ? true : !collapsed[key];
  }
  function toggle(key: string) {
    setCollapsed((current) => ({ ...current, [key]: isExpanded(key) }));
  }

  const plantKey = `plant:${plant.id}`;

  function renderMachine(machine: MachineItem) {
    return (
      <SimTreeButton
        key={machine.id}
        icon={<Hash className="h-4 w-4" />}
        label={machine.machine_id}
        count={machineTotal(counts, machine)}
        active={selection?.kind === "machine" && selection.id === machine.id}
        hasChildren={false}
        expanded={false}
        onToggle={() => {}}
        onClick={() => onSelect({ kind: "machine", id: machine.id })}
      />
    );
  }

  function renderHpt(hpt: HptItem) {
    const key = `hpt:${hpt.id}`;
    return (
      <div key={hpt.id}>
        <SimTreeButton
          icon={<Users className="h-4 w-4" />}
          label={hpt.name}
          count={hptTotal(counts, hpt)}
          active={selection?.kind === "hpt" && selection.id === hpt.id}
          hasChildren={hpt.machines.length > 0}
          expanded={isExpanded(key)}
          onToggle={() => toggle(key)}
          onClick={() => onSelect({ kind: "hpt", id: hpt.id })}
        />
        {isExpanded(key) && hpt.machines.length > 0 ? (
          <div className="ml-4 mt-1 space-y-1 border-l pl-2">{hpt.machines.map(renderMachine)}</div>
        ) : null}
      </div>
    );
  }

  function renderMu(mu: ManufacturingUnitItem) {
    const key = `mu:${mu.id}`;
    return (
      <div key={mu.id}>
        <SimTreeButton
          icon={<Layers3 className="h-4 w-4" />}
          label={mu.name}
          count={muTotal(counts, mu)}
          active={selection?.kind === "mu" && selection.id === mu.id}
          hasChildren={mu.hpts.length > 0}
          expanded={isExpanded(key)}
          onToggle={() => toggle(key)}
          onClick={() => onSelect({ kind: "mu", id: mu.id })}
        />
        {isExpanded(key) && mu.hpts.length > 0 ? (
          <div className="ml-4 mt-1 space-y-1 border-l pl-2">{mu.hpts.map(renderHpt)}</div>
        ) : null}
      </div>
    );
  }

  return (
    <div className="rounded-md border bg-card p-2">
      <SimTreeButton
        icon={<Factory className="h-4 w-4" />}
        label={plant.name}
        count={plantTotal(counts, plant)}
        active={selection?.kind === "plant" && selection.id === plant.id}
        hasChildren={plant.manufacturing_units.length > 0}
        expanded={isExpanded(plantKey)}
        onToggle={() => toggle(plantKey)}
        onClick={() => onSelect({ kind: "plant", id: plant.id })}
      />
      {isExpanded(plantKey) && plant.manufacturing_units.length > 0 ? (
        <div className="ml-4 mt-1 space-y-1 border-l pl-2">{plant.manufacturing_units.map(renderMu)}</div>
      ) : null}
    </div>
  );
}

function SimTreeButton({
  icon,
  label,
  count,
  active,
  hasChildren,
  expanded,
  onToggle,
  onClick,
}: {
  icon: ReactNode;
  label: string;
  count: number;
  active: boolean;
  hasChildren: boolean;
  expanded: boolean;
  onToggle: () => void;
  onClick: () => void;
}) {
  return (
    <div
      className={cn(
        "flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-left text-sm transition-colors hover:bg-accent",
        active && "bg-accent font-medium text-accent-foreground"
      )}
    >
      {hasChildren ? (
        <button
          type="button"
          aria-label={expanded ? "Collapse" : "Expand"}
          aria-expanded={expanded}
          onClick={(event) => {
            event.stopPropagation();
            onToggle();
          }}
          className="shrink-0 rounded-sm text-muted-foreground hover:bg-background/80 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          {expanded ? <ChevronDown className="h-3.5 w-3.5" /> : <ChevronRight className="h-3.5 w-3.5" />}
        </button>
      ) : (
        <span className="h-3.5 w-3.5 shrink-0" />
      )}
      <button type="button" onClick={onClick} title={`${label} · ${count} data`} className="flex min-w-0 flex-1 items-center gap-2 text-left">
        <span className="shrink-0 text-muted-foreground">{icon}</span>
        <span className="min-w-0 flex-1 truncate">{label}</span>
        <span
          className={cn(
            "shrink-0 rounded-full px-1.5 py-0.5 text-[11px] tabular-nums",
            count > 0 ? "bg-[#004ea8]/10 text-[#004ea8]" : "bg-slate-100 text-slate-400"
          )}
          title={`${count} data record${count === 1 ? "" : "s"}`}
        >
          {count}
        </span>
      </button>
    </div>
  );
}

function KpiListItem({
  kpi,
  businessAreaName,
  isSelected,
  onSelect,
}: {
  kpi: KpiDefinition;
  businessAreaName: string | null;
  isSelected: boolean;
  onSelect: () => void;
}) {
  const isManual = kpi.source_type === "manual";
  const isComputed = kpi.source_type === "computed";
  return (
    <li>
      <button
        type="button"
        onClick={onSelect}
        className={cn(
          "flex w-full flex-col gap-1 rounded-md px-2 py-1.5 text-left text-xs transition-colors",
          isSelected ? "bg-accent text-accent-foreground font-medium" : "hover:bg-accent/60"
        )}
      >
        <div className="flex w-full items-center gap-2">
          <span className="min-w-0 flex-1 truncate font-medium">{kpi.name}</span>
          {businessAreaName ? (
            <span className="inline-flex max-w-[5rem] shrink-0 items-center gap-1 truncate rounded-full bg-[#004ea8]/10 px-1.5 py-0.5 text-[10px] font-medium text-[#004ea8]">
              <Tags className="h-3 w-3 shrink-0" />
              <span className="truncate">{businessAreaName}</span>
            </span>
          ) : null}
          <span
            className={cn(
              "shrink-0 rounded-full px-1.5 py-0.5 text-[10px] font-semibold uppercase",
              isComputed
                ? "bg-violet-100 text-violet-700"
                : isManual
                ? "bg-amber-100 text-amber-700"
                : "bg-slate-100 text-slate-600"
            )}
          >
            {isComputed
              ? kpi.computation_kind === "temporal"
                ? "Aggregation"
                : "Roll-up"
              : isManual
              ? "Manual"
              : "Auto"}
          </span>
          <span
            className={cn(
              "shrink-0 rounded-full px-1.5 py-0.5 text-[10px] font-semibold uppercase",
              kpi.is_live ? "bg-green-100 text-green-700" : "bg-muted text-muted-foreground"
            )}
          >
            {kpi.is_live ? "Live" : "Off"}
          </span>
        </div>
        {kpi.latest_value != null && kpi.latest_timestamp ? (
          <div className="flex w-full items-baseline justify-between gap-2 text-[10px] text-muted-foreground">
            <span className="font-semibold tabular-nums text-slate-700">
              {formatKpiValue(kpi.latest_value, kpi.value_type)}
              {kpi.unit ? <span className="ml-0.5 font-normal text-muted-foreground">{kpi.unit}</span> : null}
            </span>
            <span className="shrink-0 tabular-nums">{formatRelativeTime(kpi.latest_timestamp)}</span>
          </div>
        ) : (
          <div className="text-[10px] text-muted-foreground">No data yet</div>
        )}
      </button>
    </li>
  );
}

function KpiDetail({
  kpi,
  onEdit,
  onDeleted,
  onChanged,
}: {
  kpi: KpiDefinition;
  onEdit: () => void;
  onDeleted: () => void;
  onChanged: () => void;
}) {
  const qc = useQueryClient();

  const generateMut = useMutation({
    mutationFn: () => generateKpiHistory(kpi.id),
    onSuccess: () => {
      onChanged();
      qc.invalidateQueries({ queryKey: ["kpi-data", kpi.id] });
    },
  });

  const startMut = useMutation({
    mutationFn: () => startLive(kpi.id),
    onSuccess: (updated) => {
      qc.setQueryData<KpiDefinition[]>(["simulator-kpis"], (items) =>
        items?.map((item) => (item.id === updated.id ? updated : item))
      );
      qc.invalidateQueries({ queryKey: ["kpi-data", kpi.id] });
      onChanged();
    },
  });
  const stopMut = useMutation({
    mutationFn: () => stopLive(kpi.id),
    onSuccess: (updated) => {
      qc.setQueryData<KpiDefinition[]>(["simulator-kpis"], (items) =>
        items?.map((item) => (item.id === updated.id ? updated : item))
      );
      onChanged();
    },
  });
  const deleteMut = useMutation({ mutationFn: () => deleteKpi(kpi.id), onSuccess: onDeleted });

  const { data: dataResp } = useQuery({
    queryKey: ["kpi-data", kpi.id],
    queryFn: () => getKpiData(kpi.id, 5),
    refetchInterval: kpi.is_live ? 5000 : false,
  });
  const { data: masterData } = useQuery({
    queryKey: ["master-data", "simulator-machine-label"],
    queryFn: () => fetchMasterData(""),
  });
  const { data: businessAreas = [] } = useQuery({
    queryKey: ["simulator-business-areas-all"],
    queryFn: () => listBusinessAreas(true),
  });
  const ownerDisplayName = findOwnerDisplayName(masterData?.items ?? [], kpi);
  const businessAreaName =
    kpi.data_business_area_id != null
      ? businessAreas.find((a) => a.id === kpi.data_business_area_id)?.name ?? "—"
      : "—";
  const simulated = kpi.source_type === "automatic" && kpi.is_simulated;

  return (
    <div className="flex max-w-2xl flex-col gap-6">
      <div className="flex items-start justify-between gap-4">
        <div>
          <h2 className="text-xl font-semibold">{kpi.name}</h2>
          <p className="text-sm text-muted-foreground">
            {ownerDisplayName} · {kpi.unit}
          </p>
        </div>
        <div className="flex gap-2">
          <Button size="sm" variant="outline" onClick={onEdit}>
            <Edit className="mr-1 h-4 w-4" />
            Edit
          </Button>
          <Button
            size="sm"
            variant="destructive"
            onClick={() => {
              if (confirm(`Delete KPI "${kpi.name}" and all its data?`)) deleteMut.mutate();
            }}
            disabled={deleteMut.isPending}
          >
            <Trash2 className="mr-1 h-4 w-4" />
            Delete
          </Button>
        </div>
      </div>


      <div className="grid grid-cols-2 gap-3 rounded-md border bg-slate-50 p-4 text-sm sm:grid-cols-3">
        <KvRow
          label="Source type"
          value={
            kpi.source_type === "manual"
              ? "Manual input"
              : kpi.source_type === "computed"
              ? kpi.computation_kind === "temporal"
                ? "Computed (aggregation)"
                : "Computed (roll-up)"
              : "Automatic"
          }
        />
        {kpi.source_type === "automatic" ? (
          <KvRow label="Data mode" value={kpi.is_simulated ? "Simulated" : "Plant Data Hub"} />
        ) : null}
        {kpi.source_type === "manual" ? (
          <KvRow label="Collection frequency" value={manualFrequencyLabel(kpi.manual_frequency)} />
        ) : null}
        {kpi.source_type === "manual" ? (
          <KvRow
            label="Entry form"
            value={(() => {
              const form = findEntryFormForDataPoint(kpi.name);
              return form ? (
                <Link to={form.route} className="text-primary underline-offset-2 hover:underline">
                  {form.name}
                </Link>
              ) : (
                <span className="text-muted-foreground">—</span>
              );
            })()}
          />
        ) : null}
        <KvRow label="Data business area" value={businessAreaName} />
        {simulated ? (
          <>
            <KvRow label="Range" value={`${kpi.min_value} - ${kpi.max_value} ${kpi.unit}`} />
            <KvRow label="Value type" value={valueTypeLabel(kpi.value_type)} />
            <KvRow label="Better direction" value={kpi.higher_better ? "Higher is better" : "Lower is better"} />
            <KvRow label="Pattern" value={patternLabel(kpi.pattern)} />
            <KvRow label="Frequency" value={formatFrequency(kpi.frequency_seconds)} />
            <KvRow label="Data points" value={String(kpi.data_point_count)} />
            <KvRow label="History start" value={toDatetimeLocalValue(kpi.history_start)} />
            <KvRow label="History end" value={toDatetimeLocalValue(kpi.history_end)} />
            <KvRow label="Live" value={kpi.is_live ? "Running" : "Stopped"} />
          </>
        ) : null}
        {kpi.source_type === "automatic" && !kpi.is_simulated ? (
          <KvRow label="Plant Data Hub Topic" value={kpi.data_hub_topic || "—"} />
        ) : null}
      </div>

      {kpi.source_type === "manual" || kpi.source_type === "computed" ? (
        <ManualThresholdEditor kpi={kpi} />
      ) : null}

      {kpi.source_type === "manual" ? (
        <div>
          <h3 className="mb-2 text-sm font-medium text-muted-foreground">
            Latest data points ({dataResp?.total ?? 0} total)
          </h3>
          {!dataResp || dataResp.items.length === 0 ? (
            <div className="rounded-md border border-dashed p-6 text-center text-sm text-muted-foreground">
              No data yet. Values entered through Manual Forms will appear here.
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
                      <td className="px-4 py-1.5 text-right font-mono tabular-nums">
                        {formatKpiValue(pt.value, kpi.value_type)} {kpi.unit}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      ) : null}

      {simulated ? (
        <>
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="sm" onClick={() => generateMut.mutate()} disabled={generateMut.isPending}>
              <RefreshCw className={cn("mr-1 h-4 w-4", generateMut.isPending && "animate-spin")} />
              {generateMut.isPending ? "Generating..." : "Generate History"}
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

          {generateMut.isError ? <p className="text-sm text-destructive">{(generateMut.error as Error).message}</p> : null}
          {startMut.isError ? <p className="text-sm text-destructive">{(startMut.error as Error).message}</p> : null}
          {stopMut.isError ? <p className="text-sm text-destructive">{(stopMut.error as Error).message}</p> : null}

          <AlarmThresholdEditor kpi={kpi} />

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
                        <td className="px-4 py-1.5 text-right font-mono tabular-nums">
                          {formatKpiValue(pt.value, kpi.value_type)} {kpi.unit}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      ) : null}
    </div>
  );
}

export function KpiForm({
  existing,
  fixedOwner,
  massToChildren = false,
  onSaved,
  onMassCreated,
  onCancel,
}: {
  existing?: KpiDefinition;
  fixedOwner?: { kind: KpiOwnerKind; id: number; label: string };
  massToChildren?: boolean;
  onSaved?: (kpi: KpiDefinition) => void;
  onMassCreated?: (result: KpiReplicateResult) => void;
  onCancel: () => void;
}) {
  const initialForm = existing
    ? {
        owner_kind: existing.owner_kind,
        owner_id: ownerId(existing),
        data_business_area_id: existing.data_business_area_id,
        name: existing.name,
        unit: existing.unit,
        min_value: existing.min_value,
        max_value: existing.max_value,
        value_type: existing.value_type,
        higher_better: existing.higher_better,
        history_start: toDatetimeLocalValue(existing.history_start),
        history_end: toDatetimeLocalValue(existing.history_end),
        frequency_seconds: existing.frequency_seconds,
        pattern: existing.pattern,
        source_type: existing.source_type,
        is_simulated: existing.is_simulated,
        data_hub_topic: existing.data_hub_topic ?? "",
        manual_frequency: existing.manual_frequency ?? "daily",
      }
    : { ...EMPTY_FORM, owner_kind: fixedOwner?.kind ?? EMPTY_FORM.owner_kind, owner_id: fixedOwner?.id ?? EMPTY_FORM.owner_id };
  const [form, setForm] = useState<KpiFormState>(initialForm);

  const { data: businessAreas = [] } = useQuery({
    queryKey: ["simulator-business-areas"],
    queryFn: () => listBusinessAreas(false),
  });

  const [selectedPlantId, setSelectedPlantId] = useState<number | null>(null);
  const [selectedMuId, setSelectedMuId] = useState<number | null>(null);
  const [selectedHptId, setSelectedHptId] = useState<number | null>(null);

  const { data: masterData } = useQuery({
    queryKey: ["master-data", "simulator-form"],
    queryFn: () => fetchMasterData(""),
    enabled: !existing && !fixedOwner,
  });
  const plants = masterData?.items ?? [];
  const selectedPlant = useMemo(() => plants.find((p) => p.id === selectedPlantId) ?? null, [plants, selectedPlantId]);
  const mus = selectedPlant?.manufacturing_units ?? [];
  const selectedMu = useMemo(() => mus.find((m) => m.id === selectedMuId) ?? null, [mus, selectedMuId]);
  const hpts = selectedMu?.hpts ?? [];
  const selectedHpt = useMemo(() => hpts.find((h) => h.id === selectedHptId) ?? null, [hpts, selectedHptId]);
  const machines = selectedHpt?.machines ?? [];

  const isAutomatic = form.source_type === "automatic";
  const requiresSim = isAutomatic && form.is_simulated;

  const qc = useQueryClient();

  // Optional two-level (yellow/red) alarm threshold maintained with a new data point.
  const [thWarnLow, setThWarnLow] = useState<string>("");
  const [thWarnHigh, setThWarnHigh] = useState<string>("");
  const [thCritLow, setThCritLow] = useState<string>("");
  const [thCritHigh, setThCritHigh] = useState<string>("");
  const [thEnabled, setThEnabled] = useState<boolean>(true);

  const parseNum = (v: string) => (v.trim() === "" ? null : Number(v));
  const thWarnLowVal = parseNum(thWarnLow);
  const thWarnHighVal = parseNum(thWarnHigh);
  const thCritLowVal = parseNum(thCritLow);
  const thCritHighVal = parseNum(thCritHigh);

  const thManualNaN = [thWarnLowVal, thWarnHighVal, thCritLowVal, thCritHighVal].some(
    (v) => v !== null && Number.isNaN(v)
  );
  const thWarnOrderBad = thWarnLowVal !== null && thWarnHighVal !== null && thWarnLowVal >= thWarnHighVal;
  const thCritOrderBad = thCritLowVal !== null && thCritHighVal !== null && thCritLowVal >= thCritHighVal;
  const thManualInvalid = thManualNaN || thWarnOrderBad || thCritOrderBad;

  // Both manual and automatic/simulated data points use the two-level threshold.
  const thresholdApplies = requiresSim || form.source_type === "manual";
  const thresholdInvalid = !existing && thresholdApplies && thManualInvalid;

  const buildThreshold = (): KpiThresholdInput | null => {
    if (existing || !thresholdApplies) return null;
    if (thWarnLowVal === null && thWarnHighVal === null && thCritLowVal === null && thCritHighVal === null)
      return null;
    return {
      warn_low: thWarnLowVal,
      warn_high: thWarnHighVal,
      crit_low: thCritLowVal,
      crit_high: thCritHighVal,
      is_enabled: thEnabled,
    };
  };

  const saveMut = useMutation<KpiDefinition | KpiReplicateResult, Error>({
    mutationFn: () => {
      const isSimulated = isAutomatic && form.is_simulated;
      const payload = {
        name: form.name.trim(),
        unit: form.unit.trim(),
        data_business_area_id: form.data_business_area_id ?? null,
        source_type: form.source_type,
        is_simulated: isSimulated,
        data_hub_topic: isAutomatic && !form.is_simulated ? form.data_hub_topic?.trim() || null : null,
        manual_frequency: form.source_type === "manual" ? form.manual_frequency ?? "daily" : null,
        min_value: form.min_value,
        max_value: form.max_value,
        value_type: form.value_type,
        higher_better: form.higher_better,
        history_start: toApiDatetime(form.history_start),
        history_end: toApiDatetime(form.history_end),
        frequency_seconds: Math.max(60, form.frequency_seconds),
        pattern: form.pattern,
      };
      if (existing) return updateKpi(existing.id, payload);
      if (form.owner_id === null) throw new Error("Owner is required");
      const withThreshold = { ...payload, threshold: buildThreshold() };
      if (massToChildren)
        return massCreateToChildren({ ...withThreshold, owner_kind: form.owner_kind, owner_id: form.owner_id });
      return createKpi({ ...withThreshold, owner_kind: form.owner_kind, owner_id: form.owner_id });
    },
    onSuccess: (result) => {
      qc.invalidateQueries({ queryKey: ["simulator-alarm-thresholds"] });
      if (massToChildren) onMassCreated?.(result as KpiReplicateResult);
      else onSaved?.(result as KpiDefinition);
    },
  });

  const valid =
    (existing || form.owner_id !== null) &&
    form.name.trim().length >= 2 &&
    form.unit.trim().length >= 1 &&
    !thresholdInvalid &&
    (!requiresSim ||
      (form.min_value < form.max_value &&
        (form.value_type !== "integer" || hasIntegerValueInRange(form.min_value, form.max_value)) &&
        form.history_start < form.history_end &&
        form.frequency_seconds >= 60));

  return (
    <div className="max-w-lg">
      <h2 className="mb-4 text-lg font-semibold">
        {existing
          ? "Edit KPI Definition"
          : massToChildren
            ? "New Data on Sub-level (Mass creation)"
            : "New KPI Definition"}
      </h2>

      <div className="flex flex-col gap-4">
        {!existing && fixedOwner ? (
          <div className="rounded-md border bg-slate-50 p-3 text-sm text-muted-foreground">
            {massToChildren ? (
              <>
                Creates this data point on every{" "}
                <span className="font-medium text-foreground">
                  {childKindLabel(childKindOf(fixedOwner.kind))}
                </span>{" "}
                under <span className="font-medium text-foreground">{fixedOwner.label}</span> — not on{" "}
                {fixedOwner.label} itself.
              </>
            ) : (
              <>
                Owner: <span className="font-medium text-foreground">{fixedOwner.label}</span>
              </>
            )}
          </div>
        ) : !existing ? (
          <fieldset className="rounded-md border p-3">
            <legend className="px-1 text-xs font-medium text-muted-foreground">Select Owner</legend>
            <div className="flex flex-col gap-2">
              <CascadeSelect
                label="Plant"
                value={selectedPlantId}
                placeholder="- select plant -"
                options={plants.map((p) => ({ value: p.id, label: `${p.code} · ${p.name}` }))}
                onChange={(v) => {
                  setSelectedPlantId(v);
                  setSelectedMuId(null);
                  setSelectedHptId(null);
                  setForm((f) => ({ ...f, owner_kind: "plant", owner_id: v }));
                }}
              />
              <CascadeSelect
                label="MU"
                value={selectedMuId}
                placeholder="- select MU -"
                disabled={!selectedPlantId}
                options={mus.map((m) => ({ value: m.id, label: `${m.code} · ${m.name}` }))}
                onChange={(v) => {
                  setSelectedMuId(v);
                  setSelectedHptId(null);
                  setForm((f) => ({ ...f, owner_kind: "mu", owner_id: v }));
                }}
              />
              <CascadeSelect
                label="HPT"
                value={selectedHptId}
                placeholder="- select HPT -"
                disabled={!selectedMuId}
                options={hpts.map((h) => ({ value: h.id, label: `${h.code} · ${h.name}` }))}
                onChange={(v) => {
                  setSelectedHptId(v);
                  setForm((f) => ({ ...f, owner_kind: "hpt", owner_id: v }));
                }}
              />
              <CascadeSelect
                label="Machine"
                value={form.owner_kind === "machine" ? form.owner_id : null}
                placeholder="- select machine -"
                disabled={!selectedHptId}
                options={machines.map((m) => ({ value: m.id, label: m.machine_id + (m.name ? ` · ${m.name}` : "") }))}
                onChange={(v) => setForm((f) => ({ ...f, owner_kind: "machine", owner_id: v }))}
              />
            </div>
          </fieldset>
        ) : (
          <ExistingOwnerLabel kpi={existing} />
        )}

        <FormField label="KPI Name">
          <Input value={form.name} onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))} />
        </FormField>

        <FormField label="Unit">
          <Input value={form.unit} placeholder="e.g. %, ms, 件/小时" onChange={(e) => setForm((f) => ({ ...f, unit: e.target.value }))} />
        </FormField>

        <FormField label="Data Business Area">
          <Select
            value={form.data_business_area_id === null || form.data_business_area_id === undefined ? "" : String(form.data_business_area_id)}
            options={[
              { value: "", label: "- none -" },
              ...businessAreas.map((a) => ({ value: String(a.id), label: a.name })),
            ]}
            onChange={(value) =>
              setForm((f) => ({ ...f, data_business_area_id: value === "" ? null : Number(value) }))
            }
          />
        </FormField>

        <FormField label="Source Type">
          <Select
            value={form.source_type}
            options={[
              { value: "automatic", label: "Automatic (system integration)" },
              { value: "manual", label: "Manual (manual input)" },
            ]}
            onChange={(value) => setForm((f) => ({ ...f, source_type: value as KpiSourceType }))}
          />
        </FormField>

        {isAutomatic ? (
          <FormField label="Data Mode">
            <Select
              value={form.is_simulated ? "simulated" : "datahub"}
              options={[
                { value: "simulated", label: "Simulated data" },
                { value: "datahub", label: "Plant Data Hub (real data)" },
              ]}
              onChange={(value) => setForm((f) => ({ ...f, is_simulated: value === "simulated" }))}
            />
          </FormField>
        ) : null}

        {requiresSim ? (
          <>
            <FormField label="Simulation Pattern">
              <Select
                value={form.pattern}
                options={[
                  { value: "random_walk", label: "Random walk (smooth trend)" },
                  { value: "pure_random", label: "Pure random" },
                ]}
                onChange={(value) => setForm((f) => ({ ...f, pattern: value as KpiPattern }))}
              />
            </FormField>

            <FormField label="Value Type">
              <Select
                value={form.value_type}
                options={[
                  { value: "decimal", label: "Decimal" },
                  { value: "integer", label: "Integer" },
                ]}
                onChange={(value) => setForm((f) => ({ ...f, value_type: value as KpiValueType }))}
              />
            </FormField>

            <FormField label="Better direction">
              <Select
                value={form.higher_better ? "higher" : "lower"}
                options={[
                  { value: "higher", label: "Higher is better" },
                  { value: "lower", label: "Lower is better" },
                ]}
                onChange={(value) => setForm((f) => ({ ...f, higher_better: value === "higher" }))}
              />
            </FormField>

            <div className="grid grid-cols-2 gap-3">
              <FormField label="Min Value">
                <Input type="number" step={form.value_type === "integer" ? 1 : "any"} value={form.min_value} onChange={(e) => setForm((f) => ({ ...f, min_value: Number(e.target.value) }))} />
              </FormField>
              <FormField label="Max Value">
                <Input type="number" step={form.value_type === "integer" ? 1 : "any"} value={form.max_value} onChange={(e) => setForm((f) => ({ ...f, max_value: Number(e.target.value) }))} />
              </FormField>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <FormField label="History Start">
                <Input type="datetime-local" value={form.history_start} onChange={(e) => setForm((f) => ({ ...f, history_start: e.target.value }))} />
              </FormField>
              <FormField label="History End">
                <Input type="datetime-local" value={form.history_end} onChange={(e) => setForm((f) => ({ ...f, history_end: e.target.value }))} />
              </FormField>
            </div>

            <FrequencyPicker
              seconds={form.frequency_seconds}
              onChange={(seconds) => setForm((f) => ({ ...f, frequency_seconds: seconds }))}
            />
          </>
        ) : null}

        {isAutomatic && !form.is_simulated ? (
          <FormField label="Plant Data Hub Topic">
            <Input
              value={form.data_hub_topic ?? ""}
              placeholder="e.g. plant/line1/oee"
              onChange={(e) => setForm((f) => ({ ...f, data_hub_topic: e.target.value }))}
            />
          </FormField>
        ) : null}

        {form.source_type === "manual" ? (
          <FormField label="Collection Frequency">
            <Select
              value={form.manual_frequency ?? "daily"}
              options={[
                { value: "shift", label: "Shift (per shift)" },
                { value: "daily", label: "Daily" },
                { value: "weekly", label: "Weekly" },
                { value: "monthly", label: "Monthly" },
              ]}
              onChange={(value) => setForm((f) => ({ ...f, manual_frequency: value as KpiManualFrequency }))}
            />
          </FormField>
        ) : null}

        {!existing && thresholdApplies ? (
          <fieldset className="rounded-md border p-3">
            <legend className="px-1 text-xs font-medium text-muted-foreground">
              Alarm Thresholds (optional)
            </legend>
            <p className="mb-2 text-xs text-muted-foreground">
              Maintain yellow (warning) and red (critical) limits. Every limit is optional — keep
              only the ones you need.
            </p>
            <div className="flex flex-wrap items-end gap-3">
              <FormField label="Yellow low">
                <Input className="w-24" type="number" value={thWarnLow} placeholder="—" onChange={(e) => setThWarnLow(e.target.value)} />
              </FormField>
              <FormField label="Yellow high">
                <Input className="w-24" type="number" value={thWarnHigh} placeholder="—" onChange={(e) => setThWarnHigh(e.target.value)} />
              </FormField>
              <FormField label="Red low">
                <Input className="w-24" type="number" value={thCritLow} placeholder="—" onChange={(e) => setThCritLow(e.target.value)} />
              </FormField>
              <FormField label="Red high">
                <Input className="w-24" type="number" value={thCritHigh} placeholder="—" onChange={(e) => setThCritHigh(e.target.value)} />
              </FormField>
            </div>
            <label className="mt-2 flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                className="h-4 w-4 cursor-pointer accent-primary"
                checked={thEnabled}
                onChange={(e) => setThEnabled(e.target.checked)}
              />
              Enabled
            </label>
            {thWarnOrderBad ? (
              <p className="mt-1 text-[11px] text-destructive">Yellow low must be &lt; yellow high.</p>
            ) : null}
            {thCritOrderBad ? (
              <p className="mt-1 text-[11px] text-destructive">Red low must be &lt; red high.</p>
            ) : null}
          </fieldset>
        ) : null}

        {saveMut.isError ? <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p> : null}

        <div className="flex gap-2">
          <Button disabled={!valid || saveMut.isPending} onClick={() => saveMut.mutate()}>
            {saveMut.isPending
              ? "Saving..."
              : existing
                ? "Save Changes"
                : massToChildren
                  ? "Create on Sub-level"
                  : "Create KPI"}
          </Button>
          <Button variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        </div>
      </div>
    </div>
  );
}

function DerivedKpiForm({
  owner,
  existing,
  onSaved,
  onCancel,
}: {
  owner: { kind: KpiOwnerKind; id: number; label: string };
  existing?: KpiDefinition;
  onSaved?: (kpi: KpiDefinition) => void;
  onCancel: () => void;
}) {
  const qc = useQueryClient();
  const isEdit = !!existing;
  const initialKind: DerivedKind =
    existing?.computation_kind === "temporal" ? "temporal" : "rollup";
  const [kind, setKind] = useState<DerivedKind>(initialKind);
  const [name, setName] = useState("");
  const [unit, setUnit] = useState(existing?.unit ?? "");
  const [valueType, setValueType] = useState<KpiValueType>(existing?.value_type ?? "decimal");
  const [higherBetter, setHigherBetter] = useState<boolean>(existing?.higher_better ?? true);
  const [rollupMethod, setRollupMethod] = useState(
    existing?.computation_kind === "rollup" ? existing.agg_method ?? "sum" : "sum"
  );
  const [temporalPeriod, setTemporalPeriod] = useState<TemporalPeriod>(
    (existing?.temporal_period as TemporalPeriod) ?? "mtd"
  );
  const [temporalAgg, setTemporalAgg] = useState(
    existing?.computation_kind === "temporal" ? existing.agg_method ?? "sum" : "sum"
  );
  const [selectedIds, setSelectedIds] = useState<Set<number>>(
    new Set(existing?.computation_kind === "rollup" ? existing.source_ids ?? [] : [])
  );
  const [temporalSourceId, setTemporalSourceId] = useState<number | null>(
    existing?.computation_kind === "temporal" ? existing.source_ids?.[0] ?? null : null
  );

  const { data: candidates = [], isLoading: candidatesLoading } = useQuery({
    queryKey: ["simulator-subtree-candidates", owner.kind, owner.id],
    queryFn: () => listSubtreeCandidates(owner.kind, owner.id),
    enabled: kind === "rollup",
  });

  const { data: nodeKpis = [], isLoading: nodeKpisLoading } = useQuery({
    queryKey: ["simulator-kpis", owner.kind, owner.id],
    queryFn: () => listKpis({ owner_kind: owner.kind, owner_id: owner.id }),
    enabled: kind === "temporal",
  });

  function toggle(id: number) {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  const saveMut = useMutation({
    mutationFn: () => {
      if (isEdit && existing) {
        if (kind === "rollup") {
          return updateDerivedKpi(existing.id, {
            name: name.trim(),
            unit: unit.trim(),
            value_type: valueType,
            higher_better: higherBetter,
            agg_method: rollupMethod,
            source_ids: Array.from(selectedIds),
          });
        }
        return updateDerivedKpi(existing.id, {
          name: name.trim(),
          unit: unit.trim(),
          value_type: valueType,
          higher_better: higherBetter,
          agg_method: temporalAgg,
          temporal_period: temporalPeriod,
          source_ids: temporalSourceId != null ? [temporalSourceId] : [],
        });
      }
      if (kind === "rollup") {
        return createDerivedKpi({
          owner_kind: owner.kind,
          owner_id: owner.id,
          name: name.trim(),
          unit: unit.trim(),
          value_type: valueType,
          higher_better: higherBetter,
          computation_kind: "rollup",
          agg_method: rollupMethod,
          source_ids: Array.from(selectedIds),
        });
      }
      return createDerivedKpi({
        owner_kind: owner.kind,
        owner_id: owner.id,
        name: name.trim(),
        unit: unit.trim(),
        value_type: valueType,
        higher_better: higherBetter,
        computation_kind: "temporal",
        agg_method: temporalAgg,
        temporal_period: temporalPeriod,
        source_ids: temporalSourceId != null ? [temporalSourceId] : [],
      });
    },
    onSuccess: (kpi) => {
      qc.invalidateQueries({ queryKey: ["simulator-kpis"] });
      onSaved?.(kpi);
    },
  });

  const valid =
    kind === "rollup" ? selectedIds.size >= 1 : temporalSourceId != null;

  return (
    <div className="max-w-lg">
      <h2 className="mb-4 text-lg font-semibold">
        {isEdit ? "Edit Derived Data Point" : "New Derived Data Point"}
      </h2>

      <div className="flex flex-col gap-4">
        <div className="rounded-md border bg-slate-50 p-3 text-sm text-muted-foreground">
          On <span className="font-medium text-foreground">{owner.label}</span>
        </div>

        <FormField label="Derivation Type">
          <Select
            value={kind}
            disabled={isEdit}
            options={[
              { value: "rollup", label: "Roll-up (aggregate sources below this node)" },
              { value: "temporal", label: "Period aggregation (MTD/YTD… of a source on this node)" },
            ]}
            onChange={(v) => setKind(v as DerivedKind)}
          />
        </FormField>

        {kind === "rollup" ? (
          <>
            <FormField label="Roll-up Method">
              <Select
                value={rollupMethod}
                options={[
                  { value: "sum", label: "Sum" },
                  { value: "avg", label: "Average" },
                  { value: "min", label: "Min" },
                  { value: "max", label: "Max" },
                ]}
                onChange={setRollupMethod}
              />
            </FormField>
            <FormField label="Source Data Points (below this node)">
              {candidatesLoading ? (
                <div className="text-sm text-muted-foreground">Loading candidates...</div>
              ) : candidates.length === 0 ? (
                <div className="rounded-md border p-3 text-sm text-muted-foreground">
                  No data points below this node. Create inputs on child nodes first.
                </div>
              ) : (
                <div className="max-h-64 space-y-1 overflow-y-auto rounded-md border p-2">
                  {candidates.map((c: SubtreeCandidate) => (
                    <label
                      key={c.id}
                      className="flex cursor-pointer items-start gap-2 rounded px-2 py-1.5 text-sm hover:bg-slate-50"
                    >
                      <input
                        type="checkbox"
                        className="mt-0.5"
                        checked={selectedIds.has(c.id)}
                        onChange={() => toggle(c.id)}
                      />
                      <span className="min-w-0">
                        <span className="font-medium">{c.name}</span>
                        <span className="block text-[11px] text-muted-foreground">{c.owner_label}</span>
                      </span>
                    </label>
                  ))}
                </div>
              )}
            </FormField>
          </>
        ) : (
          <>
            <FormField label="Source Data Point (on this node)">
              {nodeKpisLoading ? (
                <div className="text-sm text-muted-foreground">Loading...</div>
              ) : (
                <Select
                  value={temporalSourceId != null ? String(temporalSourceId) : ""}
                  placeholder="- select source -"
                  options={nodeKpis.map((k) => ({ value: String(k.id), label: k.name }))}
                  onChange={(v) => setTemporalSourceId(v ? Number(v) : null)}
                />
              )}
            </FormField>
            <div className="grid grid-cols-2 gap-3">
              <FormField label="Period">
                <Select
                  value={temporalPeriod}
                  options={[
                    { value: "mtd", label: "Month to date" },
                    { value: "ytd", label: "Year to date" },
                    { value: "monthly", label: "Monthly" },
                    { value: "weekly", label: "Weekly" },
                  ]}
                  onChange={(v) => setTemporalPeriod(v as TemporalPeriod)}
                />
              </FormField>
              <FormField label="Aggregation">
                <Select
                  value={temporalAgg}
                  options={[
                    { value: "sum", label: "Sum" },
                    { value: "avg", label: "Average" },
                    { value: "last", label: "Last" },
                  ]}
                  onChange={setTemporalAgg}
                />
              </FormField>
            </div>
          </>
        )}

        <FormField label="Name (optional)">
          <Input value={name} placeholder="Auto-named if left blank" onChange={(e) => setName(e.target.value)} />
        </FormField>

        <div className="grid grid-cols-2 gap-3">
          <FormField label="Unit">
            <Input value={unit} onChange={(e) => setUnit(e.target.value)} />
          </FormField>
          <FormField label="Value Type">
            <Select
              value={valueType}
              options={[
                { value: "decimal", label: "Decimal" },
                { value: "integer", label: "Integer" },
              ]}
              onChange={(v) => setValueType(v as KpiValueType)}
            />
          </FormField>
        </div>

        <FormField label="Better direction">
          <Select
            value={higherBetter ? "higher" : "lower"}
            options={[
              { value: "higher", label: "Higher is better" },
              { value: "lower", label: "Lower is better" },
            ]}
            onChange={(v) => setHigherBetter(v === "higher")}
          />
        </FormField>

        {saveMut.isError ? <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p> : null}

        <div className="flex gap-2">
          <Button disabled={!valid || saveMut.isPending} onClick={() => saveMut.mutate()}>
            {saveMut.isPending
              ? isEdit
                ? "Saving..."
                : "Creating..."
              : isEdit
                ? "Save Changes"
                : "Create Derived Data Point"}
          </Button>
          <Button variant="outline" onClick={onCancel}>
            Cancel
          </Button>
        </div>
      </div>
    </div>
  );
}

function FrequencyPicker({ seconds, onChange }: { seconds: number; onChange: (seconds: number) => void }) {
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.max(0, Math.floor((seconds % 3600) / 60));

  function update(nextHours: number, nextMinutes: number) {
    const total = nextHours * 3600 + nextMinutes * 60;
    onChange(Math.max(60, total));
  }

  return (
    <div className="grid grid-cols-2 gap-3">
      <FormField label="Frequency Hours">
        <Input type="number" min={0} value={hours} onChange={(e) => update(Number(e.target.value), minutes)} />
      </FormField>
      <FormField label="Frequency Minutes">
        <Input type="number" min={0} max={59} value={minutes} onChange={(e) => update(hours, Number(e.target.value))} />
      </FormField>
    </div>
  );
}

function ExistingOwnerLabel({ kpi }: { kpi: KpiDefinition }) {
  const { data: masterData } = useQuery({
    queryKey: ["master-data", "simulator-owner-label"],
    queryFn: () => fetchMasterData(""),
  });
  const ownerDisplayName = findOwnerDisplayName(masterData?.items ?? [], kpi);

  return <div className="rounded-md border bg-slate-50 p-3 text-sm text-muted-foreground">{ownerDisplayName}</div>;
}

function KvRow({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div>
      <dt className="text-xs text-muted-foreground">{label}</dt>
      <dd className="mt-0.5 font-medium">{value}</dd>
    </div>
  );
}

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
        <Select
          value={value === null ? "" : String(value)}
          placeholder={placeholder}
          disabled={disabled || options.length === 0}
          options={options.map((o) => ({ value: String(o.value), label: o.label }))}
          onChange={(nextValue) => onChange(Number(nextValue))}
        />
      </div>
    </div>
  );
}

function Select({
  value,
  placeholder,
  options,
  disabled,
  onChange,
}: {
  value: string;
  placeholder?: string;
  options: { value: string; label: string }[];
  disabled?: boolean;
  onChange: (value: string) => void;
}) {
  return (
    <div className="relative">
      <select
        className="h-10 w-full appearance-none rounded-md border border-input bg-background px-3 pr-8 text-sm focus:outline-none focus:ring-2 focus:ring-ring disabled:cursor-not-allowed disabled:opacity-50"
        value={value}
        disabled={disabled}
        onChange={(e) => onChange(e.target.value)}
      >
        {placeholder ? (
          <option value="" disabled>
            {placeholder}
          </option>
        ) : null}
        {options.map((o) => (
          <option key={o.value} value={o.value}>
            {o.label}
          </option>
        ))}
      </select>
      <ChevronDown className="pointer-events-none absolute right-2 top-3 h-4 w-4 text-muted-foreground" />
    </div>
  );
}

function EvalConfigTab() {
  const qc = useQueryClient();
  const { data: cfg } = useQuery({ queryKey: ["cm-eval-config"], queryFn: getEvalConfig });
  const [windowDays, setWindowDays] = useState<string>("");
  const [deadband, setDeadband] = useState<string>("");
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    if (cfg) {
      setWindowDays(String(cfg.window_days));
      setDeadband(String(cfg.deadband_pct));
    }
  }, [cfg]);

  const saveMut = useMutation({
    mutationFn: () =>
      updateEvalConfig({ window_days: Number(windowDays), deadband_pct: Number(deadband) }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["cm-eval-config"] });
      setSaved(true);
      setTimeout(() => setSaved(false), 2000);
    },
  });

  const wd = Number(windowDays);
  const dbv = Number(deadband);
  const valid = Number.isFinite(wd) && wd >= 1 && wd <= 365 && Number.isFinite(dbv) && dbv >= 0 && dbv <= 100;

  return (
    <div className="min-h-0 flex-1 overflow-y-auto p-6">
      <div className="max-w-xl space-y-4 rounded-lg border bg-background p-6">
        <div>
          <h2 className="text-base font-semibold text-slate-800">Countermeasure effectiveness</h2>
          <p className="mt-1 text-sm text-muted-foreground">
            How Why-Why countermeasures are evaluated against their associated KPIs. Each
            countermeasure compares the average KPI value in the window before vs after its
            implementation date. A change within the deadband counts as{" "}
            <span className="font-medium">no effect</span>. When the effect is none or
            negative, the Why-Why report is flagged for re-evaluation. The evaluation runs
            only once the after-window has fully elapsed.
          </p>
        </div>

        <FormField label="Before / after window (days)">
          <Input
            type="number"
            min={1}
            max={365}
            value={windowDays}
            onChange={(e) => setWindowDays(e.target.value)}
          />
        </FormField>

        <FormField label="No-effect deadband (% relative change)">
          <Input
            type="number"
            min={0}
            max={100}
            step="0.1"
            value={deadband}
            onChange={(e) => setDeadband(e.target.value)}
          />
        </FormField>

        {saveMut.isError ? (
          <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p>
        ) : null}

        <div className="flex items-center gap-3">
          <Button disabled={!valid || saveMut.isPending} onClick={() => saveMut.mutate()}>
            Save
          </Button>
          {saved ? <span className="text-sm text-emerald-600">Saved</span> : null}
        </div>
      </div>
    </div>
  );
}

function BusinessAreaTab() {
  const qc = useQueryClient();
  const [newName, setNewName] = useState("");
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editName, setEditName] = useState("");

  const { data: areas = [], isLoading } = useQuery({
    queryKey: ["simulator-business-areas-all"],
    queryFn: () => listBusinessAreas(true),
  });

  function refresh() {
    qc.invalidateQueries({ queryKey: ["simulator-business-areas-all"] });
    qc.invalidateQueries({ queryKey: ["simulator-business-areas"] });
  }

  const createMut = useMutation({
    mutationFn: () => createBusinessArea({ name: newName.trim(), display_order: areas.length }),
    onSuccess: () => {
      setNewName("");
      refresh();
    },
  });
  const updateMut = useMutation({
    mutationFn: (vars: { id: number; payload: { name?: string; is_active?: boolean } }) =>
      updateBusinessArea(vars.id, vars.payload),
    onSuccess: () => {
      setEditingId(null);
      refresh();
    },
  });
  const deleteMut = useMutation({
    mutationFn: (id: number) => deleteBusinessArea(id),
    onSuccess: refresh,
  });

  return (
    <div className="min-h-0 flex-1 overflow-y-auto p-6">
      <div className="max-w-2xl">
        <h2 className="mb-1 text-lg font-semibold">Data Business Area Options</h2>
        <p className="mb-4 text-sm text-muted-foreground">
          Maintain the dropdown options used by simulator KPI definitions.
        </p>

        <div className="mb-4 flex items-end gap-2">
          <div className="flex-1">
            <Label className="text-xs text-muted-foreground">New option name</Label>
            <Input
              value={newName}
              placeholder="e.g. Quality, Production, Maintenance"
              onChange={(e) => setNewName(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter" && newName.trim().length >= 1) createMut.mutate();
              }}
            />
          </div>
          <Button disabled={newName.trim().length < 1 || createMut.isPending} onClick={() => createMut.mutate()}>
            <Plus className="mr-1 h-4 w-4" />
            Add
          </Button>
        </div>

        {createMut.isError ? (
          <p className="mb-3 text-sm text-destructive">{(createMut.error as Error).message}</p>
        ) : null}

        {isLoading ? (
          <div className="text-sm text-muted-foreground">Loading...</div>
        ) : areas.length === 0 ? (
          <div className="rounded-md border border-dashed p-6 text-center text-sm text-muted-foreground">
            No options yet. Add one above.
          </div>
        ) : (
          <div className="overflow-hidden rounded-md border">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-2 text-left">Name</th>
                  <th className="px-4 py-2 text-left">Status</th>
                  <th className="px-4 py-2 text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {areas.map((area) => (
                  <tr key={area.id} className="border-t hover:bg-slate-50">
                    <td className="px-4 py-2">
                      {editingId === area.id ? (
                        <Input value={editName} onChange={(e) => setEditName(e.target.value)} />
                      ) : (
                        <span className={cn(!area.is_active && "text-muted-foreground line-through")}>{area.name}</span>
                      )}
                    </td>
                    <td className="px-4 py-2">
                      <span
                        className={cn(
                          "rounded-full px-2 py-0.5 text-[11px] font-semibold uppercase",
                          area.is_active ? "bg-green-100 text-green-700" : "bg-slate-100 text-slate-500"
                        )}
                      >
                        {area.is_active ? "Active" : "Inactive"}
                      </span>
                    </td>
                    <td className="px-4 py-2">
                      <div className="flex justify-end gap-2">
                        {editingId === area.id ? (
                          <>
                            <Button
                              size="sm"
                              disabled={editName.trim().length < 1 || updateMut.isPending}
                              onClick={() => updateMut.mutate({ id: area.id, payload: { name: editName.trim() } })}
                            >
                              Save
                            </Button>
                            <Button size="sm" variant="outline" onClick={() => setEditingId(null)}>
                              Cancel
                            </Button>
                          </>
                        ) : (
                          <>
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => {
                                setEditingId(area.id);
                                setEditName(area.name);
                              }}
                            >
                              <Edit className="h-4 w-4" />
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => updateMut.mutate({ id: area.id, payload: { is_active: !area.is_active } })}
                              disabled={updateMut.isPending}
                            >
                              {area.is_active ? "Disable" : "Enable"}
                            </Button>
                            <Button
                              size="sm"
                              variant="destructive"
                              onClick={() => {
                                if (confirm(`Delete option "${area.name}"?`)) deleteMut.mutate(area.id);
                              }}
                              disabled={deleteMut.isPending}
                            >
                              <Trash2 className="h-4 w-4" />
                            </Button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {updateMut.isError ? (
          <p className="mt-3 text-sm text-destructive">{(updateMut.error as Error).message}</p>
        ) : null}
        {deleteMut.isError ? (
          <p className="mt-3 text-sm text-destructive">{(deleteMut.error as Error).message}</p>
        ) : null}
      </div>
    </div>
  );
}

function AlarmThresholdEditor({ kpi }: { kpi: KpiDefinition }) {
  const qc = useQueryClient();
  const { data: rows = [], isLoading } = useQuery({
    queryKey: ["simulator-alarm-thresholds"],
    queryFn: listAlarmThresholds,
  });
  const threshold = rows.find((r) => r.kpi_id === kpi.id)?.threshold ?? null;

  const [warnLow, setWarnLow] = useState<string>("");
  const [warnHigh, setWarnHigh] = useState<string>("");
  const [critLow, setCritLow] = useState<string>("");
  const [critHigh, setCritHigh] = useState<string>("");
  const [enabled, setEnabled] = useState<boolean>(true);
  const [policy, setPolicy] = useState<AlarmPolicy>(() => policyFromThreshold(null));

  useEffect(() => {
    setWarnLow(threshold?.warn_low != null ? String(threshold.warn_low) : "");
    setWarnHigh(threshold?.warn_high != null ? String(threshold.warn_high) : "");
    setCritLow(threshold?.crit_low != null ? String(threshold.crit_low) : "");
    setCritHigh(threshold?.crit_high != null ? String(threshold.crit_high) : "");
    setEnabled(threshold?.is_enabled ?? true);
    setPolicy(policyFromThreshold(threshold));
  }, [
    threshold?.warn_low,
    threshold?.warn_high,
    threshold?.crit_low,
    threshold?.crit_high,
    threshold?.is_enabled,
    threshold?.red_action,
    threshold?.yellow_action,
    threshold?.red_escalation_action,
    threshold?.yellow_escalation_action,
    kpi.id,
  ]);

  const parse = (v: string) => (v.trim() === "" ? null : Number(v));
  const warnLowVal = parse(warnLow);
  const warnHighVal = parse(warnHigh);
  const critLowVal = parse(critLow);
  const critHighVal = parse(critHigh);

  const anyNaN = [warnLowVal, warnHighVal, critLowVal, critHighVal].some(
    (v) => v !== null && Number.isNaN(v)
  );
  const allEmpty =
    warnLowVal === null && warnHighVal === null && critLowVal === null && critHighVal === null;
  const warnOrderBad = warnLowVal !== null && warnHighVal !== null && warnLowVal >= warnHighVal;
  const critOrderBad = critLowVal !== null && critHighVal !== null && critLowVal >= critHighVal;
  const invalid = anyNaN || allEmpty || warnOrderBad || critOrderBad || !policyIsValid(policy);

  const saveMut = useMutation({
    mutationFn: () =>
      upsertAlarmThreshold(kpi.id, {
        warn_low: warnLowVal,
        warn_high: warnHighVal,
        crit_low: critLowVal,
        crit_high: critHighVal,
        is_enabled: enabled,
        ...policy,
      }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["simulator-alarm-thresholds"] }),
  });

  const field = (label: string, value: string, setValue: (v: string) => void, dotClass: string) => (
    <div className="flex flex-col gap-1">
      <Label className="flex items-center gap-1.5 text-xs text-muted-foreground">
        <span className={cn("inline-block h-2 w-2 rounded-full", dotClass)} />
        {label}
      </Label>
      <Input className="h-9 w-28" type="number" value={value} placeholder="—" onChange={(e) => setValue(e.target.value)} />
    </div>
  );

  return (
    <div className="rounded-md border bg-background">
      <div className="flex items-center gap-2 border-b px-4 py-3">
        <TriangleAlert className="h-4 w-4 text-muted-foreground" />
        <h3 className="text-sm font-semibold">Alarm Thresholds</h3>
      </div>
      <div className="p-4">
        <p className="mb-3 text-xs text-muted-foreground">
          Maintain yellow (warning) and red (critical) limits. When a live data point breaches an
          enabled limit, an alarm event of the matching severity is raised in Close Loop monitoring.
        </p>
        {isLoading ? (
          <div className="text-sm text-muted-foreground">Loading...</div>
        ) : (
          <div className="flex flex-col gap-4">
            <div className="flex flex-wrap items-end gap-4">
              {field("Yellow low", warnLow, setWarnLow, "bg-amber-400")}
              {field("Yellow high", warnHigh, setWarnHigh, "bg-amber-400")}
              {field("Red low", critLow, setCritLow, "bg-red-500")}
              {field("Red high", critHigh, setCritHigh, "bg-red-500")}
            </div>
            <AlarmPolicySection policy={policy} onChange={setPolicy} />
            <div className="flex flex-wrap items-center gap-4">
              <label className="flex items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  className="h-4 w-4 cursor-pointer accent-primary"
                  checked={enabled}
                  onChange={(e) => setEnabled(e.target.checked)}
                />
                Enabled
              </label>
              <Button size="sm" disabled={invalid || saveMut.isPending} onClick={() => saveMut.mutate()}>
                Save
              </Button>
            </div>
          </div>
        )}
        <p className="mt-2 text-xs text-muted-foreground">
          Range: {kpi.min_value} – {kpi.max_value} {kpi.unit}
        </p>
        {allEmpty && !isLoading ? (
          <p className="mt-2 text-[11px] text-destructive">At least one limit is required.</p>
        ) : null}
        {warnOrderBad ? (
          <p className="mt-1 text-[11px] text-destructive">Yellow low must be &lt; yellow high.</p>
        ) : null}
        {critOrderBad ? (
          <p className="mt-1 text-[11px] text-destructive">Red low must be &lt; red high.</p>
        ) : null}
        {saveMut.isError ? (
          <p className="mt-1 text-[11px] text-destructive">{(saveMut.error as Error).message}</p>
        ) : null}
      </div>
    </div>
  );
}

function ManualThresholdEditor({ kpi }: { kpi: KpiDefinition }) {
  const qc = useQueryClient();
  const { data: rows = [], isLoading } = useQuery({
    queryKey: ["simulator-alarm-thresholds"],
    queryFn: listAlarmThresholds,
  });
  const threshold = rows.find((r) => r.kpi_id === kpi.id)?.threshold ?? null;

  const [warnLow, setWarnLow] = useState<string>("");
  const [warnHigh, setWarnHigh] = useState<string>("");
  const [critLow, setCritLow] = useState<string>("");
  const [critHigh, setCritHigh] = useState<string>("");
  const [enabled, setEnabled] = useState<boolean>(true);
  const [policy, setPolicy] = useState<AlarmPolicy>(() => policyFromThreshold(null));

  useEffect(() => {
    setWarnLow(threshold?.warn_low != null ? String(threshold.warn_low) : "");
    setWarnHigh(threshold?.warn_high != null ? String(threshold.warn_high) : "");
    setCritLow(threshold?.crit_low != null ? String(threshold.crit_low) : "");
    setCritHigh(threshold?.crit_high != null ? String(threshold.crit_high) : "");
    setEnabled(threshold?.is_enabled ?? true);
    setPolicy(policyFromThreshold(threshold));
  }, [
    threshold?.warn_low,
    threshold?.warn_high,
    threshold?.crit_low,
    threshold?.crit_high,
    threshold?.is_enabled,
    threshold?.red_action,
    threshold?.yellow_action,
    threshold?.red_escalation_action,
    threshold?.yellow_escalation_action,
    kpi.id,
  ]);

  const parse = (v: string) => (v.trim() === "" ? null : Number(v));
  const warnLowVal = parse(warnLow);
  const warnHighVal = parse(warnHigh);
  const critLowVal = parse(critLow);
  const critHighVal = parse(critHigh);

  const anyNaN = [warnLowVal, warnHighVal, critLowVal, critHighVal].some(
    (v) => v !== null && Number.isNaN(v)
  );
  const allEmpty =
    warnLowVal === null && warnHighVal === null && critLowVal === null && critHighVal === null;
  const warnOrderBad = warnLowVal !== null && warnHighVal !== null && warnLowVal >= warnHighVal;
  const critOrderBad = critLowVal !== null && critHighVal !== null && critLowVal >= critHighVal;
  const invalid = anyNaN || allEmpty || warnOrderBad || critOrderBad || !policyIsValid(policy);

  const saveMut = useMutation({
    mutationFn: () =>
      upsertManualThreshold(kpi.id, {
        warn_low: warnLowVal,
        warn_high: warnHighVal,
        crit_low: critLowVal,
        crit_high: critHighVal,
        is_enabled: enabled,
        ...policy,
      }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["simulator-alarm-thresholds"] }),
  });

  const field = (
    label: string,
    value: string,
    setValue: (v: string) => void,
    dotClass: string,
  ) => (
    <div className="flex flex-col gap-1">
      <Label className="flex items-center gap-1.5 text-xs text-muted-foreground">
        <span className={cn("inline-block h-2 w-2 rounded-full", dotClass)} />
        {label}
      </Label>
      <Input
        className="h-9 w-28"
        type="number"
        value={value}
        placeholder="—"
        onChange={(e) => setValue(e.target.value)}
      />
    </div>
  );

  return (
    <div className="rounded-md border bg-background">
      <div className="flex items-center gap-2 border-b px-4 py-3">
        <TriangleAlert className="h-4 w-4 text-muted-foreground" />
        <h3 className="text-sm font-semibold">Alarm Thresholds</h3>
      </div>
      <div className="p-4">
        <p className="mb-3 text-xs text-muted-foreground">
          Maintain yellow (warning) and red (critical) limits for this data point. Every
          limit is optional — keep only the ones you need.
        </p>
        {isLoading ? (
          <div className="text-sm text-muted-foreground">Loading...</div>
        ) : (
          <div className="flex flex-col gap-4">
            <div className="flex flex-wrap items-end gap-4">
              {field("Yellow low", warnLow, setWarnLow, "bg-amber-400")}
              {field("Yellow high", warnHigh, setWarnHigh, "bg-amber-400")}
              {field("Red low", critLow, setCritLow, "bg-red-500")}
              {field("Red high", critHigh, setCritHigh, "bg-red-500")}
            </div>
            <AlarmPolicySection policy={policy} onChange={setPolicy} />
            <div className="flex flex-wrap items-center gap-4">
              <label className="flex items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  className="h-4 w-4 cursor-pointer accent-primary"
                  checked={enabled}
                  onChange={(e) => setEnabled(e.target.checked)}
                />
                Enabled
              </label>
              <Button size="sm" disabled={invalid || saveMut.isPending} onClick={() => saveMut.mutate()}>
                Save
              </Button>
            </div>
          </div>
        )}
        {allEmpty && !isLoading ? (
          <p className="mt-2 text-[11px] text-destructive">At least one limit is required.</p>
        ) : null}
        {warnOrderBad ? (
          <p className="mt-1 text-[11px] text-destructive">Yellow low must be &lt; yellow high.</p>
        ) : null}
        {critOrderBad ? (
          <p className="mt-1 text-[11px] text-destructive">Red low must be &lt; red high.</p>
        ) : null}
        {saveMut.isError ? (
          <p className="mt-1 text-[11px] text-destructive">{(saveMut.error as Error).message}</p>
        ) : null}
      </div>
    </div>
  );
}
