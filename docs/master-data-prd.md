# Master Data PRD

## 1. Document Purpose

This PRD describes the current implemented state of the Master Data module and its relationship with Dashboard. It is the product reference for future requirement changes in this area.

When Master Data requirements change, this document should be updated in the same change set so it continues to describe the actual product behavior.

## 2. Product Scope

### In Scope

- Maintain production-unit master data as a four-level hierarchy:
  - Plant
  - Manufacturing Unit (MU)
  - High Performance Team (HPT)
  - Machine ID
- Support CRUD operations for each hierarchy level.
- Support active/inactive status management for each record.
- Provide a tree-based management UI for Master Data.
- Support simulator data definitions scoped to any hierarchy level: Plant, MU, HPT, or Machine ID.
- Provide a Dashboard view that visualizes the hierarchy from Master Data.

### Out of Scope in Current Implementation

- BRD-level business strategy, business case, or stakeholder analysis.
- Bulk import/export.
- Version history or audit-log UI.
- Role-based authorization beyond authenticated access.
- Cross-plant permission scoping.
- Dashboard KPI metrics, charts, alerts, or real-time data.
- Search across MU, HPT, or Machine records.

## 3. Users and Access

Current implementation assumes an authenticated user can access Master Data and Dashboard.

- API endpoints require `get_current_user`.
- Create and update operations store creator/updater user IDs where supported by the data model.
- Delete and list operations validate authentication but do not currently enforce business-scope authorization.

## 4. Information Architecture

Master Data is organized as a strict parent-child hierarchy:

| Level | Entity | Parent | Key Fields | Uniqueness |
| --- | --- | --- | --- | --- |
| 1 | Plant | None | `code`, `name`, `is_active` | `code` is globally unique |
| 2 | Manufacturing Unit | Plant | `code`, `name`, `is_active` | `code` is unique within a Plant |
| 3 | HPT | Manufacturing Unit | `code`, `name`, `is_active` | `code` is unique within an MU |
| 4 | Machine ID | HPT | `machine_id`, `name`, `serial_number`, `is_active` | `machine_id` is unique within an HPT |

Deleting a parent removes its child records through cascade behavior.

## 5. Functional Requirements

### 5.1 Master Data List and Summary

The Master Data page loads a paginated hierarchy from the backend.

- Default request uses `limit=100`.
- Backend supports `limit` from 1 to 100 and `offset >= 0`.
- Response includes:
  - `items`: Plant records with nested MU, HPT, and Machine records.
  - `total`: total matching Plant count.
  - `summary`: global counts for Plants, MUs, HPTs, and Machines.
- Records are ordered by name or machine ID according to model relationships.

### 5.2 Search

Master Data search currently filters Plants only.

- Search input is available in the left tree panel.
- Backend matches Plant `name` or Plant `code` using case-insensitive partial matching.
- Nested records are returned only under matching Plants.

### 5.3 Create Records

Users can create records at the valid hierarchy level:

| Selected Context | Available Create Action |
| --- | --- |
| No selection / left panel | Add Plant |
| Plant | Add MU |
| MU | Add HPT |
| HPT | Add Machine ID |
| Machine ID | No child create action |

Create forms:

- Plant, MU, and HPT require `code` and `name`.
- Machine ID requires `machine_id`; `name` and `serial_number` are optional.
- Codes and machine IDs are trimmed and normalized to uppercase before submission.
- Successful creation selects the newly created record and refreshes Master Data queries.

### 5.4 Edit Records

The right details panel supports editing the selected record.

- Plant, MU, and HPT support editing `code` and `name`.
- Machine ID supports editing `machine_id`, `name`, and `serial_number`.
- The details panel displays last updated time.
- Machine details additionally display parent HPT, MU, and Plant as read-only fields.
- Save refreshes Master Data queries after success.

### 5.5 Activate and Deactivate

Each selected record can be toggled between active and inactive.

- Active status is shown with a status badge.
- Inactive records remain visible in the tree and lists with reduced visual emphasis.
- Deactivating a parent does not automatically deactivate child records in current implementation.

### 5.6 Delete Records

Each selected record can be deleted from the details panel.

