import { type ReactNode, useMemo, useState } from "react";
import ReactECharts from "echarts-for-react";
import {
  Activity,
  AlarmClock,
  BarChart3,
  Clock3,
  RefreshCw,
  ShieldAlert,
  TimerReset,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

type PeriodDays = 7 | 15 | 30 | 90;
type Severity = "critical" | "warning";
type WorkflowStatus = "open" | "acknowledged" | "to_be_closed" | "closed";
type TeamCode = "A" | "B" | "C" | "D";
type ShiftNumber = 1 | 2 | 3;

interface DemoMachine {
  id: string;
  type: "Mixer" | "Extruder" | "Calendar";
}

interface DemoAlert {
  id: number;
  machine: DemoMachine;
  alertType: string;
  severity: Severity;
  status: WorkflowStatus;
  team: TeamCode;
  shift: ShiftNumber;
  triggeredAt: Date;
  acknowledgedAt: Date | null;
  recoveredAt: Date | null;
  closedAt: Date | null;
}

const PERIODS: Array<{ days: PeriodDays; label: string }> = [
  { days: 7, label: "Last 7 Days" },
  { days: 15, label: "Last 15 Days" },
  { days: 30, label: "Last 30 Days" },
  { days: 90, label: "Last Quarter" },
];

const MACHINES: DemoMachine[] = [
  { id: "MIXER01", type: "Mixer" },
  { id: "MIXER02", type: "Mixer" },
  { id: "MIXER03", type: "Mixer" },
  { id: "MIXER04", type: "Mixer" },
  { id: "EXT01", type: "Extruder" },
  { id: "EXT02", type: "Extruder" },
  { id: "EXT03", type: "Extruder" },
  { id: "CALENDER01", type: "Calendar" },
  { id: "CALENDER02", type: "Calendar" },
];

const ALERT_TYPES: Record<DemoMachine["type"], string[]> = {
  Mixer: [
    "High Temperature",
    "Excessive Vibration",
    "Pressure High",
    "Mechanical Overload",
  ],
  Extruder: [
    "High Temperature",
    "Pressure High",
    "Thickness Deviation",
    "Drive Overload",
  ],
  Calendar: [
    "Roll Gap Deviation",
    "Tension High",
    "Temperature High",
    "Thickness Deviation",
  ],
};

const DAY_MS = 24 * 60 * 60 * 1000;
const HOUR_MS = 60 * 60 * 1000;
const MINUTE_MS = 60 * 1000;

function createDemoAlerts(): DemoAlert[] {
  const now = Date.now();
  return Array.from({ length: 240 }, (_, index) => {
    const machine = MACHINES[(index * 5 + Math.floor(index / 9)) % MACHINES.length];
    const types = ALERT_TYPES[machine.type];
    const dayOffset = (index * 11 + Math.floor(index / 4)) % 90;
    const minuteOffset = (index * 37) % 1320;
    const triggeredAt = new Date(now - dayOffset * DAY_MS - minuteOffset * MINUTE_MS);
    const responseMinutes =
      3 +
      ((index * 7 + (machine.type === "Mixer" ? 8 : 0) + ((index % 4) * 3)) %
        35);
    const repairMinutes =
      18 +
      ((index * 17 +
        (machine.type === "Mixer" ? 45 : machine.type === "Extruder" ? 24 : 12)) %
        190);
    const statusIndex = index % 12;
    const status: WorkflowStatus =
      statusIndex === 0
        ? "open"
        : statusIndex === 1
          ? "acknowledged"
          : statusIndex === 2
            ? "to_be_closed"
            : "closed";
    const acknowledgedAt =
      status === "open"
        ? null
        : new Date(triggeredAt.getTime() + responseMinutes * MINUTE_MS);
    const recoveredAt =
      status === "open" || status === "acknowledged"
        ? null
        : new Date(triggeredAt.getTime() + repairMinutes * MINUTE_MS);
    const closedAt =
      status === "closed" && recoveredAt
        ? new Date(recoveredAt.getTime() + (5 + (index % 28)) * MINUTE_MS)
        : null;

    return {
      id: index + 1,
      machine,
      alertType: types[(index * 3 + machine.id.length) % types.length],
      severity: index % 4 === 0 || index % 9 === 0 ? "critical" : "warning",
      status,
      team: (["A", "B", "C", "D"] as TeamCode[])[(index * 3) % 4],
      shift: ((index % 3) + 1) as ShiftNumber,
      triggeredAt,
      acknowledgedAt,
      recoveredAt,
      closedAt,
    };
  });
}

const DEMO_ALERTS = createDemoAlerts();

function average(values: number[]) {
  return values.length
    ? values.reduce((total, value) => total + value, 0) / values.length
    : 0;
}

function minutesBetween(start: Date, end: Date | null) {
  return end ? (end.getTime() - start.getTime()) / MINUTE_MS : null;
}

function calculateMtbfHours(alerts: DemoAlert[]) {
  if (alerts.length < 2) return 0;
  const ordered = [...alerts].sort(
    (left, right) => left.triggeredAt.getTime() - right.triggeredAt.getTime(),
  );
  return average(
    ordered
      .slice(1)
      .map(
        (alert, index) =>
          (alert.triggeredAt.getTime() -
            ordered[index].triggeredAt.getTime()) /
          HOUR_MS,
      ),
  );
}

function formatMetric(value: number, unit: string, decimals = 1) {
  return `${value.toFixed(decimals)}${unit}`;
}

export function AlertHandlingAnalysisPage() {
  const [period, setPeriod] = useState<PeriodDays>(30);
  const [machineType, setMachineType] = useState("");
  const [machineId, setMachineId] = useState("");
  const [alertType, setAlertType] = useState("");
  const [team, setTeam] = useState("");
  const [shift, setShift] = useState("");

  const periodAlerts = useMemo(() => {
    const cutoff = Date.now() - period * DAY_MS;
    return DEMO_ALERTS.filter((alert) => alert.triggeredAt.getTime() >= cutoff);
  }, [period]);

  const availableMachines = useMemo(
    () =>
      MACHINES.filter(
        (machine) => !machineType || machine.type === machineType,
      ),
    [machineType],
  );
  const availableAlertTypes = useMemo(
    () =>
      Array.from(
        new Set(
          periodAlerts
            .filter(
              (alert) =>
                (!machineType || alert.machine.type === machineType) &&
                (!machineId || alert.machine.id === machineId),
            )
            .map((alert) => alert.alertType),
        ),
      ).sort(),
    [machineId, machineType, periodAlerts],
  );

  const filteredAlerts = useMemo(
    () =>
      periodAlerts.filter(
        (alert) =>
          (!machineType || alert.machine.type === machineType) &&
          (!machineId || alert.machine.id === machineId) &&
          (!alertType || alert.alertType === alertType) &&
          (!team || alert.team === team) &&
          (!shift || alert.shift === Number(shift)),
      ),
    [alertType, machineId, machineType, periodAlerts, shift, team],
  );

  const metrics = useMemo(() => {
    const responseTimes = filteredAlerts
      .map((alert) => minutesBetween(alert.triggeredAt, alert.acknowledgedAt))
      .filter((value): value is number => value !== null);
    const repairTimes = filteredAlerts
      .map((alert) => minutesBetween(alert.triggeredAt, alert.recoveredAt))
      .filter((value): value is number => value !== null);
    const closed = filteredAlerts.filter((alert) => alert.status === "closed");
    return {
      total: filteredAlerts.length,
      critical: filteredAlerts.filter((alert) => alert.severity === "critical")
        .length,
      response: average(responseTimes),
      mttr: average(repairTimes),
      mtbf: calculateMtbfHours(filteredAlerts),
      closeRate: filteredAlerts.length
        ? (closed.length / filteredAlerts.length) * 100
        : 0,
    };
  }, [filteredAlerts]);

  const machineTypeOption = useMemo(() => {
    const categories: DemoMachine["type"][] = ["Mixer", "Extruder", "Calendar"];
    return {
      animationDuration: 350,
      tooltip: { trigger: "axis" },
      legend: { top: 0, data: ["Critical", "Warning"] },
      grid: { left: 42, right: 18, top: 38, bottom: 30 },
      xAxis: { type: "category", data: categories },
      yAxis: { type: "value", minInterval: 1, name: "Alerts" },
      series: [
        {
          name: "Critical",
          type: "bar",
          stack: "severity",
          barMaxWidth: 42,
          itemStyle: { color: "#dc2626" },
          data: categories.map(
            (type) =>
              filteredAlerts.filter(
                (alert) =>
                  alert.machine.type === type && alert.severity === "critical",
              ).length,
          ),
        },
        {
          name: "Warning",
          type: "bar",
          stack: "severity",
          barMaxWidth: 42,
          itemStyle: { color: "#d97706" },
          data: categories.map(
            (type) =>
              filteredAlerts.filter(
                (alert) =>
                  alert.machine.type === type && alert.severity === "warning",
              ).length,
          ),
        },
      ],
    };
  }, [filteredAlerts]);

  const alertTypeOption = useMemo(() => {
    const counts = new Map<string, number>();
    filteredAlerts.forEach((alert) =>
      counts.set(alert.alertType, (counts.get(alert.alertType) ?? 0) + 1),
    );
    return {
      animationDuration: 350,
      tooltip: { trigger: "item" },
      legend: {
        type: "scroll",
        orient: "vertical",
        right: 4,
        top: 24,
        bottom: 18,
      },
      series: [
        {
          name: "Alert Type",
          type: "pie",
          radius: ["43%", "70%"],
          center: ["37%", "55%"],
          label: { show: false },
          data: [...counts.entries()]
            .map(([name, value]) => ({ name, value }))
            .sort((left, right) => right.value - left.value),
        },
      ],
    };
  }, [filteredAlerts]);

  const teamOption = useMemo(() => {
    const teams: TeamCode[] = ["A", "B", "C", "D"];
    const teamValues = teams.map((teamCode) => {
      const teamAlerts = filteredAlerts.filter(
        (alert) => alert.team === teamCode,
      );
      return {
        response: average(
          teamAlerts
            .map((alert) =>
              minutesBetween(alert.triggeredAt, alert.acknowledgedAt),
            )
            .filter((value): value is number => value !== null),
        ),
        mttr: average(
          teamAlerts
            .map((alert) => minutesBetween(alert.triggeredAt, alert.recoveredAt))
            .filter((value): value is number => value !== null),
        ),
      };
    });
    return {
      animationDuration: 350,
      tooltip: { trigger: "axis" },
      legend: { top: 0, data: ["Avg Response", "MTTR"] },
      grid: { left: 50, right: 18, top: 38, bottom: 30 },
      xAxis: { type: "category", data: teams.map((value) => `Team ${value}`) },
      yAxis: { type: "value", name: "Minutes" },
      series: [
        {
          name: "Avg Response",
          type: "bar",
          itemStyle: { color: "#2563eb" },
          data: teamValues.map((value) => Number(value.response.toFixed(1))),
        },
        {
          name: "MTTR",
          type: "bar",
          itemStyle: { color: "#64748b" },
          data: teamValues.map((value) => Number(value.mttr.toFixed(1))),
        },
      ],
    };
  }, [filteredAlerts]);

  const trendOption = useMemo(() => {
    const days = Array.from({ length: period }, (_, index) => {
      const date = new Date(Date.now() - (period - index - 1) * DAY_MS);
      return date.toISOString().slice(0, 10);
    });
    const counts = new Map<string, { total: number; critical: number }>();
    filteredAlerts.forEach((alert) => {
      const key = alert.triggeredAt.toISOString().slice(0, 10);
      const value = counts.get(key) ?? { total: 0, critical: 0 };
      value.total += 1;
      if (alert.severity === "critical") value.critical += 1;
      counts.set(key, value);
    });
    return {
      animationDuration: 350,
      tooltip: { trigger: "axis" },
      legend: { top: 0, data: ["All Alerts", "Critical"] },
      grid: { left: 42, right: 18, top: 36, bottom: 54 },
      xAxis: {
        type: "category",
        data: days,
        axisLabel: {
          formatter: (value: string) => value.slice(5),
          hideOverlap: true,
        },
      },
      yAxis: { type: "value", minInterval: 1, name: "Alerts" },
      dataZoom: period > 30 ? [{ type: "inside" }, { type: "slider" }] : [],
      series: [
        {
          name: "All Alerts",
          type: "line",
          smooth: true,
          symbolSize: 5,
          itemStyle: { color: "#2563eb" },
          areaStyle: { color: "rgba(37,99,235,0.10)" },
          data: days.map((day) => counts.get(day)?.total ?? 0),
        },
        {
          name: "Critical",
          type: "line",
          smooth: true,
          symbolSize: 5,
          itemStyle: { color: "#dc2626" },
          data: days.map((day) => counts.get(day)?.critical ?? 0),
        },
      ],
    };
  }, [filteredAlerts, period]);

  const shiftRows = ([1, 2, 3] as ShiftNumber[]).map((shiftNumber) => {
    const alerts = filteredAlerts.filter((alert) => alert.shift === shiftNumber);
    const responses = alerts
      .map((alert) => minutesBetween(alert.triggeredAt, alert.acknowledgedAt))
      .filter((value): value is number => value !== null);
    const repairTimes = alerts
      .map((alert) => minutesBetween(alert.triggeredAt, alert.recoveredAt))
      .filter((value): value is number => value !== null);
    return {
      shift: shiftNumber,
      alerts: alerts.length,
      critical: alerts.filter((alert) => alert.severity === "critical").length,
      response: average(responses),
      mttr: average(repairTimes),
      mtbf: calculateMtbfHours(alerts),
    };
  });

  function resetFilters() {
    setMachineType("");
    setMachineId("");
    setAlertType("");
    setTeam("");
    setShift("");
  }

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="shrink-0 border-b bg-background px-4 py-2">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="flex items-center gap-2 text-lg font-semibold text-slate-800">
              <BarChart3 className="h-5 w-5 text-blue-600" />
              Alert Handling Analysis
            </h1>
            <p className="mt-1 text-xs text-muted-foreground">
              Demo analysis of alert frequency, response speed, MTTR, MTBF,
              Teams, and Shifts
            </p>
          </div>
          <div className="flex flex-wrap gap-1 rounded-lg border bg-slate-50 p-1">
            {PERIODS.map((item) => (
              <button
                key={item.days}
                type="button"
                onClick={() => setPeriod(item.days)}
                className={cn(
                  "rounded-md px-3 py-1.5 text-xs font-medium transition",
                  period === item.days
                    ? "bg-slate-700 text-white"
                    : "text-slate-600 hover:bg-white",
                )}
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>
      </header>

      <main className="flex min-h-0 flex-1 flex-col overflow-hidden p-3">
        <section className="shrink-0 rounded-lg border bg-background p-2">
          <div className="flex flex-wrap items-end gap-2">
            <AnalysisSelect
              label="Machine Type"
              value={machineType}
              onChange={(value) => {
                setMachineType(value);
                setMachineId("");
                setAlertType("");
              }}
              options={["Mixer", "Extruder", "Calendar"]}
              allLabel="All Machine Types"
            />
            <AnalysisSelect
              label="Machine"
              value={machineId}
              onChange={(value) => {
                setMachineId(value);
                setAlertType("");
              }}
              options={availableMachines.map((machine) => machine.id)}
              allLabel="All Machines"
            />
            <AnalysisSelect
              label="Alert Type"
              value={alertType}
              onChange={setAlertType}
              options={availableAlertTypes}
              allLabel="All Alert Types"
            />
            <AnalysisSelect
              label="Team"
              value={team}
              onChange={setTeam}
              options={["A", "B", "C", "D"]}
              optionLabel={(value) => `Team ${value}`}
              allLabel="All Teams"
            />
            <AnalysisSelect
              label="Shift"
              value={shift}
              onChange={setShift}
              options={["1", "2", "3"]}
              optionLabel={(value) => `Shift ${value}`}
              allLabel="All Shifts"
            />
            <Button
              type="button"
              size="sm"
              variant="outline"
              onClick={resetFilters}
              className="h-8"
            >
              <RefreshCw className="mr-1 h-3.5 w-3.5" />
              Reset
            </Button>
          </div>
        </section>

        <section className="mt-2 grid shrink-0 grid-cols-2 gap-2 md:grid-cols-3 xl:grid-cols-6">
          <MetricCard
            label="Total Alerts"
            value={String(metrics.total)}
            icon={Activity}
            tone="slate"
          />
          <MetricCard
            label="Critical"
            value={String(metrics.critical)}
            icon={ShieldAlert}
            tone="red"
          />
          <MetricCard
            label="Avg Response"
            value={formatMetric(metrics.response, "m")}
            icon={AlarmClock}
            tone="blue"
          />
          <MetricCard
            label="MTTR"
            value={formatMetric(metrics.mttr, "m")}
            icon={TimerReset}
            tone="orange"
          />
          <MetricCard
            label="MTBF (Alert)"
            value={formatMetric(metrics.mtbf, "h")}
            icon={Clock3}
            tone="teal"
          />
          <MetricCard
            label="Closed Rate"
            value={formatMetric(metrics.closeRate, "%")}
            icon={BarChart3}
            tone="green"
          />
        </section>

        <section className="mt-2 grid min-h-0 flex-1 gap-2 xl:grid-cols-3">
          <AnalysisPanel
            title="Problem Distribution by Machine Type"
            subtitle="Click a Machine Type bar to drill down"
          >
            <ReactECharts
              option={machineTypeOption}
              style={{ height: "100%", minHeight: 190 }}
              onEvents={{
                click: (params: { name?: string }) => {
                  if (!params.name) return;
                  setMachineType(params.name);
                  setMachineId("");
                  setAlertType("");
                },
              }}
            />
          </AnalysisPanel>
          <AnalysisPanel
            title="Alert Category Distribution"
            subtitle="Click a category to drill down"
          >
            <ReactECharts
              option={alertTypeOption}
              style={{ height: "100%", minHeight: 190 }}
              onEvents={{
                click: (params: { name?: string }) => {
                  if (params.name) setAlertType(params.name);
                },
              }}
            />
          </AnalysisPanel>
          <AnalysisPanel
            title="Handling Speed by Team"
            subtitle="Average response time and MTTR in minutes"
          >
            <ReactECharts
              option={teamOption}
              style={{ height: "100%", minHeight: 190 }}
              onEvents={{
                click: (params: { name?: string }) => {
                  const code = params.name?.replace("Team ", "");
                  if (code) setTeam(code);
                },
              }}
            />
          </AnalysisPanel>
        </section>

        <section className="mt-2 grid min-h-0 flex-1 gap-2 xl:grid-cols-[2fr_1fr]">
          <AnalysisPanel
            title={`Alert Trend · ${PERIODS.find((item) => item.days === period)?.label}`}
            subtitle="All alerts compared with Critical alerts"
          >
            <ReactECharts
              option={trendOption}
              style={{ height: "100%", minHeight: 190 }}
            />
          </AnalysisPanel>
          <AnalysisPanel
            title="Shift Comparison"
            subtitle="Alert frequency and handling performance"
          >
            <div className="h-full overflow-x-auto pt-1">
              <table className="h-full w-full text-xs">
                <thead>
                  <tr className="border-b bg-slate-50 text-left text-muted-foreground">
                    <th className="px-3 py-2">Shift</th>
                    <th className="px-3 py-2 text-right">Alerts</th>
                    <th className="px-3 py-2 text-right">Critical</th>
                    <th className="px-3 py-2 text-right">Response</th>
                    <th className="px-3 py-2 text-right">MTTR</th>
                    <th className="px-3 py-2 text-right">MTBF</th>
                  </tr>
                </thead>
                <tbody>
                  {shiftRows.map((row) => (
                    <tr
                      key={row.shift}
                      onClick={() => setShift(String(row.shift))}
                      className={cn(
                        "cursor-pointer border-b hover:bg-blue-50",
                        shift === String(row.shift) && "bg-blue-50",
                      )}
                    >
                      <td className="px-3 py-2 font-semibold">
                        Shift {row.shift}
                      </td>
                      <td className="px-3 py-2 text-right">{row.alerts}</td>
                      <td className="px-3 py-2 text-right text-red-600">
                        {row.critical}
                      </td>
                      <td className="px-3 py-2 text-right">
                        {formatMetric(row.response, "m")}
                      </td>
                      <td className="px-3 py-2 text-right">
                        {formatMetric(row.mttr, "m")}
                      </td>
                      <td className="px-3 py-2 text-right">
                        {formatMetric(row.mtbf, "h")}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </AnalysisPanel>
        </section>
      </main>
    </div>
  );
}

function AnalysisSelect({
  label,
  value,
  onChange,
  options,
  allLabel,
  optionLabel = (option) => option,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  options: string[];
  allLabel: string;
  optionLabel?: (option: string) => string;
}) {
  return (
    <label className="text-[10px] font-medium text-slate-600">
      {label}
      <select
        value={value}
        onChange={(event) => onChange(event.target.value)}
        className="mt-1 block h-8 min-w-36 rounded-md border bg-background px-2 text-xs"
      >
        <option value="">{allLabel}</option>
        {options.map((option) => (
          <option key={option} value={option}>
            {optionLabel(option)}
          </option>
        ))}
      </select>
    </label>
  );
}

function MetricCard({
  label,
  value,
  icon: Icon,
  tone,
}: {
  label: string;
  value: string;
  icon: typeof Activity;
  tone: "slate" | "red" | "blue" | "orange" | "teal" | "green";
}) {
  const tones = {
    slate: "border-slate-200 bg-white text-slate-700",
    red: "border-red-200 bg-red-50 text-red-700",
    blue: "border-blue-200 bg-blue-50 text-blue-700",
    orange: "border-orange-200 bg-orange-50 text-orange-700",
    teal: "border-teal-200 bg-teal-50 text-teal-700",
    green: "border-emerald-200 bg-emerald-50 text-emerald-700",
  };
  return (
    <div className={cn("rounded-lg border px-3 py-2", tones[tone])}>
      <div className="flex items-center justify-between">
        <span className="text-[10px] font-semibold uppercase tracking-wide">
          {label}
        </span>
        <Icon className="h-4 w-4 opacity-70" />
      </div>
      <div className="mt-0.5 text-lg font-bold">{value}</div>
    </div>
  );
}

function AnalysisPanel({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle: string;
  children: ReactNode;
}) {
  return (
    <div className="flex h-full min-h-0 flex-col overflow-hidden rounded-lg border bg-background">
      <div className="border-b px-3 py-1.5">
        <h2 className="text-sm font-semibold text-slate-800">{title}</h2>
        <p className="mt-0.5 text-[10px] text-muted-foreground">{subtitle}</p>
      </div>
      <div className="min-h-0 flex-1 px-1 py-0.5">{children}</div>
    </div>
  );
}
