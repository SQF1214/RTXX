# ap-pdp System As-Is Documentation

> Version: current-state snapshot · Date: 2026-07-25
> System: ap-pdp (IoT production data platform, Goodyear RTMC & RTEM)

## 1. Purpose

This document describes the **current (As-Is)** architecture, technical components, data flows,
and business functions of the ap-pdp system. It serves as the baseline reference for the
subsequent "AI engineering changes / local development / single-device → multi-device" work.

---

## 2. System Overview

ap-pdp is an **Industrial IoT (IIoT) data acquisition, monitoring, and alarming platform** for tire
manufacturing plants. The system uses **CSV files** as its data source (stored in AWS S3 in production),
periodically collecting production-line equipment data such as real-time monitoring (RTMC), energy
consumption (RTEM), vibration (VIBRATION), pressure/PH (EXT3), mixer current (ELCM), and batch-off (PLC).
The data is parsed and fed into messaging and time-series storage, providing plant staff with equipment
monitoring, data analysis, fault snapshots, and alarm notifications.

**Target users**: plant operations/process engineers, production-line managers.
**Core value**: unify, structure, and visualize scattered production-line CSV data, and raise real-time alarms on anomalies.

---

## 3. Overall Architecture

The system uses a **Spring Cloud Alibaba microservices architecture**, with Nacos as the configuration and
registry center, a unified API gateway as the entry point, and a Vue.js single-page application as the frontend.
It is deployed on AWS (ECS).

```mermaid
flowchart TB
    subgraph Client[Frontend]
        FE[Vue 2.7 SPA<br/>Nginx]
    end

    subgraph Auth[Authentication]
        AAD[Azure AD<br/>SAML 2.0 IdP]
    end

    subgraph Gateway[Gateway Layer]
        GW[xiot-gateway :7002<br/>Spring Cloud Gateway]
    end

    subgraph Services[Microservices]
        OAUTH[xiot-oauth :7011<br/>SSO/OAuth2/JWT]
        SYS[xiot-system :7005<br/>System/Notify/Email]
        DEV[xiot-device :7006<br/>Device/Data Storage]
        ALM[xiot-alarm :7003<br/>Alarm Engine]
        ACC[xiot-access :16001<br/>CSV Ingestion]
    end

    subgraph Data[Data Source & Middleware]
        S3[(AWS S3<br/>CSV files)]
        KFK[[Kafka]]
        MYSQL[(MySQL 8)]
        REDIS[(Redis)]
        INFLUX[(InfluxDB)]
        ES[(Elasticsearch 7.15)]
        NACOS[(Nacos<br/>Config+Registry)]
    end

    FE --> GW
    GW -->|SAML redirect| OAUTH
    OAUTH <--> AAD
    GW --> SYS & DEV & ALM
    S3 --> ACC
    ACC -->|property-post-send| KFK
    KFK --> DEV
    KFK --> ALM
    DEV --> INFLUX & ES & MYSQL
    ALM --> MYSQL
    SYS -->|SMTP/MS Graph| MAIL[Mail Server]
    OAUTH & SYS & DEV & ALM & ACC & GW -.-> NACOS
    OAUTH & SYS & DEV & ALM -.-> REDIS
```

---

## 4. Technology Stack & Component Inventory

### 4.1 Backend
| Component | Version | Purpose |
|-----------|---------|---------|
| Java | 1.8 | Runtime |
| Spring Boot | 2.5.2 | Application framework |
| Spring Cloud | 2020.0.4 | Microservices framework |
| Spring Cloud Alibaba | 2.2.6.RELEASE | Nacos integration |
| Nacos | 2.2.6 | Config center + service registry/discovery |
| Spring Cloud Gateway | - | API gateway (reactive WebFlux) |
| Spring Security OAuth2 + JWT | - | Authentication & authorization |
| MyBatis-Plus | 3.4.1 | ORM |
| Druid | 1.2.8 | DB connection pool |
| ShardingSphere | 4.0.0-RC1 | Sharding (xiot-system) |
| Spring Kafka | 2.8.0 | Message queue client |
| AWS SDK for Java | 2.31.8 | S3 / STS (xiot-access) |
| Elasticsearch REST Client | 7.15.0 | Historical data retrieval |
| InfluxDB Java | - | Time-series storage |
| Hutool | 5.8.5 | Utility library |
| Lombok | 1.18.28 | Code simplification |
| msal4j / microsoft-graph | - | Email OAuth2 (optional) |

