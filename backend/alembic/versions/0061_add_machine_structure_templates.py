"""Add HPT machine-structure templates and machine snapshots.

Revision ID: 0061_machine_structures
Revises: 0060_remove_pcvc
Create Date: 2026-08-12
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0061_machine_structures"
down_revision = "0060_remove_pcvc"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_structure_templates",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("hpt_id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("description", sa.Text(), nullable=True),
        sa.Column("created_by_id", sa.Integer(), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["hpt_id"], ["high_performance_teams.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["created_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.ForeignKeyConstraint(["updated_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.UniqueConstraint("hpt_id", "name", name="uq_machine_structure_templates_hpt_name"),
    )
    op.create_index(
        "ix_machine_structure_templates_hpt_id",
        "machine_structure_templates",
        ["hpt_id"],
    )
    op.create_table(
        "machine_structure_template_function_locations",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("template_id", sa.Integer(), nullable=False),
        sa.Column("code", sa.String(length=64), nullable=True),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("display_order", sa.Integer(), nullable=False, server_default="0"),
        sa.ForeignKeyConstraint(
            ["template_id"], ["machine_structure_templates.id"], ondelete="CASCADE"
        ),
        sa.UniqueConstraint(
            "template_id",
            "name",
            name="uq_machine_structure_template_function_locations_name",
        ),
    )
    op.create_index(
        "ix_machine_structure_template_function_locations_template_id",
        "machine_structure_template_function_locations",
        ["template_id"],
    )
    op.create_table(
        "machine_structure_template_equipments",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("function_location_id", sa.Integer(), nullable=False),
        sa.Column("code", sa.String(length=64), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("display_order", sa.Integer(), nullable=False, server_default="0"),
        sa.ForeignKeyConstraint(
            ["function_location_id"],
            ["machine_structure_template_function_locations.id"],
            ondelete="CASCADE",
        ),
        sa.UniqueConstraint(
            "function_location_id",
            "code",
            name="uq_machine_structure_template_equipments_code",
        ),
    )
    op.create_index(
        "ix_machine_structure_template_equipments_function_location_id",
        "machine_structure_template_equipments",
        ["function_location_id"],
    )
    op.create_table(
        "machine_structure_assignments",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_id", sa.Integer(), nullable=False),
        sa.Column("source_template_id", sa.Integer(), nullable=True),
        sa.Column("source_template_name", sa.String(length=120), nullable=False),
        sa.Column("assigned_by_id", sa.Integer(), nullable=True),
        sa.Column("assigned_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.ForeignKeyConstraint(["machine_id"], ["machines.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(
            ["source_template_id"], ["machine_structure_templates.id"], ondelete="SET NULL"
        ),
        sa.ForeignKeyConstraint(["assigned_by_id"], ["users.id"], ondelete="SET NULL"),
        sa.UniqueConstraint("machine_id", name="uq_machine_structure_assignments_machine_id"),
    )
    op.create_index(
        "ix_machine_structure_assignments_source_template_id",
        "machine_structure_assignments",
        ["source_template_id"],
    )
    op.create_table(
        "machine_function_locations",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("assignment_id", sa.Integer(), nullable=False),
        sa.Column("code", sa.String(length=64), nullable=True),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("display_order", sa.Integer(), nullable=False, server_default="0"),
        sa.ForeignKeyConstraint(
            ["assignment_id"], ["machine_structure_assignments.id"], ondelete="CASCADE"
        ),
        sa.UniqueConstraint(
            "assignment_id",
            "name",
            name="uq_machine_function_locations_assignment_name",
        ),
    )
    op.create_index(
        "ix_machine_function_locations_assignment_id",
        "machine_function_locations",
        ["assignment_id"],
    )
    op.create_table(
        "machine_equipments",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("function_location_id", sa.Integer(), nullable=False),
        sa.Column("code", sa.String(length=64), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("display_order", sa.Integer(), nullable=False, server_default="0"),
        sa.ForeignKeyConstraint(
            ["function_location_id"], ["machine_function_locations.id"], ondelete="CASCADE"
        ),
        sa.UniqueConstraint(
            "function_location_id",
            "code",
            name="uq_machine_equipments_function_location_code",
        ),
    )
    op.create_index(
        "ix_machine_equipments_function_location_id",
        "machine_equipments",
        ["function_location_id"],
    )


def downgrade() -> None:
    op.drop_table("machine_equipments")
    op.drop_table("machine_function_locations")
    op.drop_table("machine_structure_assignments")
    op.drop_table("machine_structure_template_equipments")
    op.drop_table("machine_structure_template_function_locations")
    op.drop_table("machine_structure_templates")
