"""remove machine type hierarchy

Revision ID: 0006
Revises: 0005
Create Date: 2026-05-26
"""
from alembic import op
import sqlalchemy as sa

revision = "0006"
down_revision = "0005"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("machines", sa.Column("hpt_id", sa.Integer(), nullable=True))
    op.execute(
        """
        UPDATE machines
        SET hpt_id = machine_types.hpt_id
        FROM machine_types
        WHERE machines.machine_type_id = machine_types.id
        """
    )
    op.alter_column("machines", "hpt_id", nullable=False)
    op.create_foreign_key(
        "fk_machines_hpt_id_high_performance_teams",
        "machines",
        "high_performance_teams",
        ["hpt_id"],
        ["id"],
        ondelete="CASCADE",
    )
    op.create_index("ix_machines_hpt_id", "machines", ["hpt_id"])
    op.drop_constraint("uq_machines_type_machine_id", "machines", type_="unique")
    op.drop_constraint("machines_machine_type_id_fkey", "machines", type_="foreignkey")
    op.drop_index("ix_machines_machine_type_id", table_name="machines")
    op.drop_column("machines", "machine_type_id")
    op.create_unique_constraint("uq_machines_hpt_machine_id", "machines", ["hpt_id", "machine_id"])
    op.drop_table("machine_types")


def downgrade() -> None:
    op.create_table(
        "machine_types",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("hpt_id", sa.Integer(), sa.ForeignKey("high_performance_teams.id", ondelete="CASCADE"), nullable=False),
        sa.Column("code", sa.String(length=32), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id"), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.UniqueConstraint("hpt_id", "code", name="uq_machine_types_hpt_code"),
    )
    op.create_index("ix_machine_types_hpt_id", "machine_types", ["hpt_id"])
    op.execute(
        """
        INSERT INTO machine_types (hpt_id, code, name)
        SELECT DISTINCT hpt_id, 'DEFAULT', 'Default'
        FROM machines
        """
    )
    op.add_column("machines", sa.Column("machine_type_id", sa.Integer(), nullable=True))
    op.execute(
        """
        UPDATE machines
        SET machine_type_id = machine_types.id
        FROM machine_types
        WHERE machines.hpt_id = machine_types.hpt_id
        """
    )
    op.alter_column("machines", "machine_type_id", nullable=False)
    op.create_foreign_key(
        "machines_machine_type_id_fkey",
        "machines",
        "machine_types",
        ["machine_type_id"],
        ["id"],
        ondelete="CASCADE",
    )
    op.create_index("ix_machines_machine_type_id", "machines", ["machine_type_id"])
    op.drop_constraint("uq_machines_hpt_machine_id", "machines", type_="unique")
    op.drop_constraint("fk_machines_hpt_id_high_performance_teams", "machines", type_="foreignkey")
    op.drop_index("ix_machines_hpt_id", table_name="machines")
    op.drop_column("machines", "hpt_id")
    op.create_unique_constraint("uq_machines_type_machine_id", "machines", ["machine_type_id", "machine_id"])