### 4.2 Frontend
| Component | Version | Purpose |
|-----------|---------|---------|
| Vue | 2.7.14 | Frontend framework |
| Vue Router | 3.0.6 | Routing |
| Vuex | 3.1.0 | State management |
| Element-UI | 2.15.7 | UI component library |
| ECharts | 5.6.0 | Chart visualization |
| Axios | 0.30.0 | HTTP client |
| vue-i18n | 8.26.7 | Internationalization |
| Nginx (alpine) | - | Static hosting + reverse proxy |

### 4.3 Middleware & Infrastructure
| Component | Purpose | Used by |
|-----------|---------|---------|
| MySQL 8.0.13 | Relational data (users, device config, alarm rules, system dictionaries) | oauth/device/alarm/system |
| Redis | Cache / session / rate limiting | gateway/oauth/device/alarm/system |
| Kafka 2.8.0 | Message bus for the ingestion data flow | access (produce)/device/alarm (consume) |
| InfluxDB | Device time-series data | device |
| Elasticsearch 7.15 | Historical data retrieval & analysis | device |
| Nacos | Config center + registry | all services |
| AWS S3 | CSV data source storage | access |
| AWS STS / IAM Role | S3 temporary credentials (AssumeRole) | access |
| Azure AD | SSO identity provider (SAML 2.0) | oauth |
| Grafana | Visualization dashboards (external integration) | frontend integration |

---

## 5. Microservice Responsibilities

| Service | Port | App name | Responsibility |
|---------|------|----------|----------------|
| **xiot-gateway** | 7002 | xiot-gateway | Unified API entry; JWT validation, routing, rate limiting, XSS/URL allowlist |
| **xiot-oauth** | 7011 | xiot-oauth | SSO (SAML 2.0 with Azure AD), OAuth2 token issuance, JWT enhancement |
| **xiot-access** | 16001 | xiot-access-srv | Read CSV from S3/local → parse 6 data types → send to Kafka |
| **xiot-device** | 7006 | xiot-device-srv | Consume Kafka data → store to InfluxDB/ES; device/product/property management (dual data source) |
| **xiot-alarm** | 7003 | xiot-alarm-srv | Consume data stream, alarm detection & data-interruption detection via rules/Siddhi engine |
| **xiot-system** | 7005 | xiot-system-srv | System management (users/roles/departments/dictionaries/logs), notification/email/MQTT (dual data source) |

**Service dependencies (Feign)**: oauth→system; device→system, alarm.
**Recommended startup order**: oauth → system → gateway → device → alarm → access.

---

## 6. Core Data Flow (Ingestion Pipeline)

```
CSV files (S3 / local)
  → xiot-access: S3Service download → UnifiedCsvParser parse
    (identify CsvType by filename: RTMC/RTEM/VIBRATION/EXT3/ELCM/PLC)
  → DataProcessor assembles device properties → PropertyPostMessage
  → Kafka topic: property-post-send
  → xiot-device: DataConsumer consumes
    → InfluxDB (time-series values) + Elasticsearch (retrieval) + MySQL (metadata)
  → xiot-alarm: consume alarm input → rule detection → alarm records / notifications
  → xiot-system: email (SMTP / MS Graph) / MQTT notifications
```

**Ingestion periods** (`gty.period.*`, minutes): ELCM 5, RTEM 10, EXT3 15, RTMC 15, PLC 10, VIB 5.

**Main Kafka topics**:
- `property-post-send` (access→device, device property reporting)
- `alarm-siddhi-input` / `alarm-siddhi-output` (alarm engine)
- `gw_msg_to_plat`, `xiot_device_status` (gateway/device status → system)

---

## 7. Business Function Modules (Frontend)

