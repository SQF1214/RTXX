# ap-pdp 系统现状说明文档 (As-Is)

> 版本：现状快照 · 编制日期：2026-07-25
> 适用系统：ap-pdp（IoT 生产数据平台，Goodyear RTMC & RTEM）

## 1. 文档目的

本文档描述 ap-pdp 系统**当前（As-Is）**的架构、技术组件、数据流与业务功能，
作为后续「AI 工程化改造 / 本地开发 / 单设备→多设备」工作的基线参考。

---

## 2. 系统概述

ap-pdp 是一套面向轮胎生产工厂的 **工业物联网（IIoT）数据采集、监控与告警平台**。
系统以 **CSV 文件** 为数据源（生产环境存放于 AWS S3），周期性采集产线设备的
实时监控（RTMC）、能耗（RTEM）、振动（VIBRATION）、压力/PH（EXT3）、
搅拌机电流（ELCM）、批次下片（PLC）等数据，经解析后进入消息与时序存储，
面向工厂人员提供设备监控、数据分析、故障快照与告警通知能力。

**目标用户**：工厂运维/工艺工程师、产线管理人员。
**核心价值**：将分散的产线 CSV 数据统一采集、结构化、可视化，并对异常进行实时告警。

---

## 3. 总体架构

系统采用 **Spring Cloud Alibaba 微服务架构**，以 Nacos 作为配置中心与注册中心，
API 网关统一入口，前端为 Vue.js 单页应用。整体部署于 AWS（ECS）。

```mermaid
flowchart TB
    subgraph Client[前端]
        FE[Vue 2.7 SPA<br/>Nginx]
    end

    subgraph Auth[认证]
        AAD[Azure AD<br/>SAML 2.0 IdP]
    end

    subgraph Gateway[网关层]
        GW[xiot-gateway :7002<br/>Spring Cloud Gateway]
    end

    subgraph Services[微服务]
        OAUTH[xiot-oauth :7011<br/>SSO/OAuth2/JWT]
        SYS[xiot-system :7005<br/>系统/通知/邮件]
        DEV[xiot-device :7006<br/>设备/数据存储]
        ALM[xiot-alarm :7003<br/>告警引擎]
        ACC[xiot-access :16001<br/>CSV采集]
    end

    subgraph Data[数据源与中间件]
        S3[(AWS S3<br/>CSV 文件)]
        KFK[[Kafka]]
        MYSQL[(MySQL 8)]
        REDIS[(Redis)]
        INFLUX[(InfluxDB)]
        ES[(Elasticsearch 7.15)]
        NACOS[(Nacos<br/>配置+注册)]
    end

    FE --> GW
    GW -->|SAML 重定向| OAUTH
    OAUTH <--> AAD
    GW --> SYS & DEV & ALM
    S3 --> ACC
    ACC -->|property-post-send| KFK
    KFK --> DEV
    KFK --> ALM
    DEV --> INFLUX & ES & MYSQL
    ALM --> MYSQL
    SYS -->|SMTP/MS Graph| MAIL[邮件服务器]
    OAUTH & SYS & DEV & ALM & ACC & GW -.-> NACOS
    OAUTH & SYS & DEV & ALM -.-> REDIS
```

---

## 4. 技术栈与组件清单

### 4.1 后端
| 组件 | 版本 | 用途 |
|------|------|------|
| Java | 1.8 | 运行时 |
| Spring Boot | 2.5.2 | 应用框架 |
| Spring Cloud | 2020.0.4 | 微服务框架 |
| Spring Cloud Alibaba | 2.2.6.RELEASE | Nacos 集成 |
| Nacos | 2.2.6 | 配置中心 + 服务注册发现 |
| Spring Cloud Gateway | - | API 网关（WebFlux 反应式） |
| Spring Security OAuth2 + JWT | - | 认证授权 |
| MyBatis-Plus | 3.4.1 | ORM |
| Druid | 1.2.8 | 数据库连接池 |
| ShardingSphere | 4.0.0-RC1 | 分库分表（xiot-system） |
| Spring Kafka | 2.8.0 | 消息队列客户端 |
| AWS SDK for Java | 2.31.8 | S3 / STS（xiot-access） |
| Elasticsearch REST Client | 7.15.0 | 历史数据检索 |
| InfluxDB Java | - | 时序数据存储 |
| Hutool | 5.8.5 | 工具库 |
| Lombok | 1.18.28 | 代码简化 |
| msal4j / microsoft-graph | - | 邮件 OAuth2（可选） |

