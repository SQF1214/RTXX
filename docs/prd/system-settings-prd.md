# Alarm & Sensor Settings PRD

## Navigation

- System Settings is a first-level expandable sidebar group.
- **Alarm & Sensor Settings** is a child link at
  `/settings/alarm-sensor`.
- The page has three tabs: Sensor Types, Alert Types, and Checklist Templates.

## Type Maintenance

- Sensor Types and Alert Types are independent active/inactive lookup tables.
- Both support create, rename, activate/deactivate, and delete.
- Sensor Maintenance requires an active Sensor Type.
- Alarm Configure requires an active Alert Type.
- A type assigned to a Sensor, Alarm Rule, or Checklist Template cannot be
  deleted.

## Checklist Templates

- A Checklist Template contains a name, optional description, active status,
  and one or more ordered checklist items.
- An item can be marked Required.
- A template must use at least one applicability key:
  - Alert Type only: applies to that Alert Type across all Sensor Types.
  - Sensor Type only: applies to that Sensor Type across all Alert Types.
  - Sensor Type plus Alert Type: applies to the exact combination.
- Only one template may exist for a given applicability-key combination.

## Alarm Detail Resolution

- Equipment Sensor alarms resolve their checklist using the Alarm Rule's Alert
  Type and primary Sensor's Sensor Type.
- An active exact-combination template takes precedence.
- When no exact template exists, applicable Sensor-only and Alert-only
  templates are combined.
- Alarm Details displays the resolved template names and checklist items.
- Checklist responses remain persisted on the Alarm Event.
- Required checklist items must be saved as complete before the alarm can be
  closed.
- KPI alarms without Sensor/Alert Type context do not receive these templates.

## API

- `GET/POST/PATCH/DELETE /api/v1/system-settings/sensor-types`
- `GET/POST/PATCH/DELETE /api/v1/system-settings/alert-types`
- `GET/POST /api/v1/system-settings/checklist-templates`
- `PUT/DELETE /api/v1/system-settings/checklist-templates/{template_id}`