| Module | Page path | Business function |
|--------|-----------|-------------------|
| **Login** | `views/login` | Login via gateway redirect to Azure AD SSO |
| **Equipment monitoring** | `views/equipment/ext`, `equipment/mix` | Real-time monitoring dashboards for EXT3 (extrusion) and MIX4 (mixing) equipment |
| **Data analysis** | `views/analyse` (RTMC, RTEM, logAnalyse, faultSnapshot) | Real-time monitoring analysis, energy analysis, log analysis, fault snapshot replay |
| **Alarm management** | `views/alert` (currentAlert, historyAlert, alertAnalyse) | Current alarms, historical alarms, alarm analysis |
| **Configuration** | `views/config` (dataConfig, alertConfig, analyseCardConfig, noticeConfig) | Device data config, alarm rule config, analysis card config, notification config |
| **System management** | `views/system` (user, role, department, dictionary, log, message, workTeam, blacklist, rtemConfig, audioConfig) | Users/roles/departments/dictionaries/logs/messages/teams/blacklist/RTEM config/alarm-audio config |
| **Tenant management** | `views/tenantManage` | Multi-tenant management |

---

## 8. External Integration & Security

- **SSO**: xiot-oauth integrates with **Azure AD** via **SAML 2.0** (Tenant `939e8966-...`);
  it also provides an OAuth2 token service (supports password / refresh_token grant), issuing JWTs validated by the gateway.
- **Email**: xiot-system supports two methods — standard **SMTP** (`spring-boot-starter-mail`) or
  **Microsoft Graph API** (msal4j + microsoft-graph, OAuth2 authorization).
- **Data source**: xiot-access accesses S3 via **AWS SDK v2**; production uses **IAM Role + STS AssumeRole**
  for temporary credentials (1-hour validity, refreshed 5 minutes early); development uses DefaultCredentialsProvider.
- **Configuration security (risk notes)**:
  - The JWT keystore password is hardcoded in code;
  - The Azure Client Secret is stored in plaintext in Nacos;
  - Recommendation: migrate to a secrets management service / environment variables.

---

## 9. Deployment & Environment

- **Configuration management**: all connection and business configuration is centralized in the **Nacos config center**
  (namespace `8d6574b9-3cb5-47d4-b01f-47635731684c`, group `pre`, YAML format);
  each service's local `bootstrap.yml` only stores the Nacos connection info.
- **Spring profiles**: Docker default `--spring.profiles.active=pre`; `dev`/`pre` config files also exist.
- **Containerization**: each backend service has its own Dockerfile (alpine + OracleJRE8, non-root user);
  the frontend is an Nginx image with static files under `/opt/xiot-v2/front`.
- **Frontend access**: dev port 9528, proxies `VUE_APP_BASE_API` (=`/iot-api`) to the gateway `:7002`;
  production reverse-proxies to the gateway via Nginx.
- **Cloud platform**: AWS ECS (containers obtain PRIVATE_IP via ECS Metadata and register to Nacos).

---

## 10. Current Limitations (As-Is Constraints)

1. **Only a single piece of equipment is supported**: equipment identifiers (e.g., `EXTRU03`/`MIXER04`) and
   CSV filename patterns (`EXT3`/`MIX4`/`CNP04`) are **hardcoded** in multiple places:
   - `UnifiedCsvParser.CsvType` enum hardcodes filename patterns;
   - `DataProcessor` hardcodes `equipmentName`/`equipmentPartName`;
   - Alarm `AlarmDataAnalysisMapper` SQL and `AlarmDetectionJob` hardcode `EXTRU03`;
   - Frontend `equipment/ext`, `equipment/mix` routes are hardcoded.
   - Note: the `equipment_configuration` table already supports multiple rows, but the application layer does not fully leverage it.
2. **Data source tightly coupled to S3**: `ReadCsvSendKafka.readFromS3` is a hardcoded boolean (although local path config already exists).
3. **No database initialization scripts**: the repo contains no schema/DDL SQL; the schema relies on a pre-existing database.
4. **Configuration fully depends on Nacos**: the services cannot start independently without the cloud Nacos.

---

*This document is the As-Is baseline and contains no reconstruction plan. See the To-Be document for the redesign.*
