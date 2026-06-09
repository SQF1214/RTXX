import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { MonitorCog, Pencil, Plus, Grid3x3 } from "lucide-react";
import { Button } from "@/components/ui/button";
import type { HptItem, MachineItem, ManufacturingUnitItem, PlantItem } from "@/features/master-data/api";
import {
  createWidget,
  deleteWidget,
  listWidgets,
  reorderWidgets,
  updateWidget,
  type DashboardWidget,
  type WidgetCreate,
  type WidgetUpdate,
} from "@/features/dashboard/api";
import { listKpis } from "@/features/simulator/api";
import { BackButton, EmptyState } from "@/features/dashboard/hierarchy";
import { LayoutCanvas, hasGridCollision } from "@/features/dashboard/machine/LayoutCanvas";
import {
  WidgetEditorDrawer,
  defaultForm,
  formFromWidget,
  type WidgetFormState,
} from "@/features/dashboard/machine/WidgetForm";
import {
  findSizeByKey,
  fitAreaInGrid,
  sizeOptionsFor,
  type GridArea,
  type GridCell,
} from "@/features/dashboard/machine/constants";

export function MachineWidgetDashboard({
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
  const [anchorCell, setAnchorCell] = useState<GridCell | null>(null);
  const [draggingWidgetId, setDraggingWidgetId] = useState<number | null>(null);
  const [dragGrabOffset, setDragGrabOffset] = useState<{ rowOffset: number; columnOffset: number }>(
    { rowOffset: 0, columnOffset: 0 },
  );
  const [dropPreviewArea, setDropPreviewArea] = useState<GridArea | null>(null);
  const [showGrid, setShowGrid] = useState(true);

  const widgetsQuery = useQuery({
    queryKey: ["dashboard-widgets", machine.id],
    queryFn: () => listWidgets(machine.id),
  });

  const kpisQuery = useQuery({
    queryKey: ["kpis", machine.id],
    queryFn: () => listKpis({ machine_id: machine.id }),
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

  const kpis = kpisQuery.data ?? [];
  const editorMode: "add" | "edit" | null = showAddForm ? "add" : editingWidgetId !== null ? "edit" : null;
  const editingWidget = useMemo(
    () => localWidgets.find((w) => w.id === editingWidgetId) ?? null,
    [localWidgets, editingWidgetId],
  );

  // Computed preview area for the editor.
  const previewArea: GridArea | null = useMemo(() => {
    if (editorMode === "add") {
      if (!anchorCell) return null;
      const size = findSizeByKey(addForm.size_key, addForm.display_mode);
      return fitAreaInGrid({
        row: anchorCell.row,
        column: anchorCell.column,
        rowSpan: size.rowSpan,
        columnSpan: size.columnSpan,
      });
    }
    if (editorMode === "edit" && editingWidget) {
      const size = findSizeByKey(editForm.size_key, editForm.display_mode);
      return fitAreaInGrid({
        row: editForm.size_key === formFromWidget(editingWidget).size_key ? editingWidget.grid_row : editingWidget.grid_row,
        column: editingWidget.grid_column,
        rowSpan: size.rowSpan,
        columnSpan: size.columnSpan,
      });
    }
    return null;
  }, [editorMode, anchorCell, addForm.size_key, addForm.display_mode, editingWidget, editForm.size_key, editForm.display_mode]);

  const previewInvalid = useMemo(() => {
    if (!previewArea) return false;
    return hasGridCollision(localWidgets, previewArea, editorMode === "edit" ? editingWidgetId ?? undefined : undefined);
  }, [previewArea, localWidgets, editorMode, editingWidgetId]);

  const dropPreviewInvalid = useMemo(() => {
    if (!dropPreviewArea || draggingWidgetId === null) return false;
    return hasGridCollision(localWidgets, dropPreviewArea, draggingWidgetId);
  }, [dropPreviewArea, localWidgets, draggingWidgetId]);

  function resetEditor() {
    setShowAddForm(false);
    setEditingWidgetId(null);
    setAddForm(defaultForm());
    setEditForm(defaultForm());
    setAnchorCell(null);
    setDraggingWidgetId(null);
  }

  function handleStartAdd() {
    setEditingWidgetId(null);
    setAddForm(defaultForm());
    setShowAddForm(true);
    setAnchorCell(null);
  }

  function handleEditClick(widget: DashboardWidget) {
    setShowAddForm(false);
    setEditingWidgetId(widget.id);
    setEditForm(formFromWidget(widget));
    setAnchorCell(null);
  }

  function handleGridCellClick(cell: GridCell) {
    if (!editing) return;
    if (editorMode === null) {
      setEditingWidgetId(null);
      setShowAddForm(true);
    }
    if (editorMode === "edit") {
      // Move widget to clicked anchor.
      const widget = editingWidget;
      if (!widget) return;
      const size = findSizeByKey(editForm.size_key, editForm.display_mode);
      const next = fitAreaInGrid({ row: cell.row, column: cell.column, rowSpan: size.rowSpan, columnSpan: size.columnSpan });
      if (hasGridCollision(localWidgets, next, widget.id)) return;
      setLocalWidgets((ws) =>
        ws.map((w) =>
          w.id === widget.id
            ? { ...w, grid_row: next.row, grid_column: next.column, grid_row_span: next.rowSpan, grid_column_span: next.columnSpan }
            : w,
        ),
      );
      return;
    }
    setAnchorCell(cell);
  }

  function handleGridCellHover(cell: GridCell) {
    if (!editing || editorMode !== "add" || anchorCell !== null) return;
    // Preview while hovering before commit.
    setAnchorCell(cell);
  }

  function handleGridCellDragOver(cell: GridCell) {
    if (!editing || draggingWidgetId === null) return;
    const widget = localWidgets.find((w) => w.id === draggingWidgetId);
    if (!widget) return;
    const next = fitAreaInGrid({
      row: cell.row - dragGrabOffset.rowOffset,
      column: cell.column - dragGrabOffset.columnOffset,
      rowSpan: widget.grid_row_span,
      columnSpan: widget.grid_column_span,
    });
    setDropPreviewArea((prev) =>
      prev && prev.row === next.row && prev.column === next.column ? prev : next,
    );
  }

  function handleWidgetDrop(cell: GridCell) {
    if (!editing || draggingWidgetId === null) return;
    const widget = localWidgets.find((w) => w.id === draggingWidgetId);
    setDraggingWidgetId(null);
    setDropPreviewArea(null);
    if (!widget) return;
    const next = fitAreaInGrid({
      row: cell.row - dragGrabOffset.rowOffset,
      column: cell.column - dragGrabOffset.columnOffset,
      rowSpan: widget.grid_row_span,
      columnSpan: widget.grid_column_span,
    });
    if (hasGridCollision(localWidgets, next, widget.id)) return;
    setLocalWidgets((ws) =>
      ws.map((w) =>
        w.id === widget.id
          ? { ...w, grid_row: next.row, grid_column: next.column, grid_row_span: next.rowSpan, grid_column_span: next.columnSpan }
          : w,
      ),
    );
    // Persist immediately so it survives reload.
    updateMut.mutate({
      id: widget.id,
      payload: { grid_row: next.row, grid_column: next.column, grid_row_span: next.rowSpan, grid_column_span: next.columnSpan },
    });
    if (editingWidgetId === widget.id) {
      setEditForm((f) => ({ ...f, size_key: `${next.rowSpan}x${next.columnSpan}` }));
    }
  }

  function handleAddWidget() {
    if (!addForm.kpi_definition_id || !previewArea || previewInvalid) return;
    const payload: WidgetCreate = {
      kpi_definition_id: addForm.kpi_definition_id,
      title: addForm.title.trim() || null,
      display_mode: addForm.display_mode,
      chart_type: addForm.chart_type,
      time_window_days: addForm.time_window_days,
      date_offset: addForm.date_offset,
      y_axis_mode: addForm.y_axis_mode,
      grid_row: previewArea.row,
      grid_column: previewArea.column,
      grid_row_span: previewArea.rowSpan,
      grid_column_span: previewArea.columnSpan,
    };
    createMut.mutate(payload, {
      onSuccess: () => {
        setAddForm(defaultForm());
        setShowAddForm(false);
        setAnchorCell(null);
      },
    });
  }

  function handleSaveWidget() {
    if (!editingWidget || !previewArea || previewInvalid) return;
    const payload: WidgetUpdate = {
      title: editForm.title.trim() || null,
      display_mode: editForm.display_mode,
      chart_type: editForm.chart_type,
      time_window_days: editForm.time_window_days,
      date_offset: editForm.date_offset,
      y_axis_mode: editForm.y_axis_mode,
      grid_row: previewArea.row,
      grid_column: previewArea.column,
      grid_row_span: previewArea.rowSpan,
      grid_column_span: previewArea.columnSpan,
    };
    updateMut.mutate(
      { id: editingWidget.id, payload },
      {
        onSuccess: () => {
          setEditingWidgetId(null);
          setEditForm(defaultForm());
        },
      },
    );
  }

  function handleDone() {
    reorderMut.mutate(localWidgets.map((w) => w.id));
    setEditing(false);
    resetEditor();
  }

  // Ensure size_key is valid when display_mode changes in edit form.
  useEffect(() => {
    if (editorMode !== "edit") return;
    const opts = sizeOptionsFor(editForm.display_mode);
    if (!opts.find((o) => o.key === editForm.size_key)) {
      setEditForm((f) => ({ ...f, size_key: opts[0].key }));
    }
  }, [editForm.display_mode, editorMode, editForm.size_key]);

  const invalidReason = useMemo(() => {
    if (editorMode === "add") {
      if (!addForm.kpi_definition_id) return "Please select KPI first";
      if (!previewArea) return "Click a free cell on the canvas to set the anchor";
      if (previewInvalid) return "Selected area overlaps an existing widget";
      return null;
    }
    if (editorMode === "edit") {
      if (previewInvalid) return "Size overlaps another widget — drag the widget to a free area";
      return null;
    }
    return null;
  }, [editorMode, addForm.kpi_definition_id, previewArea, previewInvalid]);

  return (
    <div className="flex h-full min-h-0 flex-col gap-2">
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-md border bg-background px-3 py-1.5">
        <div className="min-w-0">
          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <MonitorCog className="h-3.5 w-3.5" />
            {`${plant.name} / ${selectedMu.name} / ${selectedHpt.name} / Machine View`}
          </div>
          <h2 className="truncate text-base font-semibold leading-tight">{machine.machine_id}</h2>
        </div>
        <div className="flex items-center gap-2">
          {editing ? (
            <>
              <Button type="button" variant="outline" size="sm" onClick={handleStartAdd}>
                <Plus className="mr-1 h-4 w-4" />
                Add Widget
              </Button>
              <Button type="button" size="sm" onClick={handleDone}>
                Done
              </Button>
            </>
          ) : (
            <>
              <Button
                type="button"
                variant={showGrid ? "secondary" : "outline"}
                size="sm"
                onClick={() => setShowGrid((v) => !v)}
              >
                <Grid3x3 className="mr-1 h-4 w-4" />
                {showGrid ? "Hide Grid" : "Show Grid"}
              </Button>
              <Button type="button" variant="outline" size="sm" onClick={() => setEditing(true)}>
                <Pencil className="mr-1 h-4 w-4" />
                Edit Dashboard
              </Button>
              <BackButton label="HPT View" onClick={onBack} />
            </>
          )}
        </div>
      </div>

      {widgetsQuery.isLoading ? (
        <EmptyState text="Loading widgets..." />
      ) : editing ? (
        <div className="grid min-h-0 flex-1 gap-3 xl:grid-cols-[minmax(0,1fr)_360px]">
          <div className="min-h-0 overflow-hidden">
            <LayoutCanvas
              widgets={localWidgets}
              editing
              selectedArea={previewArea}
              selectedAreaInvalid={previewInvalid}
              dropPreviewArea={dropPreviewArea}
              dropPreviewInvalid={dropPreviewInvalid}
              editingWidgetId={editingWidgetId}
              selectionEnabled={editorMode === "add"}
              draggingWidgetId={draggingWidgetId}
              onGridCellClick={handleGridCellClick}
              onGridCellHover={handleGridCellHover}
              onGridCellDragOver={handleGridCellDragOver}
              onGridDrop={handleWidgetDrop}
              onWidgetDragStart={(widget, offset) => {
                setDraggingWidgetId(widget.id);
                setDragGrabOffset(offset);
              }}
              onWidgetDragEnd={() => {
                setDraggingWidgetId(null);
                setDropPreviewArea(null);
                setDragGrabOffset({ rowOffset: 0, columnOffset: 0 });
              }}
              onEditWidget={handleEditClick}
              onDeleteWidget={(id) => deleteMut.mutate(id)}
            />
          </div>

          <WidgetEditorDrawer
            mode={editorMode}
            selectedArea={previewArea}
            invalidReason={invalidReason}
            addForm={addForm}
            setAddForm={setAddForm}
            editForm={editForm}
            setEditForm={setEditForm}
            editingWidget={editingWidget}
            kpis={kpis}
            onAdd={handleAddWidget}
            onSave={handleSaveWidget}
            onCancel={resetEditor}
            onStartAdd={handleStartAdd}
            addPending={createMut.isPending}
            savePending={updateMut.isPending}
          />
        </div>
      ) : (
        <div className="min-h-0 flex-1 overflow-hidden">
          <LayoutCanvas
            widgets={localWidgets}
            editing={false}
            selectedArea={null}
            editingWidgetId={null}
            selectionEnabled={false}
            draggingWidgetId={null}
            showGrid={showGrid}
          />
        </div>
      )}
    </div>
  );
}
