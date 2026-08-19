# Simulation Backend PRD

## 1. Purpose

The synthetic-data backend is retained as infrastructure for future RTMC
telemetry testing. It is not exposed as the former KPI management UI.

## 2. Current Runtime Scope

The backend under `/api/v1/simulator` can:

- Persist a legacy data definition scoped to Plant, MU, HPT, or Machine.
- Generate bounded historical synthetic measurements.
- Start and stop periodic live synthetic generation.
- Store generated values with timestamps.
- Maintain two-level warning and critical thresholds.
- Raise edge-triggered alarm events consumed by Close Loop.
- Compute retained roll-up and temporal series.
- Store countermeasure evaluation configuration used by Why-Why.

## 3. Synthetic Generation

- Patterns: bounded random walk and independent pure random values.
- Value types: decimal or integer.
- Generation uses configured min/max bounds, date range, and frequency.
- Historical generation is capped at 10,000 points.
- Live generation backfills the gap from the latest point before continuing.
- Only automatic simulated definitions support generation.

## 4. Threshold Evaluation

- Optional warning limits: `warn_low`, `warn_high`.
- Optional critical limits: `crit_low`, `crit_high`.
- Critical limits are evaluated before warning limits.
- A continuing breach updates the active event rather than creating alarm spam.
- A recovered value records recovery but does not close the event automatically.

## 5. Legacy Internal Model

The retained implementation still uses these technical names:

- `KpiDefinition`
- `KpiDataPoint`
- `KpiAlarmThreshold`
- `/simulator/kpis/*`

These names describe existing code and database compatibility only. The target
RTMC telemetry model has not yet been defined.

## 6. UI Status

The Data Connection & Setting workspace and the old hierarchy KPI editor,
Data Business Area editor, manual-entry linkage, mass KPI creation, and KPI
detail pages are not active routes. The retained API supports existing alarm,
KPI-history, dashboard, and Why-Why behavior only.

## 7. Limitations

- No real PLC or Plant Data Hub ingestion.
- There is no user-facing workspace for configuring this retained backend.
