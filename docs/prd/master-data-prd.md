# Master Data PRD

## 1. Document Purpose

This PRD describes the current implemented state of the Master Data module: the
four-level production-unit hierarchy and its CRUD/management UI. Dashboard,
Simulator, and KPI Record have their own PRDs in this folder.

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
- Provide an in-context "Data" section so any hierarchy level can own Simulator
  KPI definitions (see [simulator-prd.md](simulator-prd.md)).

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
- Machine ID requires `machine_id`; `name`, `serial_number`, and `machine_type` are optional.
- `machine_type` selects the **3D model variant** used in the Plant Digital Twin
  (one of `mixing`, `extruder`, `calendar`, `assembly`, `curing`); empty means a
  plain block is rendered.
- Codes and machine IDs are trimmed and normalized to uppercase before submission.
- Successful creation selects the newly created record and refreshes Master Data queries.

### 5.4 Edit Records

The right details panel supports editing the selected record.

- Plant, MU, and HPT support editing `code` and `name`.
- Machine ID supports editing `machine_id`, `name`, `serial_number`, and `machine_type`.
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

Each selected hierarchy level can own Simulator KPI data definitions. Full
behavior is documented in [simulator-prd.md](simulator-prd.md); the Master Data
responsibilities are:

- The center panel shows a Data section below the selected record's child list or profile.
- The Data section lists Simulator KPI definitions scoped directly to the selected Plant, MU, HPT, or Machine ID.
- Users can click Add Data from that section to open the Simulator KPI definition form.
- The form uses the current selected hierarchy item as the owner, so no machine selector is shown in Master Data.
- Created data definitions appear immediately in the selected hierarchy level's Data list and in the Simulator module's KPI menu.
- Existing machine-scoped Simulator KPI definitions remain supported and are still available for machine dashboard widgets.
- Plant, MU, and HPT scoped Simulator KPI definitions are not selectable in machine dashboard widgets.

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
- Plant, MU, and HPT expansion controls show or hide their child records.
- Machine ID expansion controls show or hide compact machine details, including serial and active status.
- Keyboard left/right arrows can resize the tree separator.
- If no record is selected and data exists, the first Plant is selected automatically.
- Empty states are shown when no Plant, child record, or Machine exists.
- The center panel's Data section appears for Plant, MU, HPT, and Machine selections, below the child list or machine profile.
- Add Data in Master Data reuses Simulator KPI fields: KPI name, unit, simulation pattern, min/max value, history range, and frequency.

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

## 9. Data Model

Current persistent entities:

- `plants`
- `manufacturing_units`
- `high_performance_teams`
- `machines`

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
