"""Add maintained Sensor and Alert Types.

Revision ID: 0068_sensor_alert_types
Revises: 0067_alarm_handling_form
Create Date: 2026-08-15
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0068_sensor_alert_types"
down_revision = "0067_alarm_handling_form"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "sensor_types",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("name", sa.String(length=64), nullable=False, unique=True),
        sa.Column(
            "is_active",
            sa.Boolean(),
            nullable=False,
            server_default=sa.text("true"),
        ),
        sa.Column(
            "created_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
    )
    op.create_table(
        "alert_types",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("name", sa.String(length=64), nullable=False, unique=True),
        sa.Column(
            "is_active",
            sa.Boolean(),
            nullable=False,
            server_default=sa.text("true"),
        ),
        sa.Column(
            "created_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.func.now(),
        ),
    )
    op.add_column(
        "equipment_sensors",
        sa.Column("sensor_type_id", sa.Integer(), nullable=True),
    )
    op.create_index(
        "ix_equipment_sensors_sensor_type_id",
        "equipment_sensors",
        ["sensor_type_id"],
    )
    op.create_foreign_key(
        "fk_equipment_sensors_sensor_type_id",
        "equipment_sensors",
        "sensor_types",
        ["sensor_type_id"],
        ["id"],
        ondelete="RESTRICT",
    )
    op.drop_column("equipment_sensors", "sensor_type")

    op.add_column(
        "equipment_alarm_rules",
        sa.Column("alert_type_id", sa.Integer(), nullable=True),
    )
    op.create_index(
        "ix_equipment_alarm_rules_alert_type_id",
        "equipment_alarm_rules",
        ["alert_type_id"],
    )
    op.create_foreign_key(
        "fk_equipment_alarm_rules_alert_type_id",
        "equipment_alarm_rules",
        "alert_types",
        ["alert_type_id"],
        ["id"],
        ondelete="RESTRICT",
    )


def downgrade() -> None:
    op.drop_constraint(
        "fk_equipment_alarm_rules_alert_type_id",
        "equipment_alarm_rules",
        type_="foreignkey",
    )
    op.drop_index(
        "ix_equipment_alarm_rules_alert_type_id",
        table_name="equipment_alarm_rules",
    )
    op.drop_column("equipment_alarm_rules", "alert_type_id")

    op.add_column(
        "equipment_sensors",
        sa.Column(
            "sensor_type",
            sa.String(length=64),
            nullable=False,
            server_default="Unassigned",
        ),
    )
    op.drop_constraint(
        "fk_equipment_sensors_sensor_type_id",
        "equipment_sensors",
        type_="foreignkey",
    )
    op.drop_index(
        "ix_equipment_sensors_sensor_type_id", table_name="equipment_sensors"
    )
    op.drop_column("equipment_sensors", "sensor_type_id")
    op.drop_table("alert_types")
    op.drop_table("sensor_types")
