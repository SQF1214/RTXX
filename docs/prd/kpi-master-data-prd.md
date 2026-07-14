# KPI Master Data PRD

Status: **Removed** (module deleted 2026-07)

## Summary

The KPI Master Data module — a separate place to define a logical KPI ("metric")
with a base input + derivations that materialized per-node `KpiDefinition`
instances — has been **removed**. All KPI / data-point master data is now created
and maintained directly in **Data Connection** (see
[simulator-prd.md](simulator-prd.md)):

- **Input data points** (manual or automatic) are created on any node of the org
  tree in Data Connection.
- **Derived data points** (roll-up / temporal aggregation) are created
  node-centrically in Data Connection with explicitly selected sources
  (`kpi_definition_sources`); see simulator-prd §4.4. They are also editable
  there.
- **Built-in forms** (Manual Forms / Form Center) are backed by Data Connection
  manual input data points **matched by name**, not by a metric. See
  [manual-forms-prd.md](manual-forms-prd.md).

## What was removed

- Frontend: `frontend/src/features/kpi-master-data/` (page, API client) and the
  `/kpi-master-data` route + sidebar entry.
- Backend: `api/v1/kpi_metric.py`, `schemas/kpi_metric.py`, `models/kpi_metric.py`
  (tables `kpi_metrics`, `kpi_metric_members`, `kpi_metric_derivations`), and all
  metric materialization / derivation logic in `services/kpi_metric.py`
  (the service now retains only the node-centric derived-series computation used
  by Data Connection).
- `kpi_definitions.metric_id` and `kpi_definitions.derivation_id` columns.

## Migration

`0045_remove_kpi_metrics`: drops `kpi_definitions.metric_id` / `derivation_id`
(FKs + indexes + columns) and the three `kpi_metric*` tables. Existing input
data points and their entered values are **preserved** (they live on
`kpi_definitions` / `kpi_data_points`); only the metric linkage is removed. The
downgrade recreates the tables and columns (empty).
