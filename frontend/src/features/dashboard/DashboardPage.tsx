import { useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight, Factory, GripVertical, Layers3, MonitorCog, Pencil, Plus, Trash2, Users } from "lucide-react";
import ReactECharts from "echarts-for-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";
import { fetchMasterData, HptItem, MachineItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";
import {
  createWidget,
  deleteWidget,
  getWidgetData,
  listWidgets,
  reorderWidgets,
  updateWidget,
  type DashboardWidget,
  type WidgetCreate,
  type WidgetUpdate,
} from "@/features/dashboard/api";
import { listKpis, type KpiDefinition } from "@/features/simulator/api";

type DashboardView = "plant" | "mu" | "hpt" | "machine";

export function DashboardPage() {
  const [plantId, setPlantId] = useState<number | null>(null);
  const [selectedMuId, setSelectedMuId] = useState<number | null>(null);
  const [selectedHptId, setSelectedHptId] = useState<number | null>(null);
  const [selectedMachineId, setSelectedMachineId] = useState<number | null>(null);
  const [view, setView] = useState<DashboardView>("plant");
  const query = useQuery({ queryKey: ["master-data", "dashboard"], queryFn: () => fetchMasterData("") });
  const plants = query.data?.items ?? [];

  useEffect(() => {
    if (plantId === null && plants.length > 0) setPlantId(plants[0].id);
  }, [plantId, plants]);

  const plant = useMemo(() => plants.find((item) => item.id === plantId) ?? plants[0] ?? null, [plantId, plants]);
  const selectedMu = useMemo(
    () => plant?.manufacturing_units.find((item) => item.id === selectedMuId) ?? null,
    [plant, selectedMuId]
  );
  const selectedHpt = useMemo(() => selectedMu?.hpts.find((item) => item.id === selectedHptId) ?? null, [selectedHptId, selectedMu]);
  const selectedMachine = useMemo(
    () => selectedHpt?.machines.find((item) => item.id === selectedMachineId) ?? null,
    [selectedHpt, selectedMachineId]
  );

  function selectPlant(nextPlantId: number) {
    setPlantId(nextPlantId);
    setSelectedMuId(null);
    setSelectedHptId(null);
    setSelectedMachineId(null);
    setView("plant");
  }

  function openMu(mu: ManufacturingUnitItem) {
    setSelectedMuId(mu.id);
    setSelectedHptId(null);
    setSelectedMachineId(null);
    setView("mu");
  }

  function openHpt(hpt: HptItem) {
    setSelectedHptId(hpt.id);
    setSelectedMachineId(null);
    setView("hpt");
  }

  function openMachine(machine: MachineItem) {
    setSelectedMachineId(machine.id);
    setView("machine");
  }

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <main className="min-h-0 flex-1 overflow-auto p-4 lg:p-6">
        {query.isLoading ? <EmptyState text="Loading master data..." /> : null}
        {!query.isLoading && !plant ? <EmptyState text="No plant master data." /> : null}
        {plant && view === "plant" ? (
          <PlantView
            plant={plant}
            plants={plants}
            loading={query.isLoading}
            onSelectPlant={selectPlant}
            onOpenMu={openMu}
          />
        ) : null}
        {plant && view === "mu" ? <MuView plant={plant} selectedMu={selectedMu} onBack={() => setView("plant")} onOpenHpt={openHpt} /> : null}
        {plant && view === "hpt" ? (
          <HptView
            plant={plant}
            selectedMu={selectedMu}
            selectedHpt={selectedHpt}
            onBack={() => setView("mu")}
            onOpenMachine={openMachine}
          />
        ) : null}
        {plant && view === "machine" ? (
          <MachineView
            plant={plant}
            selectedMu={selectedMu}
            selectedHpt={selectedHpt}
            selectedMachine={selectedMachine}
            onBack={() => setView("hpt")}
          />
        ) : null}
      </main>
    </div>
  );
}

