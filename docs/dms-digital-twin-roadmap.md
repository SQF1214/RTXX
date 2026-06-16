# 设备 Digital Twin 与问题解决闭环 — 方案与项目计划

> 本文档将白板草图（设备 Digital Twin 与 DMS 问题解决闭环）映射到当前
> **Factory Info Management System** 的现状，给出演进方案与分阶段项目计划。
>
> **重要约束**：数据来源在本阶段**不接入任何外部系统**（Safety/Quality/Machine/Delivery/
> Energy/Cost 等），所有设备数据、参数、状态、报警一律由现有 **Simulator** 模拟产生。
> 外部系统接入仅作为"未来接口预留"，不在本计划实现范围内。

---

## 1. 目标蓝图（来自草图）

草图描述了一条从数据到闭环治理的链路，分为四大段：

```
外部系统 / 设备数据源（Data Hub）
        ↓
设备 Digital Twin 数据底座（统一编码 / 工艺参数 / 运行状态 / 设备画像 + 实时状态 + 历史绩效）
        ↓
DMS 运营管理系统（在同一系统内完成）：
    ③ Dashboard  → ④ Alarm → ⑤ Work Order → ⑥ RCA
    看得到异常 → 自动触发 → 有人接单 → 反馈结果 → 追溯根因
        ↓
改善治理与 KPI 闭环模块：
    ⑦ 高对策方案 → ⑧ KPI 分析 → ⑨ 长期对策回流
    长期对策再次进入 DMS，形成持续改善闭环
```

核心逻辑：**Data Source → Digital Twin → DMS Operation System → Governance & KPI Loop → System Feedback**

---

## 2. 当前系统现状

### 已实现能力

| 模块 | 现状 | 与蓝图的对应 |
| --- | --- | --- |
| **Master Data** | Plant → MU → HPT → Machine 四级层级 CRUD，启停状态，树形 UI | Digital Twin 的"统一设备编码"骨架 ✅ |
| **Simulator** | 按 owner（plant/mu/hpt/machine）定义 KPI，生成历史数据（random_walk / pure_random）、实时 live 推送、频率/范围/类型可配 | Digital Twin 的"实时状态 + 历史绩效"数据源 ✅（正是本计划的数据来源） |
| **Dashboard** | 按层级浏览；Machine 级可配置 widget（图表类型、时间窗、网格布局），读取 simulator 数据点 | 蓝图 ③ Dashboard 雏形 ✅ |
| **KPI Record** | Plant/MU/HPT 的月度/周/日 KPI 录入（safety/quality/delivery/cost_waste/people 五分类，含目标 vs 实际、YTD、月度明细） | 蓝图 ⑧ KPI 分析的数据基础 ✅ |
| **Plant Digital Twin** | Three.js 3D 厂区布局编辑器（建筑/机台摆放） | 设备画像的可视化补充 ✅ |
| **Close Loop Management** | 仅占位页（"Coming soon"） | 蓝图 ④⑤⑥⑦⑨ **核心缺口** ❌ |
| **Auth** | JWT (RS256) 登录鉴权 | 安全基线 ✅ |

### 关键缺口（蓝图要求但尚未实现）

1. **④ Alarm 报警**：无阈值/规则引擎，无报警生成与状态管理。
2. **⑤ Work Order 工单**：无派单/接单/反馈流程。
3. **⑥ RCA 根因分析**：无 5Why / 根因记录。
4. **⑦ 高对策方案**：无对策（工程/标准/防呆）登记与跟踪落地。
5. **⑨ 长期对策回流**：无对策→标准/PM/培训的回流闭环。
6. **Digital Twin 实时状态层**：simulator 有数据点，但缺"设备当前运行状态/画像"聚合视图与统一实时通道（WebSocket）面向报警消费。

---

## 3. 演进方案（总体架构）

保持现有技术栈（React18+TS+Vite / FastAPI / PostgreSQL / Redis / 原生 WebSocket），
新增一个贯穿性的 **DMS 闭环域（close-loop domain）**，并把 Simulator 升级为"Digital Twin 实时底座"的唯一数据来源。

### 3.1 数据来源策略（本阶段）

- 所有设备测点、运行状态、参数值均来自 **Simulator** 的 `KpiDefinition` + `KpiDataPoint` + live 推送。
- 报警规则直接绑定到 simulator 的 KPI 定义（machine 级优先），通过比对实时值与阈值触发。
- 预留 `data_source` 字段（默认 `simulator`），未来可扩展 `external`，但**不实现外部接入**。

### 3.2 新增后端领域模型（建议）

放入 `backend/app/models/close_loop.py`：

