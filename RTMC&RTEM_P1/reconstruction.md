# ap-pdp 系统改造计划 (Reconstruction Plan)

> 版本：改造设计 v1（第一批：数据来源 + 数据处理/告警架构）
> 编制日期：2026-07-25
> 关联文档：[as-is_function.md](as-is_function.md)（现状基线）

## 0. 本文范围

本文覆盖用户提出的**前两部分**改造需求：

1. **数据来源改造**：从「AWS S3 + CSV 轮询」迁移到「本地 MQTT Data Broker 订阅（Litmus Data Hub + Unified Namespace）」，并支持在系统内创建机器类型/ID 并绑定 topic。
2. **数据处理与告警架构改造**：由 Litmus 在边缘侧完成 IoT 数据处理、告警触发与数据压缩；app 转为「订阅告警 + 按需拉取告警窗口高频数据 + 接收降采样数据入 InfluxDB」。

3. **AWS→本地迁移的最小高可用与数据库备份**：将系统从 AWS(13 容器 + 3 托管服务)迁到工厂本地自托管，并补齐 MySQL 的最小 HA 与备份可靠性(见 §6)。

> 后续批次（本文暂不展开）：SSO 本地开发绕过、多设备前端改造落地、合并回测试环境流程。

---

## ⭐ 改造点速览（TL;DR）

**一句话**：数据链路从「**拉取式批处理**（S3+CSV+解析+中心检测）」→「**订阅式事件驱动**（MQTT+设备映射+边缘检测+按需取数）」；
app 从「**数据加工厂**」退化为「**数据消费者 + 配置管理 + 分析展示**」，整体**净轻量化**，且从 AWS 云端迁移到**本地自托管**。

### 变动点一览表

| 维度 | 现状 (As-Is) | 改造后 (To-Be) | 动作 |
|------|-------------|---------------|------|
| 数据来源 | AWS S3 上的 CSV 文件 | broker 里的 MQTT topic | 🔁 替换 |
| 数据接入 | `xiot-access` 轮询下载 + CSV 解析 | MQTT 订阅 → 按**系统维护的设备 ID/映射**归集 | 🔁 重写为轻量接入 |
| 设备↔数据绑定 | 代码硬编码（EXT3/MIX4/CNP04） | 系统内创建设备 ID + 绑定 topic（DB 驱动） | ➕ 新增 |
| 高频数据处理 | app 内处理 + 全量入 InfluxDB/ES | **移到 Litmus 边缘**；app 不再做高频处理 | ➖ 移除 |
| 告警检测 | `xiot-alarm` Siddhi 中心侧检测 | **Litmus 端检测**（触发 + 恢复） | ➖ 移除 / 迁移 |
| 告警规则 | app 配置 + app 检测 | app 维护规则/阈值 → **下发 Litmus** 检测 | 🔁 改为下发 |
| 数据存储 | 全量高频入 InfluxDB + ES | 降采样常态入库 + 告警窗口按需入库（双 RP） | 🔁 收敛 |
| Elasticsearch | 历史高频检索 | **移除候选**（InfluxDB 承载即可） | ➖ 移除 |
| Kafka | CSV→device 内部总线 | **保留**为内部总线（降低改造面） | ✅ 保留 |
| SSO / 网关 / 系统管理 | Azure AD SAML / 用户/通知/邮件 | 不变 | ✅ 保留 |
| 托管环境 | AWS ECS（云端） | 本地自托管 | 🔁 迁移 |

图例：➕ 新增 · ➖ 移除 · 🔁 替换/改造 · ✅ 保留

### To-Be 极简数据流

```mermaid
flowchart LR
    BROKER[[MQTT Broker<br/>UNS topics]] -->|订阅+设备映射| INGEST[MQTT 接入]
    INGEST -->|内部总线| KFK[[Kafka]] --> DEV[xiot-device]
    RULE[xiot-alarm<br/>规则/阈值维护] -->|下发| BROKER
    BROKER -->|降采样序列| DEV
    BROKER -->|告警/恢复| ALM[告警订阅]
    ALM -->|按窗口拉取| LIT[(Litmus InfluxDB<br/>秒级高频)]
    DEV --> IDB[(app InfluxDB<br/>降采样+告警窗口)]
    ALM --> IDB
```

### ⚠️ 一个关键权衡
复杂度并非消失，而是**从 app 转移到 Litmus**：检测、降采样、恢复判定、高频历史存储都由 Litmus 承担。
因此 app 变轻的代价是**运行时强依赖 Litmus 与 broker 的可靠性**。