### 4.2 前端
| 组件 | 版本 | 用途 |
|------|------|------|
| Vue | 2.7.14 | 前端框架 |
| Vue Router | 3.0.6 | 路由 |
| Vuex | 3.1.0 | 状态管理 |
| Element-UI | 2.15.7 | UI 组件库 |
| ECharts | 5.6.0 | 图表可视化 |
| Axios | 0.30.0 | HTTP 客户端 |
| vue-i18n | 8.26.7 | 国际化 |
| Nginx（alpine） | - | 静态托管 + 反向代理 |

### 4.3 中间件与基础设施
| 组件 | 用途 | 使用方 |
|------|------|--------|
| MySQL 8.0.13 | 关系数据（用户、设备配置、告警规则、系统字典） | oauth/device/alarm/system |
| Redis | 缓存 / 会话 / 限流 | gateway/oauth/device/alarm/system |
| Kafka 2.8.0 | 采集数据流转的消息总线 | access(生产)/device/alarm(消费) |
| InfluxDB | 设备时序数据 | device |
| Elasticsearch 7.15 | 历史数据检索与分析 | device |
| Nacos | 配置中心 + 注册中心 | 全部服务 |
| AWS S3 | CSV 数据源存储 | access |
| AWS STS / IAM Role | S3 临时凭证（AssumeRole） | access |
| Azure AD | SSO 身份提供商（SAML 2.0） | oauth |
| Grafana | 可视化仪表板（外部集成） | 前端集成 |

---

## 5. 微服务职责说明

| 服务 | 端口 | 应用名 | 职责 |
|------|------|--------|------|
| **xiot-gateway** | 7002 | xiot-gateway | 统一 API 入口；JWT 校验、路由转发、限流、XSS/URL 白名单 |
| **xiot-oauth** | 7011 | xiot-oauth | SSO（SAML 2.0 对接 Azure AD）、OAuth2 令牌签发、JWT 增强 |
| **xiot-access** | 16001 | xiot-access-srv | 从 S3/本地读取 CSV → 解析 6 类数据 → 发送到 Kafka |
| **xiot-device** | 7006 | xiot-device-srv | 消费 Kafka 数据 → 存 InfluxDB/ES；设备/产品/属性管理（双数据源） |
| **xiot-alarm** | 7003 | xiot-alarm-srv | 消费数据流，基于规则/Siddhi 引擎进行告警检测与数据中断检测 |
| **xiot-system** | 7005 | xiot-system-srv | 系统管理（用户/角色/部门/字典/日志）、通知/邮件/MQTT（双数据源） |

**服务依赖（Feign）**：oauth→system；device→system、alarm。
**建议启动顺序**：oauth → system → gateway → device → alarm → access。

---

## 6. 核心数据流（采集链路）

```
CSV 文件（S3 / 本地）
  → xiot-access: S3Service 下载 → UnifiedCsvParser 解析
    （按文件名识别 CsvType：RTMC/RTEM/VIBRATION/EXT3/ELCM/PLC）
  → DataProcessor 组装设备属性 → PropertyPostMessage
  → Kafka topic: property-post-send
  → xiot-device: DataConsumer 消费
    → InfluxDB（时序值） + Elasticsearch（检索） + MySQL（元数据）
  → xiot-alarm: 消费告警输入 → 规则检测 → 告警记录 / 通知
  → xiot-system: 邮件（SMTP / MS Graph）/ MQTT 通知
```

**采集周期**（`gty.period.*`，单位分钟）：ELCM 5、RTEM 10、EXT3 15、RTMC 15、PLC 10、VIB 5。

**主要 Kafka Topic**：
- `property-post-send`（access→device，设备属性上报）
- `alarm-siddhi-input` / `alarm-siddhi-output`（告警引擎）
- `gw_msg_to_plat`、`xiot_device_status`（网关/设备状态→system）

---

## 7. 业务功能模块（前端）

