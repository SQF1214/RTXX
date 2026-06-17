// Demo machine status / alarm data for the Plant Digital Twin status boards.
//
// This is a stand-in until live telemetry is wired in. It derives a *stable*
// pseudo status from a seed (the placement id) so the scene stays steady across
// re-renders instead of flickering. Swap getMachineStatusDemo for a real data
// source (WebSocket / query) when telemetry is available — the shape below is
// what the status board UI consumes.

export type MachineStatusLevel = "running" | "warning" | "fault" | "idle";

export interface MachineAlarm {
  code: string;
  label: string;
  severity: "warning" | "fault";
}

export interface MachineStatusDemo {
  level: MachineStatusLevel;
  /** Indicator colour for dots / badges. */
  color: string;
  /** Human label, e.g. "Running". */
  label: string;
  /** Overall equipment effectiveness, 0..100. */
  oee: number;
  /** Output rate, units per hour. */
  output: number;
  /** Cycle time, seconds. */
  cycleTime: number;
  /** Process temperature, °C. */
  temperature: number;
  alarms: MachineAlarm[];
}

const STATUS_META: Record<MachineStatusLevel, { color: string; label: string }> = {
  running: { color: "#22c55e", label: "Running" },
  warning: { color: "#f59e0b", label: "Warning" },
  fault: { color: "#ef4444", label: "Fault" },
  idle: { color: "#94a3b8", label: "Idle" },
};

const WARNING_ALARMS: MachineAlarm[] = [
  { code: "TMP-204", label: "Barrel temperature high", severity: "warning" },
  { code: "VIB-118", label: "Vibration above threshold", severity: "warning" },
  { code: "PRS-077", label: "Hydraulic pressure drifting", severity: "warning" },
  { code: "FLW-145", label: "Coolant flow low", severity: "warning" },
];

const FAULT_ALARMS: MachineAlarm[] = [
  { code: "DRV-501", label: "Main drive fault", severity: "fault" },
  { code: "EMG-001", label: "E-stop engaged", severity: "fault" },
  { code: "SNS-330", label: "Sensor signal lost", severity: "fault" },
];

/** FNV-1a hash — small, stable, well-distributed for short id strings. */
function hash(str: string): number {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

/**
 * Deterministic demo status for a machine, keyed by a stable seed (placement id).
 * Most machines run green; a minority warn (amber) or fault (red), a few are idle.
 */
export function getMachineStatusDemo(seed: string): MachineStatusDemo {
  const h = hash(seed);
  const roll = h % 100;

  let level: MachineStatusLevel;
  if (roll < 62) level = "running";
  else if (roll < 84) level = "warning";
  else if (roll < 94) level = "fault";
  else level = "idle";

  const meta = STATUS_META[level];
  const r1 = ((h >>> 3) % 1000) / 1000; // 0..1
  const r2 = ((h >>> 7) % 1000) / 1000; // 0..1
  const cycleTime = 18 + (h % 42);

  let oee = 0;
  let output = 0;
  let temperature = 35;
  let alarms: MachineAlarm[] = [];

  if (level === "running") {
    oee = 75 + Math.round(r1 * 17); // 75..92
    output = 40 + Math.round(r2 * 35); // 40..75
    temperature = 68 + Math.round(r1 * 26); // 68..94
  } else if (level === "warning") {
    oee = 55 + Math.round(r1 * 16); // 55..71
    output = 28 + Math.round(r2 * 22); // 28..50
    temperature = 96 + Math.round(r1 * 24); // 96..120
    alarms = [WARNING_ALARMS[h % WARNING_ALARMS.length]];
  } else if (level === "fault") {
    temperature = 90 + Math.round(r1 * 30);
    alarms = [FAULT_ALARMS[h % FAULT_ALARMS.length]];
    if (r2 > 0.5) alarms.push(WARNING_ALARMS[(h >>> 4) % WARNING_ALARMS.length]);
  } else {
    // idle
    temperature = 30 + Math.round(r1 * 12);
  }

  return {
    level,
    color: meta.color,
    label: meta.label,
    oee,
    output,
    cycleTime,
    temperature,
    alarms,
  };
}