---

## 1. 需求合理性评估

### 1.1 总体结论
两部分需求**方向合理、技术可行**，符合现代工业物联网的两大主流范式：

- **UNS（Unified Namespace）+ MQTT** 作为单一事实来源（Single Source of Truth），替代点对点 CSV 拉取，天然支持多类型/多数量机器灵活接入。
- **Edge-first 处理**：把高频数据处理、告警检测、压缩下沉到边缘（Litmus），云/中心侧只保留「告警驱动的高频取数」与「降采样长期存储」，可大幅降低中心存储与带宽压力。

这两点与此前识别的「单设备硬编码 → 多设备」痛点方向一致：**topic ↔ 机器类型/ID 的映射表**正好取代散落在代码里的硬编码。

### 1.2 已确认的关键决策（v1 补充）

| # | 事项 | 决策 |
|---|------|------|
| D1 | **MQTT 载荷格式** | 暂定**自定义 JSON**（待定稿统一 schema）；接入层按 JSON 解析 |
| D2 | **告警规则归属** | **app 维护**告警规则类型与阈值 → 通过 broker **下发给 Litmus** → Litmus 调用其内置报警程序 + app 下发阈值执行检测 |
| D3 | **告警生命周期** | 告警**触发与恢复均由 Litmus 检测**：触发信号、恢复（结束）信号都发到 broker，app 订阅接收 |
| D4 | **Litmus 历史接口** | Litmus InfluxDB 提供**数天保留的秒级高频数据查询接口**，供 app 按告警窗口拉取 |
| D5 | **app 内部高频处理** | app **不再做高频数据处理/整合**；相关能力（含 ES 高频检索）作为移除候选 |
| D6 | **Kafka 内部总线** | 见 §1.4 建议（倾向保留以降低改造风险） |

### 1.3 仍待明确

| # | 事项 | 建议 |
|---|------|------|
| Q1 | **UNS 主题层级规范** | 采用 ISA-95 层级：`enterprise/site/area/line/cell/<metric>`，机器 ID 对应某一层 |
| Q2 | **JSON 载荷 schema** | 定义统一字段：机器标识、metric、value、时间戳、质量码等 |
| Q3 | **规则下发协议** | app→Litmus 的规则/阈值下发 topic 与消息格式（含规则类型枚举、阈值、生效机器） |
| Q4 | **告警消息可靠性** | MQTT QoS≥1 + 持久会话（cleanSession=false），触发/恢复均需可靠送达 |
| Q5 | **降采样契约** | 与 Litmus 约定粒度（1min/15min）与聚合函数（均值等），app 侧只按契约入库 |
| Q6 | **告警窗口大小** | 统一 ±5min 还是按告警类型区分 |

### 1.4 潜在风险与建议
- **Kafka 去留（建议保留）**：新数据经 MQTT 进入后，建议 `xiot-ingest → Kafka → xiot-device` 保留内部总线，使下游消费逻辑基本不动、保留缓冲/回放能力、改造风险最低；后续可再评估直连 MQTT 极简化。
- **双分辨率数据一致性**：InfluxDB 中同时存在「连续降采样序列」与「告警窗口高频突发序列」，需用不同 measurement / retention policy 区分，避免混淆分析。
- **告警窗口取数的时序竞态**：告警到达 → 拉取高频数据，若 Litmus InfluxDB 尚未落全该窗口数据，可能取不全；需定义「延迟等待 + 窗口重取」策略。
- **规则单一归属**：规则由 app 维护、Litmus 执行，避免双写漂移；需保证下发的原子性与版本一致。
- **无 schema 强约束的 JSON 载荷**会把「脏数据治理」压力转移到接入层。

---

## 2. Part 1 — 数据来源改造（S3/CSV → MQTT/UNS）

### 2.1 现状回顾
- `xiot-access` 周期性从 S3 下载 CSV → `UnifiedCsvParser` 按文件名识别 `CsvType`（写死 EXT3/MIX4/CNP04）→ `DataProcessor` 组装（写死 equipmentName）→ 发 Kafka `property-post-send` → `xiot-device` 消费落 InfluxDB/ES。
- 机器类型/ID、文件名模式、设备属性均**硬编码**。

### 2.2 目标架构

