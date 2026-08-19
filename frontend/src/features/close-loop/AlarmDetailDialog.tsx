import { ReactNode, useEffect, useRef, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import ReactECharts from "echarts-for-react";
import { ArrowLeft, CheckCircle2, Clock3, PlayCircle } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  acknowledgeAlarm,
  closeAlarmWithCause,
  getAlarm,
  getAlarmChart,
  listAlarmHandlingPeople,
  updateAlarmHandling,
} from "@/features/close-loop/api";
import { cn } from "@/lib/utils";

const STATUS_LABEL = {
  open: "Open",
  acknowledged: "In Progress",
  to_be_closed: "To Be Closed",
  closed: "Closed",
} as const;

function formatDuration(startIso: string, endIso?: string | null) {
  const seconds = Math.max(
    0,
    Math.floor(
      ((endIso ? new Date(endIso) : new Date()).getTime() -
        new Date(startIso).getTime()) /
        1000,
    ),
  );
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);
  const remainder = seconds % 60;
  return [
    hours ? `${hours}h` : "",
    minutes ? `${minutes}m` : "",
    `${remainder}s`,
  ]
    .filter(Boolean)
    .join(" ");
}

export function AlarmDetailPage() {
  const { alarmId: alarmIdParam } = useParams();
  const alarmId = Number(alarmIdParam);
  const navigate = useNavigate();
  const location = useLocation();
  const navigationState = location.state as {
    returnTo?: string;
    returnState?: Record<string, unknown>;
  } | null;
  const returnTo = navigationState?.returnTo ?? "/close-loop";
  const queryClient = useQueryClient();
  const [description, setDescription] = useState("");
  const [rootCause, setRootCause] = useState("");
  const [handlingPersonId, setHandlingPersonId] = useState<number | null>(null);
  const [checks, setChecks] = useState<Record<string, boolean>>({});
  const formInitialized = useRef(false);
  const alarmQuery = useQuery({
    queryKey: ["close-loop-alarm", alarmId],
    queryFn: () => getAlarm(alarmId),
    enabled: Number.isFinite(alarmId),
    refetchInterval: 5000,
  });
  const alarm = alarmQuery.data;
  const requiredChecklistComplete =
    alarm?.checklist_items
      .filter((item) => item.is_required)
      .every((item) => Boolean(alarm.checklist_data?.[item.key])) ?? true;
  useEffect(() => {
    if (!alarm || formInitialized.current) return;
    setDescription(alarm.handling_description ?? "");
    setRootCause(alarm.root_cause ?? "");
    setHandlingPersonId(alarm.handling_person_id);
    setChecks(alarm.checklist_data ?? {});
    formInitialized.current = true;
  }, [alarm]);
  const chartQuery = useQuery({
    queryKey: ["close-loop-alarm-chart", alarmId],
    queryFn: () => getAlarmChart(alarmId),
    enabled: Number.isFinite(alarmId),
    refetchInterval: alarm?.status === "closed" ? false : 5000,
  });
  const handlingPeopleQuery = useQuery({
    queryKey: ["alarm-handling-people", alarmId],
    queryFn: () => listAlarmHandlingPeople(alarmId),
    enabled: Number.isFinite(alarmId),
  });
  const acknowledgeMutation = useMutation({
    mutationFn: () => acknowledgeAlarm(alarmId),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["close-loop-alarm", alarmId] }),
        queryClient.invalidateQueries({ queryKey: ["close-loop-alarms"] }),
      ]);
    },
  });
  const closeMutation = useMutation({
    mutationFn: () => closeAlarmWithCause(alarmId, alarm?.root_cause ?? ""),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["close-loop-alarm", alarmId] }),
        queryClient.invalidateQueries({ queryKey: ["close-loop-alarms"] }),
      ]);
    },
  });
  const updateMutation = useMutation({
    mutationFn: () =>
      updateAlarmHandling(alarmId, {
        handling_person_id: handlingPersonId,
        checklist_data: checks,
        description: description.trim() || null,
        root_cause: rootCause.trim() || null,
      }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["close-loop-alarm", alarmId] }),
        queryClient.invalidateQueries({ queryKey: ["close-loop-alarms"] }),
      ]);
    },
  });

  const chart = chartQuery.data;
  const colors = ["#2563eb", "#7c3aed", "#0f766e"];
  const series = (chart?.series ?? []).map((item, index) => {
    const data: Array<[string, number | null]> = [];
    item.points.forEach((point, pointIndex) => {
      const previous = item.points[pointIndex - 1];
      if (
        previous &&
        new Date(point.timestamp).getTime() -
          new Date(previous.timestamp).getTime() >
          item.expected_interval_seconds * 1500
      ) {
        data.push([
          new Date(
            new Date(previous.timestamp).getTime() +
              item.expected_interval_seconds * 1000,
          ).toISOString(),
          null,
        ]);
      }
      data.push([point.timestamp, point.value]);
    });
    return {
      name: item.name,
      type: "line",
      data,
      connectNulls: false,
      showSymbol: data.length <= 40,
      symbolSize: 5,
      lineStyle: { width: 2, color: colors[index % colors.length] },
      itemStyle: { color: colors[index % colors.length] },
    };
  });
  const thresholdData = chart
    ? [
        ["Yellow Low", chart.warn_low, "#d97706"],
        ["Yellow High", chart.warn_high, "#d97706"],
        ["Red Low", chart.crit_low, "#dc2626"],
        ["Red High", chart.crit_high, "#dc2626"],
      ]
        .filter((item) => item[1] != null)
        .map(([name, value, color]) => ({
          name,
          yAxis: value,
          lineStyle: { color, type: "dashed", width: 2 },
          label: { formatter: `${name}: ${value}`, color, fontSize: 10 },
        }))
    : [];
  if (series[0] && thresholdData.length) {
    Object.assign(series[0], {
      markLine: { silent: true, symbol: "none", data: thresholdData },
    });
  }
  const axisValues = [
    ...(chart?.series.flatMap((item) => item.points.map((point) => point.value)) ?? []),
    chart?.warn_low,
    chart?.warn_high,
    chart?.crit_low,
    chart?.crit_high,
  ].filter((value): value is number => value != null && Number.isFinite(value));
  const axisMin = axisValues.length ? Math.min(...axisValues) - 5 : undefined;
  const axisMax = axisValues.length ? Math.max(...axisValues) + 5 : undefined;
  const option = {
    animation: false,
    color: colors,
    legend: { top: 0 },
    tooltip: { trigger: "axis" },
    grid: { left: 58, right: 24, top: 42, bottom: 70 },
    xAxis: {
      type: "time",
      min: chart ? new Date(chart.start).getTime() : undefined,
      max: chart ? new Date(chart.end).getTime() : undefined,
    },
    yAxis: { type: "value", scale: true, min: axisMin, max: axisMax },
    dataZoom: [
      { type: "inside" },
      { type: "slider", height: 18, bottom: 12 },
    ],
    series,
  };

  return (
    <div className="flex h-full min-h-0 flex-col overflow-hidden bg-slate-50 text-sm">
      <div className="shrink-0 border-b bg-background px-4 py-2">
        <div className="mx-auto flex max-w-[1500px] items-center gap-3">
          <Button
            size="sm"
            variant="ghost"
            onClick={() =>
              navigate(returnTo, { state: navigationState?.returnState })
            }
          >
            <ArrowLeft className="mr-1 h-4 w-4" />
            Back
          </Button>
          <div>
            <h2 className="text-base font-semibold">{alarm?.kpi_name ?? "Alarm Details"}</h2>
            <p className="mt-1 text-xs text-muted-foreground">
              {[alarm?.machine_code, alarm?.function_location_name, alarm?.equipment_name]
                .filter(Boolean)
                .join(" / ")}
            </p>
          </div>
        </div>
      </div>

      {alarm ? (
        <div className="mx-auto grid min-h-0 w-full max-w-[1700px] flex-1 items-stretch gap-3 p-3 lg:grid-cols-[minmax(0,1fr)_510px]">
          <div className="flex min-h-0 flex-col gap-3">
            <div className="grid shrink-0 gap-2 sm:grid-cols-4">
              <Info label="Status">
                <span
                  className={cn(
                    "rounded-full px-2 py-1 text-xs font-semibold",
                    alarm.status === "closed"
                      ? "bg-emerald-100 text-emerald-700"
                      : alarm.status === "to_be_closed"
                        ? "bg-blue-100 text-blue-700"
                        : alarm.status === "acknowledged"
                          ? "bg-amber-100 text-amber-700"
                          : "bg-red-100 text-red-700",
                  )}
                >
                  {STATUS_LABEL[alarm.status]}
                </span>
              </Info>
              <Info label="Continuous Alarm Duration">
                <span className="inline-flex items-center gap-1 font-semibold">
                  <Clock3 className="h-4 w-4 text-muted-foreground" />
                  {formatDuration(alarm.triggered_at, alarm.recovered_at)}
                </span>
              </Info>
              <Info label="Triggered">
                {new Date(alarm.triggered_at).toLocaleString()}
              </Info>
              <Info label="Recovered">
                {alarm.recovered_at
                  ? new Date(alarm.recovered_at).toLocaleString()
                  : "Not recovered"}
              </Info>
              <Info label="Severity">
                {alarm.severity === "critical" ? "Red / Critical" : "Yellow / Warning"}
              </Info>
              <Info label="Value">{alarm.last_value ?? alarm.value}</Info>
              <Info label="Threshold">{alarm.threshold_value}</Info>
              <Info label="Direction">{alarm.kind === "high" ? "High" : "Low"}</Info>
            </div>

            {alarm.status === "open" ? (
              <div className="flex shrink-0 items-center justify-between rounded-md border border-amber-200 bg-amber-50 px-3 py-2">
                <span className="text-xs text-amber-800">
                  Accept this alarm to start handling it.
                </span>
                <Button
                  size="sm"
                  disabled={acknowledgeMutation.isPending}
                  onClick={() => acknowledgeMutation.mutate()}
                >
                  <PlayCircle className="mr-1 h-4 w-4" />
                  Set In Progress
                </Button>
              </div>
            ) : null}

            <section className="flex min-h-0 flex-1 flex-col rounded-md border bg-background">
              <div className="shrink-0 border-b px-3 py-2">
                <h3 className="text-sm font-semibold">Alarm Data</h3>
                <p className="mt-1 text-xs text-muted-foreground">
                  Five minutes before trigger through{" "}
                  {alarm.recovered_at ? "five minutes after recovery" : "the current time"}.
                </p>
              </div>
              <div className="min-h-0 min-w-0 flex-1 p-1">
                <ReactECharts
                  option={option}
                  notMerge
                  style={{ height: "100%", width: "100%" }}
                  opts={{ renderer: "canvas" }}
                />
              </div>
            </section>

          </div>

          <aside className="flex min-h-0 flex-col overflow-hidden rounded-md border bg-background p-3">
            <h3 className="text-sm font-semibold">Alarm Checklist</h3>
            <p className="mt-1 text-xs text-muted-foreground">
              {alarm.checklist_template_names.length
                ? `Template: ${alarm.checklist_template_names.join(" + ")}`
                : "No applicable checklist template is configured."}
            </p>
            <label className="mt-3 block text-xs font-medium">
              Handling Person
              <select
                value={handlingPersonId ?? ""}
                onChange={(event) =>
                  setHandlingPersonId(
                    event.target.value ? Number(event.target.value) : null,
                  )
                }
                disabled={
                  handlingPeopleQuery.isLoading || alarm.status === "closed"
                }
                className="mt-1 h-8 w-full rounded-md border bg-background px-2 text-xs"
              >
                <option value="">Unassigned</option>
                {(handlingPeopleQuery.data ?? []).map((person) => (
                  <option key={person.id} value={person.id}>
                    {person.name} · {person.worker_code} · Team{" "}
                    {person.team_code}
                  </option>
                ))}
              </select>
              {!handlingPeopleQuery.isLoading &&
              (handlingPeopleQuery.data ?? []).length === 0 ? (
                <span className="mt-1 block text-[10px] text-amber-700">
                  Select a current Team and confirm its members on the Machine
                  Dashboard first.
                </span>
              ) : null}
            </label>
            <div className="mt-3 space-y-1.5">
              {alarm.checklist_items.map((item) => (
                <label
                  key={item.key}
                  className="flex cursor-pointer items-center gap-2 rounded-md border px-2 py-1.5 text-xs hover:bg-slate-50"
                >
                  <input
                    type="checkbox"
                    checked={Boolean(checks[item.key])}
                    disabled={alarm.status === "closed"}
                    onChange={(event) =>
                      setChecks((current) => ({
                        ...current,
                        [item.key]: event.target.checked,
                      }))
                    }
                    className="mt-0.5 h-4 w-4 rounded border-slate-300"
                  />
                  <span>
                    {item.label}
                    {item.is_required ? (
                      <span className="ml-1 text-red-600">*</span>
                    ) : null}
                  </span>
                </label>
              ))}
            </div>
            <label className="mt-3 flex min-h-0 flex-1 flex-col text-xs font-medium">
              Description
              <textarea
                value={description}
                onChange={(event) => setDescription(event.target.value)}
                disabled={alarm.status === "closed"}
                className="mt-1 min-h-16 flex-1 resize-none rounded-md border bg-background px-2 py-1.5 text-xs"
                placeholder="Add checklist findings or handling notes..."
              />
            </label>
            <label className="mt-3 block text-xs font-medium">
              Root Cause
              <textarea
                value={rootCause}
                onChange={(event) => setRootCause(event.target.value)}
                disabled={alarm.status === "closed"}
                className="mt-1 min-h-16 w-full resize-none rounded-md border bg-background px-2 py-1.5 text-xs"
                placeholder="Root Cause is required before the alert can be closed..."
              />
            </label>
            <div className="mt-3 shrink-0 border-t pt-3">
              {alarm.recovered_at ? (
                <p className="mb-3 flex items-center gap-2 text-xs text-emerald-700">
                  <CheckCircle2 className="h-4 w-4" />
                  Recovery condition satisfied
                </p>
              ) : (
                <p className="mb-3 text-xs text-amber-700">
                  Close Alert remains disabled until the recovery condition is satisfied.
                </p>
              )}
              <div className="flex gap-3">
                <Button
                  type="button"
                  variant="outline"
                  className="flex-1"
                  disabled={alarm.status === "closed" || updateMutation.isPending}
                  onClick={() => updateMutation.mutate()}
                >
                  Update
                </Button>
                <Button
                  type="button"
                  className="flex-1"
                  disabled={
                    alarm.status !== "to_be_closed" ||
                    !alarm.recovered_at ||
                    !alarm.root_cause?.trim() ||
                    !requiredChecklistComplete ||
                    closeMutation.isPending
                  }
                  onClick={() => closeMutation.mutate()}
                >
                  Close Alert
                </Button>
              </div>
              {!alarm.root_cause?.trim() && alarm.status !== "closed" ? (
                <p className="mt-2 text-xs text-muted-foreground">
                  Enter Root Cause and click Update before closing.
                </p>
              ) : null}
            </div>
          </aside>
        </div>
      ) : (
        <div className="mx-auto max-w-[1500px] p-6 text-sm text-muted-foreground">
          Loading alarm details...
        </div>
      )}
    </div>
  );
}

function Info({
  label,
  children,
}: {
  label: string;
  children: ReactNode;
}) {
  return (
    <div className="rounded-md border bg-slate-50 px-2.5 py-2 text-xs">
      <div className="mb-0.5 text-[10px] uppercase leading-tight text-muted-foreground">
        {label}
      </div>
      <div className="leading-tight">{children}</div>
    </div>
  );
}
