# Master Data PRD

## 1. Document Purpose

This PRD describes the current implemented state of the Master Data module: the
four-level production-unit hierarchy and its CRUD/management UI. RTMC Data
Connection reuses this hierarchy to select Machine scopes.

When Master Data requirements change, this document must be updated in the same
change set so it continues to describe the actual product behavior.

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
- Maintain HPT-level Machine Structure Templates with the hierarchy
  **Machine → Function Location → Equipment**.
- Assign a Template to a Machine as an independent snapshot and customize that
  Machine's Function Locations and Equipment without changing the Template or
  other assigned Machines.
- Show the assigned Function Location and Equipment levels below each Machine in
  the Master Data tree.
- Maintain sensors against a selected assigned Equipment.

### Out of Scope in Current Implementation

- BRD-level business strategy, business case, or stakeholder analysis.
- Bulk import/export.
- Version history or audit-log UI.
- Role-based authorization beyond authenticated access.
- Cross-plant permission scoping.
- Search across MU, HPT, or Machine records.

## 3. Users and Access

Current implementation assumes an authenticated user can access Master Data.

- API endpoints require `get_current_user`.
- Create and update operations store creator/updater user IDs where supported by
  the data model.
- Delete and list operations validate authentication but do not currently enforce
  business-scope authorization.

## 4. Information Architecture

Master Data is organized as a strict parent-child hierarchy:

| Level | Entity | Parent | Key Fields | Uniqueness |
| --- | --- | --- | --- | --- |
| 1 | Plant | None | `code`, `name`, `is_active` | `code` is globally unique |
| 2 | Manufacturing Unit | Plant | `code`, `name`, `is_active` | `code` is unique within a Plant |
| 3 | HPT | Manufacturing Unit | `code`, `name`, `is_active` | `code` is unique within an MU |
| 4 | Machine ID | HPT | `machine_id`, `name`, `serial_number`, `machine_type`, `is_active` | `machine_id` is unique within an HPT |

Deleting a parent removes its child records through cascade behavior.

Machine Structure Templates are separate from the organization hierarchy. A
Template belongs to one HPT. A Machine can only be assigned a Template from its
own HPT. Assignment copies the complete Template into an independent Machine
snapshot; later Template edits are not propagated.

Assigned structures extend the navigable tree to six levels:
**Plant → MU → HPT → Machine → Function Location → Equipment**. Sensors belong
to the assigned Equipment snapshot and are removed when that Equipment or its
parent structure is deleted.

## 5. Functional Requirements

### 5.1 Master Data List and Summary

The Master Data page loads a paginated hierarchy from the backend.

- Default request uses `limit=100`.
- Backend supports `limit` from 1 to 100 and `offset >= 0`.
- Response includes:
  - `items`: Plant records with nested MU, HPT, Machine, assigned Function
    Location, and Equipment records.
  - `total`: total matching Plant count.
  - `summary`: global counts for Plants, MUs, HPTs, and Machines.
- Records are ordered by name or machine ID according to model relationships.

### 5.2 Search

Master Data search filters the complete loaded hierarchy.

- Search input is available in the left tree panel.
- Matching is case-insensitive across Plant, MU, HPT, Machine, Function Location,
  and Equipment names/identifiers.
- A matched node becomes a result root and retains all of its descendants.
- Ancestors above the matched level and unrelated sibling branches are hidden.
- If a parent matches, matching descendants are not repeated as separate roots.

### 5.3 Create Records

Users can create records at the valid hierarchy level:

| Selected Context | Available Create Action |
| --- | --- |
| No selection / left panel | Add Plant |
| Plant | Add MU |
| MU | Add HPT |
| HPT | Add Machine ID |
| Machine ID | Assign or customize structure |
| Function Location | No child create action |
| Equipment | Add Sensor |

Create forms:

- Plant, MU, and HPT require `code` and `name`.
- Machine ID requires `machine_id`; `name`, `serial_number`, and `machine_type` are optional.
- `machine_type` selects the **3D model variant** used in the Plant Digital Twin
  (one of `mixing`, `extruder`, `calendar`, `assembly`, `curing`); empty means a
  plain block is rendered.
- Codes and machine IDs are trimmed and normalized to uppercase before submission.
- Successful creation selects the newly created record and refreshes Master Data queries.
- Selecting an HPT exposes Template creation and editing as a left-aligned,
  collapsible tree consistent with the main Master Data tree. Users expand one
  level at a time from Template to Function Location to Equipment.
- Function Locations and Equipment use one name field only; neither level has a
  separate code field.

### 5.4 Edit Records

The right edit panel is hidden by default so the hierarchy workspace uses the
available width. Selecting Edit for a Plant, MU, HPT, or Machine opens the panel;
closing it returns the page to the full-width workspace.

- Plant, MU, and HPT support editing `code` and `name`.
- Machine ID supports editing `machine_id`, `name`, `serial_number`, and `machine_type`.
- The details panel displays last updated time.
- Machine edit details display parent HPT, MU, and Plant as read-only fields.
- No separate Machine Profile card is shown in the main workspace.
- Machine details allow assigning/reassigning an HPT Template and then adding,
  renaming, or deleting Function Locations and Equipment in that Machine's snapshot.