```mermaid
flowchart LR
    subgraph Edge[工厂边缘 - Litmus Data Hub]
        MACH[各类机器/PLC/传感器]
        BROKER[[MQTT Broker<br/>Unified Namespace]]
        MACH --> BROKER
    end

    subgraph App[本地自托管 app]
        ING[新增: xiot-ingest<br/>MQTT 订阅 + 解码 + 映射]
        MAP[(机器/Topic 映射表<br/>machine_type / machine_id / topic)]
        KFK[[Kafka 内部总线]]
        DEV[xiot-device<br/>消费入库]
        INFLUX[(InfluxDB)]
        ING -->|按映射解析| KFK
        MAP -. 驱动 .-> ING
        KFK --> DEV --> INFLUX
    end

    BROKER -->|subscribe topics| ING
```

### 2.3 关键改造点

**① 新增数据接入模块（替代 `xiot-access`）**
- 建议新建 `xiot-ingest`（或在 `xiot-access` 内新增 MQTT profile，逐步替换 S3 逻辑）。
- 技术选型：Eclipse Paho / Spring Integration MQTT（注：`xiot-system` 已有 MQTT 使用先例 `MqttConfig`，可复用经验）。若为 Sparkplug B，引入 `tahu` 库解码。
- 职责：订阅 UNS topic（通配符）→ 解码载荷 → 依据映射表定位 machine_type/machine_id → 组装为现有 `PropertyPostMessage` 格式 → 发 Kafka（保持下游不变）。

**② 机器↔Topic 映射模型（去硬编码的核心）**
- 复用/扩展现有 `equipment_configuration` 表，新增字段：

| 字段 | 说明 |
|------|------|
| `machine_type` | 机器类型（如 EXT / MIX / MIXER） |
| `machine_id` | 机器实例 ID |
| `mqtt_topic` | 绑定的 UNS topic（支持层级/通配） |
| `payload_format` | 载荷格式（SPARKPLUG_B / JSON） |
| `metric_mapping` | 载荷字段 → 内部属性的映射（JSON） |
| `is_active` | 是否启用 |

- 前端在「配置管理 > 数据配置」中提供「创建机器类型/ID → 绑定 topic → 配置字段映射」的界面（扩展现有 `views/config/dataConfig`）。

**③ 移除/停用 S3 相关逻辑**
- `S3Config`、`S3Service`、`AssumeRoleCredentialsProvider`、`ReadCsvSendKafka` 的 S3 分支、`UnifiedCsvParser` 的 `CsvType` 硬编码枚举随之退役（可保留本地 CSV 作为离线回放/测试工具）。
- 相关配置 `gty.aws.s3.*`、`s3.paths.*` 移除。

**④ 配置项（新增，进本地 Nacos / 配置文件）**
```yaml
mqtt:
  broker: tcp://<litmus-broker-host>:1883
  clientId: xiot-ingest
  username: <user>
  password: <secret>          # 使用密钥管理，勿硬编码
  qos: 1
  cleanSession: false          # 持久会话，避免漏消息
  topics:                      # 或全部由映射表动态订阅
    - "enterprise/+/+/+/+/#"
uns:
  payload-format: JSON         # v1 暂定自定义 JSON（待定稿统一 schema）
```

### 2.4 改造收益
- 实时订阅取代分钟级轮询，延迟从「周期」降到「秒级」。
- 新增机器 = 建一条映射记录，**无需改代码**。
- 数据源与云 S3 解耦，支持本地自托管。

---

## 3. Part 2 — 数据处理与告警架构改造（Edge-first）

### 3.1 现状回顾
- 全量 IoT 数据落 InfluxDB（`xiot-device`）。
- 告警由 `xiot-alarm` 消费数据流、用 Siddhi/规则在中心侧检测。

### 3.2 目标架构

```mermaid
flowchart TB
    subgraph App[本地 app]
        RULE[告警规则/阈值维护<br/>xiot-alarm]
        ASUB[告警/恢复订阅器]
        PULL[高频取数器<br/>查询 Litmus InfluxDB]
        DSUB[降采样订阅器]
        INFLUX[(app InfluxDB)]
        ALMDB[(告警库 MySQL)]
    end

    subgraph Litmus[Litmus 边缘]
        PROC[内置报警程序<br/>数据处理 + 告警/恢复检测]
        LTSDB[(Litmus InfluxDB<br/>数天秒级高频)]
        DS[降采样: 1min/15min]
    end

    RULE -->|下发规则+阈值| RBK[[MQTT: rule topic]] --> PROC
    PROC --> LTSDB
    PROC --> DS
    PROC -->|告警/恢复事件| ABK[[MQTT: alarm/recovery topic]]
    DS -->|降采样序列| DBK[[MQTT: downsampled topic]]
    ABK --> ASUB
    ASUB --> ALMDB
    ASUB -->|触发时| PULL
    PULL -->|查询告警窗口| LTSDB
    PULL --> INFLUX
    DBK --> DSUB --> INFLUX
```

