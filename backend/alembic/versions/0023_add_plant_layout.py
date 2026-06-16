"""add plant_layouts table for shared Plant Digital Twin V3 layouts

Revision ID: 0023_add_plant_layout
Revises: 0022_add_kpi_source_type
Create Date: 2026-06-14 00:00:00.000000
"""

from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql


revision = "0023_add_plant_layout"
down_revision = "0022_add_kpi_source_type"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "plant_layouts",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("plant_id", sa.Integer(), nullable=False),
        sa.Column("data", postgresql.JSONB(astext_type=sa.Text()), nullable=False),
        sa.Column("updated_by_id", sa.Integer(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("now()"), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.text("now()"), nullable=False),
        sa.ForeignKeyConstraint(["plant_id"], ["plants.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["updated_by_id"], ["users.id"]),
        sa.UniqueConstraint("plant_id", name="uq_plant_layouts_plant_id"),
    )
    op.create_index("ix_plant_layouts_plant_id", "plant_layouts", ["plant_id"])


def downgrade() -> None:
    op.drop_index("ix_plant_layouts_plant_id", table_name="plant_layouts")
    op.drop_table("plant_layouts")
