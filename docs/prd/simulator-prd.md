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
- Maintain per-KPI alarm thresholds. Every data point (manual and automatic) uses
  the same **two-level yellow / red** limits. For automatic/simulated data the
  bands are evaluated during live generation and raise alarm events (with
  warning/critical severity) consumed by Close Loop (see
  [close-loop-prd.md](close-loop-prd.md)); manual data persists the same limits.
- Create a data point directly on every immediate child node one level below,
  without creating it on the mother node ("Mass to sub-level"). Opened from a
  button next to **New**.

### Out of Scope in Current Implementation

- Ingesting data from any external system (Safety / Quality / Machine / Delivery /
  Energy / Cost). All data is synthetic.
- Rule-based alarm operators beyond the two-level yellow / red bands per KPI.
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
| `higher_better` | bool | desired direction (default true = higher is better); used to judge countermeasure before/after effect in Why-Why re-evaluation |
| `history_start`, `history_end` | datetime | range for generated history |
| `frequency_seconds` | int | sampling interval; also live push interval |
| `pattern` | enum | `random_walk` (default) or `pure_random` |
| `source_type` | enum | `automatic` (default, system integration), `manual` (manual input), or `computed` (a **derived** roll-up/temporal data point created node-centrically in the tree, see §4.4 — read-only here, shown with a **Roll-up** badge) |
| `is_simulated` | bool | only meaningful when `source_type=automatic`; `true` = synthetic simulated data, `false` = real Plant Data Hub feed |
| `computation_kind` | enum | `input` (default) / `rollup` / `temporal` / `formula`; set on derived data points created node-centrically in Data Connection (§4.4) |
| `agg_method` | string(16), nullable | derived data points only: the aggregation — roll-up `sum`\|`avg`\|`min`\|`max`, temporal `sum`\|`avg`\|`last` |
| `temporal_period` | string(16), nullable | temporal derived points only: `mtd`\|`ytd`\|`monthly`\|`weekly` |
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
- **Manual** → no data generation. A **multi-level alarm threshold** set can be
  maintained (yellow/red, upper/lower); see §6. Other simulation fields carry
  placeholder defaults and are ignored. The detail view also shows an **Entry
  form** row: the built-in form that provides a data-entry window for this data
  point. The linkage is **hard-coded** per form (matched by data-point name in
  `frontend/src/features/manual-forms/builtins.ts`, `entryDataPointNames`); until
  a form is built for it the row shows empty (`—`). Forms are not user-configurable.

Computed (roll-up / aggregation) data points (§4.4) can also maintain the same
multi-level yellow/red threshold set; they are evaluated on demand (§6.3).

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
  most recent data point, or the derived series' latest), used by the UI to show
  the current reading.

### 4.4 Derived data points

Derived data points are created **directly on a node in the tree** with
**explicitly selected sources**. This is the model for heterogeneous roll-ups
where the child data points differ per area (e.g. plant
OEE = roll-up of the MIXING / EXTRUSION / CBC HPT OEE data points).

- Entry point: **New derived** in the middle column of Data Connection (next to
  **New** and **Mass to sub-level**). Two kinds:
  - **Roll-up**: pick `agg_method` (`sum`/`avg`/`min`/`max`) and check one or more
    **source data points located strictly below the target node** (any level, any
    `computation_kind` — inputs or other derived points). The value at each
    timestamp is `agg_method` over the sources present; the period is flagged
    **incomplete** (`is_complete=false`) when any source lacks that timestamp or
    is itself incomplete.
  - **Temporal**: pick exactly **one source data point on the same node**, a
    `temporal_period` (`mtd`/`ytd`/`monthly`/`weekly`) and `agg_method`
    (`sum`/`avg`/`last`). MTD/YTD run up to yesterday; a bucket is
    complete only when every prior base period is present.
- Persisted as a `KpiDefinition` (`source_type=computed`, `computation_kind`
  `rollup`/`temporal`, `agg_method`, `temporal_period`), plus one row per source
  in **`kpi_definition_sources`** (`derived_id`, `source_id`, unique per pair,
  both FKs cascade-delete). Deleting a derived point or a source removes the links.
- Computed like any derived instance (no stored points; series derived
  on read with `is_complete`), and surfaces in Data Connection with a descriptive
  name and **Roll-up** badge.
- **Editable**: the **Edit** action on a node-centric derived point reopens the
  derived form (`PUT /simulator/kpis/{id}/derived`) to change its sources,
  `agg_method`, `temporal_period`, unit, and value type; the derivation kind
  (roll-up vs temporal) and owner node are fixed at creation. Saving revalidates
  the sources and rebuilds the `kpi_definition_sources` rows. (Editing a derived
  point does **not** go through the standard input/manual KPI edit form.)
- Derived data points are the **only** kind of derived KPI in the system;
  all KPI master data is maintained here in Data Connection (the former KPI
  Master Data / metric materialization path was removed, see
  [kpi-master-data-prd.md](kpi-master-data-prd.md)).

