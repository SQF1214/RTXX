# Team Shift Arrangement PRD

## Purpose

Team Shift Arrangement is a top-level module at `/team-shift-arrangement` for
maintaining machine-specific Team A/B/C/D rosters and assigning those teams to
Shift 1/2/3 on a monthly calendar.

## Machine Selection

- The machine selector reads the Plant → Manufacturing Unit → HPT → Machine
  hierarchy from Machine Master Data.
- The hierarchy is read-only in this module.
- Selecting an active machine loads only that machine's teams, workers, and
  calendar assignments.

## Teams and Workers

- Every machine has four fixed teams: A, B, C, and D.
- Each team supports any number of workers.
- A worker has a Worker ID and Name and belongs to one machine team.
- Workers are independent from application users and do not require login
  accounts.
- Users can add and remove workers from the roster.

## Monthly Assignment Calendar

- The page defaults to the current month and supports previous/next month,
  direct month selection, and return to the current month.
- Every calendar day contains Shift 1, Shift 2, and Shift 3.
- A working shift is assigned Team A, B, C, or D.
- A shift may instead be marked Holiday, Stop, or PM.
- Day Action applies Holiday, Stop, PM, or Clear to all three shifts for a
  date; individual shifts can then be overridden.
- Assignments save immediately. A machine/date/shift combination has at most
  one assignment.

## Current Team Selection

- Each Machine Function Location detail page displays a Current Team selector
  in the upper-right corner instead of the Function Location count.
- The selector lists all four available Machine Teams and each Team's member
  count.
- Exactly one Team can be selected as current for a Machine.
- Selecting a Team opens an in-app confirmation dialog containing that Team's
  member roster. The operator checks the members who are currently present and
  confirms the dialog before the Team and selected members are saved together.
- Current Team selection is persisted independently from the monthly Shift
  Plan.

## Migrated Demo Data

- The Team Member demo roster was migrated from the D-DMS instance on port
  18080 for CALENDER01/02, EXT01/02/03/05, and MIXER01–06.
- Each migrated machine has six workers in each Team A/B/C/D.
- The complete August 2026 plan was migrated for those 12 machines: 31 days ×
  3 shifts × 12 machines = 1,116 assignments.

## Authorization

- All APIs require authentication.
- Admin users have full access.
- Non-admin access follows existing Plant/MU/HPT `UserOrgScope` grants.

## API

- `GET /api/v1/team-shift-arrangement/machines/{machine_id}?year&month`
- `POST /api/v1/team-shift-arrangement/machines/{machine_id}/workers`
- `PATCH /api/v1/team-shift-arrangement/machines/{machine_id}/workers/{worker_id}`
- `DELETE /api/v1/team-shift-arrangement/machines/{machine_id}/workers/{worker_id}`
- `PUT /api/v1/team-shift-arrangement/machines/{machine_id}/assignments`
- `GET/PUT /api/v1/team-shift-arrangement/machines/{machine_id}/current-team`
