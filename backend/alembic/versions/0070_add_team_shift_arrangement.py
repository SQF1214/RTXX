"""Add Team Shift Arrangement and migrate August demo plan.

Revision ID: 0070_team_shift
Revises: 0069_alarm_checklists
Create Date: 2026-08-15
"""

from __future__ import annotations

import sqlalchemy as sa
from alembic import op


revision = "0070_team_shift"
down_revision = "0069_alarm_checklists"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "machine_teams",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "machine_id",
            sa.Integer(),
            sa.ForeignKey("machines.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("code", sa.String(length=1), nullable=False),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id")),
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
        sa.UniqueConstraint(
            "machine_id", "code", name="uq_machine_teams_machine_code"
        ),
        sa.CheckConstraint(
            "code IN ('A','B','C','D')", name="ck_machine_teams_code"
        ),
    )
    op.create_index("ix_machine_teams_machine_id", "machine_teams", ["machine_id"])

    op.create_table(
        "shift_workers",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "machine_team_id",
            sa.Integer(),
            sa.ForeignKey("machine_teams.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("worker_code", sa.String(length=64), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id")),
        sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id")),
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
        sa.UniqueConstraint(
            "machine_team_id",
            "worker_code",
            name="uq_shift_workers_team_code",
        ),
    )
    op.create_index(
        "ix_shift_workers_machine_team_id",
        "shift_workers",
        ["machine_team_id"],
    )

    op.create_table(
        "machine_shift_assignments",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column(
            "machine_id",
            sa.Integer(),
            sa.ForeignKey("machines.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("assignment_date", sa.Date(), nullable=False),
        sa.Column("shift", sa.Integer(), nullable=False),
        sa.Column("team_code", sa.String(length=1)),
        sa.Column("status", sa.String(length=16), nullable=False),
        sa.Column("created_by_id", sa.Integer(), sa.ForeignKey("users.id")),
        sa.Column("updated_by_id", sa.Integer(), sa.ForeignKey("users.id")),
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
        sa.UniqueConstraint(
            "machine_id",
            "assignment_date",
            "shift",
            name="uq_machine_shift_assignment_slot",
        ),
        sa.CheckConstraint(
            "shift IN (1,2,3)", name="ck_machine_shift_assignment_shift"
        ),
        sa.CheckConstraint(
            "status IN ('working','holiday','stop','pm')",
            name="ck_machine_shift_assignment_status",
        ),
        sa.CheckConstraint(
            "(status = 'working' AND team_code IN ('A','B','C','D')) "
            "OR (status <> 'working' AND team_code IS NULL)",
            name="ck_machine_shift_assignment_team_status",
        ),
    )
    op.create_index(
        "ix_machine_shift_assignments_machine_id",
        "machine_shift_assignments",
        ["machine_id"],
    )
    op.create_index(
        "ix_machine_shift_assignments_assignment_date",
        "machine_shift_assignments",
        ["assignment_date"],
    )

    op.execute(
        """
        INSERT INTO machine_teams (machine_id, code)
        SELECT machine.id, team.code
        FROM machines AS machine
        CROSS JOIN (VALUES ('A'), ('B'), ('C'), ('D')) AS team(code)
        """
    )
    op.execute(
        """
        WITH demo_machines(machine_code, suffix) AS (
            VALUES
                ('CALENDER01', 1), ('CALENDER02', 2),
                ('EXT01', 3), ('EXT02', 4), ('EXT03', 5), ('EXT05', 6),
                ('MIXER01', 7), ('MIXER02', 8), ('MIXER03', 9),
                ('MIXER04', 10), ('MIXER05', 11), ('MIXER06', 12)
        ),
        people(team_code, worker_number, base_name) AS (
            VALUES
                ('A', 1, 'Zhang Wei（张伟）'),
                ('A', 2, 'Wang Fang（王芳）'),
                ('A', 3, 'Li Qiang（李强）'),
                ('A', 4, 'Liu Yang（刘洋）'),
                ('A', 5, 'Chen Jie（陈杰）'),
                ('A', 6, 'Zhao Min（赵敏）'),
                ('B', 1, 'Huang Lei（黄磊）'),
                ('B', 2, 'Zhou Jing（周静）'),
                ('B', 3, 'Wu Hao（吴浩）'),
                ('B', 4, 'Xu Na（徐娜）'),
                ('B', 5, 'Sun Peng（孙鹏）'),
                ('B', 6, 'Ma Li（马丽）'),
                ('C', 1, 'Zhu Tao（朱涛）'),
                ('C', 2, 'Hu Yan（胡燕）'),
                ('C', 3, 'Guo Kai（郭凯）'),
                ('C', 4, 'He Lin（何琳）'),
                ('C', 5, 'Gao Feng（高峰）'),
                ('C', 6, 'Luo Mei（罗梅）'),
                ('D', 1, 'Deng Chao（邓超）'),
                ('D', 2, 'Liang Xue（梁雪）'),
                ('D', 3, 'Xie Jun（谢军）'),
                ('D', 4, 'Tang Yu（唐宇）'),
                ('D', 5, 'Han Lu（韩璐）'),
                ('D', 6, 'Feng Bo（冯波）')
        )
        INSERT INTO shift_workers (machine_team_id, worker_code, name)
        SELECT
            team.id,
            'MEC-' || demo.machine_code || '-' || people.team_code || '-'
                || LPAD(people.worker_number::text, 2, '0'),
            people.base_name || '-' || demo.suffix
        FROM demo_machines AS demo
        JOIN machines AS machine ON machine.machine_id = demo.machine_code
        CROSS JOIN people
        JOIN machine_teams AS team
            ON team.machine_id = machine.id
            AND team.code = people.team_code
        """
    )
    op.execute(
        """
        WITH demo_machines(machine_code) AS (
            VALUES
                ('CALENDER01'), ('CALENDER02'),
                ('EXT01'), ('EXT02'), ('EXT03'), ('EXT05'),
                ('MIXER01'), ('MIXER02'), ('MIXER03'),
                ('MIXER04'), ('MIXER05'), ('MIXER06')
        ),
        slots AS (
            SELECT
                day::date AS assignment_date,
                shift,
                (
                    ARRAY['A', 'B', 'C', 'D']
                )[
                    MOD(
                        shift - 1
                        - ((EXTRACT(DAY FROM day)::int - 1) / 2)
                        + 40,
                        4
                    ) + 1
                ] AS team_code
            FROM generate_series(
                DATE '2026-08-01',
                DATE '2026-08-31',
                INTERVAL '1 day'
            ) AS day
            CROSS JOIN generate_series(1, 3) AS shift
        )
        INSERT INTO machine_shift_assignments (
            machine_id, assignment_date, shift, team_code, status
        )
        SELECT machine.id, slots.assignment_date, slots.shift, slots.team_code, 'working'
        FROM demo_machines AS demo
        JOIN machines AS machine ON machine.machine_id = demo.machine_code
        CROSS JOIN slots
        """
    )


def downgrade() -> None:
    op.drop_index(
        "ix_machine_shift_assignments_assignment_date",
        table_name="machine_shift_assignments",
    )
    op.drop_index(
        "ix_machine_shift_assignments_machine_id",
        table_name="machine_shift_assignments",
    )
    op.drop_table("machine_shift_assignments")
    op.drop_index(
        "ix_shift_workers_machine_team_id", table_name="shift_workers"
    )
    op.drop_table("shift_workers")
    op.drop_index("ix_machine_teams_machine_id", table_name="machine_teams")
    op.drop_table("machine_teams")
