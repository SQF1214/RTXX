# KPI Record PRD

## 1. Document Purpose

This PRD describes the current implemented state of the KPI Record module: the
monthly / weekly / daily KPI tracking sheets used by Plant DOR, MU DOR Scorecard,
and HPT DOR boards. Each level has its own data store and UI page, but they share
the same field schema and shape.

When KPI Record requirements change, this document must be updated in the same
change set so it continues to describe the actual product behavior.

## 2. Scope

### In Scope

- Three independent levels: Plant, Manufacturing Unit (MU), High Performance Team
  (HPT). Each has its own table and its own UI page.
- The MU & HPT KPI page additionally offers an HPT sub-view that opens an
  Excel-style daily input table (12 months + 31 days) seeded from the MU DOR
  Scorecard templates. Data for this view lives in a dedicated
  `mu_hpt_kpi_records` table so MU-level and HPT-level data stay independent.
- Categories per level: `safety`, `quality`, `delivery`, `cost_waste`, `people`.
- KPI frequency types: `monthly`, `weekly`, `daily`. Daily KPIs additionally
  support a per-day actual/goal sub-table.
- CRUD on KPI rows; daily-value bulk upsert per (year, month).
- Owner is stored as free text.

### Out of Scope in Current Implementation

- No approval workflow on KPI changes.
- No automatic roll-up between HPT → MU → Plant.
- No formula-driven KPI calculation (all values are user-entered).
- No template library or copy-from-previous-year flow.

## 3. Users and Access

- All KPI endpoints require an authenticated user.
- Create/update store creator/updater user IDs.
- No business-scope or role-based authorization beyond authentication.

## 4. Information Architecture

The KPI Record top-level navigation contains sub-pages, accessed by selecting:

- Plant KPI: select Plant + Year.
- MU & HPT KPI: select Plant → MU + Year, with an HPT chip row to switch between
  the MU overview and each HPT's MU-HPT scoped data.

The selection bar uses the same compact form as the Dashboard Summary View. Year is
required for every page; switching scope resets category filters but keeps the
year. Each page renders a tabbed view; each tab corresponds to one category.

## 5. Data Model

KPI level tables created by Alembic revisions `0014_kpi_full_schema` and
`0015_add_mu_hpt_kpi`:

- `plant_kpi_records`, `mu_kpi_records`, `hpt_kpi_records`, `mu_hpt_kpi_records`
- `plant_kpi_daily_values`, `mu_kpi_daily_values`, `hpt_kpi_daily_values`, `mu_hpt_kpi_daily_values`

MU and MU-HPT KPI rows are populated automatically on first read for a given
parent/year using template libraries:

- MU rows seed from the `MU_DOR_TEMPLATE` (18 rows across the five categories).
- `mu_hpt_kpi_records` has the same column shape as `hpt_kpi_records` (parent FK =
  `hpt_id`, cascade delete). It seeds on first read for a given `(hpt_id, year)`
  from a built-in template library matched against the HPT name (mixing /
  extruders / comp prep / tire assembly / curing / final finish; fallback =
  mixing).
- Plant-level rows are **not** auto-seeded; they require manual creation.

Migration `0015` renames the `cost` enum value to `cost_waste` in both
`mu_kpi_records` and `hpt_kpi_records` CHECK constraints. Migration `0018` aligns
Plant KPI categories to the same five-category MU/HPT set.

Shared KPI record columns:

| Field | Type | Notes |
| --- | --- | --- |
| `id` | int PK | |
| `<parent>_id` | int FK | `plant_id` / `mu_id` / `hpt_id` (cascade delete) |
| `year` | int | 2000–2100 |
| `category` | enum string | safety / quality / delivery / cost_waste / people |
| `name` | string(160) | KPI display name (trimmed) |
| `kpi_type` | enum string | `monthly` / `weekly` / `daily` |
| `owner` | string(120), nullable | free text |
| `unit` | string(32), nullable | e.g. `%`, `#`, `pcs` |
| `prev_y2_actual`, `prev_y2_goal` | float, nullable | year-2 columns on the sheet |
| `prev_y1_actual`, `prev_y1_goal` | float, nullable | year-1 columns on the sheet |
| `ytd_actual`, `ytd_goal` | float, nullable | |
| `jan_actual` .. `dec_actual` | float, nullable | 12 monthly actuals |
| `jan_goal` .. `dec_goal` | float, nullable | 12 monthly goals |
| `comments` | text, nullable | max 2000 chars |
| `display_order` | int, default 0 | UI sort within a category (0–10,000) |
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

## 6. API Surface

