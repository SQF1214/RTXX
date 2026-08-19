# Product Requirements (PRD) Index

PRDs describe the current implemented behavior.

## Current Product Direction

The application is being rebuilt as a Real-Time Machine Control System. The
retired PCVC/SPC analysis, imported process-control data, and Run-quality alarm
model have been removed while reusable equipment, access-control, plant-view,
KPI alarm, and close-loop capabilities remain.

## Feature PRDs

| Feature | PRD | Main implementation |
| --- | --- | --- |
| Simulation Backend | [simulator-prd.md](simulator-prd.md) | `backend/app/api/v1/simulator.py` |
| Machine Master Data | [master-data-prd.md](master-data-prd.md) | `features/master-data/`, `api/v1/master_data.py` |
| Plant Machine Status Overview | [plant-twin-prd.md](plant-twin-prd.md) | `features/plant-twin/`, `api/v1/plant_twin.py` |
| Close Loop | [close-loop-prd.md](close-loop-prd.md) | `features/close-loop/`, `api/v1/close_loop.py` |
| Why-Why Report | [why-why-report-prd.md](why-why-report-prd.md) | `features/close-loop/`, `api/v1/whywhy.py` |
| Auth | [auth-prd.md](auth-prd.md) | `features/auth/`, `api/v1/auth.py` |
| User & Roles | [user-roles-prd.md](user-roles-prd.md) | `features/user-roles/`, roles and job-title APIs |
| Alarm & Sensor Settings | [system-settings-prd.md](system-settings-prd.md) | `features/system-settings/`, `api/v1/system_settings.py` |
| Team Shift Arrangement | [team-shift-arrangement-prd.md](team-shift-arrangement-prd.md) | `features/team-shift-arrangement/`, `api/v1/team_shift_arrangement.py` |

## Maintenance

- Update every affected PRD in the same change as a behavior or API change.
- Do not document planned functionality as implemented.
- The existing simulator backend retains legacy internal KPI naming until the
  RTMC telemetry model is defined.
