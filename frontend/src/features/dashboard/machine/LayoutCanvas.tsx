import { useLayoutEffect, useRef, useState } from "react";
import { cn } from "@/lib/utils";
import type { DashboardWidget } from "@/features/dashboard/api";
import {
  GRID_COLUMN_COUNT,
  GRID_GAP_PX,
  GRID_ROW_COUNT,
  areasOverlap,
  cellInArea,
  type GridArea,
  type GridCell,
} from "@/features/dashboard/machine/constants";
import { EditModeWidgetCard, ViewModeWidgetCard } from "@/features/dashboard/machine/WidgetCards";

type Props = {
  widgets: DashboardWidget[];
  editing: boolean;
  selectedArea: GridArea | null;
  selectedAreaInvalid?: boolean;
  dropPreviewArea?: GridArea | null;
  dropPreviewInvalid?: boolean;
  editingWidgetId: number | null;
  selectionEnabled: boolean;
  draggingWidgetId: number | null;
  showGrid?: boolean;
  onGridCellClick?: (cell: GridCell) => void;
  onGridCellHover?: (cell: GridCell) => void;
  onGridCellDragOver?: (cell: GridCell) => void;
  onGridDrop?: (cell: GridCell) => void;
  onWidgetDragStart?: (
    widget: DashboardWidget,
    grabOffset: { rowOffset: number; columnOffset: number },
  ) => void;
  onWidgetDragEnd?: () => void;
  onEditWidget?: (widget: DashboardWidget) => void;
  onDeleteWidget?: (widgetId: number) => void;
};

export function LayoutCanvas(props: Props) {
  const {
    widgets,
    editing,
    selectedArea,
    selectedAreaInvalid,
    dropPreviewArea,
    dropPreviewInvalid,
    editingWidgetId,
    selectionEnabled,
    draggingWidgetId,
    onGridCellClick,
    onGridCellHover,
    onGridCellDragOver,
    onGridDrop,
    onWidgetDragStart,
    onWidgetDragEnd,
    onEditWidget,
    onDeleteWidget,
    showGrid = false,
  } = props;

  const rowsToRender = GRID_ROW_COUNT;
  const RATIO = GRID_COLUMN_COUNT / GRID_ROW_COUNT;
  const outerRef = useRef<HTMLDivElement>(null);
  const gridRef = useRef<HTMLDivElement>(null);
  const [canvasSize, setCanvasSize] = useState({ width: 0, height: 0 });

  useLayoutEffect(() => {
    const el = outerRef.current;
    if (!el) return;
    const ro = new ResizeObserver(([entry]) => {
      const w = entry.contentRect.width;
      const h = entry.contentRect.height;
      if (w === 0 || h === 0) return;
      const fitByHeight = h * RATIO;
      const width = Math.min(w, fitByHeight);
      const height = width / RATIO;
      setCanvasSize({ width, height });
    });
    ro.observe(el);
    return () => ro.disconnect();
  }, [RATIO]);

  const isCellBlocked = (cell: GridCell, ignoreWidgetId?: number) =>
    widgets.some((widget) => widget.id !== ignoreWidgetId && cellInArea(cell, widgetToArea(widget)));

  const cellSelected = (cell: GridCell) => (selectedArea ? cellInArea(cell, selectedArea) : false);

  const gridStyle = {
    gap: `${GRID_GAP_PX}px`,
    gridTemplateColumns: `repeat(${GRID_COLUMN_COUNT}, minmax(0, 1fr))`,
    gridTemplateRows: `repeat(${rowsToRender}, minmax(0, 1fr))`,
  } as const;

  const wrapper = (
    <div
      className="relative h-full w-full"
      onDragOver={(event) => {
        if (!editing || draggingWidgetId === null) return;
        const rect = gridRef.current?.getBoundingClientRect();
        if (!rect) return;
        event.preventDefault();
        const cell = pickCellFromPoint(rect, event.clientX, event.clientY, rowsToRender);
        onGridCellDragOver?.(cell);
      }}
      onDrop={(event) => {
        if (!editing || draggingWidgetId === null) return;
        const rect = gridRef.current?.getBoundingClientRect();
        if (!rect) return;
        event.preventDefault();
        const cell = pickCellFromPoint(rect, event.clientX, event.clientY, rowsToRender);
        onGridDrop?.(cell);
      }}
    >
      {!editing && showGrid ? (
        <div
          className="pointer-events-none absolute inset-0 grid"
          style={gridStyle}
        >
          {Array.from({ length: rowsToRender * GRID_COLUMN_COUNT }).map((_, i) => (
            <div key={i} className="rounded border border-dashed border-slate-200" />
          ))}
        </div>
      ) : null}

      {editing ? (
        <div
          ref={gridRef}
          className="absolute inset-0 grid"
          style={gridStyle}
        >
          {Array.from({ length: rowsToRender }).map((_, rowIndex) =>
            Array.from({ length: GRID_COLUMN_COUNT }).map((__, colIndex) => {
              const cell: GridCell = { row: rowIndex + 1, column: colIndex + 1 };
              const blocked = isCellBlocked(cell, draggingWidgetId ?? undefined);
              const selected = cellSelected(cell);
              return (
                <button
                  key={`${cell.row}-${cell.column}`}
                  type="button"
                  className={cn(
                    "min-h-0 rounded border border-dashed border-slate-200 bg-white/90 transition-colors",
                    selectionEnabled && !blocked && "hover:bg-primary/10",
                    selectionEnabled && selected && !selectedAreaInvalid && "border-primary bg-primary/15",
                    selectionEnabled && selected && selectedAreaInvalid && "border-red-400 bg-red-100",
                    draggingWidgetId !== null && !blocked && "hover:bg-emerald-100",
                    blocked && "bg-slate-100",
                  )}
                  onMouseDown={() => onGridCellClick?.(cell)}
                  onMouseEnter={() => onGridCellHover?.(cell)}
                />
              );
            }),
          )}
        </div>
      ) : null}

      <div
        className="pointer-events-none absolute inset-0 grid"
        style={gridStyle}
      >
        {widgets.map((widget) => {
          const area = widgetToArea(widget);
          return (
            <div
              key={widget.id}
              draggable={editing && !selectionEnabled}
              onDragStart={(event) => {
                const rect = event.currentTarget.getBoundingClientRect();
                const cellW = rect.width / widget.grid_column_span;
                const cellH = rect.height / widget.grid_row_span;
                const colOffset = Math.min(
                  widget.grid_column_span - 1,
                  Math.max(0, Math.floor((event.clientX - rect.left) / cellW)),
                );
                const rowOffset = Math.min(
                  widget.grid_row_span - 1,
                  Math.max(0, Math.floor((event.clientY - rect.top) / cellH)),
                );
                onWidgetDragStart?.(widget, { rowOffset, columnOffset: colOffset });
              }}
              onDragEnd={() => onWidgetDragEnd?.()}
              onClick={() => {
                if (!editing || selectionEnabled) return;
                onEditWidget?.(widget);
              }}
              className={cn(
                "rounded-md border bg-background shadow-sm transition-opacity",
                editingWidgetId === widget.id && "ring-2 ring-primary",
                draggingWidgetId === widget.id && "opacity-20",
                editing && !selectionEnabled && "pointer-events-auto cursor-pointer",
                editing && draggingWidgetId !== null && draggingWidgetId !== widget.id && "pointer-events-none",
                !editing && "pointer-events-auto",
              )}
              style={gridAreaStyle(area)}
            >
              {editing ? (
                <EditModeWidgetCard
                  widget={widget}
                  onEdit={() => onEditWidget?.(widget)}
                  onDelete={() => onDeleteWidget?.(widget.id)}
                />
              ) : (
                <ViewModeWidgetCard widget={widget} />
              )}
            </div>
          );
        })}
      </div>

      {editing && selectedArea ? (
        <div
          className="pointer-events-none absolute z-30 grid"
          style={{ ...gridStyle, inset: 0 }}
        >
          <div
            className={cn(
              "rounded-md border-2",
              selectedAreaInvalid ? "border-red-500 bg-red-200/30" : "border-primary bg-primary/15",
            )}
            style={gridAreaStyle(selectedArea)}
          />
        </div>
      ) : null}

      {editing && draggingWidgetId !== null && dropPreviewArea ? (
        <div
          className="pointer-events-none absolute z-40 grid"
          style={{ ...gridStyle, inset: 0 }}
        >
          <div
            className={cn(
              "rounded-md border-2 border-dashed shadow-lg",
              dropPreviewInvalid
                ? "border-red-500 bg-red-200/40"
                : "border-emerald-500 bg-emerald-200/40",
            )}
            style={gridAreaStyle(dropPreviewArea)}
          />
        </div>
      ) : null}
    </div>
  );

  return (
    <div ref={outerRef} className="flex h-full w-full items-center justify-center overflow-hidden">
      {editing ? (
        <div
          className="rounded-md border bg-slate-50 p-2"
          style={{ width: canvasSize.width, height: canvasSize.height }}
        >
          {wrapper}
        </div>
      ) : (
        <div className="h-full w-full rounded-md border bg-slate-50 p-2">{wrapper}</div>
      )}
    </div>
  );
}

