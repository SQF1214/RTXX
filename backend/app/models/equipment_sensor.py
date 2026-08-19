from __future__ import annotations

from datetime import datetime
from typing import TYPE_CHECKING

from sqlalchemy import Boolean, CheckConstraint, DateTime, Float, ForeignKey, Integer, String, Text, UniqueConstraint, func
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base

if TYPE_CHECKING:
    from app.models.machine_structure import MachineEquipment
    from app.models.system_setting import AlertType, SensorType


class EquipmentSensor(Base):
    __tablename__ = "equipment_sensors"
    __table_args__ = (
        CheckConstraint(
            "simulation_pattern IN ('random_walk', 'pure_random')",
            name="ck_equipment_sensors_simulation_pattern",
        ),
        CheckConstraint("simulation_min < simulation_max", name="ck_equipment_sensors_simulation_range"),
        CheckConstraint("decimal_places BETWEEN 0 AND 8", name="ck_equipment_sensors_decimal_places"),
        CheckConstraint("frequency_seconds >= 1", name="ck_equipment_sensors_frequency"),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_equipment_id: Mapped[int] = mapped_column(
        ForeignKey("machine_equipments.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    sensor_id: Mapped[str] = mapped_column(
        String(64), unique=True, nullable=False
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    sensor_type_id: Mapped[int | None] = mapped_column(
        ForeignKey("sensor_types.id", ondelete="RESTRICT"), index=True, nullable=True
    )
    unit: Mapped[str | None] = mapped_column(String(32), nullable=True)
    simulation_min: Mapped[float] = mapped_column(Float, nullable=False, default=0)
    simulation_max: Mapped[float] = mapped_column(Float, nullable=False, default=100)
    simulation_pattern: Mapped[str] = mapped_column(
        String(20), nullable=False, default="random_walk", server_default="random_walk"
    )
    decimal_places: Mapped[int] = mapped_column(Integer, nullable=False, default=2, server_default="2")
    frequency_seconds: Mapped[int] = mapped_column(Integer, nullable=False, default=1, server_default="1")
    is_live: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False, server_default="false")
    notes: Mapped[str | None] = mapped_column(Text, nullable=True)
    is_active: Mapped[bool] = mapped_column(
        Boolean, nullable=False, default=True, server_default="true"
    )
    created_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id", ondelete="SET NULL"), nullable=True
    )
    updated_by_id: Mapped[int | None] = mapped_column(
        ForeignKey("users.id", ondelete="SET NULL"), nullable=True
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        server_default=func.now(),
        onupdate=func.now(),
    )

    equipment: Mapped[MachineEquipment] = relationship(back_populates="sensors")
    sensor_type_definition: Mapped[SensorType | None] = relationship()
    data_points: Mapped[list[EquipmentSensorDataPoint]] = relationship(
        back_populates="sensor", cascade="all, delete-orphan"
    )

    @property
    def sensor_type_name(self) -> str | None:
        return (
            self.sensor_type_definition.name
            if self.sensor_type_definition is not None
            else None
        )


class EquipmentSensorDataPoint(Base):
    __tablename__ = "equipment_sensor_data_points"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    equipment_sensor_id: Mapped[int] = mapped_column(
        ForeignKey("equipment_sensors.id", ondelete="CASCADE"), index=True, nullable=False
    )
    timestamp: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, index=True)
    value: Mapped[float] = mapped_column(Float, nullable=False)

    sensor: Mapped[EquipmentSensor] = relationship(back_populates="data_points")


class EquipmentAlarmRule(Base):
    __tablename__ = "equipment_alarm_rules"
    __table_args__ = (
        UniqueConstraint(
            "machine_equipment_id", "name", name="uq_equipment_alarm_rules_equipment_name"
        ),
        CheckConstraint("rule_type IN ('single', 'difference')", name="ck_equipment_alarm_rules_type"),
        CheckConstraint(
            "trigger_mode IN ('consecutive_points', 'continuous_duration', 'exceedances_in_window')",
            name="ck_equipment_alarm_rules_trigger_mode",
        ),
        CheckConstraint(
            "recovery_mode IN ('immediate', 'consecutive_points', 'continuous_duration')",
            name="ck_equipment_alarm_rules_recovery_mode",
        ),
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    machine_equipment_id: Mapped[int] = mapped_column(
        ForeignKey("machine_equipments.id", ondelete="CASCADE"), index=True, nullable=False
    )
    name: Mapped[str] = mapped_column(String(120), nullable=False)
    rule_type: Mapped[str] = mapped_column(String(16), nullable=False, default="single")
    primary_sensor_id: Mapped[int] = mapped_column(
        ForeignKey("equipment_sensors.id", ondelete="CASCADE"), index=True, nullable=False
    )
    secondary_sensor_id: Mapped[int | None] = mapped_column(
        ForeignKey("equipment_sensors.id", ondelete="CASCADE"), index=True, nullable=True
    )
    warn_low: Mapped[float | None] = mapped_column(Float, nullable=True)
    warn_high: Mapped[float | None] = mapped_column(Float, nullable=True)
    crit_low: Mapped[float | None] = mapped_column(Float, nullable=True)
    crit_high: Mapped[float | None] = mapped_column(Float, nullable=True)
    trigger_mode: Mapped[str] = mapped_column(String(32), nullable=False)
    trigger_count: Mapped[int | None] = mapped_column(Integer, nullable=True)
    trigger_duration_seconds: Mapped[int | None] = mapped_column(Integer, nullable=True)
    trigger_window_minutes: Mapped[int | None] = mapped_column(Integer, nullable=True)
    recovery_mode: Mapped[str] = mapped_column(String(32), nullable=False)
    recovery_count: Mapped[int | None] = mapped_column(Integer, nullable=True)
    recovery_duration_seconds: Mapped[int | None] = mapped_column(Integer, nullable=True)
    is_enabled: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, server_default="true")
    created_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id", ondelete="SET NULL"))
    updated_by_id: Mapped[int | None] = mapped_column(ForeignKey("users.id", ondelete="SET NULL"))
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now()
    )
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), nullable=False, server_default=func.now(), onupdate=func.now()
    )

    samples: Mapped[list[EquipmentAlarmRuleSample]] = relationship(
        back_populates="rule", cascade="all, delete-orphan"
    )
    equipment: Mapped[MachineEquipment] = relationship()
    primary_sensor: Mapped[EquipmentSensor] = relationship(
        foreign_keys=[primary_sensor_id]
    )
    secondary_sensor: Mapped[EquipmentSensor | None] = relationship(
        foreign_keys=[secondary_sensor_id]
    )
    alert_type_id: Mapped[int | None] = mapped_column(
        ForeignKey("alert_types.id", ondelete="RESTRICT"), index=True, nullable=True
    )
    alert_type_definition: Mapped[AlertType | None] = relationship()

    @property
    def alert_type_name(self) -> str | None:
        return (
            self.alert_type_definition.name
            if self.alert_type_definition is not None
            else None
        )


class EquipmentAlarmRuleSample(Base):
    __tablename__ = "equipment_alarm_rule_samples"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    equipment_alarm_rule_id: Mapped[int] = mapped_column(
        ForeignKey("equipment_alarm_rules.id", ondelete="CASCADE"), index=True, nullable=False
    )
    timestamp: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, index=True)
    value: Mapped[float] = mapped_column(Float, nullable=False)
    kind: Mapped[str | None] = mapped_column(String(8), nullable=True)
    severity: Mapped[str | None] = mapped_column(String(8), nullable=True)

    rule: Mapped[EquipmentAlarmRule] = relationship(back_populates="samples")
