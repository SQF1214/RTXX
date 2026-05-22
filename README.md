# Factory Info Management System

工厂信息管理系统：可视化 2D layout 编辑 / drill-down 查看，KPI 实时监控。

## 技术栈
见 [`.github/copilot-instructions.md`](.github/copilot-instructions.md) Rule 2。

## 快速开始

```bash
cp .env.example .env
docker compose up --build
```

- 访问：http://localhost:18080
- 默认管理员（首次启动自动创建，见 `.env`）：
  - 邮箱：`admin@example.com`
  - 密码：`admin12345`

## 开发模式（代码热重载）

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

## 目录结构
见 `.github/copilot-instructions.md` Rule 3。
