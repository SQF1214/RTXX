#!/usr/bin/env sh
set -e

# 1. 生成 JWT 密钥（首次启动）
python -m app.scripts.gen_keys

# 2. 运行 alembic 迁移
alembic upgrade head

# 3. 创建种子管理员
python -m app.scripts.seed

# 4. 启动服务
exec "$@"