## 5. Data Business Area

A simple managed option list used to categorize KPI definitions.

- Fields: `name` (unique, case-insensitive), `is_active`, `display_order`,
  timestamps.
- CRUD via API; names are trimmed and uniqueness is enforced (409 on conflict).
- Inactive options are hidden from the active dropdown but remain in the admin
  list.

## 5a. CM Effectiveness (evaluation config)

A third tab in the Data Connection screen (**CM Effectiveness**) edits the global
singleton config that drives Why-Why countermeasure re-evaluation
(`whywhy_eval_config`, see why-why-report-prd.md):

- `window_days` (default 30): the before/after averaging window for a
  countermeasure's associated KPIs.
- `deadband_pct` (default 2.0): the relative % change within which a KPI is
  considered unchanged ("no effect").
- Read/updated via `GET` / `PUT /simulator/eval-config`.


## 6. Alarm Thresholds

Each KPI definition can have at most one alarm threshold row (unique per KPI).
**Every** data point — manual and automatic — uses the same **two-level
yellow/red** limits (the old single low/high band was removed).

### 6.1 Two-level (yellow / red) limits

- Fields: `warn_low`, `warn_high` (yellow / warning), `crit_low`, `crit_high`
  (red / critical), all nullable, plus `is_enabled` (default true), timestamps.
- Every limit is optional and independent: any subset may be maintained (e.g. only
  a red upper limit, or only the two yellow limits).
- Validation: at least one of the four limits must be set; if both same-colour
  limits are set, `warn_low < warn_high` and `crit_low < crit_high`. Cross-colour
  ordering is **not** enforced.
- Maintained from two places: on the create form for a new data point (single
  create and Mass to sub-level), and from the detail panel of an existing data
  point. Manual, automatic/simulated, and **computed** (roll-up / aggregation)
  data points all show the same yellow/red editor.

### 6.2 Trigger evaluation (automatic / simulated live)

During live generation each new point is evaluated against the bands, red first:

- `value > crit_high` or `value < crit_low` → **critical** alarm (`kind` high/low).
- else `value > warn_high` or `value < warn_low` → **warning** alarm.
- Disabled thresholds are skipped.
- Each raised `alarm_events` row carries a `severity` of `warning` or `critical`.
- Evaluation is **edge-triggered**: at most one active (non-closed) alarm exists
  per KPI. A sustained breach of the same direction updates that alarm
  (`breach_count`, `last_value`, worst `value`) instead of creating new rows, and
  **escalates** its severity to `critical` if a later point crosses the red band; a
  return within bounds marks it `recovered_at` but keeps it open. See
  [close-loop-prd.md](close-loop-prd.md) §4.1.
- Manual and computed data points persist the same limits. They are not evaluated
  by the live generator; instead they are evaluated on demand via the
  **Trigger Alerts** action (see §6.3).

### 6.3 Manual on-demand evaluation (Trigger Alerts)

`POST /api/v1/simulator/alarms/evaluate` re-evaluates enabled thresholds against
their KPI's latest value and raises/updates the matching alarm events using
the same edge-triggered logic as §6.2:

- An optional `metric_id` query param scopes the sweep to a single metric's data
  points (its inputs + roll-up / aggregation instances); omitting it evaluates
  every enabled threshold.
- Manual and automatic inputs use their most recent stored `KpiDataPoint`;
  **computed** roll-up / aggregation instances use their latest read-time
  computed value (no stored points).
- Returns `{evaluated, triggered, warning, critical}` counts.
- Exposed to users via the **Trigger Alerts** button on every built-in manual
  form, scoped to that form's metric (see
  [manual-forms-prd.md](manual-forms-prd.md) §1e).

### 6.4 Handling workflow policy

Each threshold also carries a **handling policy** (edited in the same threshold
editor, for automatic, manual, and computed data points) that determines the
**required resolution** for the alarms it raises:

- **Base action per severity**: `red_action` and `yellow_action`, each one of
  `ack_close` / `investigation` / `why_why` (defaults: red → `why_why`,
  yellow → `ack_close`).
- **Point-count escalation** per severity (optional): within the last
  `*_escalation_window` data points, if at least `*_escalation_count` reached that
  severity's band, the required action escalates to `*_escalation_action`
  (`investigation` or `why_why`). The window is measured in **data points, not
  time**, so it works across KPIs of different cadences. The red rule counts
  points in the red band; the yellow rule counts points at or above the yellow
  band. Escalation only ever raises the effort (`ack_close` < `investigation` <
  `why_why`).
- When an alarm is raised or updated, the resolved action is stored on
  `alarm_events.required_action`. Recent points are read from the KPI's stored
  data points (or the read-time computed series for roll-ups / aggregations).
