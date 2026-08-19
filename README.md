# Real-Time Machine Control System

面向固特异轮胎工厂的实时机器控制系统。

当前重点：

- 以 Plant → MU → HPT → Machine 管理设备组织层级。
- 在 Data Connection 中为实时设备连接与机器控制参数预留配置空间。
- 保留设备主数据、工厂状态总览、用户权限、KPI 告警、Why-Why 和闭环处理能力。
- PCVC/SPC 分析、EXT03 导入数据、六项过程参数及其报警逻辑已移除。

## 技术栈
见 [`.cursor/rules/00-project-foundation.mdc`](.cursor/rules/00-project-foundation.mdc)。

## 快速开始

```bash
cp .env.example .env
docker compose up --build
```

- 访问：http://localhost:38080
- 默认管理员（首次启动自动创建，见 `.env`）：
  - 邮箱：`admin@example.com`
  - 密码：`admin123`

## 开发模式（代码热重载）

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

## 目录结构
见 [`.cursor/rules/00-project-foundation.mdc`](.cursor/rules/00-project-foundation.mdc)。
