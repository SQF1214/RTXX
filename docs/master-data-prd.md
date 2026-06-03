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
- Shows Machine IDs under the selected HPT as clickable horizontal bands.
- Provides a back action to MU View.

### 8.4 Machine View

- Opens after selecting a Machine ID from HPT View.
- Provides a back action to HPT View.
- Current implementation renders an intentionally blank dashboard canvas area for the selected machine.

### 8.5 Dashboard Current Limitations

- Dashboard does not yet show production KPIs.
- Dashboard does not yet use charts or ECharts.
- Dashboard does not yet provide real-time updates.
- Dashboard does not expose create/edit/delete actions.
- Dashboard displays only the hierarchy currently returned by Master Data.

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
