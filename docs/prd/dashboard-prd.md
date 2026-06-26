# Dashboard PRD

## 1. Document Purpose

This PRD describes the current implemented state of the Dashboard module:
hierarchy navigation that consumes Master Data, a Summary View demo KPI summary,
and the Machine-level configurable KPI widget dashboard that reads Simulator data points.

When Dashboard requirements change, this document must be updated in the same
change set so it continues to describe the actual product behavior.

## 2. Product Scope

### In Scope

- Drill-down navigation Plant → MU → HPT → Machine, sourced from Master Data.
- A Summary View demo that displays a local mock Plant summary and local mock MU summaries inspired by Plant KPI categories.
- A configurable KPI widget dashboard at the Machine level.
- Reading KPI data points produced by the Simulator module.

### Out of Scope in Current Implementation

- Backend-backed KPI rollups at Plant / MU / HPT navigation levels.
- Multiple KPIs inside one chart.
- Real-time push updates (live KPIs are polled, not pushed).
- Alarm overlays / anomaly highlighting on the dashboard.

## 3. Users and Access

- Dashboard requires an authenticated user.
- It reuses the same `fetchMasterData` API as Master Data for hierarchy data.
- Plant and MU summaries in Summary View are local mock data and do not call KPI backend APIs.

## 4. Navigation Views

### 4.1 Summary View

- Loads Master Data using the same `fetchMasterData("")` API.
- Shows a row of view tabs (Summary View, Production View, Quality View, Safety View, Cost View, People View). Only Summary View is active; the remaining tabs are presentation-only demo placeholders with no navigation behavior.
- Selects the first Plant by default when available.
- Allows switching Plant through a dropdown.
- Shows a Plant KPI demo summary with Safety, Quality, Delivery, Cost / Waste, and People KPI cards, including actual, target, on-track/watch status, and a small six-month trend.
- Shows each Manufacturing Unit under the selected Plant as a clickable area column with a local mock MU summary, including score, YTD/goal/gap, and Safety / Quality / Delivery / Cost-Waste / People KPI rows.

### 4.2 MU View

- Opens after selecting an MU from Summary View.
- Shows HPTs under the selected MU as clickable area columns.
- Provides a back action to Summary View.

### 4.3 HPT View

- Opens after selecting an HPT from MU View.
- Shows Machine IDs under the selected HPT as clickable blocks in a two-column grid.
- The HPT machine grid always uses an even number of blocks; if the machine count is odd, one empty placeholder block is appended so 3 machines render as 4 blocks and 5 machines render as 6 blocks.
- Provides a back action to MU View.

### 4.4 Machine View

- Opens after selecting a Machine ID from HPT View.
- Provides a back action to HPT View.
- Renders a configurable KPI widget dashboard (see section 5).

## 5. Machine Widget Dashboard

The Machine Dashboard is a fixed 10-row × 16-column grid that hosts KPI widgets.

### 5.1 Widget Templates

Widget size is constrained to a fixed set of templates. Free row-height / scale
controls are not exposed to the user.

| Display Mode | Allowed Sizes (row × column) |
| --- | --- |
| `today_summary` (single value card) | 1×2, 2×2 |
| `trend_chart` (line / bar chart) | 2×4, 2×6, 2×8, 3×6, 3×9, 3×12 |

- Backend rejects sizes outside the allowed set for the widget's `display_mode`.
- Widgets cannot overlap; backend enforces collision detection on create / update.

### 5.2 Widget Fields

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

### 5.3 Internal Rendering Adaptation

- Charts fill the assigned grid cell using ECharts at 100% width / height.
- Chart styling is selected from a size profile based on `row_span × col_span`
  (font size, axis padding, legend visibility). No DOM `transform: scale()` is
  used, so labels stay readable at every size.
- Single-value cards use `clamp()` to scale the value font with available width;
  the 1×2 compact card hides min/max/avg stats.

### 5.4 Edit Workflow

- "Edit Dashboard" enters edit mode; canvas shows the 10×16 grid with all cells.
- "Add Widget" opens the right drawer. User picks KPI + size + options, then
  clicks any free cell on the canvas to anchor the top-left of the widget.
  Selection is rejected (red overlay) when it overlaps an existing widget.
- Click an existing widget to edit it; size and other options are editable from
  the drawer; clicking another free cell relocates the widget.
- Drag-and-drop a widget to another free cell to move it (size preserved).
- "Done" exits edit mode and saves widget order.

### 5.5 View Mode

- Only the rows actually occupied by widgets are rendered (the canvas does not
  reserve all 10 rows when empty).
- Live KPIs refetch every 30 seconds.
- Empty state when no widgets exist.

## 6. API Surface

Dashboard reads Master Data through `/api/v1/master-data/plants`. The current
Summary View Plant/MU summaries read local mock data only. Machine widget
configuration is served by `/api/v1/dashboard` routes (widget CRUD scoped to a
machine) and consumes Simulator KPI data points.

## 7. Current Limitations

- Dashboard does not yet support multiple KPIs in a single chart (planned).
- Dashboard does not yet provide real-time push updates (data is polled every 30s for live KPIs).
- Summary View Plant/MU summary rollups are presentation-only mock data and are not yet backed by persisted KPI records or live calculations.
- MU / HPT navigation levels do not yet show KPI rollups.
- No alarm overlay / anomaly highlighting (planned in the close-loop roadmap).