- **AlarmRule**：`kpi_definition_id`、`operator`（gt/lt/gte/lte/out_of_range/eq）、`threshold_min/max`、`severity`（info/warning/critical）、`is_enabled`、`debounce_seconds`。
- **Alarm**（报警实例）：`rule_id`、`machine_id`、`kpi_definition_id`、`triggered_value`、`severity`、`status`（open/acknowledged/closed）、`triggered_at`、`acknowledged_at`、`closed_at`、`work_order_id`。
- **WorkOrder**：`alarm_id`(可空，支持手动建单)、`machine_id`、`title`、`description`、`assignee_id`、`status`（new/assigned/in_progress/feedback/done/cancelled）、`priority`、时间戳与 SLA。
- **RcaRecord**：`work_order_id`、`method`（5why/fishbone）、`why_chain`(JSON)、`root_cause`、`confirmed_by_id`。
- **Countermeasure**（⑦高对策）：`rca_id`/`work_order_id`、`type`（engineering/standard/poka_yoke）、`description`、`owner_id`、`due_date`、`status`（planned/in_progress/done/verified）、`is_long_term`。
- **CountermeasureFeedback / KPI 关联**（⑨回流）：`countermeasure_id`、`feedback_type`（update_threshold/pm/quality_param/work_standard/training）、`target_ref`（如 alarm_rule_id）、`applied_at`。

> 所有写操作遵循 Rule 5：校验用户对目标范围（plant/mu/hpt/machine）的权限；list 默认分页、`limit` ≤ 100。

### 3.3 后端服务与 API（`api/v1/close_loop.py`, `services/close_loop.py`, `services/alarm_engine.py`）

- **报警引擎**：复用 simulator 的 live 循环，在写入新数据点时评估启用的 AlarmRule，命中则按 debounce 去抖后创建 Alarm，并通过 Redis Pub/Sub + WebSocket 推送。
- **WebSocket 通道**：`/api/v1/ws/alarms`（携带并校验 JWT），前端订阅实时报警。
- REST：AlarmRule CRUD、Alarm 列表/ack/close、WorkOrder CRUD+流转、RCA CRUD、Countermeasure CRUD、回流应用接口。

### 3.4 前端（`features/close-loop/`，替换占位页）

将 Close Loop Management 拆为闭环工作台，对应蓝图编号：

- **③ Dashboard**：复用现有 Dashboard，叠加报警角标/异常高亮。
- **④ Alarm 中心**：实时报警列表（WebSocket）、规则配置、确认/关闭。
- **⑤ Work Order**：看板（new→assigned→in_progress→feedback→done），从报警一键建单。
- **⑥ RCA**：5Why 录入面板，挂在工单下。
- **⑦ Countermeasure**：对策登记与跟踪落地。
- **⑧ KPI 分析**：趋势/复发/损失分析（复用 KPI Record + alarm 统计）。
- **⑨ 长期对策回流**：把对策应用为新阈值/PM/质量参数/作业标准/培训，并标记回流闭环。

状态用 Zustand（看板/UI）、TanStack Query（服务端数据）、ECharts（趋势/KPI 图）。

---

## 4. 项目计划（分阶段）

> 每阶段交付后按 Rule 7 执行 `docker compose up --build -d`，并同步更新 PRD（Rule 8 — 闭环模块 PRD 为 `docs/prd/close-loop-prd.md`，随各阶段实现逐步补充）。

### Phase 0 — 设计对齐与脚手架（基础）
- 确认领域模型与状态机；建立 `close_loop` 模型/服务/路由/前端目录骨架。
- 新增 Alembic 迁移（空表结构）。
- 验收：迁移可运行，前端路由可访问空白闭环工作台。

### Phase 1 — Digital Twin 实时底座强化
- Simulator 增加"设备实时状态/画像"聚合视图；统一 WebSocket 实时通道。
- 验收：Machine 级可看到实时值与历史绩效，WebSocket 可订阅。

### Phase 2 — ④ Alarm 报警
- AlarmRule 模型 + CRUD UI；报警引擎接入 simulator live；实时推送报警中心。
- 验收：配置阈值后，模拟值越界自动生成报警并实时展示，可 ack/close。

### Phase 3 — ⑤ Work Order 工单
- 工单模型 + 看板 UI；报警一键建单、派单/接单/反馈流转。
- 验收：从报警建单并走完状态流转。

### Phase 4 — ⑥ RCA + ⑦ Countermeasure
- 5Why/根因记录；对策登记、负责人、截止、跟踪落地。
- 验收：工单可挂 RCA 与对策并跟踪到完成/验证。

### Phase 5 — ⑧ KPI 分析 + ⑨ 长期对策回流
- 趋势/复发/损失分析图；对策回流为阈值/PM/质量参数/作业标准/培训，标记闭环。
- 验收：长期对策可回流并影响后续报警规则，形成持续改善闭环。

### Phase 6 — 打磨与文档
- 权限校验、分页、错误处理、空态/加载态；完善 `docs/prd/close-loop-prd.md`。
- 验收：满足 Rule 5 安全基线，PRD 与实现一致。

---

## 5. 风险与决策点（需用户确认）

1. **报警引擎实现位置**：复用 simulator live 循环 vs 独立后台任务（建议复用，减少复杂度）。
2. **工单状态机粒度**：是否需要 SLA/超时升级（建议先简化，后续扩展）。
3. **权限模型**：当前仅"已认证即可访问"，闭环涉及派单/接单是否需要角色（建议引入轻量角色：viewer/operator/manager）。
4. **KPI 分析与现有 KPI Record 的关系**：是否复用现有月度 KPI 表，还是基于报警/工单聚合新指标（建议两者结合）。

> 以上为方案建议。按 Rule 1，对 rules/skills 的任何沉淀，以及实际编码实现，均需你确认后再执行。