function PlantView({
  plant,
  plants,
  loading,
  onSelectPlant,
  onOpenMu,
}: {
  plant: PlantItem;
  plants: PlantItem[];
  loading: boolean;
  onSelectPlant: (plantId: number) => void;
  onOpenMu: (mu: ManufacturingUnitItem) => void;
}) {
  const items = plant.manufacturing_units;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <PlantViewHeader plant={plant} plants={plants} loading={loading} onSelectPlant={onSelectPlant} />
      {items.length === 0 ? <EmptyState text="No manufacturing units under this plant." /> : null}
      {items.length > 0 ? (
        <div className="grid min-h-0 flex-1 gap-3" style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}>
          {items.map((mu) => (
            <AreaColumn key={mu.id} title={mu.name} code={mu.code} icon={<Layers3 className="h-4 w-4" />} onClick={() => onOpenMu(mu)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function PlantViewHeader({
  plant,
  plants,
  loading,
  onSelectPlant,
}: {
  plant: PlantItem;
  plants: PlantItem[];
  loading: boolean;
  onSelectPlant: (plantId: number) => void;
}) {
  return (
    <div className="flex min-h-32 flex-col justify-between rounded-md border bg-background px-4 py-4">
      <div className="flex items-center gap-2 text-sm text-muted-foreground">
        <Factory className="h-4 w-4" />
        Plant View
      </div>
      <label className="mt-3 block w-40 text-sm font-medium">
        <span className="sr-only">Plant</span>
        <select
          className="h-11 w-full rounded-md border border-input bg-background px-3 text-lg font-semibold outline-none focus:ring-2 focus:ring-ring"
          value={plant.id}
          onChange={(event) => onSelectPlant(Number(event.target.value))}
          disabled={loading || plants.length === 0}
        >
          {plants.map((item) => (
            <option key={item.id} value={item.id}>
              {item.name}
            </option>
          ))}
        </select>
      </label>
    </div>
  );
}

function MuView({
  plant,
  selectedMu,
  onBack,
  onOpenHpt,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  onBack: () => void;
  onOpenHpt: (hpt: HptItem) => void;
}) {
  if (!selectedMu) return <EmptyState text="Select a manufacturing unit from Plant View." />;
  const items = selectedMu.hpts;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <ViewTitle icon={<Layers3 className="h-4 w-4" />} title={selectedMu.name} subtitle={`${plant.name} / MU View`}>
        <BackButton label="Plant View" onClick={onBack} />
      </ViewTitle>
      {items.length === 0 ? <EmptyState text="No HPT under this manufacturing unit." /> : null}
      {items.length > 0 ? (
        <div className="grid min-h-0 flex-1 gap-3" style={{ gridTemplateColumns: `repeat(${items.length}, minmax(220px, 1fr))` }}>
          {items.map((hpt) => (
            <AreaColumn key={hpt.id} title={hpt.name} code={hpt.code} icon={<Users className="h-4 w-4" />} onClick={() => onOpenHpt(hpt)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function HptView({
  plant,
  selectedMu,
  selectedHpt,
  onBack,
  onOpenMachine,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  selectedHpt: HptItem | null;
  onBack: () => void;
  onOpenMachine: (machine: MachineItem) => void;
}) {
  if (!selectedMu || !selectedHpt) return <EmptyState text="Select an HPT from MU View." />;
  const machines = selectedHpt.machines;

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      <ViewTitle icon={<Users className="h-4 w-4" />} title={selectedHpt.name} subtitle={`${plant.name} / ${selectedMu.name} / HPT View`}>
        <BackButton label="MU View" onClick={onBack} />
      </ViewTitle>
      {machines.length === 0 ? <EmptyState text="No machine IDs under this HPT." /> : null}
      {machines.length > 0 ? (
        <div className="flex min-h-0 flex-1 flex-col gap-3">
          {machines.map((machine) => (
            <MachineBand key={machine.id} machine={machine} onClick={() => onOpenMachine(machine)} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function MachineView({
  plant,
  selectedMu,
  selectedHpt,
  selectedMachine,
  onBack,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem | null;
  selectedHpt: HptItem | null;
  selectedMachine: MachineItem | null;
  onBack: () => void;
}) {
  if (!selectedMu || !selectedHpt || !selectedMachine) return <EmptyState text="Select a machine from HPT View." />;

  return <MachineWidgetDashboard plant={plant} selectedMu={selectedMu} selectedHpt={selectedHpt} machine={selectedMachine} onBack={onBack} />;
}

// ─── Dashboard Widget Types ───────────────────────────────────────────────────

type DisplayMode = "today_summary" | "trend_chart";
type ChartType = "line" | "bar";

interface WidgetFormState {
  kpi_definition_id: number | null;
  title: string;
  display_mode: DisplayMode;
  chart_type: ChartType;
  time_window_days: number;
  column_span: 1 | 2;
}

const defaultForm = (): WidgetFormState => ({
  kpi_definition_id: null,
  title: "",
  display_mode: "today_summary",
  chart_type: "line",
  time_window_days: 7,
  column_span: 1,
});

// ─── Main Machine Dashboard ───────────────────────────────────────────────────

function MachineWidgetDashboard({
  plant,
  selectedMu,
  selectedHpt,
  machine,
  onBack,
}: {
  plant: PlantItem;
  selectedMu: ManufacturingUnitItem;
  selectedHpt: HptItem;
  machine: MachineItem;
  onBack: () => void;
}) {
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState(false);
  const [localWidgets, setLocalWidgets] = useState<DashboardWidget[]>([]);
  const [showAddForm, setShowAddForm] = useState(false);
  const [editingWidgetId, setEditingWidgetId] = useState<number | null>(null);
  const [addForm, setAddForm] = useState<WidgetFormState>(defaultForm());
  const [editForm, setEditForm] = useState<WidgetFormState>(defaultForm());
  const [draggingId, setDraggingId] = useState<number | null>(null);

  const widgetsQuery = useQuery({
    queryKey: ["dashboard-widgets", machine.id],
    queryFn: () => listWidgets(machine.id),
  });

  const kpisQuery = useQuery({
    queryKey: ["kpis", machine.id],
    queryFn: () => listKpis(machine.id),
    enabled: editing,
  });

  useEffect(() => {
    if (widgetsQuery.data) setLocalWidgets(widgetsQuery.data);
  }, [widgetsQuery.data]);

  const createMut = useMutation({
    mutationFn: (payload: WidgetCreate) => createWidget(machine.id, payload),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["dashboard-widgets", machine.id] }),
  });

  const updateMut = useMutation({
    mutationFn: ({ id, payload }: { id: number; payload: WidgetUpdate }) => updateWidget(id, payload),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["dashboard-widgets", machine.id] }),
  });

  const deleteMut = useMutation({
    mutationFn: (id: number) => deleteWidget(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["dashboard-widgets", machine.id] }),
  });

  const reorderMut = useMutation({
    mutationFn: (ids: number[]) => reorderWidgets(machine.id, ids),
  });

  function handleAddWidget() {
    if (!addForm.kpi_definition_id) return;
    const payload: WidgetCreate = {
      kpi_definition_id: addForm.kpi_definition_id,
      title: addForm.title.trim() || null,
      display_mode: addForm.display_mode,
      chart_type: addForm.chart_type,
      time_window_days: addForm.time_window_days,
      column_span: addForm.column_span,
    };
    createMut.mutate(payload, {
      onSuccess: () => {
        setAddForm(defaultForm());
        setShowAddForm(false);
      },
    });
  }

  function handleSaveWidget() {
    if (editingWidgetId === null) return;
    const payload: WidgetUpdate = {
      title: editForm.title.trim() || null,
      display_mode: editForm.display_mode,
      chart_type: editForm.chart_type,
      time_window_days: editForm.time_window_days,
      column_span: editForm.column_span,
    };
    updateMut.mutate({ id: editingWidgetId, payload }, { onSuccess: () => setEditingWidgetId(null) });
  }

  function handleEditClick(w: DashboardWidget) {
    setEditingWidgetId(w.id);
    setEditForm({
      kpi_definition_id: w.kpi_definition_id,
      title: w.title ?? "",
      display_mode: w.display_mode,
      chart_type: w.chart_type,
      time_window_days: w.time_window_days,
      column_span: w.column_span,
    });
  }

  function handleDone() {
    reorderMut.mutate(localWidgets.map((w) => w.id));
    setEditing(false);
    setShowAddForm(false);
    setEditingWidgetId(null);
  }

  // HTML5 drag-drop handlers
  const dragOverId = useRef<number | null>(null);

  function handleDragStart(id: number) {
    setDraggingId(id);
  }

  function handleDragOver(e: React.DragEvent, id: number) {
    e.preventDefault();
    if (id === draggingId) return;
    if (id === dragOverId.current) return;
    dragOverId.current = id;
    setLocalWidgets((prev) => {
      const from = prev.findIndex((w) => w.id === draggingId);
      const to = prev.findIndex((w) => w.id === id);
      if (from === -1 || to === -1) return prev;
      const next = [...prev];
      const [moved] = next.splice(from, 1);
      next.splice(to, 0, moved);
      return next;
    });
  }

  function handleDrop() {
    setDraggingId(null);
    dragOverId.current = null;
  }

  const kpis = kpisQuery.data ?? [];

  return (
    <div className="flex h-full min-h-[520px] flex-col gap-4">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-md border bg-background px-4 py-3">
        <div className="min-w-0">
          <div className="flex items-center gap-2 text-sm text-muted-foreground">
            <MonitorCog className="h-4 w-4" />
            {`${plant.name} / ${selectedMu.name} / ${selectedHpt.name} / Machine View`}
          </div>
          <h2 className="mt-1 truncate text-lg font-semibold">{machine.machine_id}</h2>
        </div>
        <div className="flex items-center gap-2">
          {editing ? (
            <>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => {
                  setShowAddForm((v) => !v);
                  setEditingWidgetId(null);
                }}
              >
                <Plus className="mr-1 h-4 w-4" />
                Add Widget
              </Button>
              <Button type="button" size="sm" onClick={handleDone}>
                Done
              </Button>
            </>
          ) : (
            <>
              <Button type="button" variant="outline" size="sm" onClick={() => setEditing(true)}>
                <Pencil className="mr-1 h-4 w-4" />
                Edit Dashboard
              </Button>
              <BackButton label="HPT View" onClick={onBack} />
            </>
          )}
        </div>
      </div>

      {/* Widget grid */}
      {widgetsQuery.isLoading ? (
        <EmptyState text="Loading widgets..." />
      ) : localWidgets.length === 0 && !showAddForm ? (
        <EmptyState text="No KPI widgets yet. Click Edit Dashboard to add some." />
      ) : (
        <div className="grid gap-4" style={{ gridTemplateColumns: "repeat(2, 1fr)" }}>
          {localWidgets.map((w) => {
            if (editing && editingWidgetId === w.id) {
              return (
                <div key={w.id} style={{ gridColumn: `span ${w.column_span}` }} className="rounded-md border bg-background p-4">
                  <p className="mb-3 text-sm font-medium">Edit: {w.kpi.name}</p>
                  <WidgetFormFields form={editForm} setForm={setEditForm} kpis={[]} showKpiSelector={false} />
                  <div className="mt-3 flex gap-2">
                    <Button type="button" size="sm" onClick={handleSaveWidget} disabled={updateMut.isPending}>
                      Save
                    </Button>
                    <Button type="button" variant="outline" size="sm" onClick={() => setEditingWidgetId(null)}>
                      Cancel
                    </Button>
                  </div>
                </div>
              );
            }

            return (
              <div
                key={w.id}
                style={{ gridColumn: `span ${w.column_span}` }}
                draggable={editing}
                onDragStart={() => handleDragStart(w.id)}
                onDragOver={(e) => handleDragOver(e, w.id)}
                onDrop={handleDrop}
                className={cn("rounded-md border bg-background", editing && "cursor-grab opacity-100", draggingId === w.id && "opacity-50")}
              >
                {editing ? (
                  <EditModeWidgetCard
                    widget={w}
                    onEdit={() => handleEditClick(w)}
                    onDelete={() => deleteMut.mutate(w.id)}
                    onToggleSpan={() => {
                      const newSpan: 1 | 2 = w.column_span === 1 ? 2 : 1;
                      updateMut.mutate({ id: w.id, payload: { column_span: newSpan } });
                    }}
                  />
                ) : (
                  <ViewModeWidgetCard widget={w} />
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* Add widget form */}
      {editing && showAddForm ? (
        <div className="rounded-md border bg-background p-4">
          <p className="mb-3 text-sm font-semibold">Add New Widget</p>
          <WidgetFormFields form={addForm} setForm={setAddForm} kpis={kpis} showKpiSelector />
          <div className="mt-3 flex gap-2">
            <Button type="button" size="sm" onClick={handleAddWidget} disabled={!addForm.kpi_definition_id || createMut.isPending}>
              Add
            </Button>
            <Button type="button" variant="outline" size="sm" onClick={() => setShowAddForm(false)}>
              Cancel
            </Button>
          </div>
        </div>
      ) : null}
    </div>
  );
}

// ─── Widget Form Fields ───────────────────────────────────────────────────────

function WidgetFormFields({
  form,
  setForm,
  kpis,
  showKpiSelector,
}: {
  form: WidgetFormState;
  setForm: React.Dispatch<React.SetStateAction<WidgetFormState>>;
  kpis: KpiDefinition[];
  showKpiSelector: boolean;
}) {
  return (
    <div className="flex flex-wrap gap-4">
      {showKpiSelector ? (
        <div className="flex flex-col gap-1">
          <Label className="text-xs">KPI</Label>
          <select
            className="h-8 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
            value={form.kpi_definition_id ?? ""}
            onChange={(e) => setForm((f) => ({ ...f, kpi_definition_id: Number(e.target.value) || null }))}
          >
            <option value="">Select KPI…</option>
            {kpis.map((k) => (
              <option key={k.id} value={k.id}>
                {k.name} ({k.unit})
              </option>
            ))}
          </select>
        </div>
      ) : null}

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Title (optional)</Label>
        <Input
          className="h-8 text-sm"
          placeholder="Leave blank to use KPI name"
          value={form.title}
          onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
        />
      </div>

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Display Mode</Label>
        <select
          className="h-8 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
          value={form.display_mode}
          onChange={(e) => setForm((f) => ({ ...f, display_mode: e.target.value as DisplayMode }))}
        >
          <option value="today_summary">Today Summary</option>
          <option value="trend_chart">Trend Chart</option>
        </select>
      </div>

      {form.display_mode === "trend_chart" ? (
        <>
          <div className="flex flex-col gap-1">
            <Label className="text-xs">Chart Type</Label>
            <select
              className="h-8 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
              value={form.chart_type}
              onChange={(e) => setForm((f) => ({ ...f, chart_type: e.target.value as ChartType }))}
            >
              <option value="line">Line</option>
              <option value="bar">Bar</option>
            </select>
          </div>

          <div className="flex flex-col gap-1">
            <Label className="text-xs">Time Window (days)</Label>
            <Input
              className="h-8 w-24 text-sm"
              type="number"
              min={1}
              max={30}
              value={form.time_window_days}
              onChange={(e) => setForm((f) => ({ ...f, time_window_days: Math.min(30, Math.max(1, Number(e.target.value))) }))}
            />
          </div>
        </>
      ) : null}

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Column Span</Label>
        <div className="flex gap-2">
          {([1, 2] as const).map((v) => (
            <button
              key={v}
              type="button"
              onClick={() => setForm((f) => ({ ...f, column_span: v }))}
              className={cn(
                "h-8 rounded-md border px-3 text-sm transition-colors",
                form.column_span === v ? "border-primary bg-primary text-primary-foreground" : "border-input bg-background hover:bg-accent"
              )}
            >
              {v} col
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

// ─── Edit Mode Widget Card ────────────────────────────────────────────────────

function EditModeWidgetCard({
  widget,
  onEdit,
  onDelete,
  onToggleSpan,
}: {
  widget: DashboardWidget;
  onEdit: () => void;
  onDelete: () => void;
  onToggleSpan: () => void;
}) {
  return (
    <div className="flex items-center gap-3 p-3">
      <GripVertical className="h-5 w-5 shrink-0 cursor-grab text-muted-foreground" />
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-semibold">{widget.title ?? widget.kpi.name}</p>
        <p className="truncate text-xs text-muted-foreground">{widget.kpi.name}</p>
      </div>
      <span className="shrink-0 rounded border px-2 py-0.5 text-xs text-muted-foreground">
        {widget.display_mode === "today_summary" ? "Today" : `${widget.time_window_days}d`}
      </span>
      <button
        type="button"
        onClick={onToggleSpan}
        className="shrink-0 rounded border px-2 py-0.5 text-xs text-muted-foreground transition-colors hover:bg-accent"
      >
        {widget.column_span === 1 ? "1 col" : "2 col"}
      </button>
      <Button type="button" variant="ghost" size="icon" className="h-7 w-7 shrink-0" onClick={onEdit}>
        <Pencil className="h-3.5 w-3.5" />
      </Button>
      <Button type="button" variant="ghost" size="icon" className="h-7 w-7 shrink-0 text-destructive hover:text-destructive" onClick={onDelete}>
        <Trash2 className="h-3.5 w-3.5" />
      </Button>
    </div>
  );
}

// ─── View Mode Widget Card ────────────────────────────────────────────────────

function ViewModeWidgetCard({ widget }: { widget: DashboardWidget }) {
  const now = useMemo(() => new Date(), []);

  const since = useMemo(() => {
    if (widget.display_mode === "today_summary") {
      const d = new Date(now);
      d.setUTCHours(0, 0, 0, 0);
      return d.toISOString();
    }
    const d = new Date(now);
    d.setDate(d.getDate() - widget.time_window_days);
    return d.toISOString();
  }, [widget.display_mode, widget.time_window_days, now]);

  const until = now.toISOString();

  const dataQuery = useQuery({
    queryKey: ["widget-data", widget.id, since, until],
    queryFn: () => getWidgetData(widget.id, since, until),
    refetchInterval: widget.kpi.is_live ? 30_000 : false,
  });

  const data = dataQuery.data;

  return (
    <div className="flex flex-col gap-2 p-4">
      <div className="flex items-center justify-between gap-2">
        <p className="truncate text-sm font-semibold">{widget.title ?? widget.kpi.name}</p>
        {widget.kpi.is_live ? (
          <span className="shrink-0 rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-700">Live</span>
        ) : null}
      </div>

      {dataQuery.isLoading ? (
        <div className="flex h-20 items-center justify-center text-xs text-muted-foreground">Loading…</div>
      ) : !data || data.total_points === 0 ? (
        <div className="flex h-20 items-center justify-center text-xs text-muted-foreground">No data available</div>
      ) : widget.display_mode === "today_summary" ? (
        <TodaySummaryContent data={data} unit={widget.kpi.unit} />
      ) : (
        <TrendChartContent data={data} chartType={widget.chart_type} unit={widget.kpi.unit} />
      )}
    </div>
  );
}

// ─── Today Summary ────────────────────────────────────────────────────────────

function TodaySummaryContent({ data, unit }: { data: { summary: { latest: number; min: number; max: number; avg: number } | null }; unit: string }) {
  const s = data.summary;
  if (!s) return <div className="flex h-20 items-center justify-center text-xs text-muted-foreground">No data available</div>;

  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-baseline gap-1">
        <span className="text-3xl font-bold tabular-nums">{s.latest.toFixed(2)}</span>
        <span className="text-sm text-muted-foreground">{unit}</span>
      </div>
      <div className="flex gap-4 text-xs text-muted-foreground">
        <span>Min <strong className="text-foreground">{s.min.toFixed(2)}</strong></span>
        <span>Max <strong className="text-foreground">{s.max.toFixed(2)}</strong></span>
        <span>Avg <strong className="text-foreground">{s.avg.toFixed(2)}</strong></span>
      </div>
    </div>
  );
}

// ─── Trend Chart ──────────────────────────────────────────────────────────────

function TrendChartContent({
  data,
  chartType,
  unit,
}: {
  data: { series: { timestamp: string; value: number }[] };
  chartType: "line" | "bar";
  unit: string;
}) {
  const option = useMemo(
    () => ({
      tooltip: { trigger: "axis" },
      grid: { top: 8, right: 12, bottom: 24, left: 48 },
      xAxis: {
        type: "time",
        axisLabel: { fontSize: 10 },
      },
      yAxis: {
        type: "value",
        name: unit,
        nameTextStyle: { fontSize: 10 },
        axisLabel: { fontSize: 10 },
      },
      series: [
        {
          type: chartType,
          data: data.series.map((p) => [p.timestamp, p.value]),
          showSymbol: false,
          smooth: chartType === "line",
        },
      ],
    }),
    [data.series, chartType, unit]
  );

  return <ReactECharts option={option} style={{ height: 200 }} />;
}

function ViewTitle({ icon, title, subtitle, children }: { icon: ReactNode; title: string; subtitle: string; children?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3 rounded-md border bg-background px-4 py-3">
      <div className="min-w-0">
        <div className="flex items-center gap-2 text-sm text-muted-foreground">
          {icon}
          {subtitle}
        </div>
        <h2 className="mt-1 truncate text-lg font-semibold">{title}</h2>
      </div>
      {children}
    </div>
  );
}

function BackButton({ label, onClick }: { label: string; onClick: () => void }) {
  return (
    <Button type="button" variant="outline" size="sm" onClick={onClick}>
      <ChevronLeft className="mr-2 h-4 w-4" />
      {label}
    </Button>
  );
}

function AreaColumn({ title, code, icon, onClick }: { title: string; code: string; icon: ReactNode; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-full flex-col rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      )}
    >
      <div className="flex items-center justify-between gap-3 border-b px-4 py-3">
        <div className="min-w-0">
          <div className="flex items-center gap-2 text-xs uppercase text-muted-foreground">
            {icon}
            {code}
          </div>
          <div className="mt-1 truncate text-sm font-semibold">{title}</div>
        </div>
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
      </div>
      <div className="flex flex-1 items-center justify-center p-4 text-xs text-muted-foreground" />
    </button>
  );
}

function MachineBand({ machine, onClick }: { machine: MachineItem; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "group flex min-h-28 flex-1 rounded-md border bg-background text-left transition-colors hover:border-slate-400 hover:bg-slate-50",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      )}
    >
      <div className="flex w-56 shrink-0 items-center gap-2 border-r px-4 text-sm font-semibold">
        <MonitorCog className="h-4 w-4 text-muted-foreground" />
        <span className="truncate">{machine.machine_id}</span>
      </div>
      <div className="flex flex-1 items-center justify-end px-4">
        <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5" />
      </div>
    </button>
  );
}

function EmptyState({ text }: { text: string }) {
  return <div className="flex min-h-48 items-center justify-center rounded-md border border-dashed bg-background text-sm text-muted-foreground">{text}</div>;
}