- UI asks for confirmation before deletion.
- Confirmation text warns that child records will also be deleted.
- Plant deletion removes its MUs, HPTs, and Machines.
- MU deletion removes its HPTs and Machines.
- HPT deletion removes its Machines.
- Machine deletion removes only the selected Machine ID.
- After deletion, selection is cleared and Master Data queries are refreshed.

### 5.7 Error Handling

- Backend returns `404` when a requested entity does not exist.
- Backend returns `409` when a code or machine ID violates uniqueness within its scope.
- Frontend shows request errors in the Master Data content area.

### 5.8 Hierarchy Data Definitions

Each selected hierarchy level can own simulator KPI data definitions.

- The center panel shows a Data section below the selected record's child list or profile.
- The Data section lists simulator KPI definitions scoped directly to the selected Plant, MU, HPT, or Machine ID.
- Users can click Add Data from that section to open the simulator KPI definition form.
- The form uses the current selected hierarchy item as the owner, so no machine selector is shown in Master Data.
- Created data definitions appear immediately in the selected hierarchy level's Data list.
- Created data definitions also appear in the Simulator module's KPI menu.
- Existing machine-scoped simulator KPI definitions remain supported and are still available for machine dashboard widgets.
- Plant, MU, and HPT scoped simulator KPI definitions are not selectable in machine dashboard widgets.

## 6. Validation Rules

### Plant, MU, and HPT

- `code`: 2 to 32 characters.
- `code` pattern: starts with an uppercase letter or digit, followed by uppercase letters, digits, underscore, or hyphen.
- `name`: 2 to 120 characters.

### Machine ID

- `machine_id`: 2 to 64 characters.
- `machine_id` pattern: starts with an uppercase letter or digit, followed by uppercase letters, digits, underscore, dot, or hyphen.
- `name`: optional, up to 120 characters.
- `serial_number`: optional, up to 120 characters.

## 7. Master Data UI Requirements

The current Master Data page is a three-panel workspace:

| Area | Purpose |
| --- | --- |
| Header | Shows module title and summary counts for Plants, MU, HPT, and Machines |
| Left panel | Search, Add Plant, and hierarchy tree |
| Center panel | Breadcrumb, child list/profile, and create child action |
| Right panel | Selected record details, save, activate/deactivate, and delete |

Additional UI behavior:

- The left tree panel is resizable from 280px to 640px.
- Each level in the left hierarchy tree can be expanded or collapsed through a dedicated chevron control.
- Plant, MU, and HPT expansion controls show or hide their child records.
- Machine ID expansion controls show or hide compact machine details, including serial and active status.
- Keyboard left/right arrows can resize the tree separator.
- If no record is selected and data exists, the first Plant is selected automatically.
- Empty states are shown when no Plant, child record, or Machine exists.
- The center panel's Data section appears for Plant, MU, HPT, and Machine selections, below the child list or machine profile.
- Add Data in Master Data reuses simulator KPI fields: KPI name, unit, simulation pattern, min/max value, history range, and frequency.

## 8. Dashboard Requirements

Dashboard currently consumes Master Data and provides hierarchy navigation.

### 8.1 Plant View

- Loads Master Data using the same `fetchMasterData("")` API.
- Selects the first Plant by default when available.
- Allows switching Plant through a dropdown.
- Shows each Manufacturing Unit under the selected Plant as a clickable area column.

### 8.2 MU View

- Opens after selecting an MU from Plant View.
- Shows HPTs under the selected MU as clickable area columns.
- Provides a back action to Plant View.

### 8.3 HPT View

- Opens after selecting an HPT from MU View.
- Shows Machine IDs under the selected HPT as clickable blocks in a two-column grid.
- The HPT machine grid always uses an even number of blocks; if the machine count is odd, one empty placeholder block is appended so 3 machines render as 4 blocks and 5 machines render as 6 blocks.
- Provides a back action to MU View.

### 8.4 Machine View

- Opens after selecting a Machine ID from HPT View.
- Provides a back action to HPT View.
- Renders a configurable KPI widget dashboard (see 8.5).

### 8.5 Machine Widget Dashboard

The Machine Dashboard is a fixed 10-row × 16-column grid that hosts KPI widgets.

