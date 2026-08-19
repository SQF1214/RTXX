import { useEffect, useMemo, useRef, useState } from "react";
import {
  useMutation,
  useQuery,
  useQueryClient,
} from "@tanstack/react-query";
import { useLocation, useNavigate } from "react-router-dom";
import {
  CalendarDays,
  Check,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Cpu,
  Factory,
  Gauge,
  MapPin,
  Settings2,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  getMachineAlarmSummaries,
  getMachineFunctionLocationDashboard,
  type MachineAlarmSummary,
} from "@/features/dashboard/api";
import {
  fetchMasterData,
  type HptItem,
  type MachineItem,
  type ManufacturingUnitItem,
  type PlantItem,
  type StructureFunctionLocation,
} from "@/features/master-data/api";
import {
  fetchCurrentMachineTeam,
  type TeamCode,
  updateCurrentMachineTeam,
} from "@/features/team-shift-arrangement/api";
import { cn } from "@/lib/utils";

export type DashboardMachineCategory = "mixer" | "extruder" | "calendar";
type AlarmSummaryCounts = Pick<
  MachineAlarmSummary,
  | "critical_count"
  | "warning_count"
  | "open_count"
  | "in_progress_count"
  | "to_be_closed_count"
>;

interface MachineContext {
  plant: PlantItem;
  mu: ManufacturingUnitItem;
  hpt: HptItem;
  machine: MachineItem;
}

const CATEGORY_CONFIG: Record<
  DashboardMachineCategory,
  {
    title: string;
    subtitle: string;
    machineTypes: string[];
    icon: typeof Factory;
  }
> = {
  mixer: {
    title: "Mixer Dashboard",
    subtitle: "Mixing machines defined in Machine Master Data",
    machineTypes: ["mixing", "mixer"],
    icon: Factory,
  },
  extruder: {
    title: "Extruder Dashboard",
    subtitle: "Extruders defined in Machine Master Data",
    machineTypes: ["extruder"],
    icon: Gauge,
  },
  calendar: {
    title: "Calendar Dashboard",
    subtitle: "Calendar machines defined in Machine Master Data",
    machineTypes: ["calendar", "calender"],
    icon: CalendarDays,
  },
};

