import { useEffect, useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Plus,
  Trash2,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { fetchMasterData } from "@/features/master-data/api";
import {
  createShiftWorker,
  deleteShiftWorker,
  fetchMachineArrangement,
  updateShiftAssignments,
  type AssignmentPayload,
  type AssignmentStatus,
  type ShiftAssignment,
  type ShiftNumber,
  type TeamCode,
} from "@/features/team-shift-arrangement/api";
import { cn } from "@/lib/utils";

const TEAM_CODES: TeamCode[] = ["A", "B", "C", "D"];
const SHIFTS: ShiftNumber[] = [1, 2, 3];
const WEEKDAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

function currentMonthValue() {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}`;
}

function dateValue(year: number, month: number, day: number) {
  return `${year}-${String(month).padStart(2, "0")}-${String(day).padStart(2, "0")}`;
}

function shiftMonth(value: string, amount: number) {
  const [year, month] = value.split("-").map(Number);
  const next = new Date(year, month - 1 + amount, 1);
  return `${next.getFullYear()}-${String(next.getMonth() + 1).padStart(2, "0")}`;
}

function assignmentValue(assignment: ShiftAssignment | undefined) {
  if (!assignment) return "";
  return assignment.status === "working"
    ? `team:${assignment.team_code}`
    : `status:${assignment.status}`;
}

function slotTone(assignment: ShiftAssignment | undefined) {
  if (!assignment) return "border-slate-200 bg-white text-slate-400";
  if (assignment.status === "holiday")
    return "border-violet-200 bg-violet-50 text-violet-700";
  if (assignment.status === "stop")
    return "border-rose-200 bg-rose-50 text-rose-700";
  if (assignment.status === "pm")
    return "border-amber-200 bg-amber-50 text-amber-700";
  return "border-emerald-200 bg-emerald-50 text-emerald-700";
}

export function TeamShiftArrangementPage() {
  const queryClient = useQueryClient();
  const [machineId, setMachineId] = useState<number | null>(null);
  const [monthValue, setMonthValue] = useState(currentMonthValue);
  const [workerDrafts, setWorkerDrafts] = useState<
    Record<TeamCode, { worker_code: string; name: string }>
  >({
    A: { worker_code: "", name: "" },
    B: { worker_code: "", name: "" },
    C: { worker_code: "", name: "" },
    D: { worker_code: "", name: "" },
  });
  const [dayAction, setDayAction] = useState<Record<number, string>>({});
  const [year, month] = monthValue.split("-").map(Number);

  const masterQuery = useQuery({
    queryKey: ["master-data", "team-shift-arrangement"],
    queryFn: () => fetchMasterData(""),
  });
  const machineRows = useMemo(
    () =>
      (masterQuery.data?.items ?? []).flatMap((plant) =>
        plant.manufacturing_units.flatMap((mu) =>
          mu.hpts.flatMap((hpt) =>
            hpt.machines
              .filter((machine) => machine.is_active)
              .map((machine) => ({
                machine,
                path: `${plant.name} / ${mu.name} / ${hpt.name}`,
              })),
          ),
        ),
      ),
    [masterQuery.data],
  );

  useEffect(() => {
    if (machineId == null && machineRows.length > 0) {
      setMachineId(machineRows[0].machine.id);
    }
  }, [machineId, machineRows]);

  const arrangementQuery = useQuery({
    queryKey: ["team-shift-arrangement", machineId, year, month],
    queryFn: () => fetchMachineArrangement(machineId as number, year, month),
    enabled: machineId != null,
  });
  const invalidate = () =>
    queryClient.invalidateQueries({
      queryKey: ["team-shift-arrangement", machineId],
    });
  const workerMutation = useMutation({
    mutationFn: ({ teamCode }: { teamCode: TeamCode }) => {
      if (machineId == null) throw new Error("Select a machine first.");
      return createShiftWorker(machineId, {
        team_code: teamCode,
        ...workerDrafts[teamCode],
      });
    },
    onSuccess: (_, { teamCode }) => {
      setWorkerDrafts((current) => ({
        ...current,
        [teamCode]: { worker_code: "", name: "" },
      }));
      invalidate();
    },
  });
  const deleteMutation = useMutation({
    mutationFn: (workerId: number) => {
      if (machineId == null) throw new Error("Select a machine first.");
      return deleteShiftWorker(machineId, workerId);
    },
    onSuccess: invalidate,
  });
  const assignmentMutation = useMutation({
    mutationFn: (items: AssignmentPayload[]) => {
      if (machineId == null) throw new Error("Select a machine first.");
      return updateShiftAssignments(machineId, items);
    },
    onSuccess: invalidate,
  });

  const assignments = arrangementQuery.data?.assignments ?? [];
  const assignmentMap = useMemo(
    () =>
      new Map(
        assignments.map((item) => [
          `${item.assignment_date}:${item.shift}`,
          item,
        ]),
      ),
    [assignments],
  );
  const daysInMonth = new Date(year, month, 0).getDate();
  const firstWeekday = (new Date(year, month - 1, 1).getDay() + 6) % 7;
  const calendarCells = [
    ...Array.from({ length: firstWeekday }, () => null),
    ...Array.from({ length: daysInMonth }, (_, index) => index + 1),
  ];

  function setSlot(day: number, shift: ShiftNumber, value: string) {
    const assignment_date = dateValue(year, month, day);
    const item: AssignmentPayload = !value
      ? { assignment_date, shift, status: "unassigned", team_code: null }
      : value.startsWith("team:")
        ? {
            assignment_date,
            shift,
            status: "working",
            team_code: value.slice(5) as TeamCode,
          }
        : {
            assignment_date,
            shift,
            status: value.slice(7) as AssignmentStatus,
            team_code: null,
          };
    assignmentMutation.mutate([item]);
  }

  function setWholeDay(day: number, value: string) {
    setDayAction((current) => ({ ...current, [day]: value }));
    if (!value) return;
    const assignment_date = dateValue(year, month, day);
    assignmentMutation.mutate(
      SHIFTS.map((shift) => ({
        assignment_date,
        shift,
        status:
          value === "clear"
            ? ("unassigned" as const)
            : (value as AssignmentStatus),
        team_code: null,
      })),
      {
        onSettled: () =>
          setDayAction((current) => ({ ...current, [day]: "" })),
      },
    );
  }

  const error =
    masterQuery.error ??
    arrangementQuery.error ??
    workerMutation.error ??
    deleteMutation.error ??
    assignmentMutation.error;

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-100">
      <header className="flex h-14 shrink-0 items-center justify-between border-b bg-white px-4">
        <div>
          <h1 className="text-base font-semibold text-slate-900">
            Team Shift Arrangement
          </h1>
          <p className="text-[10px] text-slate-500">
            Machine teams, external workers, and monthly shift assignments
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            className="h-8 px-2"
            onClick={() => setMonthValue(shiftMonth(monthValue, -1))}
          >
            <ChevronLeft className="h-4 w-4" />
          </Button>
          <input
            type="month"
            value={monthValue}
            onChange={(event) => setMonthValue(event.target.value)}
            className="h-8 rounded-md border bg-white px-2 text-xs"
          />
          <Button
            variant="outline"
            size="sm"
            className="h-8 px-2"
            onClick={() => setMonthValue(shiftMonth(monthValue, 1))}
          >
            <ChevronRight className="h-4 w-4" />
          </Button>
          <Button
            variant="ghost"
            size="sm"
            className="h-8 text-xs"
            onClick={() => setMonthValue(currentMonthValue())}
          >
            This month
          </Button>
        </div>
      </header>

      {error instanceof Error ? (
        <div className="mx-3 mt-2 rounded-md border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
          {error.message}
        </div>
      ) : null}

      <main className="grid min-h-0 flex-1 grid-cols-[260px_minmax(0,1fr)] gap-2 p-2">
        <aside className="min-h-0 overflow-auto rounded-lg border bg-white p-2 shadow-sm">
          <div className="mb-2 border-b px-2 pb-2">
            <h2 className="text-xs font-semibold text-slate-800">
              Machine hierarchy
            </h2>
            <p className="text-[9px] text-slate-400">
              Read only · sourced from Machine Master Data
            </p>
          </div>
          <div className="space-y-1">
            {machineRows.map(({ machine, path }) => (
              <button
                key={machine.id}
                type="button"
                onClick={() => setMachineId(machine.id)}
                className={cn(
                  "w-full rounded-md border px-2 py-1.5 text-left",
                  machine.id === machineId
                    ? "border-slate-800 bg-slate-900 text-white"
                    : "border-slate-200 hover:bg-slate-50",
                )}
              >
                <div className="truncate text-[10px] font-semibold">
                  {machine.machine_id}
                </div>
                <div
                  className={cn(
                    "truncate text-[8px]",
                    machine.id === machineId
                      ? "text-slate-300"
                      : "text-slate-400",
                  )}
                >
                  {path}
                </div>
              </button>
            ))}
          </div>
        </aside>

        <section className="flex min-h-0 flex-col gap-2">
          <div className="shrink-0 rounded-lg border bg-white p-3 shadow-sm">
            <div className="mb-2 flex items-center justify-between">
              <div>
                <h2 className="text-sm font-semibold text-slate-800">
                  {arrangementQuery.data?.machine_label ?? "Select a machine"}
                </h2>
                <p className="text-[9px] text-slate-500">
                  Four fixed teams · workers are independent from system accounts
                </p>
              </div>
              <span className="rounded-full bg-slate-100 px-2 py-1 text-[9px] font-semibold text-slate-500">
                {(arrangementQuery.data?.teams ?? []).reduce(
                  (sum, team) => sum + team.workers.length,
                  0,
                )}{" "}
                workers
              </span>
            </div>
            <div className="grid grid-cols-4 gap-2">
              {TEAM_CODES.map((code) => {
                const team = arrangementQuery.data?.teams.find(
                  (item) => item.code === code,
                );
                const draft = workerDrafts[code];
                return (
                  <div
                    key={code}
                    className="rounded-md border bg-slate-50 p-2"
                  >
                    <div className="mb-1.5 flex items-center justify-between">
                      <span className="text-[10px] font-bold text-slate-700">
                        Team {code}
                      </span>
                      <span className="text-[9px] text-slate-400">
                        {team?.workers.length ?? 0}
                      </span>
                    </div>
                    <div className="max-h-20 space-y-1 overflow-auto">
                      {(team?.workers ?? []).map((worker) => (
                        <div
                          key={worker.id}
                          className="flex items-center gap-1 rounded bg-white px-1.5 py-1 text-[9px]"
                        >
                          <span className="font-semibold text-slate-600">
                            {worker.worker_code}
                          </span>
                          <span className="min-w-0 flex-1 truncate text-slate-500">
                            {worker.name}
                          </span>
                          <button
                            type="button"
                            className="text-slate-300 hover:text-rose-500"
                            onClick={() => {
                              if (
                                confirm(
                                  `Remove ${worker.worker_code} · ${worker.name}?`,
                                )
                              ) {
                                deleteMutation.mutate(worker.id);
                              }
                            }}
                          >
                            <Trash2 className="h-3 w-3" />
                          </button>
                        </div>
                      ))}
                    </div>
                    <div className="mt-1.5 grid grid-cols-2 gap-1">
                      {(["worker_code", "name"] as const).map((field) => (
                        <input
                          key={field}
                          value={draft[field]}
                          onChange={(event) =>
                            setWorkerDrafts((current) => ({
                              ...current,
                              [code]: {
                                ...current[code],
                                [field]: event.target.value,
                              },
                            }))
                          }
                          placeholder={
                            field === "worker_code" ? "Worker ID" : "Name"
                          }
                          className="h-7 min-w-0 rounded border px-1.5 text-[9px]"
                        />
                      ))}
                    </div>
                    <Button
                      size="sm"
                      variant="outline"
                      className="mt-1 h-7 w-full text-[9px]"
                      disabled={
                        !draft.worker_code.trim() ||
                        !draft.name.trim() ||
                        workerMutation.isPending
                      }
                      onClick={() =>
                        workerMutation.mutate({ teamCode: code })
                      }
                    >
                      <Plus className="mr-1 h-3 w-3" /> Add worker
                    </Button>
                  </div>
                );
              })}
            </div>
          </div>

          <div className="min-h-0 flex-1 overflow-auto rounded-lg border bg-white p-3 shadow-sm">
            <div className="mb-2 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <CalendarDays className="h-4 w-4 text-slate-500" />
                <div>
                  <h2 className="text-xs font-semibold text-slate-800">
                    {new Intl.DateTimeFormat("en", {
                      month: "long",
                      year: "numeric",
                    }).format(new Date(year, month - 1, 1))}
                  </h2>
                  <p className="text-[9px] text-slate-400">
                    Assign Team A–D or mark Holiday / Stop / PM
                  </p>
                </div>
              </div>
              {assignmentMutation.isPending ? (
                <span className="text-[9px] text-slate-400">Saving…</span>
              ) : null}
            </div>
            <div className="grid grid-cols-7 gap-1">
              {WEEKDAYS.map((weekday) => (
                <div
                  key={weekday}
                  className="py-1 text-center text-[9px] font-semibold uppercase text-slate-400"
                >
                  {weekday}
                </div>
              ))}
              {calendarCells.map((day, index) =>
                day == null ? (
                  <div
                    key={`empty-${index}`}
                    className="min-h-28 rounded border border-transparent"
                  />
                ) : (
                  <div
                    key={day}
                    className="min-h-28 rounded-md border bg-slate-50 p-1.5"
                  >
                    <div className="mb-1 flex items-center justify-between">
                      <span className="text-[10px] font-bold text-slate-600">
                        {day}
                      </span>
                      <select
                        value={dayAction[day] ?? ""}
                        onChange={(event) =>
                          setWholeDay(day, event.target.value)
                        }
                        className="h-5 max-w-20 rounded border bg-white px-1 text-[8px] text-slate-500"
                      >
                        <option value="">Day action</option>
                        <option value="holiday">Holiday</option>
                        <option value="stop">Stop</option>
                        <option value="pm">PM</option>
                        <option value="clear">Clear</option>
                      </select>
                    </div>
                    <div className="space-y-1">
                      {SHIFTS.map((shift) => {
                        const assignment = assignmentMap.get(
                          `${dateValue(year, month, day)}:${shift}`,
                        );
                        return (
                          <label
                            key={shift}
                            className={cn(
                              "flex items-center gap-1 rounded border px-1 py-0.5",
                              slotTone(assignment),
                            )}
                          >
                            <span className="w-4 text-[8px] font-bold">
                              S{shift}
                            </span>
                            <select
                              value={assignmentValue(assignment)}
                              disabled={assignmentMutation.isPending}
                              onChange={(event) =>
                                setSlot(day, shift, event.target.value)
                              }
                              className="h-5 min-w-0 flex-1 border-0 bg-transparent text-[8px] font-semibold outline-none"
                            >
                              <option value="">Unassigned</option>
                              {TEAM_CODES.map((code) => (
                                <option key={code} value={`team:${code}`}>
                                  Team {code}
                                </option>
                              ))}
                              <option value="status:holiday">Holiday</option>
                              <option value="status:stop">Stop</option>
                              <option value="status:pm">PM</option>
                            </select>
                          </label>
                        );
                      })}
                    </div>
                  </div>
                ),
              )}
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}
