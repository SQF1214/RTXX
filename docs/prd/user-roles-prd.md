# User & Roles PRD

Status: **storage/maintenance + org-scope config only**. This module lets an
authenticated user maintain three master records — Users, Roles, and Job Titles —
and configure each user's organization access scope (which plants / MUs / HPTs a
user is associated with). Permission enforcement and data filtering based on
roles or scopes are **not implemented yet** and are tracked as future work.

## Scope

| In scope | Out of scope (planned / not implemented) |
| --- | --- |
| CRUD for users | Login/registration (handled by Auth module) |
| CRUD for roles + a permission config matrix (stored as JSON) | Enforcing role permissions anywhere in the app |
| CRUD for job titles | Approval-flow usage of job titles |
| Assigning a role and a job title to a user | — |
| Configuring per-user organization scope (Plant / MU / HPT), incl. cross-plant | Enforcing org scope for data visibility or operation permission |

## Organization Scope

A user can be associated with one or more parts of the Master Data hierarchy
(`Plant → ManufacturingUnit → HighPerformanceTeam`). HPT corresponds to a machine
type. Grants are stored at three granularities:

- **Plant** grant — access to the whole plant (all its MUs and HPTs).
- **MU** grant — access to a whole manufacturing unit (all its HPTs).
- **HPT** grant — access to a single HPT (machine type).

A coarser grant supersedes finer ones (selecting a Plant disables/clears its MU
and HPT checkboxes; selecting an MU disables/clears its HPT checkboxes). Multiple
plants may be granted to support cross-plant users.

## Frontend

- Location: `features/user-roles/` (`UserRolesPage.tsx`, `api.ts`).
- Route: `/user-roles`; sidebar entry "User & Roles".
- Single page with three tabs:
  - **Users** — table (Name, Email, Role, Job Title, Org Scope, Status,
    actions). The Org Scope column shows the number of stored grants. Add/Edit
    modal with name, email, password (blank keeps existing on edit), role select,
    job-title select, active toggle, and an **Organization Scope** tree.
    - The scope tree renders the Master Data hierarchy with expand/collapse and
      tri-level checkboxes (Plant / MU / HPT). On edit, the user's existing
      scopes are loaded and pre-checked. On save, the selection is converted into
      grant rows and replaces the user's scopes (`PUT`).
  - **Roles** — table (Role, Permission Summary, actions). Add/Edit modal with a
    name and a Module × Action checkbox matrix (read/create/update/delete) over
    the app modules. The matrix is serialized into `permissions` JSON.
  - **Job Titles** — table (Job Title, actions). Add/Edit modal with a single
    title field.

## Backend

- Models (`models/org.py`, `models/user.py`):
  - `Role`: `id`, `name` (unique), `permissions` (JSONB, default `{}`),
    timestamps.
  - `JobTitle`: `id`, `title` (unique), timestamps.
  - `UserOrgScope`: `id`, `user_id` (FK users, CASCADE), `plant_id` (FK plants,
    CASCADE, not null), `mu_id` (FK manufacturing_units, CASCADE, nullable),
    `hpt_id` (FK high_performance_teams, CASCADE, nullable), `created_at`. Unique
    on `(user_id, plant_id, mu_id, hpt_id)`. Granularity: plant only = whole
    plant; +mu = whole MU; +hpt = single HPT.
  - `User` extended with nullable `role_id` (FK roles, `ON DELETE SET NULL`) and
    `job_title_id` (FK job_titles, `ON DELETE SET NULL`). The legacy `role`
    string column is retained for auth/seed.
- API (all require a valid JWT):
  - `GET/POST /api/v1/users`, `PATCH/DELETE /api/v1/users/{id}`,
    `GET /api/v1/users/me`.
  - `GET /api/v1/users/{id}/scopes` — list a user's org-scope grants.
  - `PUT /api/v1/users/{id}/scopes` — replace all of a user's grants.
  - `GET/POST /api/v1/roles`, `PATCH/DELETE /api/v1/roles/{id}`.
  - `GET/POST /api/v1/job-titles`, `PATCH/DELETE /api/v1/job-titles/{id}`.
- Validation & constraints:
  - User email is unique; conflict returns `409`.
  - Password minimum length 5; required on create, optional on update.
  - `role_id` / `job_title_id` must reference existing rows, else `400`.
  - A role or job title that is assigned to any user cannot be deleted (`409`).
  - A user cannot delete their own account (`400`).
  - Scope validation: `plant_id` must exist; `mu_id` must belong to the plant;
    `hpt_id` must belong to the MU; an `hpt_id` requires an `mu_id`. Duplicates
    are de-duplicated.
- The user-management list returns `org_scope_count` (number of stored grants).

## Data

- Migration `0025_add_roles_job_titles`: creates `roles` and `job_titles`,
  adds `users.role_id` and `users.job_title_id` with FKs/indexes.
- Migration `0026_add_user_org_scopes`: creates `user_org_scopes` with FKs to
  users/plants/manufacturing_units/high_performance_teams (CASCADE), a unique
  constraint on the four columns, and supporting indexes.

## Known Limitations

- Permissions stored on a role have no effect on access control yet.
- Org-scope grants are stored and configurable but are **not enforced** for data
  visibility or operation permission yet.
