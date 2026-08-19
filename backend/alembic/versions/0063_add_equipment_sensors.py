"""Add sensor maintenance for assigned Machine Equipment.

Revision ID: 0063_equipment_sensors
Revises: 0062_structure_names
Create Date: 2026-08-12
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0063_equipment_sensors"
down_revision = "0062_structure_names"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "equipment_sensors",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_equipment_id", sa.Integer(), nullable=False),
        sa.Column("sensor_id", sa.String(length=64), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("sensor_type", sa.String(length=64), nullable=False),
        sa.Column("system", sa.String(length=8), nullable=False),
        sa.Column("notes", sa.Text(), nullable=True),
        sa.Column(
            "is_active",
            sa.Boolean(),
            nullable=False,
            server_default=sa.true(),
        ),
        sa.Column("created_by_id", sa.Integer(), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), nullable=True),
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
        sa.ForeignKeyConstraint(
            ["machine_equipment_id"],
            ["machine_equipments.id"],
            ondelete="CASCADE",
        ),
        sa.ForeignKeyConstraint(
            ["created_by_id"], ["users.id"], ondelete="SET NULL"
        ),
        sa.ForeignKeyConstraint(
            ["updated_by_id"], ["users.id"], ondelete="SET NULL"
        ),
        sa.UniqueConstraint("sensor_id", name="uq_equipment_sensors_sensor_id"),
        sa.CheckConstraint(
            "system IN ('RTMC', 'RTEM')",
            name="ck_equipment_sensors_system",
        ),
    )
    op.create_index(
        "ix_equipment_sensors_machine_equipment_id",
        "equipment_sensors",
        ["machine_equipment_id"],
    )
def downgrade() -> None:
    op.drop_table("equipment_sensors")
