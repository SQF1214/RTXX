# Simulator PRD

## 1. Document Purpose

This PRD describes the current implemented state of the Simulator module, the
single source of synthetic KPI data for the system. It covers KPI definitions,
historical + live data generation, Data Business Area options, and KPI alarm
thresholds.

When Simulator requirements change, this document must be updated in the same
change set so it continues to describe the actual product behavior.

## 2. Product Scope

### In Scope

- Define KPI data sources scoped to any Master Data hierarchy owner: Plant, MU,
  HPT, or Machine.
- Generate historical KPI data points (`random_walk` or `pure_random`).
- Push live KPI data points at a configurable frequency.
- Maintain a "Data Business Area" option list used to categorize KPI definitions.
- Maintain per-KPI alarm thresholds (low / high). Threshold breaches during live
  generation raise alarm events consumed by Close Loop
  (see [close-loop-prd.md](close-loop-prd.md)).

### Out of Scope in Current Implementation

- Ingesting data from any external system (Safety / Quality / Machine / Delivery /
  Energy / Cost). All data is synthetic.
- Rule-based alarm operators beyond a simple low / high band per KPI.
- WebSocket push for live values (data is polled by consumers).

## 3. Users and Access

- All Simulator API endpoints require an authenticated user (`get_current_user`).
- No role-based or business-scope authorization beyond authentication.

## 4. KPI Definitions

### 4.1 Owner Scoping

A KPI definition belongs to exactly one owner via `owner_kind`:

- `plant` → `plant_id`
- `mu` → `manufacturing_unit_id`
- `hpt` → `hpt_id`
- `machine` → `machine_id`

A database check constraint enforces that exactly one owner FK is set and matches
`owner_kind`. Only machine-scoped KPIs are selectable in Dashboard machine widgets.

### 4.2 Fields

| Field | Type | Notes |
| --- | --- | --- |
| `owner_kind` | enum | `plant` / `mu` / `hpt` / `machine` |
| owner FK | int | one of plant/mu/hpt/machine id |
| `data_business_area_id` | int, nullable | FK to Data Business Area (SET NULL on delete) |
| `name` | string(120) | KPI display name |
| `unit` | string(32) | e.g. `%`, `#`, `°C` |
| `min_value`, `max_value` | float | generation bounds |
| `value_type` | enum | `decimal` (4 dp) or `integer` |
| `history_start`, `history_end` | datetime | range for generated history |
| `frequency_seconds` | int | sampling interval; also live push interval |
| `pattern` | enum | `random_walk` (default) or `pure_random` |
| `source_type` | enum | `automatic` (default, system integration) or `manual` (manual input) |
| `is_simulated` | bool | only meaningful when `source_type=automatic`; `true` = synthetic simulated data, `false` = real Plant Data Hub feed |
| `data_hub_topic` | string(255), nullable | Plant Data Hub topic, stored only when `source_type=automatic` and `is_simulated=false` (no real Data Hub integration yet) |
| `is_live` | bool | whether a live generation task is running |
| audit | created_at, updated_at | |

Classification semantics:

- **Automatic + simulated** → full simulation config applies (min/max, value type,
  pattern, history range, frequency). History generation and live streaming are
  available.
- **Automatic + not simulated** → only a Plant Data Hub topic text field is
  captured. Simulation config, history generation, and live streaming are not
  available.
- **Manual** → no further configuration yet (manual input configuration is
  planned but not implemented). Simulation fields carry placeholder defaults and
  are ignored.

### 4.3 Data Generation

- **History**: deletes existing points and regenerates a fresh batch over
  `[history_start, history_end]` at `frequency_seconds` spacing, capped at
  10,000 points.
  - `random_walk`: starts at a random value in range, steps ±2% of range,
    clamped to `[min, max]`.
  - `pure_random`: each point independently uniform in `[min, max]`.
  - `integer` value type rounds/clamps to integer bounds; `decimal` rounds to 4 dp.
- **Live**: when started, the historical end boundary rolls forward — the gap
  between the latest data point and *now* is backfilled (continuing the pattern),
  so the historical segment connects seamlessly to the live segment, and
  `history_end` is set to `now`. A background task then generates one new point
  every `frequency_seconds` using the same pattern, evaluates the alarm
  threshold, and stops when `is_live` becomes false or the KPI is deleted. When
  live stops, `history_end` is frozen at the stop time.
- History generation and live streaming are only available for
  `source_type=automatic` data with `is_simulated=true`; the API returns 400 for
  non-simulated or manual data sources.
- The KPI definition output includes `latest_value` and `latest_timestamp` (the
  most recent data point), used by the UI to show the current reading.

## 5. Data Business Area

A simple managed option list used to categorize KPI definitions.

- Fields: `name` (unique, case-insensitive), `is_active`, `display_order`,
  timestamps.
- CRUD via API; names are trimmed and uniqueness is enforced (409 on conflict).
- Inactive options are hidden from the active dropdown but remain in the admin
  list.

## 6. Alarm Thresholds

Each KPI definition can have at most one alarm threshold (unique per KPI).

- Fields: `low_value` (nullable), `high_value` (nullable), `is_enabled`
  (default true), timestamps.
