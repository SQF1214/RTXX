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
- A report targets **one or more master-data machines** (multi-select checkbox
  list) — all under the HPT that the report's Why-Why machine type maps to. A
  free-text **Why-Why trigger** note records what triggered the analysis; it is
  auto-filled with the alarm details when the report is started from a KPI alarm
  and is otherwise blank. The note is purely informational and drives no logic.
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
  `verified`). Each task carries its own **related machines** (defaulting to the
  report's machines, editable but restricted to that set) and a set of explicitly
  **associated KPIs** (chosen from the machine-owned KPIs of the task's related
  machines). The task ↔ KPI association is what surfaces the countermeasure in the
  **KPI History & Countermeasures** analysis (see close-loop-prd.md §5); there is
  no longer any alarm- or HPT-driven auto-association.
- **Approval workflow** driven by a configurable **YY level** per report:
  - YY levels and their **approval flows** are maintained in an **Approval
    settings** dialog on the workspace. A flow is an ordered list of **steps**;
    each step may list **multiple approvers** (each a *scope level* + *job
    title*) and is passed when **any** listed approver acts — so a step can, e.g.,
    be approvable by both an HPT and a Plant job title. Steps are stored as one
    `whywhy_approval_flow_steps` row per approver sharing the same `step_order`.
  - Each Why-Why **machine type** is explicitly mapped to a master-data **HPT**
    (`hpt_id`); a report selects one or more **machines** under that HPT as its
    analysis target (for traceability — the tree itself is not split per machine).
  - Report status lifecycle: `draft` → `pending_approval` →
    `approved` / `revision_required`. A report with a YY level whose flow has
    steps enters `pending_approval` on submit (step 1); with no steps it is
    auto-`approved`.
  - A user may approve/reject the current step when their **job title** matches
    the step **and** they hold a **user org scope at exactly the step's scope
    level** (Plant / MU / HPT) for the report's node — **no
    higher-scope-covers-lower** (a Plant scope only grants Plant steps, an MU
    scope only MU steps, an HPT scope only HPT steps). An **`admin` role user
    bypasses these checks and may approve/reject any step**. So a non-admin HPT
    report is only approvable at MU level when the flow explicitly maintains an MU
    step and the approver holds an MU scope for that MU. Approvals
    advance the step; the final step approves the report. Rejecting sends it back
    to `revision_required` and clears the approval trail so a resubmit restarts
    at step 1.
  - The detail view shows the approval **pipeline**, the pending step, and the
    **approval history**.
  - **Editing while pending approval**: report **content** (incident metadata,
    5-Why tree, countermeasure tasks, photos, summary) remains freely editable
    and savable while the report is `pending_approval`; only the **YY level** and
    **analysis machines** are locked once the report has been submitted. Approval
    does not freeze the form. (Once `approved`, the form is read-only in the UI.)
- Save report as **draft**; **Submit for approval** moves it into the flow
  (setting `submitted_at`).
- Report list shows version, reporter, last update, task progress, status badge
  (`status_display` renders `approved` with no open tasks as **Completed**) and an
  **action pill** (No action / Overdue / Done / Pending verify / In progress)
  derived from task due dates and verification state.
- **Countermeasure levels** lookup master data (L{no} + description), maintained in
  the Approval settings dialog and selectable per countermeasure.
- **Countermeasure task editor** modal with all fields (corrective action, type,
  level, responsible, verifier, dates, completion/verification summaries, segmented
  verification status) and a **person picker** (job title → user, optionally scoped
  to the report's HPT) for responsible / verifier.
- **Photos** at three levels — report (flow chart / impact), 5-Why node, and task —
  with upload, count badge, and a lightbox (prev / next / delete). Stored on the
  backend filesystem and served through an authenticated media endpoint.
- **Activity log** per report (submit / approval / task / content / status events)
  shown in a collapsible section; approval steps are also summarised in the
  Approval section history.
- **PDF export** of the report (metadata, 5-Why tree, countermeasures, summary,
  approval history) via `GET /reports/{id}/export.pdf`.
- Left tree shows rollup **stat badges** (failure-mode count + unapproved report
  count) and a **modal delete-guard** that blocks deleting any node whose subtree
  still contains reports.
- A **Why-Why Tracking** view (sidebar **Close Loop → Why-Why Analysis → RE
  Why-Why Tracking**, `/close-loop/why-why-tracking`): a cross-tree table of every
  report with scope tabs (**My tasks / Draft / Approval evaluation / In progress /
  Need re-evaluation / Closed**) and five **lifecycle** stat cards (Draft/Revision,
  Approval evaluation, In progress, Need re-evaluation, Closed). Clicking a stat
  card activates the matching scope tab. A master-data **Plant → MU → HPT →
  Machine** cascade filter narrows the list to reports whose analysis machines
  include the chosen machine (`md_machine_id`), plus a **Max CM** multi-select
  dropdown (countermeasure levels). Each row shows location, YY level,
  version, **lifecycle badge**, action pill, task done/total (+ overdue /
  unverified), max CM level, and the pending approver job title(s); **Open**
  deep-links into the report editor. Expanding a row lists its countermeasures;
  those that failed re-evaluation (no / negative KPI effect) are highlighted with a
  **re-evaluate** tag. **My tasks** = reports the current user can **approve now**
  (a pending-approval step they are eligible for) **or** where they are the
  responsible / verifier on an **unfinished** countermeasure (matched by name /
  email, since those fields are free text).
- **Lifecycle & countermeasure re-evaluation**: beyond the approval status, every
  report is bucketed into a **lifecycle**:
  - `draft` (draft / revision_required) · `approval_evaluation` (pending_approval)
    · `in_progress` (approved but not all countermeasures verified) · `need_reeval`
    · `closed`.
  - A report becomes **`closed`** as soon as it is approved **and** every
    countermeasure is verified. It then only leaves `closed` for `need_reeval` once
    enough post-countermeasure data has accumulated (the after-window has elapsed)
    **and** the measured effect on an associated KPI is none/negative.
  - For each countermeasure with associated KPIs, the effect is the average KPI
    value in the configured window **before** vs **after** the countermeasure's
    implementation date (completion → due → report creation). Direction is judged by
    the KPI's `higher_better` flag; a change within the deadband counts as **no
    effect**. Countermeasures whose after-window has not elapsed are not yet
    evaluated (the report stays `closed`).
  - If **any** evaluated countermeasure shows **no or a negative** effect, the report
    becomes `need_reeval` and the offending countermeasures are flagged. Such a
    report is **re-opened for editing** (no approval) so it can be reviewed/edited,
    then **Confirmed & closed** (`reeval_confirmed_at`) → `closed`. A completed
    report with all-positive effects (or no associated KPIs) is `closed`
    automatically.
  - The window (days) and deadband (relative %) are the global
    **CM effectiveness** config, edited in Data Connection (see simulator-prd.md).

### Out of Scope (Planned, Not Implemented)

- Embedding photo images inside the exported PDF (photos are referenced by count).
- Real-time collaboration / concurrent-edit locking.

## 3. Users and Access

- All Why-Why endpoints require an authenticated user.
- Approval eligibility is derived from the user's **job title** and
  **organization scopes** (`user_org_scopes`, maintained in User & Roles) matched
  against the report's node at **exactly** each flow step's scope level, with no
  higher-scope-covers-lower behavior. An **`admin` role user bypasses these checks**
  and may approve/reject any step (parity with the legacy system).
- `created_by_id` records the report author.

## 4. Data Model

All tables are prefixed `whywhy_`.

### 4.1 Master-data tree

- `whywhy_machine_types`: `name`, `code`, `hpt_id` (FK `high_performance_teams`,
  SET NULL — the approval-routing HPT), `sort_order`, `is_active`, timestamps.
- `whywhy_machines`: `machine_type_id` (FK CASCADE), `code`, `name`,
  `sort_order`, `is_active`.
- `whywhy_components`: `machine_id` (FK CASCADE), `name`, `sort_order`,
  `is_active`.
- `whywhy_equipments`: `component_id` (FK CASCADE), `code`, `name`,
  `sort_order`, `is_active`.
- `whywhy_failure_modes`: `equipment_id` (FK CASCADE), `failure_mode`,
  `description`, `sort_order`.

Machines and Equipments carry a `code`; the other levels are name-only.

The five tree levels model the mixer function-location hierarchy (the UI labels
the top level **Machine**): **MachineType = Machine**, **Machine = Category**
(BD / Minor stop), **Component = Equipment** (混炼区域 / 上辅机构 / …),
**Equipment = Sub-equipment**
(排料门 / 投料门 / …), **FailureMode = Failure Mode**. A single generic
`mixer_template` MachineType (anchored to the MIXING HPT) holds the whole tree;
the concrete physical machines are chosen per report via `whywhy_report_machines`
(multi-select). The tree
is seeded from `Mixing function location structure.xlsx` (sheet "layer tree",
`OEE%` column skipped) via `python -m app.scripts.import_whywhy_tree --reset`,
which reads `app/scripts/data/whywhy_mixer_tree.json` (2 categories, 8 equipments,
64 sub-equipments, 224 failure modes) and first clears every existing report and
the whole tree (`--reset`).

### 4.2 Report

`whywhy_reports`: `failure_mode_id` (FK), `yy_level_id` (FK `whywhy_yy_levels`,
SET NULL), `title` (default
"Why-Why Report"), `version`, `incident_description`, `problem_statement`,
`occurred_at` (string), `downtime_minutes`, `impact`, `yy_summary`,
`trigger_note` (free text), `reporter`,
`shift`, `occurrence_trend`, `status`
(`draft` | `pending_approval` | `approved` | `revision_required`),
`approval_current_step`, `reeval_confirmed_at` (set when a `need_reeval` report is
manually confirmed closed), `created_by_id`, `submitted_at`, timestamps.

- `whywhy_report_machines`: `report_id` (FK CASCADE), `machine_id`
  (FK `machines` CASCADE), unique per pair — the report's analysis-target
  machines (all under the machine type's HPT).

New versions of an existing report clone the why-tree, tasks (with their machine
/ KPI links) and the analysis machines, resetting task verification.

- `whywhy_eval_config`: singleton (`window_days` default 30, `deadband_pct`
  default 2.0) driving countermeasure effectiveness re-evaluation; edited in Data
  Connection via `GET/PUT /simulator/eval-config`. KPI direction comes from
  `kpi_definitions.higher_better`.

### 4.2a YY levels & approval flows

- `whywhy_yy_levels`: `name` (unique), `sort_order`, `is_active`.
- `whywhy_approval_flows`: `yy_level_id` (unique FK CASCADE), `is_active`
  — one flow per YY level.
- `whywhy_approval_flow_steps`: `flow_id` (FK CASCADE), `step_order`,
  `scope_level` (`plant` | `mu` | `hpt`), `job_title_id` (FK CASCADE).
- `whywhy_report_approvals`: `report_id` (FK CASCADE), `step_order`,
  `scope_level`, `job_title_id`, `approver_id`, `comment`, `created_at`
  — append-only approval history; cleared when a report is rejected.

### 4.2b Countermeasure levels, photos, logs

- `whywhy_countermeasure_levels`: `level_no`, `description`, `sort_order`,
  `is_active` — lookup referenced by `whywhy_tasks.countermeasure_level_id`.
- `whywhy_tasks` also carries `cm_ladder` (free text) alongside the level FK.
- `whywhy_report_photos` (`kind`), `whywhy_node_photos`, `whywhy_task_photos`:
  `original_filename`, `stored_filename`, `content_type`; files live under
  `settings.WHYWHY_UPLOAD_DIR` (mounted `backend_uploads` volume), scope folders
  `report` / `node` / `task`.
- `whywhy_report_logs`: `action`, `field_name`, `old_value`, `new_value`,
  `actor_id`, `extra_json`, `created_at` — append-only activity log.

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
- `whywhy_task_machines`: `task_id` (FK CASCADE), `machine_id` (FK `machines`
  CASCADE), unique per pair — the task's related machines (a subset of the
  report's machines; defaults to all of them).
- `whywhy_task_kpis`: `task_id` (FK CASCADE), `kpi_definition_id`
  (FK `kpi_definitions` CASCADE), unique per pair — the KPIs a countermeasure is
  explicitly associated with. Candidates are machine-owned KPIs of the task's
  related machines. This is the sole driver of the KPI History &
  Countermeasures analysis.

## 5. API

Router prefix `/api/v1/whywhy`. All endpoints require authentication.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/tree` | Full master-data tree with per-failure-mode report counts. |
| GET | `/tracking` | Cross-tree report tracking list + scope counts (`scope` = `my_tasks` / `draft` / `approval_evaluation` / `in_progress` / `need_re_evaluation` / `closed`; other filters: `machine_type_ids`, `machine_id`, `component_id`, `equipment_id`, `failure_mode_id`, `md_machine_id` — matches reports whose analysis machines include it, `max_cm_levels`). |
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
| POST | `/reports/{id}/approve` | Approve the current step (optional `comment`). |
| POST | `/reports/{id}/reject` | Send back for revision (optional `comment`). |
| POST | `/reports/{id}/confirm-close` | Confirm & close a `need_reeval` report (no approval). |
| GET/POST | `/yy-levels[/{id}]` | List / create YY levels. |
| PUT/DELETE | `/yy-levels/{id}` | Update / delete a YY level (delete blocked if used). |
| GET | `/approval-flows` | Per-YY-level flow summary (has_flow, step_count). |
| GET/PUT | `/approval-flows/{yy_level_id}` | Read / replace a flow's steps. |
| GET/POST | `/countermeasure-levels[/{id}]` | Countermeasure level lookup CRUD. |
| PUT/DELETE | `/countermeasure-levels/{id}` | Update / delete a level. |
| POST | `/reports/{id}/photos` · DELETE `/report-photos/{id}` | Report photos. |
| POST | `/why-nodes/{id}/photos` · DELETE `/node-photos/{id}` | Why-node photos. |
| POST | `/tasks/{id}/photos` · DELETE `/task-photos/{id}` | Task photos. |
| GET | `/media/{scope}/{filename}` | Authenticated photo binary. |
| GET | `/reports/{id}/logs` | Activity log for a report. |
| GET | `/reports/{id}/export.pdf` | PDF export. |
| GET | `/machine-kpis` | Machine-owned KPI options (`machine_ids` CSV) for the countermeasure ↔ KPI picker. |
| GET | `/responsible/context` · `/responsible/users` | Person picker data. |

- Report **PUT** accepts `machine_ids` (the analysis-target machines) and a full
  `tasks` array (each task with its own `machine_ids` + `kpi_ids`) and performs a
  sync (create / update / delete) in one call. Submitting sets `status`
  `pending_approval` (or `approved` when the flow has no steps) and
  `submitted_at`; `yy_level_id` / `machine_ids` are locked once
  submitted, while all other report fields (and the tasks array) can still be
  updated while `pending_approval`.
  Report detail returns `machine_ids`, `machine_labels`, `machine_options`,
  `trigger_note`, `approval_pipeline`, `approval_current_step`, `approvals`, and
  `can_current_user_approve/reject`. Each task returns `machine_ids`, `kpi_ids`
  and a `kpis` list (id / name / unit / machine).
- **Analysis target**: a report targets **one or more master-data machines**
  (`machine_ids`) chosen from the HPT that the report's machine type maps to
  (`machine_options`). A task's related machines must be a subset of the report's;
  a task's associated KPIs must be machine-owned KPIs of the task's machines
  (validated server-side). When a report is **started from an alarm**, the
  machines are pre-selected from the alarm's owner (a machine-level alarm → that
  machine; an HPT-level alarm → all machines under the HPT) and the alarm details
  are recorded in `trigger_note`; both remain editable. Countermeasures surface
  in the KPI-vs-Countermeasure analysis **only** through the explicit task ↔ KPI
  association (see close-loop-prd.md §5) — there is no alarm- or HPT-driven
  spread.
- Why-node depth is capped at 6.

## 6. User Flow

1. From the left tree, drill Machine Type → Machine → Component → Equipment →
   Failure Mode, editing nodes inline as needed.
2. Select a failure mode to see its report list; click **New report** to create
   one (opens the detail editor).
3. In the detail editor: choose the **YY level** and target **machines**
   (multi-select), optionally add a **trigger** note, fill incident metadata,
   build the 5-Why tree, write the summary, and add countermeasure tasks (each
   with its own related machines and associated KPIs).
4. **Save** to keep as draft, or **Submit for approval** to enter the flow
   (status → `pending_approval`, or `approved` if no steps).
5. Eligible approvers (matching job title + org scope covering the HPT) see
   **Approve** / **Reject** on the report; approving advances the pipeline until
   the final step marks the report `approved`. Rejecting returns it to
   `revision_required` for the author to revise and resubmit.
6. YY levels and their approval flows are configured via **Approval settings** in
   the workspace header.

## 7. Relationship to Close Loop

An alarm event in [close-loop-prd.md](close-loop-prd.md) can be resolved by
**linking a standalone Why-Why report** (via `POST /close-loop/alarms/{id}/
why-why-report` — create a new report under a chosen failure mode, or link an
existing one). The link is stored on `alarm_events.whywhy_report_id`.

Completion is gated on this module: whenever a linked report reaches **completed**
(`approved` **and** every countermeasure task verified), the report's approve and
task-save endpoints call `close_alarms_for_report`, which closes every alarm
linked to that report (`resolution_type = whywhy_report`). Until then the alarm
cannot be manually closed. Reports remain anchored to the Why-Why master-data
tree; a single report may satisfy more than one alarm. The alarm link is kept
purely for this completion/auto-close flow (and to seed the report's
`trigger_note`); it no longer drives which KPIs a countermeasure appears on \u2014
that comes solely from the explicit task \u2194 KPI association.

## 8. Known Limitations

- Free-text reporter / responsible / verifier (no user linkage).
- Date fields are stored as strings.
- No attachments, general audit trail, or export (approval history is available).

## 9. Out of Scope (Planned)

See §2. Approval flow, photos, audit logs, PDF export, countermeasure-level
configuration, and user pickers are deferred to later phases.
