# Machine Dashboard PRD

## Scope

Dashboard is a first-level navigation group with four second-level pages:

- Alert Handling Analysis
- Mixer
- Extruder
- Calendar

## Alert Handling Analysis

- Alert Handling Analysis is the first Dashboard child route at
  `/dashboard/alert-analysis`, and `/dashboard` redirects to it.
- The current page is a frontend-only analytical demo. Its generated records
  are not persisted and follow the existing alarm context: Machine, Alert Type,
  Red/Yellow severity, workflow status, Team, Shift, and alarm lifecycle
  timestamps.
- The time window switches between the last 7, 15, and 30 days and the last
  quarter.
- Filters and chart clicks drill down by Machine Type, Machine, Alert Type,
  Team, and Shift.
- Summary metrics show total and Critical alerts, average response time, MTTR,
  alert-based MTBF, and Closed rate.
- Visuals compare alarm frequency by Machine Type and Alert Type, handling
  speed by Team, trends over time, and Shift-level alert/response performance.
- The charts use a compact two-row layout intended to fit on one screen; the
  page does not include a raw Alert record list.

## Machine source and classification

Each page reads active machines from Machine Master Data. Machines are assigned
to pages by `machine_type`:

- Mixer: `mixing` or `mixer`
- Extruder: `extruder`
- Calendar: `calendar` or `calender`

Changes to the number of matching master-data machines automatically change the
number of dashboard cards; cards are not separately maintained.

## Page layout

- Machine cards use a three-column by two-row layout on desktop so six cards
  fill the available dashboard area. Narrow screens fall back to two or one
  column, and short viewports scroll instead of clipping card content.
- When more than six matching machines exist, the content area scrolls
  vertically to additional rows.
- Each Machine card header displays only the Machine ID and active status. Its
  compact alarm summary sits immediately below, followed by larger subordinate
  Function Location status blocks. Plant, HPT, Sensor total, Serial, and the
  secondary Machine name are not displayed on the card.
- All Machine cards use the same muted dark-slate top bar; the bar color does
  not vary by Machine category.
- A Machine card displays up to six Function Location blocks per page in a
  three-column by two-row layout that fills the available card area. Additional Function Locations use compact
  previous/next pagination inside that Machine card.
- All six Function Location positions remain visible. Unused positions are
  rendered as dashed placeholders.
- Each populated Function Location block shows only its name and whether it has
  a live Active Alarm. Equipment, Sensor, severity-count, and workflow-count
  details are omitted from this overview.
- Machine cards separately count active Equipment Sensor alarms by severity
  (Red/Critical and Yellow/Warning) and workflow status (Open, In Progress, and
  To Be Closed).
- Red/Yellow severity counts represent only live alarms in Open or In Progress.
  Recovered To Be Closed alarms remain visible only in their workflow count and
  do not affect severity highlighting or live-alarm sorting.
- Workflow colors are consistent across Dashboard cards and expanded alarms:
  Open is Red, In Progress is Orange, and To Be Closed is Blue.
- Machines with active Equipment alarms are promoted to the top of the list,
  ordered by total active alarm count descending. Machines with equal counts
  retain their Master Data display order.
- Clicking a machine card opens a Function Location dashboard for that machine;
  it does not open the configurable KPI-widget dashboard.
- Function Location cards are sourced from the structure snapshot assigned to
  the selected machine. Each card shows its Equipment and mounted Sensor count.
- Each Function Location card contains an Equipment list frame. Every Equipment
  is displayed as its own row with active alarm count and the names of Sensors
  currently in alarm.
- Each Function Location card also shows separate Red, Yellow, Open, In
  Progress, and To Be Closed totals aggregated from its Equipment.
- The top-right Equipment status counter uses `Red : Yellow : Green`. Equipment
  with any live Critical alarm counts as Red; otherwise Equipment with a live
  Warning alarm counts as Yellow; Equipment with no live alarm counts as Green.
  To Be Closed alarms do not change Equipment from Green. Each Equipment appears
  in exactly one status count.
- Equipment with active alarms is shown first within its Function Location,
  ordered by live Open/In Progress alarm count descending. To Be Closed alarms
  do not affect priority; equal counts retain structure order.
- Clicking an Equipment row expands its Sensors in place. Each Sensor row shows
  latest value and unit, alarm severity, workflow status, and active alarm count.
- Clicking an alarming Sensor row expands its individual active Alarm entries.
  Severity and workflow status use separate compact badges with the same colors
  as the Function Location statistics. Clicking an Alarm entry opens Alarm
  Details; Back restores the originating Machine's Function Location dashboard.
- Function Location dashboard status refreshes every five seconds.
- The Function Location dashboard displays up to six cards per page in a
  responsive one/two/three-column layout. More than six Function Locations use
  Previous/Next pagination; short viewports may scroll so card contents are not
  compressed or clipped.