export function MachineCategoryDashboardPage({
  category,
}: {
  category: DashboardMachineCategory;
}) {
  const config = CATEGORY_CONFIG[category];
  const Icon = config.icon;
  const routeLocation = useLocation();
  const restoredMachine = useRef(false);
  const [selected, setSelected] = useState<MachineContext | null>(null);
  const hierarchyQuery = useQuery({
    queryKey: ["master-data", "dashboard-machines"],
    queryFn: () => fetchMasterData(""),
  });
  const alarmSummaryQuery = useQuery({
    queryKey: ["machine-alarm-summaries"],
    queryFn: getMachineAlarmSummaries,
    refetchInterval: 5000,
  });
  const machines = useMemo(() => {
    const rows: MachineContext[] = [];
    for (const plant of hierarchyQuery.data?.items ?? []) {
      for (const mu of plant.manufacturing_units) {
        for (const hpt of mu.hpts) {
          for (const machine of hpt.machines) {
            if (
              machine.is_active &&
              config.machineTypes.includes((machine.machine_type ?? "").toLowerCase())
            ) {
              rows.push({ plant, mu, hpt, machine });
            }
          }
        }
      }
    }
    return rows.sort(
      (left, right) =>
        left.machine.display_order - right.machine.display_order ||
        left.machine.machine_id.localeCompare(right.machine.machine_id),
    );
  }, [config.machineTypes, hierarchyQuery.data]);
  const alarmSummaries = useMemo(
    () =>
      new Map(
        (alarmSummaryQuery.data ?? []).map((summary) => [
          summary.machine_id,
          summary,
        ]),
      ),
    [alarmSummaryQuery.data],
  );
  const displayMachines = useMemo(
    () =>
      [...machines].sort((left, right) => {
        const leftSummary = alarmSummaries.get(left.machine.id);
        const rightSummary = alarmSummaries.get(right.machine.id);
        const leftCount =
          (leftSummary?.critical_count ?? 0) + (leftSummary?.warning_count ?? 0);
        const rightCount =
          (rightSummary?.critical_count ?? 0) + (rightSummary?.warning_count ?? 0);
        return (
          rightCount - leftCount ||
          left.machine.display_order - right.machine.display_order ||
          left.machine.machine_id.localeCompare(right.machine.machine_id)
        );
      }),
    [alarmSummaries, machines],
  );
  useEffect(() => {
    if (restoredMachine.current || !machines.length) return;
    restoredMachine.current = true;
    const machineId = (
      routeLocation.state as { openMachineId?: number } | null
    )?.openMachineId;
    if (machineId == null) return;
    const restored = machines.find((row) => row.machine.id === machineId);
    if (restored) setSelected(restored);
  }, [machines, routeLocation.state]);

  if (selected) {
    return (
      <MachineFunctionLocationDashboard
        context={selected}
        returnTo={`/dashboard/${category}`}
        onBack={() => setSelected(null)}
      />
    );
  }

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="shrink-0 border-b bg-background px-4 py-3 sm:px-6 sm:py-4">
        <div className="flex items-center justify-between gap-3 sm:gap-4">
          <div className="min-w-0">
            <h1 className="flex items-center gap-2 text-xl font-semibold text-slate-800">
              <Icon className="h-5 w-5 text-blue-600" />
              {config.title}
            </h1>
            <p className="mt-1 truncate text-sm text-muted-foreground">
              {config.subtitle}
            </p>
          </div>
          <div className="rounded-md border bg-slate-50 px-4 py-2 text-right">
            <div className="text-2xl font-semibold text-slate-800">{machines.length}</div>
            <div className="text-[10px] uppercase tracking-wide text-muted-foreground">
              Machines
            </div>
          </div>
        </div>
      </header>

      <main className="min-h-0 flex-1 overflow-y-auto p-3 sm:p-4">
        {hierarchyQuery.isLoading ? (
          <div className="flex h-full items-center justify-center text-sm text-muted-foreground">
            Loading machines...
          </div>
        ) : hierarchyQuery.isError ? (
          <div className="rounded-md border border-destructive/30 bg-destructive/5 p-6 text-sm text-destructive">
            Failed to load Machine Master Data.
          </div>
        ) : machines.length === 0 ? (
          <div className="flex h-full items-center justify-center rounded-md border border-dashed bg-background text-sm text-muted-foreground">
            No active {category} machines are configured in Machine Master Data.
          </div>
        ) : (
          <div className="grid h-full min-h-[600px] grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3 xl:grid-rows-2">
            {displayMachines.map((row) => {
              const summary = alarmSummaries.get(row.machine.id);
              return (
                <article
                  key={row.machine.id}
                  role="button"
                  tabIndex={0}
                  onClick={() => setSelected(row)}
                  onKeyDown={(event) => {
                    if (event.key === "Enter" || event.key === " ") {
                      event.preventDefault();
                      setSelected(row);
                    }
                  }}
                  className="group flex min-h-[292px] cursor-pointer flex-col overflow-hidden rounded-lg border bg-background text-left shadow-sm transition hover:-translate-y-0.5 hover:border-blue-300 hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring xl:min-h-0"
                >
                <div className="h-2 shrink-0 bg-slate-700" />
                <div className="flex min-h-0 flex-1 flex-col p-4">
                  <div className="flex items-center justify-between gap-3">
                    <h2 className="truncate text-xl font-semibold text-slate-800">
                      {row.machine.machine_id}
                    </h2>
                    <span className="rounded-full bg-emerald-100 px-2.5 py-1 text-xs font-semibold text-emerald-700">
                      Active
                    </span>
                  </div>

                  <MachineAlarmSummaryGrid summary={summary} compact />

                  <MachineFunctionLocationStatusGrid
                    locations={
                      row.machine.structure_assignment?.function_locations ?? []
                    }
                    summary={summary}
                  />

                  <div className="mt-2 flex items-center justify-between border-t pt-2 text-xs text-muted-foreground">
                    <span>{row.mu.name}</span>
                    <span className="inline-flex items-center gap-1 font-medium text-blue-600">
                      <Settings2 className="h-3.5 w-3.5" />
                      Open Dashboard
                    </span>
                  </div>
                </div>
                </article>
              );
            })}
          </div>
        )}
      </main>
    </div>
  );
}

