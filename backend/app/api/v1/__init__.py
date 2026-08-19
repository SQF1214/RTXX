from fastapi import APIRouter

from app.api.v1 import (
    auth,
    close_loop,
    dashboard,
    equipment_sensors,
    job_titles,
    machine_structure,
    master_data,
    plant_twin,
    roles,
    simulator,
    system_settings,
    team_shift_arrangement,
    users,
    whywhy,
)

api_router = APIRouter()
api_router.include_router(auth.router, prefix="/auth", tags=["auth"])
api_router.include_router(users.router, prefix="/users", tags=["users"])
api_router.include_router(roles.router, prefix="/roles", tags=["roles"])
api_router.include_router(job_titles.router, prefix="/job-titles", tags=["job-titles"])
api_router.include_router(master_data.router, prefix="/master-data", tags=["master-data"])
api_router.include_router(equipment_sensors.router, tags=["equipment-sensors"])
api_router.include_router(
    machine_structure.router,
    prefix="/machine-structures",
    tags=["machine-structures"],
)
api_router.include_router(plant_twin.router, prefix="/plant-twin", tags=["plant-twin"])
api_router.include_router(simulator.router, prefix="/simulator", tags=["simulator"])
api_router.include_router(
    system_settings.router, prefix="/system-settings", tags=["system-settings"]
)
api_router.include_router(
    team_shift_arrangement.router,
    prefix="/team-shift-arrangement",
    tags=["team-shift-arrangement"],
)
api_router.include_router(close_loop.router, prefix="/close-loop", tags=["close-loop"])
api_router.include_router(whywhy.router, prefix="/whywhy", tags=["whywhy"])
api_router.include_router(dashboard.router, prefix="/dashboard", tags=["dashboard"])
