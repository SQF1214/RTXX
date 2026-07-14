# Dashboard PRD

## 1. Document Purpose

This PRD describes the current implemented state of the Dashboard module:
hierarchy navigation that consumes Master Data, a Production View demo KPI summary,
and the Machine-level configurable KPI widget dashboard that reads Simulator data points.

When Dashboard requirements change, this document must be updated in the same
change set so it continues to describe the actual product behavior.

## 2. Product Scope

### In Scope

- Drill-down navigation Plant → MU → HPT → Machine, sourced from Master Data.
- A Production View demo that displays a local mock Plant summary and local mock MU summaries inspired by Plant KPI categories.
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
- Plant and MU summaries in Production View are local mock data and do not call KPI backend APIs.

## 4. Navigation Views

### 4.1 Production View

- Loads Master Data using the same `fetchMasterData("")` API.
- Shows a row of view tabs (Production View, Production View v2, Quality View, Safety View, Cost View, People View). On the plant page **Production View** and **Production View v2** are interactive (v2 swaps the MEC MIXING box for an OEE2 bar chart, see below); the remaining tabs are presentation-only demo placeholders with no navigation behavior.
- Selects the first Plant by default when available.
- Allows switching Plant through a dropdown.
- Mirrors the MU View structure: a **top horizontal box** holding the framework
  (view tabs + Plant dropdown) with a blank body ("No summary data yet."), and
  below it the Manufacturing Units as **area-column boxes** (one per MU, e.g.
  MEC / WBR / MRT) with blank bodies. All demo/mock summary content has been
  removed. Clicking an MU box (e.g. MEC) opens the MU View.
- The **MEC box** additionally shows a **horizontal MIXING HPT KPI highlights
  strip** with the four KPIs **OEE2 / Schedule Rate / B/D / Minor Stop** laid out
  side by side (four columns). Each column shows four numbers: the **latest
  HPT-level value** (as of the **latest OEE2 KPI date**, shown in the strip header
  and legend via `latest_date`), the **last-7-valid-data average**, the **7-day
  trend**, and the **30-day trend**. The value is colored by the **same alarm rule
  as the HPT** (red critical / amber warning / green ok/none, from its threshold).
  The average is the mean of the **last 7 valid (non-zero) data points** (not a
  calendar window). The 7-day trend is the least-squares **slope** of the **last 7
  valid points**; the 30-day trend the slope over the last 30 days — both with
  **zeros excluded** — shown as an arrow colored **red = worsening** /
  **green = improving or flat** given the KPI's higher-/lower-better sense (OEE2 &
  Schedule higher-better; B/D & Minor Stop lower-better); **flat** =
  `|slope / window mean| < 0.2%/day` (`flat_eps = 0.002`). A legend documents the
  value-color rule and the slope criteria. Data source:
  `GET /api/v1/dashboard/hpt/{hpt_id}/kpi-highlights`.
  The **MEC box header** also shows, at its **top-right**, an **open close-loop
  alarm count** for the MIXING HPT — how many alarms triggered from the MIXING
  HPT's own KPIs still have an unclosed close-loop process (`status != 'closed'`),
  rendered as a rose "HPT N" badge (green "HPT 0" when none), from the
  `open_alarms` field of the same `kpi-highlights` response.
  Other MU boxes (WBR / MRT) stay blank.
- **Production View v2**: the **Production View v2** tab (next to Production View,
  both interactive) swaps the MEC box's MIXING highlights strip for an
  **OEE2 vertical bar chart** (ECharts). Bars, left → right, grouped with a small
  gap between each segment: this year's **YTD avg**, each **month's avg**
  (Jan … current month), this month's **weekly avgs** (W1 = the week of the month's
  first Monday, then W2 … up to today; weeks are Monday-based), and the
  **last 5 days' daily values**. All averages exclude zero-value (no-production)
  days. Each **daily** bar is colored by that day's **alarm status** (red =
  critical / amber = warning / teal = ok, from the KPI's threshold), and the
  **latest day's value** is rendered larger and bold to stand out. The v2 state is preserved when drilling from the plant into the **MU
  level**: the MU page's MIXING HPT box then shows **four** such bar charts —
  **OEE2 / AR / QR / PR** in a 2×2 grid — while the other HPT boxes (EXTRUSION /
  CBC) stay blank. The empty "summary data" boxes and the per-box name/summary
  remarks (MU Summary / HPT Summary) are removed at both plant and MU levels; a
  slim toolbar (view tabs + plant dropdown / back) remains. Data source:
  `GET /api/v1/dashboard/hpt/{hpt_id}/oee2-production-v2` (returns the four
  metrics OEE2 / AR / PR / QR, each with the year/month/week/day bars, from the
  HPT's manual KPIs for the current year). The remaining view tabs (Quality /
  Safety / Cost / People) stay presentation-only placeholders.

### 4.2 MU View

- Opens after selecting an MU from Production View.
- The header is a single row: a **Plant View** back button at the far left, then the
  demo view-switch tabs (Production / Quality / Safety / Cost / People View). The
  plant/MU breadcrumb and MU title are not shown.
