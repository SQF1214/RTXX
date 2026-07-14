"""Seed initial admin user if not exists."""
from __future__ import annotations

from sqlalchemy import func, select

from app.core.config import settings
from app.core.security import hash_password
from app.db.session import SessionLocal
from app.models.manual_form import FormCategory
from app.models.user import User


def seed_form_categories(db) -> None:
    """Ensure extra Form Center categories exist (idempotent)."""
    extras = [("Engineering", "#0891b2")]
    for name, color in extras:
        if db.scalar(select(FormCategory).where(func.lower(FormCategory.name) == name.lower())):
            continue
        max_order = db.scalar(select(func.coalesce(func.max(FormCategory.display_order), 0))) or 0
        db.add(FormCategory(name=name, color=color, display_order=int(max_order) + 1))
    db.commit()


def main() -> None:
    with SessionLocal() as db:
        exists = db.scalar(select(User).where(User.email == settings.SEED_ADMIN_EMAIL))
        if exists:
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
            print(f"[seed] created admin {settings.SEED_ADMIN_EMAIL}")

        seed_form_categories(db)


if __name__ == "__main__":
    main()

