# Manual Forms PRD

Status: Implemented (current behavior only)

Frontend: `frontend/src/features/manual-forms/` (Form Center)
Backend: `backend/app/api/v1/manual_form.py`, `backend/app/models/manual_form.py`,
`backend/app/schemas/manual_form.py`

## 1. Purpose

The **Form Center** is the home for category-organized data-entry forms. It
provides **form categories** (CRUD), a **filterable catalog** (search + category
chips + hierarchy scope filter), and **built-in, category-based forms** that open
dedicated entry pages.

The previous **flexible custom-form builder** — where an admin composed reusable
templates out of manual data points, arranged them on a grid, filled them per
day, and copied them across owners — has been **removed**. Category-based forms
are code-defined (see `frontend/src/features/manual-forms/builtins.ts`); when a
new form is added, its data points are created in **Data Connection & Setting**
to back it.

The built-in forms are **data-point-backed**. The forms that ship today are the
**OEE2 KPIs** grids (daily, backed by the `Production` **Data Business Area**,
split into a machine-level and an HPT-level form — see §1e2). The generic daily
(`input-grid`) and weekly (`weekly-grid`) name-scoped endpoints remain available
for future name-backed forms. (The former KPI Master Data / metric layer was
removed — see [kpi-master-data-prd.md](kpi-master-data-prd.md). The earlier
**Mixing OEE** and **Mixer PM Cost** demo forms and their seeded data have been
removed.)

## 1e2. OEE2 KPIs (built-in, daily, business-area-backed, split by level)

Two **daily** entry grids backed by the same **Data Business Area** named
`Production`, split by the KPI's owner level so each form only shows the KPIs
that belong to it:

- **OEE2 Machine KPIs** — route `/forms/oee2-machines` (Form Center → **Production**).
  Rows = the **machine-owned** manual input KPIs in the area: the 6 mixers ×
  AR / PR / QR / OEE2 / Output (30 rows).
- **OEE2 HPT KPIs** — route `/forms/oee2-hpt` (Form Center → **Production**).
  Rows = the **HPT-owned** manual input KPIs in the area: the MIXING HPT's own
  13 KPIs (OEE2, AR / PR / QR, OEE1, schedule rate, B/D, minor stop, speed &
  remill losses, over temp, remill).

Shared behaviour:

- Each row shows the KPI name + its node (`Machine · MIXERNN` or `HPT · MIXING`) +
  unit. Columns = each day of the selected month.
- Percentage KPIs carry unit `%` (rate rows stored 0–100; source fractions were
  ×100 on import); count / minute / output KPIs carry a blank unit.
- Component `Oee2AreaFormPage` (wrappers `Oee2MachineFormPage` / `Oee2HptFormPage`);
  reads `GET /api/v1/manual-forms/area-grid?...&owner_kind=machine|hpt` and saves
  via the shared `POST /api/v1/manual-forms/input-entries`.
- **Spreadsheet-style block selection + mass copy/paste**: click-drag or
  shift-click selects a rectangle of day cells; `⌘/Ctrl+C` copies the selection as
  TSV (tab between columns, newline between rows) and `⌘/Ctrl+V` mass-pastes TSV
  (from Excel or a copied selection) starting at the active cell, spanning down
  rows and right across days (out-of-range cells are ignored). Single-cell
  copy/paste falls through to normal input behavior.
- **Threshold cell tinting**: while entering data, each cell is tinted by the
  KPI's enabled alarm band — **amber** when the value crosses a warning limit,
  **red** when it crosses a critical limit (value strictly beyond
  `warn_low/high` or `crit_low/high`, mirroring the backend alarm evaluation).
  Rows with alarms disabled or no limits set are never tinted. The tint is live
  as you type (before Save) and is independent of raising alarm events. The
  grid response carries a `threshold` object per row (`warn_low` / `warn_high` /
  `crit_low` / `crit_high`).
- Seed / import: the 43 KPIs + their Jan 1 – Jul 8 2026 daily history were loaded
  by the one-off `app.scripts.import_oee2` importer (idempotent). The area and its
  data points are ordinary Data Connection entities and can be maintained there.

## 1e. Trigger Alerts (shared form action)

Every built-in form header carries a **Trigger Alerts** button (next to Save).
Clicking it re-evaluates the enabled alarm thresholds of **that form's data points
only** (the grid's input data points plus any roll-up / aggregation instances
built on them via `kpi_definition_sources`) against each KPI's **latest value**
and raises/updates the matching alarm events (yellow warning / red critical).
Other forms' alarms are not touched.

- Manual and automatic inputs are evaluated against their most recent stored
  `KpiDataPoint`; **computed** roll-up / aggregation instances are evaluated
  against their latest read-time computed value.
- Backend: `POST /api/v1/simulator/alarms/evaluate?kpi_id=<id>&kpi_id=<id>…`
  (repeated `kpi_id` = the form's input data points; returns
  `{evaluated, triggered, warning, critical}` counts). The button shows the
  result summary inline and invalidates the Close Loop alarm list.

## 2. Manual Data Points (Data Connection)Manual data-point support in **Data Connection & Setting** (Simulator page) is
**retained** and independent of the Form Center:

- A KPI definition can have `source_type = "manual"` and an optional
  `manual_frequency` (`shift` / `daily` / `weekly` / `monthly`), stored on
  `kpi_definitions.manual_frequency` (DB check constraint restricts it to those
  four values or `null`).
- These fields are created and edited on the data point in Data Connection.

**Entry-form linkage (display-only, hard-coded).** Each built-in form declares
the manual data-point **names** it provides an entry window for
(`entryDataPointNames` in `frontend/src/features/manual-forms/builtins.ts`). A
manual data point's detail view in Data Connection shows an **Entry form** row
that links to the matching form (matched case-insensitively by name), or shows
empty (`—`) when no form has been built for it yet. This linkage is **not
user-configurable** — a form is hard-coded here when it is developed. Derived
(roll-up / temporal) data points do not carry this field.

The former linkage that surfaced manual data points as selectable form fields
(`/available-fields`) and bound them to form templates has been removed.

## 3. Categories

Form categories are fully user-configurable (CRUD) and are used to group and
filter forms in the Form Center.

- `form_categories`: `id`, `name` (unique), `color` (hex, optional),
  `display_order`, `created_at`, `updated_at`.
- Seeded on migration `0033`: Production, Safety, Quality, Finance.
- Managed via the **Categories** dialog in the Form Center header.

## 4. Form Center UI (`/forms`)

Location: sidebar **Manual Data Entry → Form Center**.

- Header: search box, **Categories** (open manager).
- Category filter chips: All + each category (with per-category color + count) +
  Uncategorized (only shown when such forms exist).
- **Scope filter**: a grouped set of cascading selects (Plant → MU → HPT →
  Machine) sourced from master data. Selecting a node keeps forms scoped to that
  node **or any descendant**; forms with no scope only appear under "All scopes".
  Each built-in form declares its scope node (`builtins.ts`): the OEE2 Machine
  KPIs and OEE2 HPT KPIs forms are scoped to the **MIXING HPT** (so they surface
  when filtering by that HPT, its MU MEC, its plant, or All).
- Card grid: each card shows the category badge, name, description, and an
  optional scope badge. Cards are the **built-in, category-based forms** and open
  their dedicated entry route on click (e.g. the OEE2 Machine KPIs form).

Removed from the Form Center: the **New Template** action, the grid **designer**
(`/forms/new`, `/forms/:id/design`), the per-day **entry** view (`/forms/:id`)
with its coverage calendar, and the cross-owner **Copy to…** flow.

## 5. API

All routes under `/api/v1/manual-forms`, JWT required.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/categories` | List categories |
| POST | `/categories` | Create category |
| PATCH | `/categories/{id}` | Update category |
| DELETE | `/categories/{id}` | Delete category |
| GET | `/input-grid?name&year&month` | Daily grid for the manual input data points named `name` |
| POST | `/input-entries` | Upsert/clear daily values (`{year, month, items:[{kpi_definition_id, day, value}]}`) |
| GET | `/weekly-grid?name&count` | Weekly grid (current + trailing weeks) for the data points named `name` |
| POST | `/weekly-entries` | Upsert/clear weekly values (`{items:[{kpi_definition_id, week_start, value}]}`) |
| GET | `/area-grid?area_id&year&month&owner_kind?` | Daily grid for manual input data points in a Data Business Area (one row per KPI; optional `owner_kind` filter — used by the split OEE2 Machine / HPT forms) |

The grid routes resolve rows as the **manual input** `KpiDefinition`s whose name
matches `name` (case-insensitive), sorted by node label; `unit` / `value_type` /
`base_level` are inferred from the matched data points. Entry routes validate
each target is a manual input data point. The Trigger Alerts button calls
`POST /api/v1/simulator/alarms/evaluate?kpi_id=<id>&kpi_id=<id>…` with the grid's
data-point ids.

Category `form_count` is reported as `0` (built-in forms are code-defined and do
not reference categories by FK).

## 6. Data Model

- `form_categories`: `id`, `name` (unique), `color`, `display_order`,
  `created_at`, `updated_at`. **Retained.**
- `kpi_definitions.manual_frequency` (`String(16)`, nullable, checked).
  **Retained** (Data Connection manual data points).
- Built-in form grids read/write `KpiDataPoint` rows directly on the matching
  manual input `KpiDefinition`s; there is **no** form-specific table.
- `manual_forms` and `manual_form_fields`: **dropped** in migration
  `0037_remove_manual_forms` (downgrade recreates them).

Migrations: `0032_add_manual_forms`, `0033_add_form_categories_and_layout`,
`0034_add_form_scope` (original build), `0037_remove_manual_forms` (removal of
the flexible-form tables).

## 7. Out of Scope / Not Implemented

- Flexible custom-form builder (designer, grid layout, field binding to data
  points): **removed**.
- Per-day form entry, coverage calendar, and value submission: **removed**.
- Cross-owner form copy: **removed**.
- The former **Security** and **LSP Findings Closure Rate** built-in forms and
  their backend endpoints/data: **removed**.
- The former **Mixing OEE** and **Mixer PM Cost** built-in forms and the seeded
  `Mixer PM Cost` data points: **removed** (seed no longer runs).
- Additional built-in category forms beyond the OEE2 KPIs grids:
  **planned, not yet implemented**.