#### 8.5.1 Widget Templates

Widget size is constrained to a fixed set of templates. Free row-height / scale
controls are not exposed to the user.

| Display Mode | Allowed Sizes (row × column) |
| --- | --- |
| `today_summary` (single value card) | 1×2, 2×2 |
| `trend_chart` (line / bar chart) | 2×4, 2×6, 2×8, 3×6, 3×9, 3×12 |

- Backend rejects sizes outside the allowed set for the widget's `display_mode`.
- Widgets cannot overlap; backend enforces collision detection on create / update.

#### 8.5.2 Widget Fields

- `kpi_definition_id`: required, must belong to the same machine.
- `title`: optional, falls back to KPI name.
- `display_mode`: `today_summary` or `trend_chart`.
- `chart_type` (trend only): `line` or `bar`.
- `time_window_days` (trend only): 1–30, default 7.
- `date_offset`: 0 (today), -1 (yesterday), -7, -30. Range -365..0.
- `y_axis_mode` (trend only): `auto` (fit data + 10% padding, default), `zero`
  (always start from 0), `tight` (fit data exactly).
- `grid_row`, `grid_column`, `grid_row_span`, `grid_column_span`: position +
  size, within 10×16 bounds and matching an allowed template.

#### 8.5.3 Internal Rendering Adaptation

- Charts fill the assigned grid cell using ECharts at 100% width / height.
- Chart styling is selected from a size profile based on `row_span × col_span`
  (font size, axis padding, legend visibility). No DOM `transform: scale()` is
  used, so labels stay readable at every size.
- Single-value cards use `clamp()` to scale the value font with available width;
  the 1×2 compact card hides min/max/avg stats.

#### 8.5.4 Edit Workflow

- "Edit Dashboard" enters edit mode; canvas shows the 10×16 grid with all cells.
- "Add Widget" opens the right drawer. User picks KPI + size + options, then
  clicks any free cell on the canvas to anchor the top-left of the widget.
  Selection is rejected (red overlay) when it overlaps an existing widget.
- Click an existing widget to edit it; size and other options are editable from
  the drawer; clicking another free cell relocates the widget.
- Drag-and-drop a widget to another free cell to move it (size preserved).
- "Done" exits edit mode and saves widget order.

#### 8.5.5 View Mode

- Only the rows actually occupied by widgets are rendered (the canvas does not
  reserve all 10 rows when empty).
- Live KPIs refetch every 30 seconds.
- Empty state when no widgets exist.

### 8.6 Dashboard Current Limitations

- Dashboard does not yet support multiple KPIs in a single chart (planned).
- Dashboard does not yet provide real-time push updates (data is polled every 30s for live KPIs).
- Hierarchy navigation (Plant / MU / HPT) does not yet show KPI rollups.

## 9. API Surface