All routes under `/api/v1/kpi`. Replace `<level>` with `plant`, `mu`, `hpt`, or
`mu-hpt`. List endpoints require the matching parent id query parameter
(`plant_id`, `mu_id`, `hpt_id`; `mu-hpt` uses `hpt_id`).

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/<level>` | List KPI rows for a parent + year (mu and mu-hpt auto-seed from templates on first call) |
| POST | `/<level>` | Create one KPI row |
| PATCH | `/<level>/{id}` | Partial update of one KPI row |
| DELETE | `/<level>/{id}` | Delete one KPI row (cascades to daily values) |
| GET | `/<level>/{id}/daily` | List daily values for that KPI in a year |
| PUT | `/<level>/{id}/daily` | Bulk replace daily values for one (year, month) |

Query parameters on list endpoints: parent id (required), `year` (optional,
defaults to current year), `category` (optional), `limit` (1–100, default 100),
`offset`.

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

Semantics: deletes all existing rows for that KPI in the given `(year, month)`,
then inserts the supplied rows. Days omitted from `values` are removed for that
month.

## 7. Validation Rules

- `year`: 2000–2100.
- `name`: 1–160 characters, required, trimmed.
- `kpi_type`: `monthly` / `weekly` / `daily`.
- `owner`: max 120 characters; `unit`: max 32; `comments`: max 2000.
- `display_order`: 0–10,000.
- Monthly / prior-year / YTD / daily values: nullable float, no range limit.
- Name uniqueness conflict within `(parent_id, year, category, name)` → 409.
- PATCH only updates a whitelisted set of fields; parent id and timestamps are
  ignored.

## 8. UI Behavior

- Each level page has a header bar (selectors + year) and a table toolbar with an
  `Edit KPI` control.
- Tabs render the same table shell across levels: meta columns (Name, Owner, Type,
  Unit), prior years pair, YTD, then 12 month columns with actual / goal displayed
  in compact `actual / goal` form. Off-track months are highlighted. Users can
  toggle visibility for the prior-year/YTD group and the 12-month group.
- The MU & HPT KPI page exposes a chip row at the left of the Excel-style table
  toolbar, followed by the daily month selector. The default chip ("MU Overview")
  shows the standard MU table. Selecting an HPT chip swaps the body to an
  Excel-style sticky table:
  - Sticky header row with category band, owner, KPI name, KPI type, prior 2
    years, YTD, 12 months, and a 31-day drill block.
  - The prior-year/YTD group, 12-month group, and 31-day drill block can each be
    hidden from the table toolbar.
  - KPI structure editing is gated behind `Edit KPI`. Outside edit mode, users can
    change only numeric table values. In edit mode, users can create KPI rows and
    edit category, owner, KPI name, and KPI type; row delete is also available only
    in this mode.
  - The drill block is bound to a single month chosen from a header dropdown
    (defaults to current month). All KPIs render expanded so the user scrolls
    horizontally to inspect days. When the selected year and month match today's
    date, the current day column is highlighted.
  - Each KPI occupies two stacked rows: actual on top, "KPI Goal -" italic on
    bottom. Cells are inline-editable; numeric blur triggers a PATCH
    (monthly/header values) or daily bulk upsert (for the day cells of the selected
    month).
  - On first open for a given `(hpt_id, year)` the backend seeds the rows
    automatically from the matching HPT template (including "Other (As needed)"
    placeholders).
- The KPI form dialog handles create and edit for the top-level pages and all
  categories. Fields:
  - Meta block: Category, Name, KPI Type, Unit, Owner, Display Order.
  - Prior years and YTD pair inputs.
  - Monthly Values grid: 12 columns × 2 rows (Actual / Goal).
  - Comments text area.
  - When the KPI being edited has `kpi_type=daily`, an embedded Daily Values editor
    is shown (month selector + 31-day grid). Daily editing is only available for
    existing rows, not at creation time.

## 9. Templates

- KPI templates are extracted from the "MU DOR Scorecard" Excel workbook in
  `services/kpi_templates.py`.
- `MU_DOR_TEMPLATE`: 18 predefined KPI rows across the five categories, each with a
  default `kpi_type`, owner, and unit.
- `template_rows_for_hpt(name)`: returns an HPT-specific template based on the HPT
  name (mixing / extruders / comp prep / tire assembly / curing / final finish;
  fallback = mixing).
- Auto-seeding runs on first GET for MU and MU-HPT when no rows exist for the
  `(parent, year)`; `display_order` follows the template order. Plant KPIs are not
  auto-seeded.

## 10. Current Limitations

- No bulk import of KPI rows from the Excel templates.
- No copy-to-next-year action; new year requires re-entry.
- Off-track highlighting uses a simple threshold heuristic and is not configurable
  per KPI direction (higher-is-better vs lower-is-better).
- No history / audit view; only `updated_at` is shown via API.
- The Daily Values editor saves one month at a time.