function MachineFunctionLocationStatusGrid({
  locations,
  summary,
}: {
  locations: StructureFunctionLocation[];
  summary: MachineAlarmSummary | undefined;
}) {
  const [page, setPage] = useState(1);
  const pageSize = 6;
  const totalPages = Math.max(1, Math.ceil(locations.length / pageSize));
  const visibleLocations = locations.slice(
    (page - 1) * pageSize,
    page * pageSize,
  );
  const slots = Array.from(
    { length: pageSize },
    (_, index) => visibleLocations[index] ?? null,
  );
  const summaries = new Map(
    (summary?.function_locations ?? []).map((item) => [
      item.function_location_id,
      item,
    ]),
  );

  return (
    <div className="mt-3 flex min-h-[132px] flex-1 flex-col">
      <div className="grid min-h-0 flex-1 grid-cols-3 grid-rows-2 gap-2">
        {slots.map((location, index) => {
          if (!location) {
            return (
              <div
                key={`empty-function-location-${index}`}
                aria-label="Available Function Location position"
                className="rounded-md border border-dashed border-slate-300 bg-slate-50/40"
              />
            );
          }
          const status = summaries.get(location.id!);
          const hasCritical = (status?.critical_count ?? 0) > 0;
          const hasWarning = (status?.warning_count ?? 0) > 0;
          const hasActiveAlarm = hasCritical || hasWarning;
          const className = status?.critical_count
            ? "border-red-300 bg-red-50 text-red-700"
            : status?.warning_count
              ? "border-amber-300 bg-amber-50 text-amber-700"
              : "border-emerald-200 bg-emerald-50 text-emerald-700";
          return (
            <div
              key={location.id}
              title={`${location.name}: ${
                hasActiveAlarm ? "Active Alarm" : "No Active Alarm"
              }`}
              className={cn(
                "flex min-w-0 flex-col items-center justify-center rounded-md border px-2 py-1.5 text-center",
                className,
              )}
            >
              <div className="w-full truncate text-[10px] font-semibold text-slate-700">
                {location.name}
              </div>
              <div className="mt-1 flex items-center gap-1 text-[9px] font-semibold">
                <span
                  className={cn(
                    "h-1.5 w-1.5 rounded-full",
                    hasCritical
                      ? "bg-red-500"
                      : hasWarning
                        ? "bg-amber-500"
                        : "bg-emerald-500",
                  )}
                />
                {hasActiveAlarm ? "Active Alarm" : "No Active Alarm"}
              </div>
            </div>
          );
        })}
      </div>
      {totalPages > 1 ? (
        <div
          className="mt-1.5 flex items-center justify-center gap-2"
          onClick={(event) => event.stopPropagation()}
        >
          <button
            type="button"
            disabled={page === 1}
            onClick={() => setPage((current) => current - 1)}
            className="rounded border px-1.5 py-0.5 text-[9px] text-slate-600 disabled:opacity-40"
          >
            <ChevronLeft className="h-3 w-3" />
          </button>
          <span className="text-[9px] text-muted-foreground">
            {page}/{totalPages}
          </span>
          <button
            type="button"
            disabled={page === totalPages}
            onClick={() => setPage((current) => current + 1)}
            className="rounded border px-1.5 py-0.5 text-[9px] text-slate-600 disabled:opacity-40"
          >
            <ChevronRight className="h-3 w-3" />
          </button>
        </div>
      ) : null}
    </div>
  );
}