### 3.3 三条数据/控制路径

**路径 C — 规则下发（控制面，app → Litmus）**
1. app（`xiot-alarm`）维护告警规则类型与阈值。
2. 规则/阈值变更时，通过 broker 的规则 topic 下发给 Litmus。
3. Litmus 接收后，调用其内置报警程序 + app 下发的阈值执行检测。
4. 规则为单一归属（app 维护、Litmus 执行），避免双写漂移。

**路径 A — 非告警数据（常态、大流量）**
1. Litmus 直接把高频数据压缩为 1min / 15min 聚合（均值等）。
2. 聚合序列发布到 MQTT 降采样 topic。
3. app 订阅后写入 InfluxDB（**降采样 measurement / 长保留 RP**）。

**路径 B — 告警与恢复（事件驱动、小流量高价值）**
1. Litmus 触发告警 → 告警事件发布到 MQTT 告警 topic（含 machine_id、告警类型、时间戳、窗口建议）。
2. app 告警订阅器收到 → 写入告警库（沿用 `xiot-alarm` 的告警记录表），状态置为「告警中」。
3. app 高频取数器按「告警时间 ± 窗口」从 **Litmus InfluxDB 秒级查询接口**拉取高频原始数据。
4. 拉取到的高频数据写入 InfluxDB（**高频 measurement / 短保留 RP**），供详细分析（`views/analyse/faultSnapshot` 故障快照）。
5. Litmus 检测到恢复 → 恢复（结束）信号发布到 broker → app 订阅收到后更新告警记录状态为「已恢复」并记录恢复时间。

### 3.4 关键改造点

**① `xiot-alarm` 角色转变（已定）**
- 从「中心侧 Siddhi 检测引擎」→「规则管理 + 规则下发 + 告警/恢复订阅 + 记录 + 通知」。
- **规则管理**：保留前端 `alertConfig` 作为规则类型/阈值维护入口（单一归属 app）。
- **规则下发**：新增下发适配器，将规则/阈值通过 broker 规则 topic 推送到 Litmus。
- **检测退役**：中心侧 Siddhi/规则检测逻辑及 `alarm-siddhi-input/output` 数据流退役（检测在 Litmus 执行）。
- **告警/恢复**：订阅 broker 的告警与恢复信号，维护告警记录的完整生命周期（告警中 → 已恢复），并联动 `xiot-system` 通知/邮件。

**② `xiot-device` 存储策略调整**
- InfluxDB 建立**双 measurement + 双 retention**：
  - `downsampled_*`：连续降采样，长保留（如 1~2 年）。
  - `hifreq_alarm_*`：告警窗口高频，短保留（如 30~90 天）。
- 移除「全量高频入库」逻辑，改为「降采样常态入库 + 告警窗口按需入库」。
- **移除 app 内部高频数据处理/整合**（高频处理全部在 Litmus 边缘完成）；
  据此 **Elasticsearch 历史高频检索作为移除候选**——降采样 + 告警窗口数据由 InfluxDB 承载即可，ES 是否保留见 §5。

**③ 新增规则下发 / 告警订阅 / 取数编排组件**
- 规则下发适配器：监听 app 规则变更 → 序列化为 Litmus 约定格式 → 发布到 broker 规则 topic。
- 告警/恢复订阅器（MQTT，QoS≥1，持久会话），维护告警生命周期。
- 高频取数器：调用 Litmus InfluxDB 秒级查询接口，含「延迟等待 + 重试补窗」策略，避免取数早于数据落地。

**④ 配置项（新增）**
```yaml
alarm-rule-publish:
  topic: "enterprise/+/+/+/+/rule"       # app → Litmus 规则/阈值下发
  qos: 1
alarm-ingest:
  alarm-topic: "enterprise/+/+/+/+/alarm"        # 告警触发
  recovery-topic: "enterprise/+/+/+/+/recovery"  # 告警恢复
  qos: 1
  cleanSession: false
litmus-historian:
  base-url: http://<litmus-host>/api/query        # 秒级高频查询
  query-window-before: 5m     # 告警前
  query-window-after: 5m      # 告警后
  fetch-delay: 30s            # 等待边缘落数
  retry: 3
influx:
  downsampled-retention: 730d
  hifreq-retention: 90d
```