Current Master Data API routes are under `/master-data`.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/plants` | List Plant hierarchy with summary |
| POST | `/plants` | Create Plant |
| PATCH | `/plants/{plant_id}` | Update Plant |
| DELETE | `/plants/{plant_id}` | Delete Plant |
| POST | `/plants/{plant_id}/manufacturing-units` | Create MU under Plant |
| PATCH | `/manufacturing-units/{manufacturing_unit_id}` | Update MU |
| DELETE | `/manufacturing-units/{manufacturing_unit_id}` | Delete MU |
| POST | `/manufacturing-units/{manufacturing_unit_id}/hpts` | Create HPT under MU |
| PATCH | `/hpts/{hpt_id}` | Update HPT |
| DELETE | `/hpts/{hpt_id}` | Delete HPT |
| POST | `/hpts/{hpt_id}/machines` | Create Machine ID under HPT |
| PATCH | `/machines/{machine_pk}` | Update Machine ID |
| DELETE | `/machines/{machine_pk}` | Delete Machine ID |

## 10. Data Model

Current persistent entities:

- `plants`
- `manufacturing_units`
- `high_performance_teams`
- `machines`

Shared metadata:

- `is_active`
- `created_by_id`
- `updated_by_id`
- `created_at`
- `updated_at`

## 11. Requirement Management Rule

For future Master Data and Dashboard changes:

- Update this PRD whenever behavior, fields, validation, API contracts, user flows, or known limitations change.
- Keep this PRD descriptive of the implemented current state, not only intended future behavior.
- If a future requirement is approved but not implemented yet, document it separately as planned scope and clearly mark it as not implemented.

## 12. KPI Record

Records the monthly / weekly / daily KPI tracking sheets used by Plant DOR, MU DOR Scorecard, and HPT DOR boards. Each level has its own data store and UI page, but they share the same field schema and shape.

### 12.1 Scope

In scope:

- Three independent levels: Plant, Manufacturing Unit (MU), High Performance Team (HPT). Each has its own table and its own UI page.
- The MU KPI page additionally offers an HPT sub-view that opens an Excel-style daily input table (12 months + 31 days) seeded from the MU DOR Scorecard templates. Data for this view lives in a dedicated `mu_hpt_kpi_records` table so MU-level and HPT-level data stay independent.
- Categories per level:
  - Plant: `safety`, `quality_waste`, `delivery`, `cost`.
  - MU, HPT, and MU-HPT view: `safety`, `quality`, `delivery`, `cost_waste`, `people`.
- KPI frequency types: `monthly`, `weekly`, `daily`. Daily KPIs additionally support a per-day actual/goal sub-table.
- CRUD on KPI rows; daily-value bulk upsert per (year, month).
- Owner is stored as free text.

Out of scope (current implementation):

- No approval workflow on KPI changes.
- No automatic roll-up between HPT → MU → Plant.
- No formula-driven KPI calculation (all values are user-entered).
- No template library or copy-from-previous-year flow.

### 12.2 Information Architecture

The KPI Record top-level navigation contains three sub-pages, accessed by selecting:

- Plant KPI: select Plant + Year.
- MU KPI: select Plant → MU + Year.
- HPT KPI: select Plant → MU → HPT + Year.

The selection bar uses the same compact form as the Dashboard Plant View. Year is required for every page; switching scope resets category filters but keeps the year.

Each page renders a tabbed view; each tab corresponds to one category.

### 12.3 Data Model

KPI level tables created by Alembic revisions `0014_kpi_full_schema` and `0015_add_mu_hpt_kpi`:

- `plant_kpi_records`, `mu_kpi_records`, `hpt_kpi_records`, `mu_hpt_kpi_records`
- `plant_kpi_daily_values`, `mu_kpi_daily_values`, `hpt_kpi_daily_values`, `mu_hpt_kpi_daily_values`

The `mu_hpt_kpi_records` table has the same column shape as `hpt_kpi_records` (parent FK = `hpt_id`, cascade delete). It is populated automatically on first read for a given `(hpt_id, year)` using a built-in template library matched against the HPT name (mixing / extruders / comp prep / tire assembly / curing / final finish; fallback = mixing).

Migration `0015` also renames the `cost` enum value to `cost_waste` in both `mu_kpi_records` and `hpt_kpi_records` CHECK constraints.

Shared KPI record columns:

| Field | Type | Notes |
| --- | --- | --- |
| `id` | int PK | |
| `<parent>_id` | int FK | `plant_id` / `mu_id` / `hpt_id` (cascade delete) |
| `year` | int | 2000–2100 |
| `category` | enum string | see 12.1 |
| `name` | string | KPI display name |
| `kpi_type` | enum string | `monthly` / `weekly` / `daily` |
| `owner` | string, nullable | free text |
| `unit` | string, nullable | e.g. `%`, `#`, `pcs` |
| `prev_y2_actual`, `prev_y2_goal` | float, nullable | year-1 columns on the sheet |
| `prev_y1_actual`, `prev_y1_goal` | float, nullable | |
| `ytd_actual`, `ytd_goal` | float, nullable | |
| `jan_actual` .. `dec_actual` | float, nullable | 12 monthly actuals |
| `jan_goal` .. `dec_goal` | float, nullable | 12 monthly goals |
| `comments` | text, nullable | |
| `display_order` | int, default 0 | UI sort within a category |
| audit | created_by_id, updated_by_id, created_at, updated_at | |

Unique constraint: `(parent_id, year, category, name)` per level table.

Daily value tables (one row per KPI per calendar day):