function CurrentTeamSelector({ machineId }: { machineId: number }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [pendingTeamCode, setPendingTeamCode] = useState<TeamCode | null>(null);
  const [checkedMemberIds, setCheckedMemberIds] = useState<Set<number>>(new Set());
  const queryKey = ["machine-current-team", machineId];
  const query = useQuery({
    queryKey,
    queryFn: () => fetchCurrentMachineTeam(machineId),
  });
  const mutation = useMutation({
    mutationFn: ({
      teamCode,
      memberIds,
    }: {
      teamCode: TeamCode;
      memberIds: number[];
    }) => updateCurrentMachineTeam(machineId, teamCode, memberIds),
    onSuccess: (result) => {
      queryClient.setQueryData(queryKey, result);
      setOpen(false);
      setPendingTeamCode(null);
    },
  });
  const selected = query.data?.current_team_code ?? null;
  const pendingTeam = query.data?.teams.find(
    (team) => team.code === pendingTeamCode,
  );

  function openMemberConfirmation(teamCode: TeamCode) {
    const team = query.data?.teams.find((item) => item.code === teamCode);
    if (!team) return;
    setCheckedMemberIds(
      new Set(
        teamCode === selected
          ? (query.data?.selected_member_ids ?? [])
          : team.members.map((member) => member.id),
      ),
    );
    setPendingTeamCode(teamCode);
    setOpen(false);
  }

  function toggleMember(memberId: number) {
    setCheckedMemberIds((current) => {
      const next = new Set(current);
      if (next.has(memberId)) next.delete(memberId);
      else next.add(memberId);
      return next;
    });
  }

  return (
    <div className="relative">
      <button
        type="button"
        onClick={() => setOpen((value) => !value)}
        className="flex min-w-44 items-center justify-between gap-3 rounded-md border bg-slate-50 px-3 py-2 text-left hover:bg-slate-100"
      >
        <div>
          <div className="text-[9px] font-medium uppercase tracking-wide text-muted-foreground">
            Current Team
          </div>
          <div className="mt-0.5 text-sm font-semibold text-slate-800">
            {selected ? `Team ${selected}` : "Select Team"}
          </div>
        </div>
        <ChevronDown
          className={cn(
            "h-4 w-4 text-slate-500 transition-transform",
            open && "rotate-180",
          )}
        />
      </button>
      {open ? (
        <div className="absolute right-0 z-30 mt-1 w-56 overflow-hidden rounded-md border bg-white shadow-lg">
          <div className="border-b px-3 py-2 text-[10px] font-semibold uppercase tracking-wide text-muted-foreground">
            Available Teams
          </div>
          {query.isLoading ? (
            <div className="px-3 py-3 text-xs text-muted-foreground">
              Loading Teams...
            </div>
          ) : (
            (query.data?.teams ?? []).map((team) => (
              <button
                key={team.code}
                type="button"
                disabled={mutation.isPending}
                onClick={() => openMemberConfirmation(team.code)}
                className="flex w-full items-center gap-2 border-b px-3 py-2 text-left text-xs last:border-b-0 hover:bg-slate-50 disabled:opacity-50"
              >
                <span
                  className={cn(
                    "flex h-4 w-4 items-center justify-center rounded border",
                    selected === team.code
                      ? "border-blue-600 bg-blue-600 text-white"
                      : "border-slate-300 bg-white",
                  )}
                >
                  {selected === team.code ? (
                    <Check className="h-3 w-3" />
                  ) : null}
                </span>
                <span className="font-semibold text-slate-700">
                  Team {team.code}
                </span>
                <span className="ml-auto text-[10px] text-muted-foreground">
                  {team.members.length} members
                </span>
              </button>
            ))
          )}
          {mutation.isError ? (
            <div className="border-t px-3 py-2 text-[10px] text-red-600">
              {(mutation.error as Error).message}
            </div>
          ) : null}
        </div>
      ) : null}
      {pendingTeam ? (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="confirm-team-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/40 p-4"
        >
          <div className="w-full max-w-md overflow-hidden rounded-lg border bg-white shadow-xl">
            <div className="border-b px-5 py-4">
              <h2
                id="confirm-team-title"
                className="text-base font-semibold text-slate-800"
              >
                Confirm Team {pendingTeam.code} Members
              </h2>
              <p className="mt-1 text-xs text-muted-foreground">
                Check the members currently working with this Machine, then
                confirm the change.
              </p>
            </div>
            <div className="max-h-72 overflow-y-auto p-4">
              {pendingTeam.members.length ? (
                <div className="space-y-2">
                  {pendingTeam.members.map((member) => (
                    <label
                      key={member.id}
                      className="flex cursor-pointer items-center gap-3 rounded-md border px-3 py-2 hover:bg-slate-50"
                    >
                      <input
                        type="checkbox"
                        checked={checkedMemberIds.has(member.id)}
                        onChange={() => toggleMember(member.id)}
                        className="h-4 w-4 rounded border-slate-300"
                      />
                      <span className="min-w-0">
                        <span className="block truncate text-sm font-medium text-slate-700">
                          {member.name}
                        </span>
                        <span className="block text-[10px] text-muted-foreground">
                          {member.worker_code}
                        </span>
                      </span>
                    </label>
                  ))}
                </div>
              ) : (
                <div className="rounded-md border border-dashed p-6 text-center text-xs text-muted-foreground">
                  This Team has no configured members.
                </div>
              )}
            </div>
            <div className="flex items-center justify-between border-t bg-slate-50 px-5 py-3">
              <span className="text-xs text-muted-foreground">
                {checkedMemberIds.size} of {pendingTeam.members.length} selected
              </span>
              <div className="flex gap-2">
                <Button
                  type="button"
                  size="sm"
                  variant="outline"
                  disabled={mutation.isPending}
                  onClick={() => setPendingTeamCode(null)}
                >
                  Cancel
                </Button>
                <Button
                  type="button"
                  size="sm"
                  disabled={mutation.isPending}
                  onClick={() =>
                    mutation.mutate({
                      teamCode: pendingTeam.code,
                      memberIds: [...checkedMemberIds],
                    })
                  }
                >
                  {mutation.isPending ? "Saving..." : "Confirm Team"}
                </Button>
              </div>
            </div>
            {mutation.isError ? (
              <div className="border-t bg-red-50 px-5 py-2 text-xs text-red-600">
                {(mutation.error as Error).message}
              </div>
            ) : null}
          </div>
        </div>
      ) : null}
    </div>
  );
}

