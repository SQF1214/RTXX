"""Seed initial admin user if not exists."""
from __future__ import annotations

from sqlalchemy import select
from sqlalchemy.orm import selectinload

from app.core.config import settings
from app.core.security import hash_password
from app.db.session import SessionLocal
from app.models.machine_structure import (
    MachineStructureTemplate,
    MachineStructureTemplateEquipment,
    MachineStructureTemplateFunctionLocation,
)
from app.models.master_data import HighPerformanceTeam
from app.models.user import User
from app.models.whywhy import WhyWhyComponent, WhyWhyMachine, WhyWhyMachineType


def ensure_mixing_structure_template(db, user_id: int) -> None:
    hpt = db.scalar(
        select(HighPerformanceTeam).where(HighPerformanceTeam.code.ilike("MIXING"))
    )
    if hpt is None:
        print("[seed] MIXING HPT not found; skipped Mixer structure template")
        return
    name = "Mixer Engineering Structure"
    if db.scalar(
        select(MachineStructureTemplate).where(
            MachineStructureTemplate.hpt_id == hpt.id,
            MachineStructureTemplate.name == name,
        )
    ):
        print(f"[seed] machine structure template {name} already exists")
        return
    source = db.scalar(
        select(WhyWhyMachine)
        .join(WhyWhyMachineType)
        .where(
            WhyWhyMachineType.hpt_id == hpt.id,
            WhyWhyMachine.code.ilike("Engineering"),
        )
        .options(
            selectinload(WhyWhyMachine.components).selectinload(
                WhyWhyComponent.equipments
            )
        )
    )
    if source is None:
        print("[seed] Why-Why Engineering Mixer structure not found; skipped template")
        return
    template = MachineStructureTemplate(
        hpt_id=hpt.id,
        name=name,
        description="Snapshot source for Mixer → Function Location → Equipment structures.",
        created_by_id=user_id,
        updated_by_id=user_id,
        function_locations=[
            MachineStructureTemplateFunctionLocation(
                name=component.name,
                display_order=component.sort_order,
                equipments=[
                    MachineStructureTemplateEquipment(
                        name=equipment.name or equipment.code,
                        display_order=equipment.sort_order,
                    )
                    for equipment in component.equipments
                ],
            )
            for component in source.components
        ],
    )
    db.add(template)
    db.commit()
    print(
        f"[seed] created {name} with {len(template.function_locations)} "
        "Function Locations"
    )


def main() -> None:
    with SessionLocal() as db:
        admin = db.scalar(select(User).where(User.email == settings.SEED_ADMIN_EMAIL))
        if admin:
            print(f"[seed] admin {settings.SEED_ADMIN_EMAIL} already exists")
        else:
            admin = User(
                email=settings.SEED_ADMIN_EMAIL,
                hashed_password=hash_password(settings.SEED_ADMIN_PASSWORD),
                full_name="Administrator",
                role="admin",
                is_active=True,
            )
            db.add(admin)
            db.commit()
            db.refresh(admin)
            print(f"[seed] created admin {settings.SEED_ADMIN_EMAIL}")
        ensure_mixing_structure_template(db, admin.id)


if __name__ == "__main__":
    main()

