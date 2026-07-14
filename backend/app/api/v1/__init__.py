from fastapi import APIRouter

from app.api.v1 import auth, close_loop, dashboard, job_titles, kpi, manual_form, master_data, plant_twin, roles, simulator, users, whywhy

api_router = APIRouter()
api_router.include_router(auth.router, prefix="/auth", tags=["auth"])
api_router.include_router(users.router, prefix="/users", tags=["users"])
api_router.include_router(roles.router, prefix="/roles", tags=["roles"])
api_router.include_router(job_titles.router, prefix="/job-titles", tags=["job-titles"])
api_router.include_router(master_data.router, prefix="/master-data", tags=["master-data"])
api_router.include_router(plant_twin.router, prefix="/plant-twin", tags=["plant-twin"])
api_router.include_router(simulator.router, prefix="/simulator", tags=["simulator"])
api_router.include_router(manual_form.router, prefix="/manual-forms", tags=["manual-forms"])
api_router.include_router(close_loop.router, prefix="/close-loop", tags=["close-loop"])
api_router.include_router(whywhy.router, prefix="/whywhy", tags=["whywhy"])
api_router.include_router(dashboard.router, prefix="/dashboard", tags=["dashboard"])
api_router.include_router(kpi.plant_router, prefix="/kpi/plant", tags=["kpi-plant"])
api_router.include_router(kpi.mu_router, prefix="/kpi/mu", tags=["kpi-mu"])
api_router.include_router(kpi.hpt_router, prefix="/kpi/hpt", tags=["kpi-hpt"])
api_router.include_router(kpi.mu_hpt_router, prefix="/kpi/mu-hpt", tags=["kpi-mu-hpt"])
