"""One-off importer for the "OEE2 Database" manual data set.

Reads a JSON payload (produced from the source spreadsheet) and, idempotently:
- ensures a Data Business Area,
- creates one manual-input daily ``KpiDefinition`` per KPI row on its node
  (``mixer`` -> the MIXING HPT, ``mixerNN`` -> machine ``MIXERNN``),
- upserts one ``KpiDataPoint`` per day at 12:00 UTC (matching the built-in form
  entry convention).

Usage (inside the backend container):
    python -m app.scripts.import_oee2 /tmp/oee2.json
"""
from __future__ import annotations

import json
import sys
from datetime import date as date_cls
from datetime import datetime, timezone

from sqlalchemy import func, select

from app.db.session import SessionLocal
from app.models.master_data import HighPerformanceTeam, Machine
from app.models.simulator import DataBusinessArea, KpiDataPoint, KpiDefinition


def _entry_ts(d: date_cls) -> datetime:
    return datetime(d.year, d.month, d.day, 12, tzinfo=timezone.utc)


def _get_area(db, name: str) -> DataBusinessArea:
    area = db.scalar(select(DataBusinessArea).where(func.lower(DataBusinessArea.name) == name.lower()))
    if area is None:
        max_order = db.scalar(select(func.coalesce(func.max(DataBusinessArea.display_order), 0))) or 0
        area = DataBusinessArea(name=name, is_active=True, display_order=int(max_order) + 1)
        db.add(area)
        db.flush()
    return area


def _find_kpi(db, name: str, owner_kind: str, owner_id: int) -> KpiDefinition | None:
    col = {
        "hpt": KpiDefinition.hpt_id,
        "machine": KpiDefinition.machine_id,
    }[owner_kind]
    return db.scalar(
        select(KpiDefinition).where(
            KpiDefinition.name == name,
            KpiDefinition.owner_kind == owner_kind,
            col == owner_id,
        )
    )


def main(path: str) -> None:
    payload = json.load(open(path, encoding="utf-8"))
    now = datetime.now(timezone.utc)

    with SessionLocal() as db:
        hpt = db.scalar(
            select(HighPerformanceTeam).where(func.upper(HighPerformanceTeam.name) == payload["hpt_name"].upper())
        )
        if hpt is None:
            raise SystemExit(f"HPT {payload['hpt_name']!r} not found")
        machines = {
            m.machine_id.upper(): m
            for m in db.scalars(select(Machine)).all()
        }
        area = _get_area(db, payload["area_name"])

        created_kpi = updated_kpi = points_written = 0
        for row in payload["kpis"]:
            if row["owner_kind"] == "hpt":
                owner_kind, owner_id, owner_fields = "hpt", hpt.id, {"hpt_id": hpt.id}
            else:
                m = machines.get((row["machine_id"] or "").upper())
                if m is None:
                    print(f"[skip] machine {row['machine_id']} not found for KPI {row['name']!r}")
                    continue
                owner_kind, owner_id, owner_fields = "machine", m.id, {"machine_id": m.id}

            kpi = _find_kpi(db, row["name"], owner_kind, owner_id)
            if kpi is None:
                kpi = KpiDefinition(
                    name=row["name"],
                    unit=row["unit"],
                    value_type="decimal",
                    source_type="manual",
                    computation_kind="input",
                    manual_frequency="daily",
                    data_business_area_id=area.id,
                    min_value=0.0,
                    max_value=100.0,
                    history_start=now,
                    history_end=now,
                    frequency_seconds=86400,
                    pattern="random_walk",
                    is_simulated=False,
                    is_live=False,
                    owner_kind=owner_kind,
                    **owner_fields,
                )
                db.add(kpi)
                db.flush()
                created_kpi += 1
            else:
                kpi.unit = row["unit"]
                kpi.source_type = "manual"
                kpi.computation_kind = "input"
                kpi.manual_frequency = "daily"
                kpi.data_business_area_id = area.id
                updated_kpi += 1

            existing = {
                p.timestamp.astimezone(timezone.utc).date(): p
                for p in db.scalars(
                    select(KpiDataPoint).where(KpiDataPoint.kpi_definition_id == kpi.id)
                ).all()
            }
            for iso, value in row["points"].items():
                d = date_cls.fromisoformat(iso)
                pt = existing.get(d)
                if pt is not None:
                    pt.value = value
                else:
                    db.add(KpiDataPoint(kpi_definition_id=kpi.id, timestamp=_entry_ts(d), value=value))
                points_written += 1

        db.commit()
        print(
            f"[oee2] area={area.name!r} kpis(created={created_kpi}, updated={updated_kpi}) "
            f"points_written={points_written}"
        )


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("usage: python -m app.scripts.import_oee2 <path-to-json>")
    main(sys.argv[1])
