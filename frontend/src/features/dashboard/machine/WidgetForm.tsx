import type { Dispatch, SetStateAction } from "react";
import { Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import type { KpiDefinition } from "@/features/simulator/api";
import type { DashboardWidget } from "@/features/dashboard/api";
import {
  DATE_OFFSET_OPTIONS,
  Y_AXIS_MODE_OPTIONS,
  findSizeByKey,
  sizeOptionsFor,
  type ChartType,
  type DisplayMode,
  type GridArea,
  type YAxisMode,
} from "@/features/dashboard/machine/constants";

export interface WidgetFormState {
  kpi_definition_id: number | null;
  title: string;
  display_mode: DisplayMode;
  chart_type: ChartType;
  time_window_days: number;
  date_offset: number;
  y_axis_mode: YAxisMode;
  size_key: string;
}

export function defaultForm(): WidgetFormState {
  return {
    kpi_definition_id: null,
    title: "",
    display_mode: "today_summary",
    chart_type: "line",
    time_window_days: 7,
    date_offset: 0,
    y_axis_mode: "auto",
    size_key: "1x2",
  };
}

export function formFromWidget(widget: DashboardWidget): WidgetFormState {
  return {
    kpi_definition_id: widget.kpi_definition_id,
    title: widget.title ?? "",
    display_mode: widget.display_mode,
    chart_type: widget.chart_type,
    time_window_days: widget.time_window_days,
    date_offset: widget.date_offset,
    y_axis_mode: widget.y_axis_mode,
    size_key: `${widget.grid_row_span}x${widget.grid_column_span}`,
  };
}

function FormFields({
  form,
  setForm,
  kpis,
  showKpiSelector,
}: {
  form: WidgetFormState;
  setForm: Dispatch<SetStateAction<WidgetFormState>>;
  kpis: KpiDefinition[];
  showKpiSelector: boolean;
}) {
  const sizeOptions = sizeOptionsFor(form.display_mode);

  return (
    <div className="grid gap-3 md:grid-cols-2">
      {showKpiSelector ? (
        <div className="flex flex-col gap-1 md:col-span-2">
          <Label className="text-xs">KPI</Label>
          <select
            className="h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
            value={form.kpi_definition_id ?? ""}
            onChange={(e) =>
              setForm((f) => ({ ...f, kpi_definition_id: Number(e.target.value) || null }))
            }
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

      <div className="flex flex-col gap-1 md:col-span-2">
        <Label className="text-xs">Title (optional)</Label>
        <Input
          className="h-9 text-sm"
          placeholder="Leave blank to use KPI name"
          value={form.title}
          onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
        />
      </div>

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Display Mode</Label>
        <select
          className="h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
          value={form.display_mode}
          onChange={(e) => {
            const nextMode = e.target.value as DisplayMode;
            const nextSize = sizeOptionsFor(nextMode)[0].key;
            setForm((f) => ({ ...f, display_mode: nextMode, size_key: nextSize }));
          }}
        >
          <option value="today_summary">Today Summary</option>
          <option value="last_value">Last Value</option>
          <option value="trend_chart">Trend Chart</option>
          <option value="period_bars">Year / Month / Week / Day Bars</option>
        </select>
      </div>

      <div className="flex flex-col gap-1">
        <Label className="text-xs">Size</Label>
        {form.display_mode === "period_bars" ? (
          <div className="flex h-9 items-center rounded-md border border-input bg-slate-50 px-2 text-sm text-muted-foreground">
            3 × 8 (fixed)
          </div>
        ) : (
          <select
            className="h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
            value={form.size_key}
            onChange={(e) => setForm((f) => ({ ...f, size_key: e.target.value }))}
          >
            {sizeOptions.map((o) => (
              <option key={o.key} value={o.key}>
                {o.label}
              </option>
            ))}
          </select>
        )}
      </div>

      {form.display_mode !== "period_bars" && form.display_mode !== "last_value" ? (
        <div className="flex flex-col gap-1">
          <Label className="text-xs">Date Offset</Label>
          <select
            className="h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
            value={String(form.date_offset)}
            onChange={(e) => setForm((f) => ({ ...f, date_offset: Number(e.target.value) }))}
          >
            {DATE_OFFSET_OPTIONS.map((item) => (
              <option key={item.value} value={item.value}>
                {item.label}
              </option>
            ))}
          </select>
        </div>
      ) : null}

      {form.display_mode === "trend_chart" ? (
        <>
          <div className="flex flex-col gap-1">
            <Label className="text-xs">Chart Type</Label>
            <select
              className="h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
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
              className="h-9 text-sm"
              type="number"
              min={1}
              max={30}
              value={form.time_window_days}
              onChange={(e) =>
                setForm((f) => ({
                  ...f,
                  time_window_days: Math.min(30, Math.max(1, Number(e.target.value) || 1)),
                }))
              }
            />
          </div>

          <div className="flex flex-col gap-1 md:col-span-2">
            <Label className="text-xs">Y-Axis Range</Label>
            <select
              className="h-9 rounded-md border border-input bg-background px-2 text-sm outline-none focus:ring-2 focus:ring-ring"
              value={form.y_axis_mode}
              onChange={(e) => setForm((f) => ({ ...f, y_axis_mode: e.target.value as YAxisMode }))}
            >
              {Y_AXIS_MODE_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
            <p className="text-[11px] text-muted-foreground">
              {Y_AXIS_MODE_OPTIONS.find((o) => o.value === form.y_axis_mode)?.hint}
            </p>
          </div>
        </>
      ) : null}
    </div>
  );
}

export function WidgetEditorDrawer({
  mode,
  selectedArea,
  invalidReason,
  addForm,
  setAddForm,
  editForm,
  setEditForm,
  editingWidget,
  kpis,
  onAdd,
  onSave,
  onCancel,
  onStartAdd,
  addPending,
  savePending,
}: {
  mode: "add" | "edit" | null;
  selectedArea: GridArea | null;
  invalidReason: string | null;
  addForm: WidgetFormState;
  setAddForm: Dispatch<SetStateAction<WidgetFormState>>;
  editForm: WidgetFormState;
  setEditForm: Dispatch<SetStateAction<WidgetFormState>>;
  editingWidget: DashboardWidget | null;
  kpis: KpiDefinition[];
  onAdd: () => void;
  onSave: () => void;
  onCancel: () => void;
  onStartAdd: () => void;
  addPending: boolean;
  savePending: boolean;
}) {
  const activeForm = mode === "add" ? addForm : editForm;
  const size = findSizeByKey(activeForm.size_key, activeForm.display_mode);

  return (
    <aside className="flex min-h-0 flex-col rounded-md border bg-background">
      <div className="border-b px-4 py-4">
        <div className="flex items-center justify-between gap-3">
          <div>
            <p className="text-sm font-semibold">
              {mode === "edit"
                ? `Edit: ${editingWidget?.kpi.name ?? "Widget"}`
                : mode === "add"
                  ? "Add Widget"
                  : "Dashboard Editor"}
            </p>
            <p className="mt-1 text-xs text-muted-foreground">
              {selectedArea
                ? `Anchor row ${selectedArea.row}, col ${selectedArea.column} · size ${size.rowSpan}×${size.columnSpan}`
                : "Choose KPI + size, then click a free cell on the canvas to anchor."}
            </p>
          </div>
          <Button type="button" variant="outline" size="sm" onClick={onCancel}>
            Close
          </Button>
        </div>
      </div>

      <div className="flex-1 overflow-auto p-4">
        {mode === null ? (
          <div className="flex h-full flex-col justify-between gap-4 rounded-md border border-dashed bg-slate-50 p-4">
            <div>
              <p className="text-sm font-medium">Canvas shows the real dashboard preview.</p>
              <p className="mt-2 text-sm text-muted-foreground">
                Click a widget to edit it, or use Add Widget to insert a new one.
              </p>
            </div>
            <Button type="button" onClick={onStartAdd}>
              <Plus className="mr-2 h-4 w-4" />
              Add Widget
            </Button>
          </div>
        ) : (
          <>
            <FormFields
              form={activeForm}
              setForm={mode === "add" ? setAddForm : setEditForm}
              kpis={kpis}
              showKpiSelector={mode === "add"}
            />
            <div className="mt-4 flex gap-2">
              {mode === "add" ? (
                <Button type="button" onClick={onAdd} disabled={Boolean(invalidReason) || addPending}>
                  Add
                </Button>
              ) : (
                <Button type="button" onClick={onSave} disabled={Boolean(invalidReason) || savePending}>
                  Save
                </Button>
              )}
            </div>
            {invalidReason ? <p className="mt-2 text-xs text-amber-700">{invalidReason}</p> : null}
          </>
        )}
      </div>
    </aside>
  );
}
