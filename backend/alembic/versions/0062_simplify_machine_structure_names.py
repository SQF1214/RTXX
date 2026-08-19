"""Use names only for Function Locations and Equipment.

Revision ID: 0062_structure_names
Revises: 0061_machine_structures
Create Date: 2026-08-12
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0062_structure_names"
down_revision = "0061_machine_structures"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.drop_constraint(
        "uq_machine_structure_template_equipments_code",
        "machine_structure_template_equipments",
        type_="unique",
    )
    op.drop_constraint(
        "uq_machine_equipments_function_location_code",
        "machine_equipments",
        type_="unique",
    )
    op.create_unique_constraint(
        "uq_machine_structure_template_equipments_name",
        "machine_structure_template_equipments",
        ["function_location_id", "name"],
    )
    op.create_unique_constraint(
        "uq_machine_equipments_function_location_name",
        "machine_equipments",
        ["function_location_id", "name"],
    )
    op.drop_column("machine_structure_template_function_locations", "code")
    op.drop_column("machine_structure_template_equipments", "code")
    op.drop_column("machine_function_locations", "code")
    op.drop_column("machine_equipments", "code")


def downgrade() -> None:
    op.add_column(
        "machine_structure_template_function_locations",
        sa.Column("code", sa.String(length=64), nullable=True),
    )
    op.add_column(
        "machine_structure_template_equipments",
        sa.Column("code", sa.String(length=64), nullable=True),
    )
    op.add_column(
        "machine_function_locations",
        sa.Column("code", sa.String(length=64), nullable=True),
    )
    op.add_column(
        "machine_equipments",
        sa.Column("code", sa.String(length=64), nullable=True),
    )
    op.execute(
        "UPDATE machine_structure_template_equipments SET code = name"
    )
    op.execute("UPDATE machine_equipments SET code = name")
    op.alter_column(
        "machine_structure_template_equipments", "code", nullable=False
    )
    op.alter_column("machine_equipments", "code", nullable=False)
    op.drop_constraint(
        "uq_machine_structure_template_equipments_name",
        "machine_structure_template_equipments",
        type_="unique",
    )
    op.drop_constraint(
        "uq_machine_equipments_function_location_name",
        "machine_equipments",
        type_="unique",
    )
    op.create_unique_constraint(
        "uq_machine_structure_template_equipments_code",
        "machine_structure_template_equipments",
        ["function_location_id", "code"],
    )
    op.create_unique_constraint(
        "uq_machine_equipments_function_location_code",
        "machine_equipments",
        ["function_location_id", "code"],
    )
