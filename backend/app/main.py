from __future__ import annotations

import logging
from contextlib import asynccontextmanager
from typing import AsyncGenerator

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.v1 import api_router
from app.core.config import settings
from app.services.simulator import task_manager
from app.services.equipment_sensor import equipment_sensor_task_manager

logging.basicConfig(
    level=logging.INFO,
    format='{"level":"%(levelname)s","name":"%(name)s","msg":"%(message)s"}',
)


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None, None]:
    await task_manager.resume_all()
    await equipment_sensor_task_manager.resume_all()
    yield
    await equipment_sensor_task_manager.stop_all()
    await task_manager.stop_all()


app = FastAPI(title="Factory Info Management API", version="0.1.0", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins_list,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(api_router, prefix="/api/v1")


@app.get("/api/health")
def health() -> dict[str, str]:
    return {"status": "ok"}
