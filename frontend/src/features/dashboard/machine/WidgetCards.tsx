import { useMemo } from "react";
import { useQuery } from "@tanstack/react-query";
import ReactECharts from "echarts-for-react";
import { Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { getWidgetData, type DashboardWidget } from "@/features/dashboard/api";
import { chartProfile, type ChartProfile, type YAxisMode } from "@/features/dashboard/machine/constants";

export function EditModeWidgetCard({
  widget,
  onDelete,
}: {
  widget: DashboardWidget;
  onEdit: () => void;
  onDelete: () => void;
}) {
  return (
    <div className="group relative h-full w-full">
      <div className="absolute right-1 top-1 z-10 flex gap-1 opacity-0 transition-opacity group-hover:opacity-100">
        <Button
          type="button"
          variant="secondary"
          size="icon"
          className="h-6 w-6"
          onClick={(e) => {
            e.stopPropagation();
            onDelete();
          }}
        >
          <Trash2 className="h-3 w-3 text-destructive" />
        </Button>
      </div>
      <ViewModeWidgetCard widget={widget} />
    </div>
  );
}

export function ViewModeWidgetCard({ widget }: { widget: DashboardWidget }) {
  const { since, until } = useMemo(() => buildWidgetRange(widget), [widget]);

  const dataQuery = useQuery({
    queryKey: ["widget-data", widget.id, since, until],
    queryFn: () => getWidgetData(widget.id, since, until),
    refetchInterval: widget.kpi.is_live ? 30_000 : false,
  });

  const data = dataQuery.data;
  const profile = chartProfile(widget.grid_row_span, widget.grid_column_span);

  return (
    <div className="flex h-full min-h-0 flex-col p-3">
      <div className="flex shrink-0 items-center justify-between gap-2">
        <p className="truncate text-sm font-semibold">{widget.title ?? widget.kpi.name}</p>
        {widget.kpi.is_live ? (
          <span className="shrink-0 rounded-full bg-green-100 px-2 py-0.5 text-[10px] font-medium text-green-700">Live</span>
        ) : null}
      </div>

      <div className="mt-2 min-h-0 flex-1">
        {dataQuery.isLoading ? (
          <CenteredHint text="Loading…" />
        ) : !data || data.total_points === 0 ? (
          <CenteredHint text="No data available" />
        ) : widget.display_mode === "today_summary" ? (
          <TodaySummaryContent
            data={data}
            unit={widget.kpi.unit}
            rowSpan={widget.grid_row_span}
            columnSpan={widget.grid_column_span}
          />
        ) : (
          <TrendChartContent
            data={data}
            chartType={widget.chart_type}
            unit={widget.kpi.unit}
            yAxisMode={widget.y_axis_mode}
            profile={profile}
          />
        )}
      </div>
    </div>
  );
}

function CenteredHint({ text }: { text: string }) {
  return <div className="flex h-full w-full items-center justify-center text-xs text-muted-foreground">{text}</div>;
}

function TodaySummaryContent({
  data,
  unit,
  rowSpan,
  columnSpan,
}: {
  data: { summary: { latest: number; min: number; max: number; avg: number } | null };
  unit: string;
  rowSpan: number;
  columnSpan: number;
}) {
  const s = data.summary;
  if (!s) return <CenteredHint text="No data available" />;
  const isCompact = rowSpan === 1 && columnSpan === 2;
  const valueFontSize = isCompact ? 18 : 26;
  const unitFontSize = isCompact ? 10 : 12;

  return (
    <div className="flex h-full w-full min-w-0 items-center justify-center">
      <div className="flex min-w-0 items-baseline gap-1 overflow-hidden">
        <span
          style={{ fontSize: valueFontSize }}
          className="truncate font-bold leading-none tabular-nums"
        >
          {s.latest.toFixed(2)}
        </span>
        <span
          style={{ fontSize: unitFontSize }}
          className="shrink-0 truncate text-muted-foreground"
        >
          {unit}
        </span>
      </div>
    </div>
  );
}

function TrendChartContent({
  data,
  chartType,
  unit,
  yAxisMode,
  profile,
}: {
  data: { series: { timestamp: string; value: number }[] };
  chartType: "line" | "bar";
  unit: string;
  yAxisMode: YAxisMode;
  profile: ChartProfile;
}) {
  const option = useMemo(() => {
    const yAxis: Record<string, unknown> = {
      type: "value",
      name: unit,
      nameTextStyle: { fontSize: profile.axisFont },
      axisLabel: {
        fontSize: profile.axisFont,
        formatter: (value: number) => {
          if (!Number.isFinite(value)) return String(value);
          const abs = Math.abs(value);
          const decimals = abs >= 100 ? 0 : abs >= 1 ? 1 : abs > 0 ? 2 : 0;
          return Number(value.toFixed(decimals)).toString();
        },
      },
      splitLine: { lineStyle: { type: "dashed", opacity: 0.5 } },
    };
    if (yAxisMode === "auto") {
      yAxis.scale = true;
      yAxis.min = ({ min, max }: { min: number; max: number }) =>
        min === max ? min - 1 : min - (max - min) * 0.1;
      yAxis.max = ({ min, max }: { min: number; max: number }) =>
        min === max ? max + 1 : max + (max - min) * 0.1;
    } else if (yAxisMode === "tight") {
      yAxis.scale = true;
    }
    return {
      tooltip: { trigger: "axis" },
      legend: profile.showLegend
        ? { type: "scroll", textStyle: { fontSize: profile.legendFont }, top: 0 }
        : undefined,
      grid: profile.grid,
      xAxis: { type: "time", axisLabel: { fontSize: profile.axisFont, hideOverlap: true } },
      yAxis,
      series: [
        {
          type: chartType,
          name: unit,
          data: data.series.map((p) => [p.timestamp, p.value]),
          showSymbol: false,
          symbolSize: profile.symbolSize,
          smooth: chartType === "line",
          lineStyle: chartType === "line" ? { width: profile.lineWidth } : undefined,
        },
      ],
    };
  }, [data.series, chartType, unit, yAxisMode, profile]);

  return (
    <ReactECharts
      option={option}
      notMerge
      style={{ height: "100%", width: "100%" }}
      opts={{ renderer: "canvas" }}
    />
  );
}

export function buildWidgetRange(widget: DashboardWidget): { since: string; until: string } {
  const now = new Date();
  const anchor = new Date(now);
  anchor.setDate(anchor.getDate() + widget.date_offset);

  const untilDate = new Date(anchor);
  if (widget.date_offset !== 0) untilDate.setHours(23, 59, 59, 999);

  if (widget.display_mode === "today_summary") {
    const sinceDate = new Date(anchor);
    sinceDate.setHours(0, 0, 0, 0);
    return { since: sinceDate.toISOString(), until: untilDate.toISOString() };
  }

  const sinceDate = new Date(untilDate);
  sinceDate.setDate(sinceDate.getDate() - widget.time_window_days);
  return { since: sinceDate.toISOString(), until: untilDate.toISOString() };
}