- Validation: at least one of low/high must be set; if both set, `low < high`.
- During live generation, each new point is evaluated:
  - `value > high_value` → raises a `high` alarm event.
  - `value < low_value` → raises a `low` alarm event.
  - Disabled thresholds are skipped.
- Evaluation is **edge-triggered**: at most one active (non-closed) alarm exists
  per KPI. A sustained breach updates that alarm (`breach_count`, `last_value`,
  worst `value`) instead of creating new rows; a return within bounds marks it
  `recovered_at` but keeps it open. See [close-loop-prd.md](close-loop-prd.md) §4.1.
- Raised events are stored as `alarm_events` and surfaced in Close Loop.

## 7. UI Requirements

The Simulator page (sidebar label "Data Connection") is a tabbed workspace:

### 7.1 Data Connection Tab

- Three-column layout:
  - **Left** — read-only production hierarchy tree (Plant → MU → HPT → Machine),
    a copy of the Master Data structure. The tree is navigation only; creating or
    editing the hierarchy is not allowed here (done in Master Data). Each node
    shows a rolled-up data count instead of its code: the node's own attached data
    count plus the sum of all descendant nodes' data counts.
  - **Middle** — the data (KPI definitions) attached to the currently selected
    node. Selecting any node (including a Plant) shows only its own data list, not
    counts of child nodes. Each list item shows the data name, Auto/Manual and
    live badges, its Data Business Area (as a tag), and a second line with the
    **latest value** (with unit) and a **relative update time** ("Xs/Xm ago"), or
    "No data yet" when empty. While any data on the node is live, the middle list
    auto-refreshes every 5 seconds so the latest readings update without a manual
    refresh. A "New" button creates data fixed to the selected node.
  - **Right** — detail / edit panel for the selected data record.
- Selecting a tree node loads its KPIs filtered by `owner_kind` + `owner_id` and
  clears the current data selection.
- Create form (when adding on a node): owner is fixed to the selected node; common
  fields are name, unit, Data Business Area, and two classification selectors:
  - **Source Type** — Automatic (system integration) or Manual (manual input).
  - **Data Mode** (only when Automatic) — Simulated data or Plant Data Hub.
  - When Automatic + Simulated, the simulation config is shown (pattern, value
    type, min/max, history range, frequency).
  - When Automatic + Plant Data Hub, a single **Plant Data Hub Topic** text field
    is shown instead of the simulation config.
  - When Manual, no further configuration is shown (manual input config is
    planned).
- Per-KPI actions: edit, delete; and for simulated data only, generate history,
  start/stop live, and preview recent data points.
- Detail panel shows owner display name, source type, data mode, and the KPI's
  Data Business Area. Simulation details, the Generate/Live controls, the embedded
  Alarm Threshold editor, and the recent data points table are shown only for
  simulated data. For Plant Data Hub data the topic is shown; for manual data a
  placeholder note is shown.
- The embedded **Alarm Threshold** editor (simulated data only) provides editable
  low limit, high limit, enabled checkbox, and Save. Client-side validation
  mirrors backend (`low < high`, at least one limit). There is no separate Alarm
  Thresholds tab.

### 7.2 Data Business Area Tab

- Maintains the option list used by KPI definitions.
- Add option (name), inline rename, enable/disable, and delete with confirmation.

## 8. API Surface

All routes under `/api/v1/simulator`.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/kpis` | List KPI definitions (optional owner / machine filters) |
| POST | `/kpis` | Create KPI definition |
| GET | `/kpis/{id}` | Get one KPI definition |
| PUT | `/kpis/{id}` | Update KPI definition |
| DELETE | `/kpis/{id}` | Delete KPI definition (cascades data points) |
| POST | `/kpis/{id}/generate` | Regenerate historical data |
| POST | `/kpis/{id}/live/start` | Start live generation |
| POST | `/kpis/{id}/live/stop` | Stop live generation |
| GET | `/kpis/{id}/data` | List recent data points (`limit`) |
| GET | `/business-areas` | List Data Business Areas (`include_inactive`) |
| POST | `/business-areas` | Create Data Business Area |
| PUT | `/business-areas/{area_id}` | Update Data Business Area |
| DELETE | `/business-areas/{area_id}` | Delete Data Business Area |
| GET | `/alarm-thresholds` | List all KPIs with their thresholds |
| PUT | `/kpis/{id}/alarm-threshold` | Create/update a KPI's threshold |
| DELETE | `/kpis/{id}/alarm-threshold` | Delete a KPI's threshold |

## 9. Data Model

- `kpi_definitions` — KPI source definitions (owner-scoped).
- `kpi_data_points` — generated samples (`timestamp`, `value`).
- `data_business_areas` — managed option list.
- `kpi_alarm_thresholds` — one optional threshold per KPI.
- `alarm_events` — events raised on breach (consumed by Close Loop).

## 10. Current Limitations

- Alarm logic is a single low/high band per KPI; no operators, severity, or
  debounce yet (planned in the close-loop roadmap).
- Live values are generated server-side and consumed by polling; no WebSocket
  push channel yet.
- History generation is capped at 10,000 points per KPI.
- No external data ingestion (all data synthetic).
