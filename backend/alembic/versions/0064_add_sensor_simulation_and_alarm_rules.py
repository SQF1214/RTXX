"""Add sensor simulation and advanced Equipment alarm rules.

Revision ID: 0064_sensor_alarm_rules
Revises: 0063_equipment_sensors
Create Date: 2026-08-12
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0064_sensor_alarm_rules"
down_revision = "0063_equipment_sensors"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.drop_constraint("ck_equipment_sensors_system", "equipment_sensors", type_="check")
    op.drop_column("equipment_sensors", "system")
    op.add_column("equipment_sensors", sa.Column("unit", sa.String(32), nullable=True))
    op.add_column(
        "equipment_sensors",
        sa.Column("simulation_min", sa.Float(), nullable=False, server_default="0"),
    )
    op.add_column(
        "equipment_sensors",
        sa.Column("simulation_max", sa.Float(), nullable=False, server_default="100"),
    )
    op.add_column(
        "equipment_sensors",
        sa.Column(
            "simulation_pattern",
            sa.String(20),
            nullable=False,
            server_default="random_walk",
        ),
    )
    op.add_column(
        "equipment_sensors",
        sa.Column("decimal_places", sa.Integer(), nullable=False, server_default="2"),
    )
    op.add_column(
        "equipment_sensors",
        sa.Column("frequency_seconds", sa.Integer(), nullable=False, server_default="1"),
    )
    op.add_column(
        "equipment_sensors",
        sa.Column("is_live", sa.Boolean(), nullable=False, server_default=sa.false()),
    )
    op.create_check_constraint(
        "ck_equipment_sensors_simulation_pattern",
        "equipment_sensors",
        "simulation_pattern IN ('random_walk', 'pure_random')",
    )
    op.create_check_constraint(
        "ck_equipment_sensors_simulation_range",
        "equipment_sensors",
        "simulation_min < simulation_max",
    )
    op.create_check_constraint(
        "ck_equipment_sensors_decimal_places",
        "equipment_sensors",
        "decimal_places BETWEEN 0 AND 8",
    )
    op.create_check_constraint(
        "ck_equipment_sensors_frequency",
        "equipment_sensors",
        "frequency_seconds >= 1",
    )

    op.create_table(
        "equipment_sensor_data_points",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("equipment_sensor_id", sa.Integer(), nullable=False),
        sa.Column("timestamp", sa.DateTime(timezone=True), nullable=False),
        sa.Column("value", sa.Float(), nullable=False),
        sa.ForeignKeyConstraint(
            ["equipment_sensor_id"], ["equipment_sensors.id"], ondelete="CASCADE"
        ),
    )
    op.create_index(
        "ix_equipment_sensor_data_points_equipment_sensor_id",
        "equipment_sensor_data_points",
        ["equipment_sensor_id"],
    )
    op.create_index(
        "ix_equipment_sensor_data_points_timestamp",
        "equipment_sensor_data_points",
        ["timestamp"],
    )

    op.create_table(
        "equipment_alarm_rules",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_equipment_id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(120), nullable=False),
        sa.Column("rule_type", sa.String(16), nullable=False),
        sa.Column("primary_sensor_id", sa.Integer(), nullable=False),
        sa.Column("secondary_sensor_id", sa.Integer(), nullable=True),
        sa.Column("warn_low", sa.Float(), nullable=True),
        sa.Column("warn_high", sa.Float(), nullable=True),
        sa.Column("crit_low", sa.Float(), nullable=True),
        sa.Column("crit_high", sa.Float(), nullable=True),
        sa.Column("trigger_mode", sa.String(32), nullable=False),
        sa.Column("trigger_count", sa.Integer(), nullable=True),
        sa.Column("trigger_duration_seconds", sa.Integer(), nullable=True),
        sa.Column("trigger_window_minutes", sa.Integer(), nullable=True),
        sa.Column("recovery_mode", sa.String(32), nullable=False),
        sa.Column("recovery_count", sa.Integer(), nullable=True),
        sa.Column("recovery_duration_seconds", sa.Integer(), nullable=True),
        sa.Column("is_enabled", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_by_id", sa.Integer(), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), nullable=True),
        sa.Column(
            "created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()
        ),
        sa.Column(
            "updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()
        ),
        sa.ForeignKeyConstraint(
            ["machine_equipment_id"], ["machine_equipments.id"], ondelete="CASCADE"
        ),
        sa.ForeignKeyConstraint(
            ["primary_sensor_id"], ["equipment_sensors.id"], ondelete="CASCADE"
        ),
        sa.ForeignKeyConstraint(
            ["secondary_sensor_id"], ["equipment_sensors.id"], ondelete="CASCADE"
        ),
        sa.ForeignKeyConstraint(["created_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.ForeignKeyConstraint(["updated_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.UniqueConstraint(
            "machine_equipment_id",
            "name",
            name="uq_equipment_alarm_rules_equipment_name",
        ),
        sa.CheckConstraint(
            "rule_type IN ('single', 'difference')",
            name="ck_equipment_alarm_rules_type",
        ),
        sa.CheckConstraint(
            "trigger_mode IN ('consecutive_points', 'continuous_duration', 'exceedances_in_window')",
            name="ck_equipment_alarm_rules_trigger_mode",
        ),
        sa.CheckConstraint(
            "recovery_mode IN ('immediate', 'consecutive_points', 'continuous_duration')",
            name="ck_equipment_alarm_rules_recovery_mode",
        ),
    )
    for column in ("machine_equipment_id", "primary_sensor_id", "secondary_sensor_id"):
        op.create_index(
            f"ix_equipment_alarm_rules_{column}",
            "equipment_alarm_rules",
            [column],
        )

    op.create_table(
        "equipment_alarm_rule_samples",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("equipment_alarm_rule_id", sa.Integer(), nullable=False),
        sa.Column("timestamp", sa.DateTime(timezone=True), nullable=False),
        sa.Column("value", sa.Float(), nullable=False),
        sa.Column("kind", sa.String(8), nullable=True),
        sa.Column("severity", sa.String(8), nullable=True),
        sa.ForeignKeyConstraint(
            ["equipment_alarm_rule_id"], ["equipment_alarm_rules.id"], ondelete="CASCADE"
        ),
    )
    op.create_index(
        "ix_equipment_alarm_rule_samples_equipment_alarm_rule_id",
        "equipment_alarm_rule_samples",
        ["equipment_alarm_rule_id"],
    )
    op.create_index(
        "ix_equipment_alarm_rule_samples_timestamp",
        "equipment_alarm_rule_samples",
        ["timestamp"],
    )

    op.alter_column("alarm_events", "kpi_definition_id", nullable=True)
    op.add_column(
        "alarm_events",
        sa.Column("equipment_alarm_rule_id", sa.Integer(), nullable=True),
    )
    op.create_foreign_key(
        "fk_alarm_events_equipment_alarm_rule_id",
        "alarm_events",
        "equipment_alarm_rules",
        ["equipment_alarm_rule_id"],
        ["id"],
        ondelete="CASCADE",
    )
    op.create_index(
        "ix_alarm_events_equipment_alarm_rule_id",
        "alarm_events",
        ["equipment_alarm_rule_id"],
    )
    op.create_check_constraint(
        "ck_alarm_events_exact_source",
        "alarm_events",
        "(kpi_definition_id IS NOT NULL) <> (equipment_alarm_rule_id IS NOT NULL)",
    )


def downgrade() -> None:
    op.drop_constraint("ck_alarm_events_exact_source", "alarm_events", type_="check")
    op.drop_column("alarm_events", "equipment_alarm_rule_id")
    op.alter_column("alarm_events", "kpi_definition_id", nullable=False)
    op.drop_table("equipment_alarm_rule_samples")
    op.drop_table("equipment_alarm_rules")
    op.drop_table("equipment_sensor_data_points")
    for name in (
        "ck_equipment_sensors_frequency",
        "ck_equipment_sensors_decimal_places",
        "ck_equipment_sensors_simulation_range",
        "ck_equipment_sensors_simulation_pattern",
    ):
        op.drop_constraint(name, "equipment_sensors", type_="check")
    for column in (
        "is_live",
        "frequency_seconds",
        "decimal_places",
        "simulation_pattern",
        "simulation_max",
        "simulation_min",
        "unit",
    ):
        op.drop_column("equipment_sensors", column)
    op.add_column(
        "equipment_sensors",
        sa.Column("system", sa.String(8), nullable=False, server_default="RTMC"),
    )
    op.create_check_constraint(
        "ck_equipment_sensors_system",
        "equipment_sensors",
        "system IN ('RTMC', 'RTEM')",
    )
