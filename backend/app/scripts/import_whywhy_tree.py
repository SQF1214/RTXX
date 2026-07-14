"""Importer for the mixer Why-Why equipment / failure-mode master-data tree.

Reads a nested JSON payload (generated from
``Mixing function location structure.xlsx`` — the "layer tree" sheet, with the
``OEE%`` column skipped) and rebuilds the Why-Why master-data tree using the
existing 5-level model:

    MachineType  = mixer_template      (approval-anchored to the MIXING HPT)
      Machine    = Category            (BD / Minor stop)
        Component  = Equipment         (混炼区域 / 上辅机构 / ...)
          Equipment  = Sub-equipment   (排料门 / 投料门 / ...)
            FailureMode                (夹胶-两侧壁 / ...)

The concrete physical machine is chosen per-report in the form (``md_machine_id``),
so the tree only carries a single generic ``mixer_template`` root.

With ``--reset`` every existing Why-Why report (and its countermeasure tasks,
why-nodes, photos, logs, approvals) and the entire tree are deleted first; alarm
links to those reports are nulled by the ``ON DELETE SET NULL`` FK. The global
countermeasure-level and approval-flow lookups are preserved.

Usage (inside the backend container):
    python -m app.scripts.import_whywhy_tree --reset
    python -m app.scripts.import_whywhy_tree --reset /tmp/tree.json
"""
from __future__ import annotations

import argparse
import json
import os

from sqlalchemy import func, select, text

from app.db.session import SessionLocal
from app.models.master_data import HighPerformanceTeam
from app.models.whywhy import (
    WhyWhyComponent,
    WhyWhyEquipment,
    WhyWhyFailureMode,
    WhyWhyMachine,
    WhyWhyMachineType,
)

DEFAULT_JSON = os.path.join(os.path.dirname(__file__), "data", "whywhy_mixer_tree.json")


def _clear(db) -> None:
    """Remove all reports and the whole tree (children cascade via FK)."""
    # Reports first: cascades to why_nodes / tasks / approvals / photos / logs and
    # nulls alarm_events.whywhy_report_id (ON DELETE SET NULL).
    db.execute(text("DELETE FROM whywhy_reports"))
    # Tree root: cascades to machines -> components -> equipments -> failure_modes.
    db.execute(text("DELETE FROM whywhy_machine_types"))
    db.flush()


def main() -> None:
    ap = argparse.ArgumentParser(description="Import the mixer Why-Why tree from JSON.")
    ap.add_argument("json_path", nargs="?", default=DEFAULT_JSON)
    ap.add_argument("--reset", action="store_true", help="Clear existing reports + tree first.")
    args = ap.parse_args()

    payload = json.load(open(args.json_path, encoding="utf-8"))
    mt_spec = payload["machine_type"]

    with SessionLocal() as db:
        hpt = db.scalar(
            select(HighPerformanceTeam).where(
                func.upper(HighPerformanceTeam.name) == mt_spec["hpt_name"].upper()
            )
        )
        if hpt is None:
            raise SystemExit(f"HPT {mt_spec['hpt_name']!r} not found")

        if args.reset:
            _clear(db)

        mt = WhyWhyMachineType(
            code=mt_spec.get("code"),
            name=mt_spec["name"],
            hpt_id=hpt.id,
            sort_order=0,
            is_active=True,
        )
        db.add(mt)
        db.flush()

        n_machines = n_components = n_equipments = n_failure_modes = 0
        for mi, m in enumerate(payload["machines"]):
            machine = WhyWhyMachine(
                machine_type_id=mt.id, code=m["code"], name=m.get("name"), sort_order=mi
            )
            db.add(machine)
            db.flush()
            n_machines += 1
            for ci, c in enumerate(m["components"]):
                comp = WhyWhyComponent(
                    machine_id=machine.id, code=c.get("code"), name=c["name"], sort_order=ci
                )
                db.add(comp)
                db.flush()
                n_components += 1
                for ei, e in enumerate(c["equipments"]):
                    equip = WhyWhyEquipment(
                        component_id=comp.id, code=e["code"], name=e.get("name"), sort_order=ei
                    )
                    db.add(equip)
                    db.flush()
                    n_equipments += 1
                    for fi, fm in enumerate(e["failure_modes"]):
                        db.add(
                            WhyWhyFailureMode(
                                equipment_id=equip.id, failure_mode=fm, sort_order=fi
                            )
                        )
                        n_failure_modes += 1

        db.commit()
        print(
            f"imported machine_type={mt.name!r} (hpt={hpt.name}) "
            f"machines={n_machines} components={n_components} "
            f"equipments={n_equipments} failure_modes={n_failure_modes}"
        )


if __name__ == "__main__":
    main()
