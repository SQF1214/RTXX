import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import ReactECharts from "echarts-for-react";
import { RefreshCw, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  type EquipmentSensor,
  fetchEquipmentAlarmRules,
  fetchEquipmentSensorData,
} from "@/features/master-data/api";

export function SensorDataChartDialog({
  equipmentId,
  sensor,
  onClose,
}: {
  equipmentId: number;
  sensor: EquipmentSensor;
  onClose: () => void;
}) {
  const [windowMinutes, setWindowMinutes] = useState(5);
  const query = useQuery({
    queryKey: ["equipment-sensor-data", equipmentId, sensor.id, windowMinutes],
    queryFn: () =>
      fetchEquipmentSensorData(equipmentId, sensor.id, windowMinutes),
    refetchInterval: sensor.is_live
      ? Math.max(1000, sensor.frequency_seconds * 1000)
      : false,
  });
  const points = query.data ?? [];
  const rulesQuery = useQuery({
    queryKey: ["equipment-alarm-rules", equipmentId],
    queryFn: () => fetchEquipmentAlarmRules(equipmentId),
  });
  const directRules = (rulesQuery.data ?? []).filter(
    (rule) =>
      rule.is_enabled &&
      rule.rule_type === "single" &&
      rule.primary_sensor_id === sensor.id,
  );
  const thresholdLines = directRules.flatMap((rule) => {
    const lines: Array<Record<string, unknown>> = [];
    const addLine = (
      value: number | null,
      level: "Yellow" | "Red",
      direction: "Low" | "High",
      color: string,
    ) => {
      if (value == null) return;
      lines.push({
        yAxis: value,
        level,
        name: `${rule.name} · ${level} ${direction}`,
        lineStyle: { color, width: 1.5, type: "dashed" },
        label: {
          show: true,
          position: "insideEndTop",
          formatter: `${rule.name} · ${level} ${direction}: ${value}`,
          color,
          fontSize: 10,
        },
      });
    };
    addLine(rule.warn_low, "Yellow", "Low", "#d97706");
    addLine(rule.warn_high, "Yellow", "High", "#d97706");
    addLine(rule.crit_low, "Red", "Low", "#dc2626");
    addLine(rule.crit_high, "Red", "High", "#dc2626");
    return lines;
  });
  const yellowThresholdLines = thresholdLines.filter(
    (line) => line.level === "Yellow",
  );
  const redThresholdLines = thresholdLines.filter(
    (line) => line.level === "Red",
  );
  const yellowThresholdValues = directRules.flatMap((rule) =>
    [rule.warn_low, rule.warn_high].filter(
      (value): value is number => value != null,
    ),
  );
  const allThresholdValues = directRules.flatMap((rule) =>
    [rule.warn_low, rule.warn_high, rule.crit_low, rule.crit_high].filter(
      (value): value is number => value != null,
    ),
  );
  const measuredValues = points.map((point) => point.value);
  const yAxisMinimum =
    Math.min(
      ...(yellowThresholdValues.length
        ? yellowThresholdValues
        : [sensor.simulation_min]),
      ...measuredValues,
      ...allThresholdValues,
    ) - 5;
  const yAxisMaximum =
    Math.max(
      ...(measuredValues.length || allThresholdValues.length
        ? [...measuredValues, ...allThresholdValues]
        : [sensor.simulation_max]),
    ) + 5;
  const windowEnd = Date.now();
  const windowStart = windowEnd - windowMinutes * 60 * 1000;
  const seriesData: Array<[string, number | null]> = [];
  const expectedIntervalMs = sensor.frequency_seconds * 1000;
  points.forEach((point, index) => {
    const previous = points[index - 1];
    if (previous) {
      const previousTime = new Date(previous.timestamp).getTime();
      const currentTime = new Date(point.timestamp).getTime();
      if (currentTime - previousTime > expectedIntervalMs * 1.5) {
        seriesData.push([
          new Date(previousTime + expectedIntervalMs).toISOString(),
          null,
        ]);
      }
    }
    seriesData.push([point.timestamp, point.value]);
  });
  const option = {
    animation: false,
    grid: { left: 58, right: 24, top: 28, bottom: 72 },
    tooltip: {
      trigger: "axis",
      valueFormatter: (value: number | null) =>
        value == null
          ? "No data"
          : `${Number(value).toFixed(sensor.decimal_places)}${sensor.unit ? ` ${sensor.unit}` : ""}`,
    },
    xAxis: {
      type: "time",
      min: windowStart,
      max: windowEnd,
      name: "Time",
      nameLocation: "middle",
      nameGap: 38,
      axisLabel: { hideOverlap: true },
    },
    yAxis: {
      type: "value",
      name: sensor.unit || "Value",
      min: yAxisMinimum,
      max: yAxisMaximum,
    },
    dataZoom: [
      { type: "inside", xAxisIndex: 0 },
      { type: "slider", xAxisIndex: 0, height: 18, bottom: 12 },
    ],
    series: [
      {
        name: sensor.name,
        type: "line",
        showSymbol: points.length <= 40,
        symbolSize: 6,
        smooth: false,
        connectNulls: false,
        lineStyle: { width: 2, color: "#2563eb" },
        itemStyle: { color: "#2563eb" },
        areaStyle: { color: "rgba(37, 99, 235, 0.08)" },
        data: seriesData,
        markLine: {
          silent: true,
          symbol: "none",
          lineStyle: { type: "dashed", color: "#94a3b8" },
          data: [
            { yAxis: sensor.simulation_min, name: "Simulation min" },
            { yAxis: sensor.simulation_max, name: "Simulation max" },
          ],
        },
      },
      ...(yellowThresholdLines.length
        ? [
            {
              name: "Yellow thresholds",
              type: "line",
              data: seriesData,
              showSymbol: false,
              silent: true,
              tooltip: { show: false },
              lineStyle: { opacity: 0 },
              areaStyle: { opacity: 0 },
              markLine: {
                silent: true,
                symbol: "none",
                lineStyle: { color: "#d97706", width: 2, type: "dashed" },
                data: yellowThresholdLines,
              },
            },
          ]
        : []),
      ...(redThresholdLines.length
        ? [
            {
              name: "Red thresholds",
              type: "line",
              data: seriesData,
              showSymbol: false,
              silent: true,
              tooltip: { show: false },
              lineStyle: { opacity: 0 },
              areaStyle: { opacity: 0 },
              markLine: {
                silent: true,
                symbol: "none",
                lineStyle: { color: "#dc2626", width: 2, type: "dashed" },
                data: redThresholdLines,
              },
            },
          ]
        : []),
    ],
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      role="dialog"
      aria-modal="true"
      aria-label={`${sensor.name} sensor data`}
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <div className="flex max-h-[92vh] w-full max-w-5xl flex-col overflow-hidden rounded-md border bg-background shadow-xl">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b px-4 py-3">
          <div>
            <h2 className="text-base font-semibold">{sensor.name}</h2>
            <p className="mt-1 text-xs text-muted-foreground">
              {sensor.sensor_id} · {sensor.sensor_type_name ?? "Type not assigned"}
              {sensor.unit ? ` · ${sensor.unit}` : ""} · {points.length} data points
              {sensor.is_live ? " · Live" : ""}
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Button
              size="sm"
              variant="outline"
              disabled={query.isFetching}
              onClick={() => void query.refetch()}
            >
              <RefreshCw
                className={`mr-1 h-4 w-4 ${query.isFetching ? "animate-spin" : ""}`}
              />
              Refresh
            </Button>
            <Button size="sm" variant="ghost" aria-label="Close" onClick={onClose}>
              <X className="h-4 w-4" />
            </Button>
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2 border-b bg-slate-50 px-4 py-2 text-xs text-muted-foreground sm:grid-cols-4">
          <span>Range: {sensor.simulation_min}–{sensor.simulation_max}</span>
          <span>
            Pattern: {sensor.simulation_pattern === "random_walk" ? "Random walk" : "Pure random"}
          </span>
          <span>Decimals: {sensor.decimal_places}</span>
          <span>Interval: {sensor.frequency_seconds}s</span>
        </div>
        <div className="flex items-center justify-end gap-2 border-b px-4 py-2">
          <label className="flex items-center gap-2 text-xs font-medium text-muted-foreground">
            Time Range
            <select
              value={windowMinutes}
              onChange={(event) => setWindowMinutes(Number(event.target.value))}
              className="h-8 rounded-md border bg-background px-2 text-sm text-foreground"
            >
              <option value={1}>Last 1 minute</option>
              <option value={5}>Last 5 minutes</option>
              <option value={15}>Last 15 minutes</option>
              <option value={30}>Last 30 minutes</option>
              <option value={60}>Last 1 hour</option>
              <option value={120}>Last 2 hours</option>
            </select>
          </label>
        </div>
        <div className="min-h-0 flex-1 overflow-auto p-4">
          {query.isError ? (
            <div className="rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-700">
              {query.error instanceof Error ? query.error.message : "Failed to load Sensor data."}
            </div>
          ) : null}
          {!query.isLoading && points.length === 0 ? (
            <div className="mb-3 rounded-md border border-dashed p-3 text-center text-sm text-muted-foreground">
              No data points yet. Generate a point or start Live simulation.
            </div>
          ) : null}
          <ReactECharts
            option={option}
            notMerge
            style={{ height: 480, width: "100%" }}
            opts={{ renderer: "canvas" }}
          />
        </div>
      </div>
    </div>
  );
}