### 3.5 改造收益
- 中心侧 InfluxDB 存储量与写入压力大幅下降（只存降采样 + 告警窗口）。
- 告警实时性由边缘保证，取数按需，分析数据聚焦高价值窗口。
- 移除 ES 与 app 内高频处理后，运维组件更少、架构更轻。

---

## 4. 影响矩阵（模块级）

| 模块 | 变化 | 说明 |
|------|------|------|
| `xiot-access` | **重构/替换** | S3+CSV 退役，新增 `xiot-ingest` MQTT 接入（或内部替换） |
| `xiot-device` | **调整** | 存储策略改双分辨率；新增降采样订阅入库；新增告警窗口高频入库 |
| `xiot-alarm` | **重定位** | 检测下沉 Litmus；转为规则维护+下发、告警/恢复订阅、记录、通知 |
| `xiot-system` | 基本不变 | 通知/邮件/MQTT 既有能力可复用 |
| `xiot-oauth` / `xiot-gateway` | 不变 | SSO/网关不受本次改造影响 |
| 前端 `config/dataConfig` | **扩展** | 新增机器类型/ID + topic 绑定 + 字段映射界面 |
| 前端 `alertConfig` | 保留+增强 | 作为规则/阈值维护入口，新增「下发 Litmus」动作 |
| 前端 `analyse/faultSnapshot` | 增强 | 基于告警窗口高频数据做详细分析 |
| InfluxDB | 调整 | 双 measurement + 双 retention |
| Elasticsearch | **移除候选** | app 不再做高频检索/整合，降采样+告警窗口由 InfluxDB 承载 |
| Kafka | 保留 | 作为接入→设备的内部总线，降低改造面 |
| AWS S3 / STS | **移除** | 不再作为数据源 |

---

## 5. 决策状态与待办

### 已确认（本轮）
- ✅ 载荷格式：暂定自定义 JSON。
- ✅ 告警规则：app 维护 + 下发 Litmus，Litmus 执行检测。
- ✅ 告警生命周期：触发与恢复均由 Litmus 检测并发信号，app 订阅。
- ✅ Litmus 提供数天秒级高频查询接口。
- ✅ app 移除内部高频数据处理/整合。

### 我的建议（待你确认）
- **Kafka（Q6）**：**建议保留**为内部总线。理由：下游 `xiot-device` 消费逻辑基本不动、保留缓冲与回放能力、改造风险最低；后续如需极简可再评估直连 MQTT。
- **Elasticsearch**：**建议移除**（或降级为可选）。app 不再做高频检索，降采样+告警窗口数据由 InfluxDB 承载即可。

### 仍待明确
1. UNS 主题层级规范（ISA-95 层级 + 机器 ID 所在层）。
2. 自定义 JSON 载荷统一 schema。
3. app→Litmus 规则下发 topic 与消息格式（规则类型枚举、阈值、生效机器）。
4. 告警/恢复消息可靠性策略（QoS≥1 + 持久会话）。
5. 降采样契约（粒度 1min/15min + 聚合函数）。
6. 告警窗口大小（统一 ±5min 或按类型区分）。

---

## 6. Part 3 — AWS→本地迁移：最小 HA 与数据库备份

### 6.1 现状云拓扑（迁移基线）
- 云端共 **13 个容器（ECS Fargate）** + **3 个 AWS 托管服务**。
- **容器（13）**：应用层 7（gateway / oauth / system / device / alarm / access / front）+ 组件层 6（nacos / seata / emqx / elasticsearch / influxdb / grafana）。
- **托管（非容器）**：MySQL → RDS、Redis → ElastiCache、Kafka → MSK。
- 迁到本地后，这 3 个托管服务**失去 AWS 自带的 HA / 备份 / 故障切换**，必须在本地自行补齐——这正是本 Part 的重点。

### 6.2 关键前提：边缘缓冲大幅降低 HA 负担
改造后为 edge-first：Litmus 在边缘**缓存数天高频数据**并完成降采样/告警。因此中心 app **短暂宕机不丢数据**（恢复后可补拉），**无需对每个组件都做重集群**——按“数据丢不得的程度”分层投入即可，兼顾可靠性与成本。

### 6.3 分层 HA 策略（按“丢不得”程度投入）

