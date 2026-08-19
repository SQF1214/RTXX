from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field, model_validator


class SettingTypeCreate(BaseModel):
    name: str = Field(min_length=1, max_length=64)


class SettingTypeUpdate(BaseModel):
    name: str | None = Field(default=None, min_length=1, max_length=64)
    is_active: bool | None = None


class SettingTypeOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    name: str
    is_active: bool
    created_at: datetime
    updated_at: datetime


class ChecklistTemplateItemInput(BaseModel):
    label: str = Field(min_length=1, max_length=300)
    is_required: bool = False


class ChecklistTemplateInput(BaseModel):
    name: str = Field(min_length=1, max_length=120)
    sensor_type_id: int | None = Field(default=None, ge=1)
    alert_type_id: int | None = Field(default=None, ge=1)
    description: str | None = Field(default=None, max_length=2000)
    is_active: bool = True
    items: list[ChecklistTemplateItemInput] = Field(min_length=1, max_length=100)

    @model_validator(mode="after")
    def validate_scope(self):
        if self.sensor_type_id is None and self.alert_type_id is None:
            raise ValueError("Select a Sensor Type, an Alert Type, or both")
        return self


class ChecklistTemplateItemOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    label: str
    display_order: int
    is_required: bool


class ChecklistTemplateOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    name: str
    sensor_type_id: int | None
    sensor_type_name: str | None
    alert_type_id: int | None
    alert_type_name: str | None
    description: str | None
    is_active: bool
    items: list[ChecklistTemplateItemOut]
    created_at: datetime
    updated_at: datetime
