import { useMemo } from "react";
import { useQuery } from "@tanstack/react-query";
import ReactECharts from "echarts-for-react";
import { Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { getWidgetData, getWidgetPeriodBars, type DashboardWidget, type WidgetPeriodBars } from "@/features/dashboard/api";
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

  const periodBarsQuery = useQuery({
    queryKey: ["widget-period-bars", widget.id],
    queryFn: () => getWidgetPeriodBars(widget.id),
    enabled: widget.display_mode === "period_bars",
    refetchInterval: widget.kpi.is_live ? 30_000 : false,
  });

  const dataQuery = useQuery({
    queryKey: ["widget-data", widget.id, since, until],
    queryFn: () => getWidgetData(widget.id, since, until),
    enabled: widget.display_mode !== "period_bars",
    refetchInterval: widget.kpi.is_live ? 30_000 : false,
  });

  const profile = chartProfile(widget.grid_row_span, widget.grid_column_span);
  const isPeriodBars = widget.display_mode === "period_bars";
  const loading = isPeriodBars ? periodBarsQuery.isLoading : dataQuery.isLoading;
  const data = dataQuery.data;
  const periodBars = periodBarsQuery.data;

  return (
    <div className={cn("flex h-full min-h-0 flex-col", isPeriodBars ? "p-1.5" : "p-3")}>
      <div className="flex shrink-0 items-center justify-between gap-2">
        <p className="truncate text-sm font-semibold">{widget.title ?? widget.kpi.name}</p>
        {widget.kpi.is_live ? (
          <span className="shrink-0 rounded-full bg-green-100 px-2 py-0.5 text-[10px] font-medium text-green-700">Live</span>
        ) : null}
      </div>

      <div className={cn("min-h-0 flex-1", isPeriodBars ? "mt-1" : "mt-2")}>
        {loading ? (
          <CenteredHint text="Loading…" />
        ) : isPeriodBars ? (
          periodBars ? (
            <PeriodBarsContent data={periodBars} profile={profile} />
          ) : (
            <CenteredHint text="No data available" />
          )
        ) : !data || data.total_points === 0 ? (
          <CenteredHint text="No data available" />
        ) : widget.display_mode === "today_summary" || widget.display_mode === "last_value" ? (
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

function PeriodBarsContent({ data, profile }: { data: WidgetPeriodBars; profile: ChartProfile }) {
  const option = useMemo(() => {
    type Seg = "ytd" | "month" | "week" | "day" | "gap";
    type BarItem = {
      label: string;
      value: number | null;
      seg: Seg;
      status?: string | null;
    };

    const bars: BarItem[] = [];
    const pushGap = () => bars.push({ label: "", value: null, seg: "gap" });

    bars.push({ label: `YTD ${String(data.year).slice(-2)}`, value: data.ytd_avg, seg: "ytd" });
    if (data.months.length) {
      pushGap();
      for (const m of data.months) bars.push({ label: m.label, value: m.value, seg: "month" });
    }
    if (data.weeks.length) {
      pushGap();
      for (const w of data.weeks) bars.push({ label: w.label, value: w.value, seg: "week" });
    }
    if (data.last5.length) {
      pushGap();
      for (const d of data.last5) bars.push({ label: d.label, value: d.value, seg: "day", status: d.status });
    }

    const labels = bars.map((b) => b.label);
    const validValues = bars
      .map((b) => b.value)
      .filter((v): v is number => typeof v === "number" && Number.isFinite(v));
    const maxV = validValues.length ? Math.max(...validValues) : 0;
    // Use a fixed baseline at 90% of the peak to emphasize near-top variation.
    const yMin = maxV > 0 ? maxV * 0.9 : 0;

    const fmt = (v: number): string => {
      const abs = Math.abs(v);
      const decimals = abs >= 100 ? 0 : abs >= 1 ? 1 : 2;
      return Number(v.toFixed(decimals)).toString();
    };

    const barData = bars.map((b) => {
      if (b.seg === "gap") {
        return {
          value: null,
          itemStyle: { color: "rgba(0,0,0,0)" },
          emphasis: { disabled: true },
          tooltip: { show: false },
          label: { show: false },
        };
      }

      let color = "#0891b2";
      if (b.seg === "ytd") color = "#1d4ed8";
      if (b.seg === "month") color = "#0284c7";
      if (b.seg === "week") color = "#0891b2";
      if (b.seg === "day") {
        const s = b.status ?? "none";
        if (s === "crit") color = "#e11d48";
        else if (s === "warn") color = "#d97706";
        else color = "#0f766e";
      }

      return {
        value: b.value,
        itemStyle: { color, borderRadius: [2, 2, 0, 0] },
        label: {
          show: b.value != null,
          position: "top",
          fontSize: Math.max(12, profile.axisFont + 2),
          color: "#334155",
          formatter: (p: { value: number }) => fmt(p.value),
        },
      };
    });

    return {
      animation: false,
      tooltip: {
        trigger: "axis",
        axisPointer: { type: "shadow" },
        formatter: (params: Array<{ dataIndex: number; value: number | null }>) => {
          const p = params?.[0];
          if (!p) return "";
          const b = bars[p.dataIndex];
          if (!b || b.seg === "gap" || b.value == null) return "";
          return `${b.label}<br/>${fmt(b.value)}${data.unit || ""}`;
        },
      },
      grid: {
        // Use tighter margins than generic widget charts so bars occupy more area.
        left: 8,
        right: 2,
          top: 30,
        bottom: 16,
        containLabel: true,
      },
      xAxis: {
        type: "category",
        data: labels,
        axisLabel: {
          fontSize: profile.axisFont + 1,
          interval: 0,
          rotate: labels.length > 16 ? 35 : 0,
          formatter: (_label: string, idx: number) => (bars[idx]?.seg === "gap" ? "" : _label),
        },
        axisTick: { show: false },
      },
      yAxis: {
        type: "value",
        scale: true,
        min: yMin,
        axisLabel: {
          fontSize: profile.axisFont + 1,
          formatter: (value: number) => fmt(value),
        },
        splitLine: { lineStyle: { type: "dashed", opacity: 0.5 } },
      },
      series: [
        {
          type: "bar",
          data: barData,
          barMaxWidth: 28,
          barCategoryGap: "18%",
        },
      ],
    };
  }, [data, profile]);

  return <ReactECharts option={option} notMerge style={{ height: "100%", width: "100%" }} opts={{ renderer: "canvas" }} />;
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

  if (widget.display_mode === "last_value") {
    const sinceDate = new Date(now);
    sinceDate.setDate(sinceDate.getDate() - 1);
    return { since: sinceDate.toISOString(), until: now.toISOString() };
  }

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
