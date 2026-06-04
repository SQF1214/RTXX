from fastapi import APIRouter

from app.api.v1 import auth, dashboard, master_data, simulator, users

api_router = APIRouter()
api_router.include_router(auth.router, prefix="/auth", tags=["auth"])
api_router.include_router(users.router, prefix="/users", tags=["users"])
api_router.include_router(master_data.router, prefix="/master-data", tags=["master-data"])
api_router.include_router(simulator.router, prefix="/simulator", tags=["simulator"])
api_router.include_router(dashboard.router, prefix="/dashboard", tags=["dashboard"])
