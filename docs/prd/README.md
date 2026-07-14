# Product Requirements (PRD) Index

This folder holds one PRD per feature module. Each PRD describes the **current
implemented state** of that feature only. Forward-looking plans live in
[../dms-digital-twin-roadmap.md](../dms-digital-twin-roadmap.md), not here.

## Maintenance Rule

Per project Rule 8: whenever a feature's behavior, fields, validation, API
contracts, user flows, or known limitations change, update that feature's PRD in
the **same change set**. PRDs must stay descriptive of the actual product
behavior, not intended future behavior.

## Feature PRDs

| Feature | PRD | Frontend | Backend |
| --- | --- | --- | --- |
| Master Data | [master-data-prd.md](master-data-prd.md) | `features/master-data/` | `api/v1/master_data.py` |
| Dashboard | [dashboard-prd.md](dashboard-prd.md) | `features/dashboard/` | `api/v1/dashboard.py` |
| Simulator | [simulator-prd.md](simulator-prd.md) | `features/simulator/` | `api/v1/simulator.py` |
| Manual Forms | [manual-forms-prd.md](manual-forms-prd.md) | `features/manual-forms/` | `api/v1/manual_form.py` |
| KPI Record | [kpi-record-prd.md](kpi-record-prd.md) | `features/kpi-record/` | `api/v1/kpi.py` |
| Plant Machine Status Overview | [plant-twin-prd.md](plant-twin-prd.md) | `features/plant-twin/` | `api/v1/plant_twin.py` |
| Close Loop | [close-loop-prd.md](close-loop-prd.md) | `features/close-loop/` | `api/v1/close_loop.py` |
| Why-Why Report | [why-why-report-prd.md](why-why-report-prd.md) | `features/close-loop/` | `api/v1/whywhy.py` |
| Auth | [auth-prd.md](auth-prd.md) | `features/auth/` | `api/v1/auth.py`, `api/v1/users.py` |
| User & Roles | [user-roles-prd.md](user-roles-prd.md) | `features/user-roles/` | `api/v1/users.py`, `api/v1/roles.py`, `api/v1/job_titles.py` |

## Notes

- The former **KPI Master Data** module (`kpi_metrics` + materialized instances)
  has been **removed**. All KPI / data-point master data is now created and
  maintained directly in **Data Connection** (Simulator module). See
  [kpi-master-data-prd.md](kpi-master-data-prd.md) for the removal record.
- Some features share backend models. For example, alarm thresholds are defined
  in the Simulator module but the alarm **events** they raise are consumed by
  Close Loop. Each PRD links to the other where responsibilities overlap.
- The closed-loop domain (Alarm rules engine, Work Order, RCA, Countermeasure,
  KPI analysis, long-term feedback loop) is mostly **planned** and tracked in the
  roadmap; the Close Loop PRD only documents what is implemented today.