function widgetToArea(widget: DashboardWidget): GridArea {
  return {
    row: widget.grid_row,
    column: widget.grid_column,
    rowSpan: widget.grid_row_span,
    columnSpan: widget.grid_column_span,
  };
}

function gridAreaStyle(area: GridArea) {
  return {
    gridRow: `${area.row} / span ${area.rowSpan}`,
    gridColumn: `${area.column} / span ${area.columnSpan}`,
  };
}

function pickCellFromPoint(
  rect: DOMRect,
  clientX: number,
  clientY: number,
  rowCount: number,
): GridCell {
  const x = Math.max(0, Math.min(rect.width - 1, clientX - rect.left));
  const y = Math.max(0, Math.min(rect.height - 1, clientY - rect.top));
  const cellW = (rect.width - (GRID_COLUMN_COUNT - 1) * GRID_GAP_PX) / GRID_COLUMN_COUNT;
  const cellH = (rect.height - (rowCount - 1) * GRID_GAP_PX) / rowCount;
  const column = Math.min(
    GRID_COLUMN_COUNT,
    Math.max(1, Math.floor(x / (cellW + GRID_GAP_PX)) + 1),
  );
  const row = Math.min(rowCount, Math.max(1, Math.floor(y / (cellH + GRID_GAP_PX)) + 1));
  return { row, column };
}

export function hasGridCollision(
  widgets: DashboardWidget[],
  area: GridArea,
  ignoreWidgetId?: number,
): boolean {
  return widgets.some(
    (widget) => widget.id !== ignoreWidgetId && areasOverlap(widgetToArea(widget), area),
  );
}