function MachineFunctionLocationDashboard({
  context,
  returnTo,
  onBack,
}: {
  context: MachineContext;
  returnTo: string;
  onBack: () => void;
}) {
  const navigate = useNavigate();
  const [page, setPage] = useState(1);
  const [expandedEquipmentIds, setExpandedEquipmentIds] = useState<Set<number>>(
    new Set(),
  );
  const [expandedSensorIds, setExpandedSensorIds] = useState<Set<number>>(
    new Set(),
  );
  const statusQuery = useQuery({
    queryKey: ["machine-function-location-dashboard", context.machine.id],
    queryFn: () => getMachineFunctionLocationDashboard(context.machine.id),
    refetchInterval: 5000,
  });
  const locations = useMemo(
    () =>
      [...(statusQuery.data?.function_locations ?? [])].sort(
        (left, right) => left.display_order - right.display_order,
      ),
    [statusQuery.data],
  );
  const pageSize = 6;
  const totalPages = Math.max(1, Math.ceil(locations.length / pageSize));
  const visibleLocations = locations.slice((page - 1) * pageSize, page * pageSize);

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="shrink-0 border-b bg-background px-4 py-3 sm:px-6 sm:py-4">
        <div className="flex flex-col items-start justify-between gap-3 sm:flex-row sm:items-center sm:gap-4">
          <div className="flex min-w-0 items-center gap-3">
            <Button type="button" size="sm" variant="outline" onClick={onBack}>
              <ChevronLeft className="mr-1 h-4 w-4" />
              Machines
            </Button>
            <div>
              <h1 className="text-xl font-semibold text-slate-800">
                {context.machine.machine_id} Function Locations
              </h1>
              <p className="mt-1 truncate text-sm text-muted-foreground">
                {context.plant.name} / {context.mu.name} / {context.hpt.name}
              </p>
            </div>
          </div>
          <CurrentTeamSelector machineId={context.machine.id} />
        </div>
      </header>

      <main className="flex min-h-0 flex-1 flex-col overflow-y-auto p-3 sm:p-4">
        {statusQuery.isLoading ? (
          <div className="flex min-h-0 flex-1 items-center justify-center text-sm text-muted-foreground">
            Loading Function Locations...
          </div>
        ) : statusQuery.isError ? (
          <div className="rounded-md border border-destructive/30 bg-destructive/5 p-6 text-sm text-destructive">
            Failed to load Function Location sensor status.
          </div>
        ) : locations.length === 0 ? (
          <div className="flex min-h-0 flex-1 items-center justify-center rounded-md border border-dashed bg-background text-sm text-muted-foreground">
            No Function Locations are assigned to this machine.
          </div>
        ) : (
          <>
            <div className="grid shrink-0 grid-cols-1 items-start gap-4 xl:grid-cols-2 2xl:grid-cols-3">
              {visibleLocations.map((location, index) => {
                const sensorCount = location.equipments.reduce(
                  (total, equipment) => total + equipment.sensor_count,
                  0,
                );
                const redEquipmentCount = location.equipments.filter(
                  (equipment) => equipment.critical_count > 0,
                ).length;
                const yellowEquipmentCount = location.equipments.filter(
                  (equipment) =>
                    equipment.critical_count === 0 &&
                    equipment.warning_count > 0,
                ).length;
                const greenEquipmentCount =
                  location.equipments.length -
                  redEquipmentCount -
                  yellowEquipmentCount;
                const alarmSummary = location.equipments.reduce<AlarmSummaryCounts>(
                  (total, equipment) => ({
                    critical_count:
                      total.critical_count + equipment.critical_count,
                    warning_count: total.warning_count + equipment.warning_count,
                    open_count: total.open_count + equipment.open_count,
                    in_progress_count:
                      total.in_progress_count + equipment.in_progress_count,
                    to_be_closed_count:
                      total.to_be_closed_count + equipment.to_be_closed_count,
                  }),
                  {
                    critical_count: 0,
                    warning_count: 0,
                    open_count: 0,
                    in_progress_count: 0,
                    to_be_closed_count: 0,
                  },
                );
                const sortedEquipments = [...location.equipments].sort(
                  (left, right) => right.alarm_count - left.alarm_count,
                );
                return (
                  <article
                    key={location.id || `${location.name}-${index}`}
                    className="h-[360px] min-h-0 overflow-hidden rounded-lg border bg-background shadow-sm"
                  >
                    <div className="flex h-full min-h-0 flex-col p-3">
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex min-w-0 items-center gap-3">
                          <span className="rounded-lg bg-blue-50 p-2 text-blue-600">
                            <MapPin className="h-5 w-5" />
                          </span>
                          <div className="min-w-0">
                            <div className="text-[10px] font-medium uppercase tracking-wide text-muted-foreground">
                              Function Location
                            </div>
                            <h2 className="mt-0.5 truncate text-base font-semibold text-slate-800">
                              {location.name}
                            </h2>
                          </div>
                        </div>
                        <div
                          className="flex items-center rounded-full border bg-white px-2.5 py-1 text-xs font-bold"
                          title="Equipment status: Red : Yellow : Green"
                        >
                          <span className="text-red-600">{redEquipmentCount}</span>
                          <span className="px-1 text-slate-300">:</span>
                          <span className="text-amber-500">{yellowEquipmentCount}</span>
                          <span className="px-1 text-slate-300">:</span>
                          <span className="text-emerald-600">{greenEquipmentCount}</span>
                        </div>
                      </div>

                      <MachineAlarmSummaryGrid
                        summary={alarmSummary}
                        compact
                      />

                      <div className="mt-2 flex items-center gap-2 text-xs text-slate-500">
                        <Cpu className="h-4 w-4 text-slate-400" />
                        {sensorCount} mounted sensor{sensorCount === 1 ? "" : "s"}
                      </div>

                      <div className="mt-2 min-h-0 flex-1 overflow-y-auto rounded-md border bg-slate-50">
                        {location.equipments.length ? (
                          sortedEquipments.map((equipment) => {
                            const expanded = expandedEquipmentIds.has(equipment.id);
                            return (
                              <div
                                key={equipment.id}
                                className="border-b bg-background last:border-b-0"
                              >
                                <button
                                  type="button"
                                  onClick={() =>
                                    setExpandedEquipmentIds((current) => {
                                      const next = new Set(current);
                                      if (next.has(equipment.id)) next.delete(equipment.id);
                                      else next.add(equipment.id);
                                      return next;
                                    })
                                  }
                                  className="flex w-full items-center gap-2 px-3 py-2 text-left hover:bg-slate-50"
                                >
                                  <ChevronDown
                                    className={cn(
                                      "h-3.5 w-3.5 shrink-0 text-slate-400 transition-transform",
                                      expanded ? "rotate-0" : "-rotate-90",
                                    )}
                                  />
                                  <div className="min-w-0 flex-1">
                                    <div className="truncate text-xs font-semibold text-slate-700">
                                      {equipment.name}
                                    </div>
                                    <div className="truncate text-[10px] text-muted-foreground">
                                      {equipment.alarming_sensor_names.length
                                        ? `Alarm: ${equipment.alarming_sensor_names.join(", ")}`
                                        : equipment.to_be_closed_count
                                          ? `${equipment.to_be_closed_count} recovered alarm${equipment.to_be_closed_count === 1 ? "" : "s"} awaiting closure`
                                        : `${equipment.sensor_count} sensor${equipment.sensor_count === 1 ? "" : "s"} · Normal`}
                                    </div>
                                  </div>
                                  {equipment.alarm_count ? (
                                    <span className="rounded-full bg-red-100 px-2 py-0.5 text-[10px] font-bold text-red-700">
                                      {equipment.alarm_count} alarm
                                    </span>
                                  ) : equipment.to_be_closed_count ? (
                                    <span className="rounded-full bg-blue-50 px-2 py-0.5 text-[10px] font-semibold text-blue-700">
                                      {equipment.to_be_closed_count} to close
                                    </span>
                                  ) : (
                                    <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-[10px] font-semibold text-emerald-700">
                                      Normal
                                    </span>
                                  )}
                                </button>
                                {expanded ? (
                                  <div className="border-t bg-slate-50 px-3 py-1.5">
                                    {equipment.sensors.length ? (
                                      equipment.sensors.map((sensor) => {
                                        const sensorExpanded =
                                          expandedSensorIds.has(sensor.id);
                                        return (
                                          <div
                                            key={sensor.id}
                                            className="border-b last:border-b-0"
                                          >
                                            <button
                                              type="button"
                                              disabled={!sensor.alarms.length}
                                              onClick={() =>
                                                setExpandedSensorIds((current) => {
                                                  const next = new Set(current);
                                                  if (next.has(sensor.id)) next.delete(sensor.id);
                                                  else next.add(sensor.id);
                                                  return next;
                                                })
                                              }
                                              className="grid w-full grid-cols-[12px_minmax(0,1fr)_auto_auto] items-center gap-2 py-1.5 text-left text-[10px] enabled:hover:bg-white"
                                            >
                                              {sensor.alarms.length ? (
                                                <ChevronDown
                                                  className={cn(
                                                    "h-3 w-3 text-slate-400 transition-transform",
                                                    sensorExpanded
                                                      ? "rotate-0"
                                                      : "-rotate-90",
                                                  )}
                                                />
                                              ) : (
                                                <span />
                                              )}
                                              <div className="min-w-0">
                                                <div className="truncate font-medium text-slate-700">
                                                  {sensor.name}
                                                </div>
                                                <div className="truncate text-muted-foreground">
                                                  {sensor.sensor_id}
                                                </div>
                                              </div>
                                              <div className="whitespace-nowrap font-mono text-xs font-semibold text-slate-700">
                                                {sensor.latest_value == null
                                                  ? "—"
                                                  : `${sensor.latest_value}${sensor.unit ? ` ${sensor.unit}` : ""}`}
                                              </div>
                                              <SensorAlarmBadge
                                                severity={sensor.alarm_severity}
                                                workflowStatus={sensor.alarm_workflow_status}
                                                count={sensor.alarm_count}
                                              />
                                            </button>
                                            {sensorExpanded ? (
                                              <div className="space-y-1 border-t bg-white p-1.5">
                                                {sensor.alarms.map((alarm) => (
                                                  <button
                                                    key={alarm.id}
                                                    type="button"
                                                    onClick={() =>
                                                      navigate(
                                                        `/close-loop/alarms/${alarm.id}`,
                                                        {
                                                          state: {
                                                            returnTo,
                                                            returnState: {
                                                              openMachineId:
                                                                context.machine.id,
                                                            },
                                                          },
                                                        },
                                                      )
                                                    }
                                                    className="flex w-full items-center justify-between gap-2 rounded-md border px-2 py-1.5 text-left hover:border-blue-300 hover:bg-blue-50"
                                                  >
                                                    <div className="min-w-0">
                                                      <div className="truncate text-[10px] font-semibold text-slate-700">
                                                        {alarm.rule_name}
                                                      </div>
                                                      <div className="text-[9px] text-muted-foreground">
                                                        {alarm.kind === "high" ? "High" : "Low"} ·{" "}
                                                        {alarm.value} / {alarm.threshold_value}
                                                      </div>
                                                    </div>
                                                    <SensorAlarmBadge
                                                      severity={alarm.severity}
                                                      workflowStatus={alarm.workflow_status}
                                                      count={1}
                                                    />
                                                  </button>
                                                ))}
                                              </div>
                                            ) : null}
                                          </div>
                                        );
                                      })
                                    ) : (
                                      <div className="py-2 text-center text-[10px] text-muted-foreground">
                                        No sensors
                                      </div>
                                    )}
                                  </div>
                                ) : null}
                              </div>
                            );
                          })
                        ) : (
                          <div className="flex h-full items-center justify-center text-xs text-muted-foreground">
                            No equipment
                          </div>
                        )}
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>

            <div className="mt-4 flex shrink-0 items-center justify-center gap-3">
              <Button
                type="button"
                size="sm"
                variant="outline"
                disabled={page === 1}
                onClick={() => setPage((current) => current - 1)}
              >
                <ChevronLeft className="mr-1 h-4 w-4" />
                Previous
              </Button>
              <span className="min-w-24 text-center text-sm text-muted-foreground">
                Page {page} of {totalPages}
              </span>
              <Button
                type="button"
                size="sm"
                variant="outline"
                disabled={page === totalPages}
                onClick={() => setPage((current) => current + 1)}
              >
                Next
                <ChevronRight className="ml-1 h-4 w-4" />
              </Button>
            </div>
          </>
        )}
      </main>
    </div>
  );
}

function MachineAlarmSummaryGrid({
  summary,
  compact = false,
}: {
  summary: AlarmSummaryCounts | undefined;
  compact?: boolean;
}) {
  const metrics = [
    {
      label: "Red",
      value: summary?.critical_count ?? 0,
      className: "bg-red-50 text-red-700",
    },
    {
      label: "Yellow",
      value: summary?.warning_count ?? 0,
      className: "bg-amber-50 text-amber-700",
    },
    {
      label: "Open",
      value: summary?.open_count ?? 0,
      className: "bg-red-50 text-red-700",
    },
    {
      label: "In Progress",
      value: summary?.in_progress_count ?? 0,
      className: "bg-orange-50 text-orange-700",
    },
    {
      label: "To Be Closed",
      value: summary?.to_be_closed_count ?? 0,
      className: "bg-blue-50 text-blue-700",
    },
  ];
  return (
    <div className={cn("grid grid-cols-5 gap-1.5", compact ? "mt-2" : "mt-4")}>
      {metrics.map((metric) => (
        <div
          key={metric.label}
          className={cn(
            "rounded-md px-2 text-center",
            compact ? "py-1.5" : "py-2",
            metric.className,
          )}
        >
          <div className={cn("font-bold leading-none", compact ? "text-sm" : "text-lg")}>
            {metric.value}
          </div>
          <div className="mt-1 truncate text-[9px] font-semibold uppercase tracking-wide">
            {metric.label}
          </div>
        </div>
      ))}
    </div>
  );
}

function SensorAlarmBadge({
  severity,
  workflowStatus,
  count,
}: {
  severity: "warning" | "critical" | null;
  workflowStatus: "open" | "acknowledged" | "to_be_closed" | null;
  count: number;
}) {
  if (workflowStatus === "to_be_closed") {
    return (
      <span className="rounded-full bg-blue-50 px-1.5 py-0.5 text-[9px] font-semibold text-blue-700">
        To Be Closed
      </span>
    );
  }
  if (!severity) {
    return (
      <span className="rounded-full bg-emerald-50 px-1.5 py-0.5 text-[9px] font-semibold text-emerald-700">
        Normal
      </span>
    );
  }
  const workflowLabel =
    workflowStatus === "acknowledged"
      ? "In Progress"
      : "Open";
  const workflowClass =
    workflowStatus === "acknowledged"
      ? "bg-orange-50 text-orange-700"
      : "bg-red-50 text-red-700";
  return (
    <span className="inline-flex items-center gap-1 whitespace-nowrap text-[9px]">
      <span
        className={cn(
          "rounded-full px-1.5 py-0.5 font-semibold",
          severity === "critical"
            ? "bg-red-50 text-red-700"
            : "bg-amber-50 text-amber-700",
        )}
      >
        {severity === "critical" ? "Critical" : "Warning"}
      </span>
      <span
        className={cn(
          "rounded-full px-1.5 py-0.5 font-semibold",
          workflowClass,
        )}
      >
        {workflowLabel}
      </span>
      {count > 1 ? (
        <span className="text-[9px] font-semibold text-slate-500">×{count}</span>
      ) : null}
    </span>
  );
}