- Reassigning replaces all existing Machine-specific structure customizations
  and Equipment sensors after confirmation.
- Save refreshes Master Data queries after success.

### 5.5 Sensor Maintenance

- Selecting an Equipment node opens its Sensor Maintenance panel.
- Users can create, edit, activate/deactivate, and delete sensors.
- Sensor Type is selected from the active Sensor Types maintained in System
  Settings; it is not entered as free text.
- Sensor simulation configuration includes value range, random-walk or
  pure-random generation, decimal places, sampling interval, and live
  simulation start/stop.
- There is no manual Generate One Data Point action.
- Created Sensors are displayed as a list; there is no RTMC/RTEM system field.
- The waveform action button on each Sensor row opens its ECharts time-series
  dialog; the Sensor name itself is not a navigation control. The chart supports
  automatic refresh during live simulation, manual refresh, zoom controls, and
  simulation-range reference lines. The default window is the current previous
  five minutes; a filter above the chart selects 1, 5, 15, 30, 60, or 120
  minutes.
- Enabled single-Sensor alarm thresholds are overlaid on the Sensor chart:
  yellow lower/upper limits use yellow dashed lines and red lower/upper limits
  use red dashed lines. Difference-rule limits are not drawn on a raw Sensor
  chart because they apply to `|A-B|`, not either individual Sensor value.
- The Y-axis lower bound is five units below the lowest yellow threshold, actual
  value, or lower alarm threshold; the upper bound is five units above the
  highest actual value or threshold so alarm lines are never clipped.
- The Equipment workspace has a separate Alarm Configure tab.
- Every Alarm Rule selects an active Alert Type maintained in System Settings.
- Tree-node metadata does not display master-data codes. Each level displays the
  recursive number of Sensors mounted below it; Equipment displays its direct
  Sensor count.
- Alarm rules select one Sensor or two Sensors from the same Equipment. Two
  Sensor rules evaluate absolute difference `|A-B|`.
- Each rule supports yellow/red lower and upper thresholds; trigger modes are
  consecutive points, continuous duration, or N exceedances within M minutes.
- Recovery modes are immediate, consecutive in-range points, or continuous
  in-range duration.
- Triggered Sensor alarms enter the existing Warning & Alert workflow.
- System Settings provides independent CRUD tables for Sensor Types and Alert
  Types. Types assigned to Sensors or Alarm Rules cannot be deleted; they can
  be made inactive to prevent new selection.
- Editing an existing Function Location or Equipment name preserves its database
  identity and attached sensors.

### 5.6 Activate and Deactivate

Each selected record can be toggled between active and inactive.

- Active status is shown with a status badge.
- Inactive records remain visible in the tree and lists with reduced visual emphasis.
- Deactivating a parent does not automatically deactivate child records in current implementation.

### 5.7 Delete Records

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

## 7. UI Requirements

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
- Double-clicking a non-leaf node label toggles its complete subtree. A partially
  expanded subtree expands through Equipment; a fully expanded subtree
  collapses completely. This behavior also applies to search results and lasts
  only for the current page session.
- Plant, MU, and HPT expansion controls show or hide their child records.
- Machine ID expansion controls show or hide compact machine details, including serial and active status.
- Keyboard left/right arrows can resize the tree separator.
- If no record is selected and data exists, the first Plant is selected automatically.
- Empty states are shown when no Plant, child record, or Machine exists.
- Selecting the MIXING HPT shows the seeded **Mixer Engineering Structure**
  Template, sourced from the Why-Why Engineering tree with four Function
  Locations and 32 Equipment records.
- The HPT center workspace does not repeat a flat Machine ID list. Users select
  Machines directly from the left hierarchy tree to edit their details and
  assigned structure.
- No Mixer receives this Template automatically. Users assign it manually from
  each Machine page.

## 8. API Surface

Current Master Data API routes are under `/api/v1/master-data`.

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

Machine Structure routes are under `/api/v1/machine-structures`:

| Method | Path | Purpose |
| --- | --- | --- |
| GET/POST | `/hpts/{hpt_id}/templates` | List or create HPT Templates |
| PUT/DELETE | `/templates/{template_id}` | Replace or delete a Template |
| GET/PUT/DELETE | `/machines/{machine_id}` | Read, replace, or remove a Machine snapshot |
| POST | `/machines/{machine_id}/assign` | Copy an HPT Template to a Machine |

## 9. Data Model

Current persistent entities:

- `plants`
- `manufacturing_units`
- `high_performance_teams`
- `machines`
- `machine_structure_templates`
- `machine_structure_template_function_locations`
- `machine_structure_template_equipments`
- `machine_structure_assignments`
- `machine_function_locations`
- `machine_equipments`

Shared metadata on each entity:

- `is_active`
- `created_by_id`
- `updated_by_id`
- `created_at`
- `updated_at`

## 10. Current Limitations

- Search is Plant-only; MU/HPT/Machine are not directly searchable.
- No bulk import/export.
- No audit-log or version-history UI (only `updated_at` timestamps).
- Deactivating a parent does not cascade to children.
- No role-based or cross-plant permission scoping.
- Template assignment is snapshot-based; there is no automatic propagation,
  version history, comparison, or merge from a later Template revision.
