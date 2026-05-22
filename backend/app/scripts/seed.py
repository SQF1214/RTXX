"""Seed initial admin user if not exists."""
from __future__ import annotations

from sqlalchemy import select

from app.core.config import settings
from app.core.security import hash_password
from app.db.session import SessionLocal
from app.models.user import User


def main() -> None:
    with SessionLocal() as db:
        exists = db.scalar(select(User).where(User.email == settings.SEED_ADMIN_EMAIL))
        if exists:
            print(f"[seed] admin {settings.SEED_ADMIN_EMAIL} already exists")
            return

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


if __name__ == "__main__":
    main()