| Field | Type |
| --- | --- |
| `id` | int PK |
| `kpi_id` | FK to the matching `*_kpi_records` (cascade delete) |
| `year`, `month` (1–12), `day` (1–31) | int |
| `actual`, `goal` | float, nullable |

Unique constraint: `(kpi_id, year, month, day)`.

### 12.4 API Surface

All routes under `/api/v1/kpi`. Replace `<level>` with `plant`, `mu`, `hpt`, or `mu-hpt`. List endpoints require the matching parent id query parameter (`plant_id`, `mu_id`, `hpt_id`; `mu-hpt` uses `hpt_id`).

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/<level>` | List KPI rows for a parent + year (mu-hpt auto-seeds from template on first call) |
| POST | `/<level>` | Create one KPI row |
| PATCH | `/<level>/{id}` | Partial update of one KPI row |
| DELETE | `/<level>/{id}` | Delete one KPI row (cascades to daily values) |
| GET | `/<level>/{id}/daily` | List daily values for that KPI in a year |
| PUT | `/<level>/{id}/daily` | Bulk replace daily values for one (year, month) |

Daily upsert payload shape:

```json
{
  "year": 2026,
  "month": 1,
  "values": [
    { "day": 1, "actual": 90, "goal": 95 },
    { "day": 2, "actual": 92, "goal": 95 }
  ]
}
```

Semantics: deletes all existing rows for that KPI in the given `(year, month)`, then inserts the supplied rows. Days omitted from `values` are removed for that month.

### 12.5 UI Behavior

- Each level page has a header bar (selectors + year + Add KPI button) and a tabbed category area.
- Tabs render the same table shell across levels: meta columns (Name, Owner, Type, Unit), prior years pair, YTD, then 12 month columns with actual / goal displayed in compact `actual / goal` form. Off-track months are highlighted. Users can toggle visibility for the prior-year/YTD group and the 12-month group.
- The MU KPI page exposes an "HPT View" chip row at the left of the Excel-style table toolbar, followed by the daily month selector. The default chip ("MU Overview") shows the standard MU table. Selecting an HPT chip swaps the body to an Excel-style sticky table:
  - Sticky header row with category band, owner, KPI name, KPI type, prior 2 years, YTD, 12 months, and a 31-day drill block.
  - The prior-year/YTD group, 12-month group, and 31-day drill block can each be hidden from the table toolbar.
  - The drill block is bound to a single month chosen from a header dropdown (defaults to current month). All KPIs render expanded so the user scrolls horizontally to inspect days. When the selected year and month match today's date, the current day column is highlighted.
  - Each KPI occupies two stacked rows: actual on top, "KPI Goal -" italic on bottom. Cells are inline-editable; numeric blur triggers a PATCH (monthly/header values) or daily bulk upsert (for the day cells of the selected month).
  - On first open for a given `(hpt_id, year)` the backend seeds the rows automatically from the matching HPT template (including "Other (As needed)" placeholders).
- The KPI form dialog handles create and edit for all three top-level pages and all categories. Fields:
  - Meta block: Category, Name, KPI Type, Unit, Owner, Display Order.
  - Prior years and YTD pair inputs.
  - Monthly Values grid: 12 columns × 2 rows (Actual / Goal).
  - Comments text area.
  - When the KPI being edited has `kpi_type=daily`, an embedded Daily Values editor is shown (month selector + 31-day grid). Daily editing is only available for existing rows, not at creation time.
### 12.6 Current Limitations

- No bulk import of KPI rows from the Excel templates.
- No copy-to-next-year action; new year requires re-entry.
- Off-track highlighting uses a simple threshold heuristic and is not configurable per KPI direction (higher-is-better vs lower-is-better).
- No history / audit view; only `updated_at` is shown via API.
- The Daily Values editor saves one month at a time.

### 12.7 Planned (Not Implemented)

- Cross-level roll-up so that HPT actuals can aggregate into MU and Plant views.
- Per-KPI direction setting (higher-is-better / lower-is-better) driving correct on/off-track coloring.
- Bulk Excel import / export aligned with the GPS DMS templates.
- Copy KPI definitions (without values) from a previous year.
