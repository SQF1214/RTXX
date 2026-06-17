"""add roles and job_titles, link from users

Revision ID: 0025_add_roles_job_titles
Revises: 0024_add_alarm_resolutions
Create Date: 2026-06-16 06:00:00.000000
"""

from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql


revision = "0025_add_roles_job_titles"
down_revision = "0024_add_alarm_resolutions"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "roles",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("name", sa.String(length=50), nullable=False),
        sa.Column(
            "permissions",
            postgresql.JSONB(astext_type=sa.Text()),
            server_default="{}",
            nullable=False,
        ),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index("ix_roles_name", "roles", ["name"], unique=True)

    op.create_table(
        "job_titles",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("title", sa.String(length=100), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index("ix_job_titles_title", "job_titles", ["title"], unique=True)

    op.add_column("users", sa.Column("role_id", sa.Integer(), nullable=True))
    op.add_column("users", sa.Column("job_title_id", sa.Integer(), nullable=True))
    op.create_index("ix_users_role_id", "users", ["role_id"])
    op.create_index("ix_users_job_title_id", "users", ["job_title_id"])
    op.create_foreign_key(
        "fk_users_role_id", "users", "roles", ["role_id"], ["id"], ondelete="SET NULL"
    )
    op.create_foreign_key(
        "fk_users_job_title_id", "users", "job_titles", ["job_title_id"], ["id"], ondelete="SET NULL"
    )


def downgrade() -> None:
    op.drop_constraint("fk_users_job_title_id", "users", type_="foreignkey")
    op.drop_constraint("fk_users_role_id", "users", type_="foreignkey")
    op.drop_index("ix_users_job_title_id", table_name="users")
    op.drop_index("ix_users_role_id", table_name="users")
    op.drop_column("users", "job_title_id")
    op.drop_column("users", "role_id")

    op.drop_index("ix_job_titles_title", table_name="job_titles")
    op.drop_table("job_titles")
    op.drop_index("ix_roles_name", table_name="roles")
    op.drop_table("roles")