- Close Loop replaces the generic **Resolve** menu with the single required
  action button (see [close-loop-prd.md](close-loop-prd.md) §5.2).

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
  - When Manual, no further data-generation configuration is shown.
  - **Alarm threshold (optional)** is maintained on the same form when creating a
    new data point (single create and Mass to sub-level, not when editing an
    existing record). Both Automatic + Simulated and Manual show the same
    multi-level yellow (warn) / red (crit) low/high limits. Every limit is
    optional — leaving them empty creates no threshold. When provided it is saved
    together with the data point (applied to every child on
    Mass to sub-level). Same-colour `low < high` is validated client- and
    server-side.
- Per-KPI actions: edit, delete; for simulated data only, generate history,
  start/stop live, and preview recent data points.
- **Mass to sub-level** is a create action opened from a button next to **New**
  in the middle panel (enabled when a Plant/MU/HPT is selected, i.e. the selected
  owner has children). It opens the KPI form; on submit it creates the new data
  point directly on every immediate child node one level below (Plant→MUs,
  MU→HPTs, HPT→Machines) **without** creating it on the mother node. It creates a
  fresh definition; any optional alarm threshold entered on the form is applied to
  every created child. The action aborts with an error and creates nothing if any
  child already has a same-named data point.
- Detail panel shows owner display name, source type, data mode, and the KPI's
  Data Business Area. Simulation details, the Generate/Live controls, the embedded
  Alarm Thresholds editor, and the recent data points table are shown only for
  simulated data. For Plant Data Hub data the topic is shown; for manual data the
  Alarm Thresholds editor is shown.
- The embedded **Alarm Thresholds** editor (both simulated and manual data)
  provides editable yellow low/high and red low/high inputs, an enabled checkbox,
  and Save. Any subset may be filled; client-side validation mirrors the backend
  (at least one limit; same-colour low &lt; high). There is no separate Alarm
  Thresholds tab.

### 7.2 Data Business Area Tab

- Maintains the option list used by KPI definitions.
- Add option (name), inline rename, enable/disable, and delete with confirmation.

## 8. API Surface

All routes under `/api/v1/simulator`.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/kpis` | List KPI definitions (optional owner / machine filters) |
| POST | `/kpis` | Create KPI definition (accepts optional `threshold` to persist alarm limits together) |
| GET | `/kpis/{id}` | Get one KPI definition |
| PUT | `/kpis/{id}` | Update KPI definition |
| DELETE | `/kpis/{id}` | Delete KPI definition (cascades data points) |
| POST | `/kpis/mass-create-to-children` | Create a new data point on every immediate child node of the given mother owner, not on the mother (accepts optional `threshold` applied to every child; 409 if any child has a same-named data point) |
| GET | `/kpis/subtree-candidates` | List data points located strictly below a node (`owner_kind`, `owner_id`) — candidate roll-up sources |
| POST | `/kpis/derived` | Create a node-centric derived data point (roll-up of sources below, or temporal of a source on the node) with explicit `source_ids`; see §4.4 |
| POST | `/kpis/{id}/generate` | Regenerate historical data |
| POST | `/kpis/{id}/live/start` | Start live generation |
| POST | `/kpis/{id}/live/stop` | Stop live generation |
| GET | `/kpis/{id}/data` | List recent data points (`limit`) |
| GET | `/business-areas` | List Data Business Areas (`include_inactive`) |
| POST | `/business-areas` | Create Data Business Area |
| PUT | `/business-areas/{area_id}` | Update Data Business Area |
| DELETE | `/business-areas/{area_id}` | Delete Data Business Area |
| GET | `/alarm-thresholds` | List all KPIs with their thresholds |
| PUT | `/kpis/{id}/alarm-threshold` | Create/update a KPI's two-level yellow/red threshold |
| PUT | `/kpis/{id}/manual-threshold` | Create/update a manual KPI's yellow/red threshold (same payload as `/alarm-threshold`) |
| DELETE | `/kpis/{id}/alarm-threshold` | Delete a KPI's threshold |

## 9. Data Model

- `kpi_definitions` — KPI source definitions (owner-scoped).
- `kpi_data_points` — generated samples (`timestamp`, `value`).
- `data_business_areas` — managed option list.
- `kpi_alarm_thresholds` — one optional threshold row per KPI, holding the
  two-level yellow/red (`warn_*`, `crit_*`) limits used by both manual and
  automatic data.
- `alarm_events` — events raised on breach, each with a `severity`
  (`warning`/`critical`); consumed by Close Loop.

## 10. Current Limitations

- Alarm logic is two fixed yellow/red bands per KPI; no custom operators or
  debounce yet (planned in the close-loop roadmap).
- Manual data points persist the same yellow/red limits; a manual-submission
  trigger is not implemented (live evaluation runs for automatic/simulated data).
- Live values are generated server-side and consumed by polling; no WebSocket
  push channel yet.
- History generation is capped at 10,000 points per KPI.
- No external data ingestion (all data synthetic).
