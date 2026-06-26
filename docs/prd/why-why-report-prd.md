# Why-Why Report PRD

## 1. Document Purpose

This PRD describes the **currently implemented** state of the **Why-Why Report**
module: a standalone, master-data-driven 5-Why root-cause analysis tool reachable
from the sidebar entry **Close Loop → Why-Why Analysis** (`/close-loop/why-why`).

It was migrated from a legacy standalone Why-Why workspace. Only the
**first-phase scope** below is implemented. Forward-looking items are listed in
§9 Out of Scope and tracked in
[../dms-digital-twin-roadmap.md](../dms-digital-twin-roadmap.md).

Per project Rule 8, this document must be updated in the same change set whenever
the module's fields, validation, API contracts, or user flows change.

## 2. Product Scope

### In Scope (Implemented)

- A dedicated Why-Why **master-data tree**, independent of the Plant → MU → HPT →
  Machine hierarchy:
  - Machine Type → Machine → Component → Equipment → Failure Mode.
  - Inline create / rename / delete at every level from the left tree panel.
- Per **failure mode**, manage one or more versioned **Why-Why reports**.
- Report metadata editing (incident description, problem statement, timing,
  downtime, impact, reporter, shift, occurrence trend, summary).
- **5-Why tree** editing rendered as a **graphical column board**: each Why level
  is a column (headers `Why 1`…`Why N`, minimum 5 columns shown, max depth 6),
  nodes are laid out with a tidy-tree algorithm and joined to their parent by SVG
  bézier connectors. One root only (`Add root Why` is disabled once a root exists).
  Each node box shows its title, description, a task-count badge, and a `›` button
  to add a child Why (level+1, hidden at level 6). Clicking a box opens a modal to
  edit title / description / *irrelevant* flag or delete the node (with its
  subtree). Nodes with children expose a collapse / expand toggle. Irrelevant nodes
  are struck through and tagged; leaf, non-irrelevant nodes are auto-flagged as
  **root causes** and highlighted. A fullscreen toggle expands the board. All node
  edits persist immediately via the why-node endpoints.
- **Countermeasure tasks** linked to the report (optionally to a root-cause node)
  with a verification status lifecycle (`open` → `pending_verification` →
  `verified`).
- Save report as **draft** or **submit** (sets `submitted_at`, status
  `submitted`).
- Report list shows version, reporter, last update, task progress, status badge.

### Out of Scope (Planned, Not Implemented)

- Multi-level approval / review workflow.
- Photo / file attachments.
- Audit logs / change history.
- PDF export.
- Countermeasure level configuration tables (a free `countermeasure_level`
  integer is stored, with no lookup table).
- Responsible / verifier user pickers (free-text names only).
- Role-based or business-scope authorization beyond authentication.

## 3. Users and Access

- All Why-Why endpoints require an authenticated user.
- No role-based or business-scope authorization beyond authentication.
- `created_by_id` records the report author.

## 4. Data Model

All tables are prefixed `whywhy_`.

### 4.1 Master-data tree

- `whywhy_machine_types`: `name`, `sort_order`, `is_active`, timestamps.
- `whywhy_machines`: `machine_type_id` (FK CASCADE), `code`, `name`,
  `sort_order`, `is_active`.
- `whywhy_components`: `machine_id` (FK CASCADE), `name`, `sort_order`,
  `is_active`.
- `whywhy_equipments`: `component_id` (FK CASCADE), `code`, `name`,
  `sort_order`, `is_active`.
- `whywhy_failure_modes`: `equipment_id` (FK CASCADE), `failure_mode`,
  `description`, `sort_order`.

Machines and Equipments carry a `code`; the other levels are name-only.

### 4.2 Report

`whywhy_reports`: `failure_mode_id` (FK), `title` (default "Why-Why Report"),
`version`, `incident_description`, `problem_statement`, `occurred_at` (string),
`downtime_minutes`, `impact`, `yy_summary`, `reporter`, `shift`,
`occurrence_trend`, `status` (`draft` | `submitted`), `created_by_id`,
`submitted_at`, timestamps.

New versions of an existing report clone the why-tree and tasks, resetting task
verification.

### 4.3 Why nodes

`whywhy_nodes`: `report_id` (FK CASCADE), `parent_id` (self-FK CASCADE), `level`,
`sort_order`, `title`, `description`, `is_irrelevant`, `is_root_cause`.

- `is_root_cause` is **derived** server-side: a node is a root cause when it is a
  leaf and not marked irrelevant. Recomputed on every node mutation.

### 4.4 Tasks

`whywhy_tasks`: `report_id` (FK CASCADE), `why_node_id` (FK SET NULL),
`corrective_action`, `countermeasure_type`, `countermeasure_level`,
`responsible`, `verifier`, `due_date` / `completion_date` / `verification_date`
(strings), `completion_summary`, `verification`, `verification_status`
(`open` | `pending_verification` | `verified`), `is_completed`.

- `is_completed` is derived from `verification_status == "verified"` and a
  present verifier.

## 5. API

Router prefix `/api/v1/whywhy`. All endpoints require authentication.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/tree` | Full master-data tree with per-failure-mode report counts. |
| POST/PUT/DELETE | `/machine-types[/{id}]` | Machine type CRUD. |
| POST/PUT/DELETE | `/machines[/{id}]` | Machine CRUD. |
| POST/PUT/DELETE | `/components[/{id}]` | Component CRUD. |
| POST/PUT/DELETE | `/equipments[/{id}]` | Equipment CRUD. |
| POST/PUT/DELETE | `/failure-modes[/{id}]` | Failure mode CRUD. |
| GET/POST | `/failure-modes/{fm_id}/reports` | List / create reports for a failure mode. |
| GET/PUT/DELETE | `/reports/{id}` | Read / update / delete a report. |
| POST | `/reports/{id}/why-nodes` | Add a why node. |
| PUT/DELETE | `/why-nodes/{id}` | Update / delete a why node. |
| POST | `/reports/{id}/tasks` | Add a task. |
| DELETE | `/tasks/{id}` | Delete a task. |

- Report **PUT** also accepts a full `tasks` array and performs a sync
  (create / update / delete) in one call, and transitions status to `submitted`
  (setting `submitted_at`) when requested.
- Why-node depth is capped at 6.

## 6. User Flow

1. From the left tree, drill Machine Type → Machine → Component → Equipment →
   Failure Mode, editing nodes inline as needed.
2. Select a failure mode to see its report list; click **New report** to create
   one (opens the detail editor).
3. In the detail editor: fill incident metadata, build the 5-Why tree, write the
   summary, and add countermeasure tasks.
4. **Save** to keep as draft, or **Submit** to finalize (status → submitted).

## 7. Relationship to Close Loop

The alarm-resolution "Why-why analysis" action in
[close-loop-prd.md](close-loop-prd.md) now links operators to this standalone
Why-Why Report workspace rather than an alarm-embedded 5-why form. The two are
otherwise independent: Why-Why Reports are anchored to the Why-Why master-data
tree, not to alarm events.

## 8. Known Limitations

- Free-text reporter / responsible / verifier (no user linkage).
- Date fields are stored as strings.
- No attachments, approvals, audit trail, or export.

## 9. Out of Scope (Planned)

See §2. Approval flow, photos, audit logs, PDF export, countermeasure-level
configuration, and user pickers are deferred to later phases.