- The top overall block is intentionally left blank (no mock demo data — shows "No summary data yet.").
- Shows HPTs under the selected MU as clickable area columns. Each column renders
  the HPT's **own KPIs**, sourced directly from the HPT-scoped manual data points
  (`owner_kind='hpt'`) via `GET /api/v1/dashboard/hpt/{hpt_id}/oee2-summary?days=7`
  — **not** rolled up from the machines. The column shows: the On Track / Watch /
  Critical status badge and latest data date in the header; a **full-width
  horizontal 7-day trend chart** of **OEE2 / AR / PR / QR** (OEE2 prominent +
  AR / PR / QR faded, same style as the machine cards, reduced height); directly
  below the chart, an **OEE2 / AR / PR / QR headline strip** (four across) with
  each metric's latest value and 7-day up/down trend in **bold**; and below that,
  the HPT's **9 other KPIs** (OEE1, schedule rate, B/D, minor stop, total speed
  loss, the two 50s remill time losses, remill, over temp) each rendered as a
  **"past 7 days" strip**: the KPI name with **7 value squares** below it (one per
  the last 7 data days, most recent on the right, missing days padded left). Each
  square shows that day's value and is **colored by that day's alarm status** —
  **red = critical, amber = warning, light green = ok** (from the KPI's threshold
  and higher-/lower-better direction); KPIs without a threshold render neutral.
  This "past 7 days squares" layout is **Production View (v1) only**; the v2 MU
  MIXING box shows the four OEE2 / AR / QR / PR bar charts instead.
  The column header also shows,
  at its **top-right**, **two open close-loop alarm counts**: a rose **"HPT N"**
  badge for alarms triggered from the HPT's own KPIs still unclosed
  (`status != 'closed'`, from `open_alarms`), and a **"Mach N"** badge for alarms
  triggered from the KPIs of all machines under the HPT still unclosed (from
  `machine_open_alarms`); each shows green "… 0" when none. Both come from
  `GET /api/v1/dashboard/hpt/{hpt_id}/oee2-summary?days=7`. HPTs without OEE2 data
  render blank ("No KPI data.").
- Provides a back action to Production View.

### 4.3 HPT View

- Opens after selecting an HPT from MU View.
- The header is a single row: a **MU View** back button at the far left, then the
  demo view-switch tabs (Production / Quality / Safety / Cost / People View). The
  plant/MU/HPT breadcrumb and HPT title are not shown.
- Shows Machine IDs under the selected HPT as clickable blocks in a two-column grid.
- The HPT machine grid always uses an even number of blocks; if the machine count is odd, one empty placeholder block is appended so 3 machines render as 4 blocks and 5 machines render as 6 blocks.
- Each real OEE2 machine card's header shows an **open close-loop alarm count** — how many alarms triggered from that machine's KPIs (AR / PR / QR / OEE2 / Output / B/D / Minor Stop) still have an unclosed close-loop process (`status != 'closed'`), as a rose "N open" badge (green "0" when none).
- **Real OEE2 machine cards**: each machine card is data-driven when the machine
  has OEE2 manual data points (AR / PR / QR / OEE2 / Output, e.g. the MIXING
  mixers). The card body is split **left / right**: the **left** is a
  **combined 7-day trend chart** (straight, non-smoothed lines) overlaying OEE2
  (prominent, filled) with AR / PR / QR (thin, faded), with a **legend** and
  **x-axis (dates) / y-axis (value)** labels (narrower than the right side). The
  **right** lists the machine's **7 KPIs — OEE2, AR, PR, QR, Output, B/D, Minor
  Stop —** each as a compact **"past 7 days" square strip**: the KPI label on the
  left and **7 value squares** on the right (one per the last 7 data days, most
  recent rightmost, missing days padded left). Each square shows that day's value
  and is **colored by its alarm status** (red = critical, amber = warning, light
  green = ok; neutral when the KPI has no threshold). A value of **0 = "no
  production that day"**.
- **Status (On Track / Watch / Critical badge + value colors)**: each KPI's status
  is its latest value vs its own alarm threshold — for higher-better KPIs
  (all OEE2-group metrics): **Critical** when `value < red limit` (`crit_low`),
  **Watch** when `red ≤ value < yellow limit` (`warn_low`), **On Track** when
  `value ≥ yellow limit`. The card's header badge reflects the **OEE2** status.
  Machines without OEE2 data fall back to the local demo machine band.
- Data source: `GET /api/v1/dashboard/hpt/{hpt_id}/oee2-machines?days=<3..180>`
  (default 7), which classifies each machine's manual input data points into the
  five metrics by name prefix (`AR-Mixer` / `PR-Mixer` / `QR-Mixer` / `OEE2 Mixer`
  / `Output Mixer`) and returns, per metric, the latest non-zero value, status,
  7-day trend (delta + direction + improving) and 7-day average (`trend_from`),
  and the daily series, plus the card's `latest_date` (most recent non-zero data
  date).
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
Production View Plant/MU summaries read local mock data only. Machine widget
configuration is served by `/api/v1/dashboard` routes (widget CRUD scoped to a
machine) and consumes Simulator KPI data points.

## 7. Current Limitations

- Dashboard does not yet support multiple KPIs in a single chart (planned).
- Dashboard does not yet provide real-time push updates (data is polled every 30s for live KPIs).
- Production View Plant/MU area-column summary rollups are presentation-only mock data and are not yet backed by persisted KPI records or live calculations.
- MU View HPT columns and the HPT View machine cards show real OEE2 KPI data (HPT columns use the HPT's own KPIs; machine cards use per-machine KPIs); other MU-View areas (the overall block, HPTs without OEE2 data) are blank pending real data.
- No alarm overlay / anomaly highlighting (planned in the close-loop roadmap).
