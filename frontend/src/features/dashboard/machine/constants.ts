export const GRID_ROW_COUNT = 10;
export const GRID_COLUMN_COUNT = 16;
export const GRID_GAP_PX = 8;
// Minimum row height in pixels. Canvas otherwise stretches rows to fit the
// available container height (1fr) so it adapts to the current page area.
// Both edit and view modes share the same rules so previews match the saved view.
export const GRID_ROW_MIN_PX = 56;

export type DisplayMode = "today_summary" | "last_value" | "trend_chart" | "period_bars";
export type ChartType = "line" | "bar";
export type YAxisMode = "auto" | "zero" | "tight";

export type SizeOption = {
  key: string;
  rowSpan: number;
  columnSpan: number;
  label: string;
};

export const SUMMARY_SIZES: SizeOption[] = [
  { key: "1x2", rowSpan: 1, columnSpan: 2, label: "1 × 2 (compact)" },
  { key: "2x2", rowSpan: 2, columnSpan: 2, label: "2 × 2 (large)" },
];

export const TREND_SIZES: SizeOption[] = [
  { key: "2x4", rowSpan: 2, columnSpan: 4, label: "2 × 4" },
  { key: "2x6", rowSpan: 2, columnSpan: 6, label: "2 × 6" },
  { key: "2x8", rowSpan: 2, columnSpan: 8, label: "2 × 8" },
  { key: "3x6", rowSpan: 3, columnSpan: 6, label: "3 × 6" },
  { key: "3x9", rowSpan: 3, columnSpan: 9, label: "3 × 9" },
  { key: "3x12", rowSpan: 3, columnSpan: 12, label: "3 × 12 (wide)" },
];

export const PERIOD_BARS_SIZES: SizeOption[] = [
  { key: "3x8", rowSpan: 3, columnSpan: 8, label: "3 × 8 (fixed)" },
];

export const DATE_OFFSET_OPTIONS: Array<{ label: string; value: number }> = [
  { label: "Today", value: 0 },
  { label: "Yesterday", value: -1 },
  { label: "7 days ago", value: -7 },
  { label: "30 days ago", value: -30 },
];

export const Y_AXIS_MODE_OPTIONS: Array<{ label: string; value: YAxisMode; hint: string }> = [
  { label: "Auto (fit data, 10% padding)", value: "auto", hint: "Best for showing variation" },
  { label: "Zero baseline", value: "zero", hint: "Always start from 0" },
  { label: "Tight (fit data exactly)", value: "tight", hint: "Maximize visible change" },
];

export function sizeOptionsFor(mode: DisplayMode): SizeOption[] {
  if (mode === "today_summary" || mode === "last_value") return SUMMARY_SIZES;
  if (mode === "period_bars") return PERIOD_BARS_SIZES;
  return TREND_SIZES;
}

export function findSizeKey(rowSpan: number, columnSpan: number, mode: DisplayMode): string {
  const opts = sizeOptionsFor(mode);
  return opts.find((o) => o.rowSpan === rowSpan && o.columnSpan === columnSpan)?.key ?? opts[0].key;
}

export function findSizeByKey(key: string, mode: DisplayMode): SizeOption {
  const opts = sizeOptionsFor(mode);
  return opts.find((o) => o.key === key) ?? opts[0];
}

export type GridArea = { row: number; column: number; rowSpan: number; columnSpan: number };
export type GridCell = { row: number; column: number };

export function clampNumber(v: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, v));
}

export function fitAreaInGrid(area: GridArea): GridArea {
  const rowSpan = Math.min(area.rowSpan, GRID_ROW_COUNT);
  const columnSpan = Math.min(area.columnSpan, GRID_COLUMN_COUNT);
  const row = clampNumber(area.row, 1, GRID_ROW_COUNT - rowSpan + 1);
  const column = clampNumber(area.column, 1, GRID_COLUMN_COUNT - columnSpan + 1);
  return { row, column, rowSpan, columnSpan };
}

export function areasOverlap(a: GridArea, b: GridArea): boolean {
  const aRowEnd = a.row + a.rowSpan - 1;
  const aColEnd = a.column + a.columnSpan - 1;
  const bRowEnd = b.row + b.rowSpan - 1;
  const bColEnd = b.column + b.columnSpan - 1;
  return !(aRowEnd < b.row || bRowEnd < a.row || aColEnd < b.column || bColEnd < a.column);
}

export function cellInArea(cell: GridCell, area: GridArea): boolean {
  return (
    cell.row >= area.row &&
    cell.row < area.row + area.rowSpan &&
    cell.column >= area.column &&
    cell.column < area.column + area.columnSpan
  );
}

export type ChartProfile = {
  size: "sm" | "md" | "lg" | "xl";
  axisFont: number;
  legendFont: number;
  grid: { top: number; right: number; bottom: number; left: number };
  showLegend: boolean;
  symbolSize: number;
  lineWidth: number;
};

export function chartProfile(rowSpan: number, columnSpan: number): ChartProfile {
  const area = rowSpan * columnSpan;
  if (area <= 8) {
    return { size: "sm", axisFont: 9, legendFont: 9, grid: { top: 16, right: 8, bottom: 22, left: 36 }, showLegend: false, symbolSize: 3, lineWidth: 1.5 };
  }
  if (area <= 16) {
    return { size: "md", axisFont: 10, legendFont: 10, grid: { top: 20, right: 12, bottom: 26, left: 44 }, showLegend: false, symbolSize: 4, lineWidth: 1.8 };
  }
  if (area <= 27) {
    return { size: "lg", axisFont: 11, legendFont: 11, grid: { top: 28, right: 16, bottom: 30, left: 52 }, showLegend: true, symbolSize: 5, lineWidth: 2 };
  }
  return { size: "xl", axisFont: 12, legendFont: 12, grid: { top: 32, right: 20, bottom: 34, left: 60 }, showLegend: true, symbolSize: 6, lineWidth: 2 };
}
