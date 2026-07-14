# Project Rules

本文件是本项目的 **唯一 project rules 来源**。Copilot 在本工作区的所有对话都应遵守。
不使用 Copilot memory 缓存，所有规则以此文件为准。

---

## Rule 1 (Meta) — Rules & Skills 变更须经用户确认

在与用户的对话过程中，当 Copilot 判断某条信息适合沉淀到 project rules，
或应被抽象为一个 skill 时，必须先以 proposal 形式向用户说明：

- 建议新增 / 修改的内容（rule 文本 或 skill 大纲）
- 归属位置（本文件 / 新 skill 文件 / 现有 skill）
- 理由

只有在用户明确确认后，才执行对本文件或 skills 文件的创建 / 更新操作。
未经确认不得自行写入。

---

## Rule 2 — 技术栈约束

固定以下技术栈，未经讨论不引入新框架/库：

**前端**
- React 18 + TypeScript + Vite
- UI：shadcn/ui + Tailwind CSS
- 状态：Zustand（本地/画布/UI），TanStack Query（服务端数据）
- 图表：ECharts（echarts-for-react）
- 实时：原生 WebSocket

**后端**
- Python 3.12 + FastAPI + Uvicorn
- SQLAlchemy 2.0 + Alembic
- PostgreSQL 16
- Redis 7（缓存 / Pub-Sub）
- 鉴权：JWT (RS256)

**运维**
- 反向代理：Nginx
- 容器化：Docker + Docker Compose

---

## Rule 3 — 目录结构约束

前后端分离，遵循以下结构：

```
backend/app/
  core/        # config, security(JWT), deps
  db/          # session, base
  models/      # SQLAlchemy
  schemas/     # Pydantic
  api/v1/      # 路由
  services/    # 业务逻辑
  tests/

frontend/src/
  app/            # 路由、Providers
  components/ui/  # shadcn 基础组件
  components/layout/  # AppShell、Sidebar 等通用布局
  features/<name>/    # 业务功能模块（页面 + store + api + 子组件）
  lib/            # api client、ws client、通用工具
  hooks/
  routes/         # 路由定义
```

新功能优先放入 `features/<name>/`；跨 feature 的工具放 `lib/` 或后端 `services/`。

---

## Rule 5 — 安全基线

- JWT 使用 RS256，私钥仅后端持有，通过 env 或挂载文件注入；公钥可下发
- 所有业务实体的写操作必须校验用户对目标范围的权限
- 所有 list 接口默认分页，`limit` 上限 100
- WebSocket 连接必须携带并校验 JWT
- 前端错误提示不暴露后端堆栈/内部信息；详细错误仅服务端结构化日志记录
- 不在仓库内提交任何密钥、私钥或 `.env`；提供 `.env.example`

---

## Rule 6 — Docker 优先

- 所有依赖服务（PostgreSQL / Redis / Nginx 等）通过 `docker-compose.yml` 启动
- 本地开发使用 `docker-compose.dev.yml` overlay：代码挂载 + 热重载
- 生产/默认镜像不挂载源码，前端为多阶段构建产物，由 Nginx 托管
- 对外端口固定为 **18080**（避免与本机 8080 冲突）

---

## Rule 7 — 代码变更后的自动构建

当 Copilot 完成代码变更，且变更需要重新 build / 重启容器才能生效时（例如修改了
`Dockerfile`、`docker-compose*.yml`、依赖文件 `pyproject.toml` / `package.json`、
Nginx 配置、或后端运行时代码），应直接执行：

```bash
docker compose up --build -d
```

无需再次询问用户。仅当变更可能影响数据（如删除 volume、数据库 reset）时才需确认。

---

## Rule 8 — PRD 与需求同步维护

- 每个功能模块对应一份 PRD，集中存放于 `docs/prd/`，索引见 `docs/prd/README.md`：
  - Master Data → `docs/prd/master-data-prd.md`
  - Dashboard → `docs/prd/dashboard-prd.md`
  - Simulator → `docs/prd/simulator-prd.md`
  - Manual Forms → `docs/prd/manual-forms-prd.md`
  - KPI Record → `docs/prd/kpi-record-prd.md`
  - Plant Machine Status Overview → `docs/prd/plant-twin-prd.md`
  - Close Loop → `docs/prd/close-loop-prd.md`
  - Auth → `docs/prd/auth-prd.md`
  - User & Roles → `docs/prd/user-roles-prd.md`
- 当任一功能的需求、字段、校验、API、用户流程或限制发生变化时，必须在**同一次变更**中同步更新对应功能的 PRD；跨功能改动需更新所有受影响的 PRD。
- PRD 只描述当前已实现现状；前瞻性规划放在 `docs/dms-digital-twin-roadmap.md`，不写入功能 PRD。Close Loop 等部分实现的模块，PRD 仅记录已实现部分，并在 out-of-scope 中标注 planned / not implemented。
- 新增功能模块时，在 `docs/prd/` 下新建对应 PRD 并更新 `docs/prd/README.md` 索引与本规则的清单。
- 后续实现需求前，先对照对应 PRD 明确变更范围；实现完成后再校准 PRD。
