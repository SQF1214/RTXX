from __future__ import annotations

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    DATABASE_URL: str
    REDIS_URL: str = "redis://redis:6379/0"

    JWT_PRIVATE_KEY_PATH: str = "/app/secrets/jwt_private.pem"
    JWT_PUBLIC_KEY_PATH: str = "/app/secrets/jwt_public.pem"
    JWT_ALGORITHM: str = "RS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 60

    # 逗号分隔字符串；通过 cors_origins_list 属性读取为 list
    CORS_ORIGINS: str = "http://localhost:18080"

    SEED_ADMIN_EMAIL: str = "admin@example.com"
    SEED_ADMIN_PASSWORD: str = "admin12345"

    # Local filesystem directory for Why-Why photo uploads.
    WHYWHY_UPLOAD_DIR: str = "/app/uploads/whywhy"

    @property
    def cors_origins_list(self) -> list[str]:
        return [item.strip() for item in self.CORS_ORIGINS.split(",") if item.strip()]


settings = Settings()