| 层级 | 组件 | 丢失影响 | 策略 |
|------|------|---------|------|
| **T1 关键** | MySQL（业务数据 + Nacos 配置） | 丢了=系统废 | 主从复制 + 自动故障切换 + 每日备份 + 异地副本 |
| **T2 可重建** | Redis、Kafka、InfluxDB（降采样） | 可从边缘重灌 | 单节点 + 定时备份，依赖 Litmus 补数据 |
| **T3 无状态** | gateway/oauth/system/device/alarm/front | 无持久数据 | 多副本自愈，天然易 HA |

### 6.4 硬件地基（HA 的前提）
软件 HA 必须建立在冗余硬件上，最小要求：
- **≥2~3 台物理机/VM**（单机无论如何配都不是 HA）。
- 每台：**RAID 磁盘** + **双电源/UPS** + 冗余网络。
- 一台独立**备份存储（NAS/SAN）**。

### 6.5 编排：docker-compose → 轻量 Kubernetes
- 开发用 docker-compose 即可；**生产 HA 不要用 compose**（单机、无自愈）。
- 采用 **k3s / RKE2**（轻量级 K8s，适合工厂几台机器）：
  - 无状态应用服务 → 多副本（replicas≥2）+ 节点故障自动重调度，**HA 近乎白送**。
  - 有状态存储 → StatefulSet + PersistentVolume，或放集群外专机跑。

### 6.6 MySQL —— 本 Part 重点（T1）
- **HA**：MySQL InnoDB Cluster（Group Replication）+ MySQL Router 自动切换；或 Galera / Percona XtraDB Cluster（3 节点）。
- **备份**：每日 `mysqldump`（逻辑）+ 定期 Percona XtraBackup（物理）+ **开 binlog** 做时间点恢复（PITR）；备份落 NAS 并**异地/云再存一份**（3-2-1 原则）。
- **Nacos 配置**存于 MySQL，被一并备份；**额外建议**把 Nacos 配置导出成文件纳入 git（GitOps），多一层保险。

### 6.7 其它组件
- **Nacos**：3 节点集群模式，后端指向 HA MySQL。
- **Redis**：要 HA 上 Sentinel（3 哨兵）；多为缓存，单节点 + RDB/AOF 快照通常够。
- **Kafka**：要 HA 用 3 broker + 副本因子≥3（KRaft 免 ZooKeeper）；否则单节点靠边缘重发。
- **InfluxDB**：OSS 版不支持集群（集群为企业版）→ 单节点 + 定时 `influxd backup`，真源在 Litmus。

### 6.8 备份策略（3-2-1）

| 数据 | 备份方式 | 频率 | 保留/异地 |
|------|---------|------|-----------|
| MySQL（业务 + Nacos 配置） | mysqldump + XtraBackup + binlog | 每日全量 + 持续 binlog | NAS + 异地/云 |
| Nacos 配置（额外） | 导出成 yaml 进 git | 每次变更 | git 远端 |
| Redis | RDB/AOF 快照 | 每日 | NAS |
| InfluxDB（降采样） | influxd backup | 每日 | NAS |
| Kafka | 依赖副本 + 保留策略（一般不单独备份） | - | - |

> 3-2-1 原则：至少 3 份副本、2 种介质、1 份异地。

### 6.9 最小可用 HA 蓝图（务实版）
1. **3 台机器** + RAID + UPS + 一台 NAS。
2. **k3s 集群**跑无状态应用服务（多副本自愈）。
3. **MySQL 主从 + 自动切换**，每日备份到 NAS + 异地。
4. **Nacos 3 节点**接 HA MySQL。
5. **Redis / Kafka / InfluxDB 单节点 + 定时备份**，依赖 Litmus 边缘补数据。
6. **Grafana + Prometheus** 监控各组件健康、磁盘、复制延迟并告警。

> 目标：扛住“任意单点故障不停服 + 数据可恢复”，又不至于每个组件都做重集群，成本可控。

### 6.10 待确认（用于定档 HA 级别）
1. **RTO**（可容忍停机时长）与 **RPO**（可容忍丢数窗口）目标值。
2. 工厂能提供的机器/节点数量。
3. MySQL 走**主从（够用）**还是 **InnoDB Cluster（更强）**——取决于 1、2。

---

*本文为改造设计草案，聚焦「数据来源」「数据处理/告警架构」「AWS→本地迁移的最小 HA 与备份」三部分。确认开放决策后，将细化为可执行的分阶段实施计划（含接口契约、表结构 DDL、配置清单与迁移步骤）。*