| 模块 | 页面路径 | 业务功能 |
|------|----------|----------|
| **登录** | `views/login` | 通过网关跳转 Azure AD SSO 登录 |
| **设备监控** | `views/equipment/ext`、`equipment/mix` | EXT3（挤出）、MIX4（搅拌）设备实时监控看板 |
| **数据分析** | `views/analyse`（RTMC、RTEM、logAnalyse、faultSnapshot） | 实时监控分析、能耗分析、日志分析、故障快照回溯 |
| **告警管理** | `views/alert`（currentAlert、historyAlert、alertAnalyse） | 当前告警、历史告警、告警分析 |
| **配置管理** | `views/config`（dataConfig、alertConfig、analyseCardConfig、noticeConfig） | 设备数据配置、告警规则配置、分析卡片配置、通知配置 |
| **系统管理** | `views/system`（user、role、department、dictionary、log、message、workTeam、blacklist、rtemConfig、audioConfig） | 用户/角色/部门/字典/日志/消息/班组/黑名单/RTEM配置/告警音配置 |
| **租户管理** | `views/tenantManage` | 多租户管理 |

---

## 8. 对外集成与安全

- **SSO**：xiot-oauth 通过 **SAML 2.0** 对接 **Azure AD**（Tenant `939e8966-...`）；
  同时提供 OAuth2 令牌服务（支持 password / refresh_token grant），签发 JWT，网关统一校验。
- **邮件**：xiot-system 支持两种方式——标准 **SMTP**（`spring-boot-starter-mail`）或
  **Microsoft Graph API**（msal4j + microsoft-graph，OAuth2 授权）。
- **数据源**：xiot-access 通过 **AWS SDK v2** 访问 S3；生产环境用 **IAM Role + STS AssumeRole**
  获取临时凭证（1 小时有效、提前 5 分钟刷新），开发环境用 DefaultCredentialsProvider。
- **配置安全现状（风险提示）**：
  - JWT 密钥库密码在代码中硬编码；
  - Azure Client Secret 在 Nacos 明文存储；
  - 建议后续迁移到密钥管理服务 / 环境变量。

---

## 9. 部署与环境

- **配置管理**：所有连接与业务配置集中在 **Nacos 配置中心**
  （namespace `8d6574b9-3cb5-47d4-b01f-47635731684c`，group `pre`，yaml 格式）；
  各服务本地 `bootstrap.yml` 仅保存 Nacos 连接信息。
- **Spring Profile**：Docker 默认 `--spring.profiles.active=pre`；另有 `dev`/`pre` 配置文件。
- **容器化**：每个后端服务独立 Dockerfile（alpine + OracleJRE8，非 root 用户）；
  前端为 Nginx 镜像，静态文件位于 `/opt/xiot-v2/front`。
- **前端接入**：dev 端口 9528，代理 `VUE_APP_BASE_API`(=`/iot-api`) 到网关 `:7002`；
  生产由 Nginx 反向代理到网关。
- **云平台**：AWS ECS（容器通过 ECS Metadata 获取 PRIVATE_IP 注册到 Nacos）。

---

## 10. 当前局限（现状约束）

1. **仅支持单台设备配置**：设备标识（如 `EXTRU03`/`MIXER04`）与 CSV 文件名模式
   （`EXT3`/`MIX4`/`CNP04`）在多处**硬编码**：
   - `UnifiedCsvParser.CsvType` 枚举写死文件名模式；
   - `DataProcessor` 写死 `equipmentName`/`equipmentPartName`；
   - 告警 `AlarmDataAnalysisMapper` SQL 与 `AlarmDetectionJob` 写死 `EXTRU03`；
   - 前端 `equipment/ext`、`equipment/mix` 路由写死。
   - 注：数据库表 `equipment_configuration` 已支持多条记录，但应用层未充分利用。
2. **数据源与 S3 强耦合**：`ReadCsvSendKafka.readFromS3` 为硬编码布尔（虽已有本地路径配置）。
3. **无数据库初始化脚本**：仓库内未包含建表 SQL，schema 依赖环境已存在的库。
4. **配置全部依赖 Nacos**：脱离云端 Nacos 无法独立启动。

---

*本文档为现状（As-Is）基线，不含改造方案。改造设计见后续 To-Be 文档。*
