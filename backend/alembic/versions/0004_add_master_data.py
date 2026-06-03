"""add master data hierarchy

Revision ID: 0004
Revises: 0003
Create Date: 2026-05-26
"""
from alembic import op
import sqlalchemy as sa

revision = "0004"
down_revision = "0003"
branch_labels = None
depends_on = None


def audit_columns() -> list[sa.Column]:
    return [
        sa.Column("description", sa.Text(), nullable=True),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
    ]


def upgrade() -> None:
    op.create_table(
        "plants",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("code", sa.String(length=32), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        *audit_columns(),
        sa.UniqueConstraint("code", name="uq_plants_code"),
    )
    op.create_index("ix_plants_code", "plants", ["code"])

    op.create_table(
        "manufacturing_units",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("plant_id", sa.Integer(), sa.ForeignKey("plants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("code", sa.String(length=32), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        *audit_columns(),
        sa.UniqueConstraint("plant_id", "code", name="uq_manufacturing_units_plant_code"),
    )
    op.create_index("ix_manufacturing_units_plant_id", "manufacturing_units", ["plant_id"])

    op.create_table(
        "high_performance_teams",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "manufacturing_unit_id",
            sa.Integer(),
            sa.ForeignKey("manufacturing_units.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("code", sa.String(length=32), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        *audit_columns(),
        sa.UniqueConstraint("manufacturing_unit_id", "code", name="uq_hpts_mu_code"),
    )
    op.create_index("ix_high_performance_teams_manufacturing_unit_id", "high_performance_teams", ["manufacturing_unit_id"])

    op.create_table(
        "machine_types",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("hpt_id", sa.Integer(), sa.ForeignKey("high_performance_teams.id", ondelete="CASCADE"), nullable=False),
        sa.Column("code", sa.String(length=32), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        *audit_columns(),
        sa.UniqueConstraint("hpt_id", "code", name="uq_machine_types_hpt_code"),
    )
    op.create_index("ix_machine_types_hpt_id", "machine_types", ["hpt_id"])

    op.create_table(
        "machines",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("machine_type_id", sa.Integer(), sa.ForeignKey("machine_types.id", ondelete="CASCADE"), nullable=False),
        sa.Column("machine_id", sa.String(length=64), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=True),
        sa.Column("serial_number", sa.String(length=120), nullable=True),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.UniqueConstraint("machine_type_id", "machine_id", name="uq_machines_type_machine_id"),
    )
    op.create_index("ix_machines_machine_type_id", "machines", ["machine_type_id"])


def downgrade() -> None:
    op.drop_table("machines")
    op.drop_table("machine_types")
    op.drop_table("high_performance_teams")
    op.drop_table("manufacturing_units")
    op.drop_table("plants")
