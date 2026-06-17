"""add user_org_scopes (per-user organization access grants)

Revision ID: 0026_add_user_org_scopes
Revises: 0025_add_roles_job_titles
Create Date: 2026-06-16 07:00:00.000000
"""

from alembic import op
import sqlalchemy as sa


revision = "0026_add_user_org_scopes"
down_revision = "0025_add_roles_job_titles"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "user_org_scopes",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("user_id", sa.Integer(), nullable=False),
        sa.Column("plant_id", sa.Integer(), nullable=False),
        sa.Column("mu_id", sa.Integer(), nullable=True),
        sa.Column("hpt_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["plant_id"], ["plants.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["mu_id"], ["manufacturing_units.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["hpt_id"], ["high_performance_teams.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("user_id", "plant_id", "mu_id", "hpt_id", name="uq_user_org_scopes_target"),
    )
    op.create_index("ix_user_org_scopes_user_id", "user_org_scopes", ["user_id"])
    op.create_index("ix_user_org_scopes_plant_id", "user_org_scopes", ["plant_id"])
    op.create_index("ix_user_org_scopes_mu_id", "user_org_scopes", ["mu_id"])
    op.create_index("ix_user_org_scopes_hpt_id", "user_org_scopes", ["hpt_id"])


def downgrade() -> None:
    op.drop_index("ix_user_org_scopes_hpt_id", table_name="user_org_scopes")
    op.drop_index("ix_user_org_scopes_mu_id", table_name="user_org_scopes")
    op.drop_index("ix_user_org_scopes_plant_id", table_name="user_org_scopes")
    op.drop_index("ix_user_org_scopes_user_id", table_name="user_org_scopes")
    op.drop_table("user_org_scopes")
