# ap-pdp System Reconstruction Plan

> Version: reconstruction design v1 (batch 1: data source + data processing/alarm architecture)
> Date: 2026-07-25
> Related document: [as-is_function_en.md](as-is_function_en.md) (current-state baseline)

## 0. Scope

This document covers the **first two parts** of the requested changes:

1. **Data source reconstruction**: migrate from "AWS S3 + CSV polling" to "local MQTT data broker subscription
   (Litmus Data Hub + Unified Namespace)", and support creating machine types/IDs in the system and binding them to topics.
2. **Data processing & alarm architecture reconstruction**: Litmus performs IoT data processing, alarm triggering,
   and data compression at the edge; the app becomes a "subscribe to alarms + on-demand pull of alarm-window
   high-frequency data + ingest downsampled data into InfluxDB" consumer.

3. **Minimal HA and database backup for the AWS→local migration**: migrate the system from AWS (13 containers + 3 managed services)
   to on-prem self-hosting at the factory, and add minimal MySQL HA and backup reliability (see §6).

> Later batches (not covered here): local-dev SSO bypass, multi-device frontend implementation, merge-back-to-test workflow.

---

## ⭐ Change Summary (TL;DR)

**In one sentence**: the data pipeline shifts from "**pull-based batch processing** (S3+CSV+parsing+central detection)"
→ "**subscribe-based event-driven** (MQTT+device mapping+edge detection+on-demand fetch)";
the app degrades from a "**data factory**" to a "**data consumer + configuration manager + analysis/visualization**",
becoming **net lighter**, and migrates from AWS cloud to **local self-hosting**.

### Change Overview Table

| Dimension | As-Is | To-Be | Action |
|-----------|-------|-------|--------|
| Data source | CSV files on AWS S3 | MQTT topics on the broker | 🔁 Replace |
| Data ingestion | `xiot-access` polling download + CSV parsing | MQTT subscription → grouped by **system-maintained device ID/mapping** | 🔁 Rewrite as lightweight ingestion |
| Device↔data binding | Hardcoded in code (EXT3/MIX4/CNP04) | Create device ID + bind topic in system (DB-driven) | ➕ Add |
| High-freq data processing | Processed in app + full ingestion into InfluxDB/ES | **Moved to Litmus edge**; app no longer does high-freq processing | ➖ Remove |
| Alarm detection | `xiot-alarm` Siddhi central detection | **Detection at Litmus** (trigger + recovery) | ➖ Remove / migrate |
| Alarm rules | Configured in app + detected in app | App maintains rules/thresholds → **pushed to Litmus** for detection | 🔁 Change to push |
| Data storage | Full high-freq into InfluxDB + ES | Downsampled continuous ingestion + on-demand alarm-window ingestion (dual RP) | 🔁 Converge |
| Elasticsearch | Historical high-freq retrieval | **Removal candidate** (InfluxDB is sufficient) | ➖ Remove |
| Kafka | CSV→device internal bus | **Kept** as internal bus (reduce change surface) | ✅ Keep |
| SSO / gateway / system mgmt | Azure AD SAML / users/notify/email | Unchanged | ✅ Keep |
| Hosting environment | AWS ECS (cloud) | Local self-hosting | 🔁 Migrate |

Legend: ➕ Add · ➖ Remove · 🔁 Replace/change · ✅ Keep

### To-Be Simplified Data Flow

```mermaid
flowchart LR
    BROKER[[MQTT Broker<br/>UNS topics]] -->|subscribe+device mapping| INGEST[MQTT Ingestion]
    INGEST -->|internal bus| KFK[[Kafka]] --> DEV[xiot-device]
    RULE[xiot-alarm<br/>rule/threshold maintenance] -->|push| BROKER
    BROKER -->|downsampled series| DEV
    BROKER -->|alarm/recovery| ALM[Alarm subscriber]
    ALM -->|pull by window| LIT[(Litmus InfluxDB<br/>second-level high-freq)]
    DEV --> IDB[(app InfluxDB<br/>downsampled+alarm window)]
    ALM --> IDB
```

### ⚠️ A Key Trade-off
Complexity does not disappear — it **moves from the app to Litmus**: detection, downsampling, recovery determination,
and high-frequency historical storage are all handled by Litmus.
Therefore the price of a lighter app is a **runtime hard dependency on the reliability of Litmus and the broker**.

---

## 1. Requirement Feasibility Assessment

### 1.1 Overall Conclusion
Both parts are **directionally sound and technically feasible**, aligning with two mainstream modern IIoT paradigms:

- **UNS (Unified Namespace) + MQTT** as the Single Source of Truth, replacing point-to-point CSV pulling and naturally
  supporting flexible ingestion of multiple types/quantities of machines.
- **Edge-first processing**: pushing high-frequency data processing, alarm detection, and compression down to the edge (Litmus),
  while the central side only keeps "alarm-driven high-frequency fetch" and "downsampled long-term storage", greatly reducing central storage and bandwidth pressure.

Both align with the previously identified "single-device hardcoding → multi-device" pain point: the **topic ↔ machine type/ID mapping table**
precisely replaces the hardcoding scattered across the code.

### 1.2 Confirmed Key Decisions (v1 additions)

| # | Item | Decision |
|---|------|----------|
| D1 | **MQTT payload format** | Tentatively **custom JSON** (unified schema TBD); ingestion layer parses as JSON |
| D2 | **Alarm rule ownership** | **App maintains** alarm rule types and thresholds → **pushed to Litmus** via broker → Litmus invokes its built-in alarm program + app-pushed thresholds to run detection |
| D3 | **Alarm lifecycle** | Both **trigger and recovery are detected by Litmus**: trigger and recovery (end) signals are published to the broker; the app subscribes to receive them |
| D4 | **Litmus historical interface** | Litmus InfluxDB provides a **query interface for second-level high-freq data with a few days of retention**, for the app to pull by alarm window |
| D5 | **App-internal high-freq processing** | The app **no longer does high-freq data processing/integration**; related capabilities (including ES high-freq retrieval) are removal candidates |
| D6 | **Kafka internal bus** | See §1.4 recommendation (lean toward keeping to reduce change risk) |

### 1.3 Still To Be Clarified

| # | Item | Recommendation |
|---|------|----------------|
| Q1 | **UNS topic hierarchy** | Use ISA-95 hierarchy: `enterprise/site/area/line/cell/<metric>`, with machine ID at a certain level |
| Q2 | **JSON payload schema** | Define unified fields: machine identifier, metric, value, timestamp, quality code, etc. |
| Q3 | **Rule push protocol** | app→Litmus rule/threshold push topic and message format (rule type enum, thresholds, target machines) |
| Q4 | **Alarm message reliability** | MQTT QoS≥1 + persistent session (cleanSession=false), with reliable delivery for both trigger and recovery |
| Q5 | **Downsampling contract** | Agree with Litmus on granularity (1min/15min) and aggregation function (mean, etc.); the app only ingests per the contract |
| Q6 | **Alarm window size** | Uniform ±5min or differentiated by alarm type |

### 1.4 Risks & Recommendations
- **Kafka keep-or-drop (recommend keep)**: after new data arrives via MQTT, keeping the internal bus `xiot-ingest → Kafka → xiot-device`
  leaves downstream consumption logic essentially unchanged, preserves buffering/replay, and minimizes change risk; direct-to-MQTT simplification can be reassessed later.
- **Dual-resolution data consistency**: InfluxDB will hold both a "continuous downsampled series" and an "alarm-window high-freq burst series";
  they must be distinguished by different measurement / retention policy to avoid analysis confusion.
- **Timing race in alarm-window fetch**: alarm arrives → pull high-freq data; if Litmus InfluxDB has not yet fully landed the window's data,
  the fetch may be incomplete; a "delay-wait + window re-fetch" strategy is needed.
- **Single rule ownership**: rules are maintained by the app and executed by Litmus, avoiding dual-write drift; push atomicity and version consistency must be ensured.
- **JSON payload without a strict schema** shifts the "dirty-data governance" burden to the ingestion layer.

---

## 2. Part 1 — Data Source Reconstruction (S3/CSV → MQTT/UNS)

### 2.1 Current State
- `xiot-access` periodically downloads CSV from S3 → `UnifiedCsvParser` identifies `CsvType` by filename (hardcoded EXT3/MIX4/CNP04)
  → `DataProcessor` assembles (hardcoded equipmentName) → sends to Kafka `property-post-send` → `xiot-device` consumes and stores to InfluxDB/ES.
- Machine type/ID, filename patterns, and device properties are all **hardcoded**.

### 2.2 Target Architecture

```mermaid
flowchart LR
    subgraph Edge[Factory Edge - Litmus Data Hub]
        MACH[Various machines/PLC/sensors]
        BROKER[[MQTT Broker<br/>Unified Namespace]]
        MACH --> BROKER
    end

    subgraph App[Locally self-hosted app]
        ING[New: xiot-ingest<br/>MQTT subscribe + decode + map]
        MAP[(Machine/Topic mapping table<br/>machine_type / machine_id / topic)]
        KFK[[Kafka internal bus]]
        DEV[xiot-device<br/>consume & store]
        INFLUX[(InfluxDB)]
        ING -->|parse by mapping| KFK
        MAP -. drives .-> ING
        KFK --> DEV --> INFLUX
    end

    BROKER -->|subscribe topics| ING
```

### 2.3 Key Changes

**① New data-ingestion module (replaces `xiot-access`)**
- Recommend creating `xiot-ingest` (or adding an MQTT profile inside `xiot-access` and gradually replacing the S3 logic).
- Technology choice: Eclipse Paho / Spring Integration MQTT (note: `xiot-system` already uses MQTT via `MqttConfig`, so experience can be reused). If Sparkplug B is chosen, add the `tahu` library for decoding.
- Responsibility: subscribe to UNS topics (wildcards) → decode payload → locate machine_type/machine_id via the mapping table → assemble into the existing `PropertyPostMessage` format → send to Kafka (keeping downstream unchanged).

**② Machine↔Topic mapping model (core of de-hardcoding)**
- Reuse/extend the existing `equipment_configuration` table with new fields:

| Field | Description |
|-------|-------------|
| `machine_type` | Machine type (e.g., EXT / MIX / MIXER) |
| `machine_id` | Machine instance ID |
| `mqtt_topic` | Bound UNS topic (supports hierarchy/wildcards) |
| `payload_format` | Payload format (SPARKPLUG_B / JSON) |
| `metric_mapping` | Mapping of payload fields → internal properties (JSON) |
| `is_active` | Whether enabled |

- The frontend provides a "create machine type/ID → bind topic → configure field mapping" UI under "Configuration > Data Config" (extending the existing `views/config/dataConfig`).

**③ Remove/disable S3-related logic**
- `S3Config`, `S3Service`, `AssumeRoleCredentialsProvider`, the S3 branch of `ReadCsvSendKafka`, and the hardcoded `CsvType` enum of `UnifiedCsvParser` are retired (local CSV can be kept as an offline replay/test tool).
- Remove related config `gty.aws.s3.*`, `s3.paths.*`.

**④ Configuration (new, into local Nacos / config files)**
```yaml
mqtt:
  broker: tcp://<litmus-broker-host>:1883
  clientId: xiot-ingest
  username: <user>
  password: <secret>          # Use secrets management; do not hardcode
  qos: 1
  cleanSession: false          # Persistent session to avoid missing messages
  topics:                      # Or fully dynamic subscription driven by the mapping table
    - "enterprise/+/+/+/+/#"
uns:
  payload-format: JSON         # v1 tentatively custom JSON (unified schema TBD)
```

### 2.4 Benefits
- Real-time subscription replaces minute-level polling; latency drops from "period" to "seconds".
- Adding a machine = create one mapping record, **no code change needed**.
- The data source is decoupled from cloud S3, enabling local self-hosting.

---

## 3. Part 2 — Data Processing & Alarm Reconstruction (Edge-first)

### 3.1 Current State
- All IoT data lands in InfluxDB (`xiot-device`).
- Alarms are detected centrally by `xiot-alarm` consuming the data stream via a Siddhi/rules engine.

### 3.2 Target Architecture

```mermaid
flowchart TB
    subgraph App[Local app]
        RULE[Alarm rule/threshold maintenance<br/>xiot-alarm]
        ASUB[Alarm/recovery subscriber]
        PULL[High-freq fetcher<br/>query Litmus InfluxDB]
        DSUB[Downsampled subscriber]
        INFLUX[(app InfluxDB)]
        ALMDB[(Alarm DB MySQL)]
    end

    subgraph Litmus[Litmus Edge]
        PROC[Built-in alarm program<br/>data processing + alarm/recovery detection]
        LTSDB[(Litmus InfluxDB<br/>days of second-level high-freq)]
        DS[Downsample: 1min/15min]
    end

    RULE -->|push rules+thresholds| RBK[[MQTT: rule topic]] --> PROC
    PROC --> LTSDB
    PROC --> DS
    PROC -->|alarm/recovery events| ABK[[MQTT: alarm/recovery topic]]
    DS -->|downsampled series| DBK[[MQTT: downsampled topic]]
    ABK --> ASUB
    ASUB --> ALMDB
    ASUB -->|on trigger| PULL
    PULL -->|query alarm window| LTSDB
    PULL --> INFLUX
    DBK --> DSUB --> INFLUX
```

### 3.3 Three Data/Control Paths

**Path C — Rule push (control plane, app → Litmus)**
1. The app (`xiot-alarm`) maintains alarm rule types and thresholds.
2. On rule/threshold change, they are pushed to Litmus via the broker's rule topic.
3. Litmus, upon receipt, invokes its built-in alarm program + app-pushed thresholds to run detection.
4. Rules have a single owner (maintained by app, executed by Litmus), avoiding dual-write drift.

**Path A — Non-alarm data (steady-state, high volume)**
1. Litmus directly compresses high-freq data into 1min / 15min aggregates (mean, etc.).
2. The aggregated series is published to the MQTT downsampled topic.
3. The app subscribes and writes to InfluxDB (**downsampled measurement / long-retention RP**).

**Path B — Alarm and recovery (event-driven, low-volume high-value)**
1. Litmus triggers an alarm → the alarm event is published to the MQTT alarm topic (with machine_id, alarm type, timestamp, suggested window).
2. The app alarm subscriber receives it → writes to the alarm DB (reusing `xiot-alarm`'s alarm record table), setting status to "in alarm".
3. The app high-freq fetcher pulls raw high-freq data by "alarm time ± window" from the **Litmus InfluxDB second-level query interface**.
4. The fetched high-freq data is written to InfluxDB (**high-freq measurement / short-retention RP**) for detailed analysis (`views/analyse/faultSnapshot`).
5. When Litmus detects recovery → a recovery (end) signal is published to the broker → the app, upon subscription, updates the alarm record status to "recovered" and records the recovery time.

### 3.4 Key Changes

**① `xiot-alarm` role change (decided)**
- From "central Siddhi detection engine" → "rule management + rule push + alarm/recovery subscription + recording + notification".
- **Rule management**: keep the frontend `alertConfig` as the rule-type/threshold maintenance entry (single ownership by app).
- **Rule push**: add a push adapter that pushes rules/thresholds to Litmus via the broker rule topic.
- **Detection retired**: central Siddhi/rules detection logic and the `alarm-siddhi-input/output` data flow are retired (detection runs at Litmus).
- **Alarm/recovery**: subscribe to the broker's alarm and recovery signals, maintain the full alarm-record lifecycle (in alarm → recovered), and integrate with `xiot-system` notification/email.

**② `xiot-device` storage strategy adjustment**
- Establish **dual measurement + dual retention** in InfluxDB:
  - `downsampled_*`: continuous downsampling, long retention (e.g., 1–2 years).
  - `hifreq_alarm_*`: alarm-window high-freq, short retention (e.g., 30–90 days).
- Remove the "full high-freq ingestion" logic, replaced by "downsampled continuous ingestion + on-demand alarm-window ingestion".
- **Remove app-internal high-freq data processing/integration** (all high-freq processing done at the Litmus edge);
  accordingly, **Elasticsearch historical high-freq retrieval becomes a removal candidate** — downsampled + alarm-window data can be carried by InfluxDB. Whether ES is kept: see §5.

**③ New rule-push / alarm-subscription / fetch-orchestration components**
- Rule push adapter: listen for app rule changes → serialize into the Litmus-agreed format → publish to the broker rule topic.
- Alarm/recovery subscriber (MQTT, QoS≥1, persistent session), maintaining the alarm lifecycle.
- High-freq fetcher: call the Litmus InfluxDB second-level query interface, with a "delay-wait + retry window-refill" strategy to avoid fetching before data lands.

**④ Configuration (new)**
```yaml
alarm-rule-publish:
  topic: "enterprise/+/+/+/+/rule"       # app → Litmus rule/threshold push
  qos: 1
alarm-ingest:
  alarm-topic: "enterprise/+/+/+/+/alarm"        # alarm trigger
  recovery-topic: "enterprise/+/+/+/+/recovery"  # alarm recovery
  qos: 1
  cleanSession: false
litmus-historian:
  base-url: http://<litmus-host>/api/query        # second-level high-freq query
  query-window-before: 5m     # before alarm
  query-window-after: 5m      # after alarm
  fetch-delay: 30s            # wait for edge to land data
  retry: 3
influx:
  downsampled-retention: 730d
  hifreq-retention: 90d
```

### 3.5 Benefits
- Central InfluxDB storage volume and write pressure drop sharply (only downsampled + alarm windows are stored).
- Alarm real-timeliness is guaranteed by the edge, fetching is on-demand, and analysis data focuses on high-value windows.
- After removing ES and app-internal high-freq processing, there are fewer operational components and a lighter architecture.

---

## 4. Impact Matrix (Module Level)

| Module | Change | Notes |
|--------|--------|-------|
| `xiot-access` | **Refactor/replace** | S3+CSV retired, new `xiot-ingest` MQTT ingestion (or internal replacement) |
| `xiot-device` | **Adjust** | Storage strategy changed to dual-resolution; add downsampled subscription ingestion; add alarm-window high-freq ingestion |
| `xiot-alarm` | **Reposition** | Detection pushed down to Litmus; becomes rule maintenance+push, alarm/recovery subscription, recording, notification |
| `xiot-system` | Mostly unchanged | Notification/email/MQTT existing capabilities are reusable |
| `xiot-oauth` / `xiot-gateway` | Unchanged | SSO/gateway unaffected by this change |
| Frontend `config/dataConfig` | **Extend** | Add machine type/ID + topic binding + field mapping UI |
| Frontend `alertConfig` | Keep+enhance | As the rule/threshold maintenance entry, add a "push to Litmus" action |
| Frontend `analyse/faultSnapshot` | Enhance | Detailed analysis based on alarm-window high-freq data |
| InfluxDB | Adjust | Dual measurement + dual retention |
| Elasticsearch | **Removal candidate** | The app no longer does high-freq retrieval/integration; downsampled+alarm-window carried by InfluxDB |
| Kafka | Keep | As the ingestion→device internal bus, reducing the change surface |
| AWS S3 / STS | **Remove** | No longer a data source |

---

## 5. Decision Status & To-Do

### Confirmed (this round)
- ✅ Payload format: tentatively custom JSON.
- ✅ Alarm rules: app maintains + pushes to Litmus, Litmus runs detection.
- ✅ Alarm lifecycle: both trigger and recovery detected by Litmus and signaled, app subscribes.
- ✅ Litmus provides a days-long second-level high-freq query interface.
- ✅ App removes internal high-freq data processing/integration.

### My Recommendations (pending your confirmation)
- **Kafka (Q6)**: **Recommend keeping** it as the internal bus. Rationale: downstream `xiot-device` consumption logic stays essentially unchanged, buffering and replay are preserved, and change risk is lowest; direct-to-MQTT can be reassessed later for extreme simplification.
- **Elasticsearch**: **Recommend removing** (or downgrading to optional). The app no longer does high-freq retrieval; downsampled+alarm-window data can be carried by InfluxDB.

### Still To Be Clarified
1. UNS topic hierarchy (ISA-95 hierarchy + which level holds the machine ID).
2. Unified custom-JSON payload schema.
3. app→Litmus rule-push topic and message format (rule type enum, thresholds, target machines).
4. Alarm/recovery message reliability strategy (QoS≥1 + persistent session).
5. Downsampling contract (granularity 1min/15min + aggregation function).
6. Alarm window size (uniform ±5min or by type).

---

## 6. Part 3 — AWS→Local Migration: Minimal HA & Database Backup

### 6.1 Current Cloud Topology (migration baseline)
- The cloud runs **13 containers (ECS Fargate)** + **3 AWS managed services**.
- **Containers (13)**: app layer 7 (gateway / oauth / system / device / alarm / access / front) + component layer 6 (nacos / seata / emqx / elasticsearch / influxdb / grafana).
- **Managed (non-container)**: MySQL → RDS, Redis → ElastiCache, Kafka → MSK.
- After migrating on-prem, these 3 managed services **lose AWS's built-in HA / backup / failover** and must be replaced locally — this is the focus of this Part.

### 6.2 Key Premise: Edge Buffering Greatly Reduces HA Burden
After the edge-first redesign, Litmus **buffers days of high-freq data** at the edge and performs downsampling/alarming.
Therefore the central app **loses no data during brief outages** (it can backfill on recovery) and **does not need heavy clustering for every component** — invest tiered by "how intolerable data loss is", balancing reliability and cost.

### 6.3 Tiered HA Strategy (invest by data criticality)

| Tier | Component | Loss impact | Strategy |
|------|-----------|-------------|----------|
| **T1 Critical** | MySQL (business data + Nacos config) | Loss = system dead | Primary-replica + automatic failover + daily backup + offsite copy |
| **T2 Rebuildable** | Redis, Kafka, InfluxDB (downsampled) | Can be re-fed from the edge | Single node + scheduled backup, rely on Litmus to backfill |
| **T3 Stateless** | gateway/oauth/system/device/alarm/front | No persistent data | Multi-replica self-healing, naturally easy HA |

### 6.4 Hardware Foundation (prerequisite for HA)
Software HA must be built on redundant hardware; minimum requirements:
- **≥2–3 physical/VM nodes** (a single box is never HA regardless of software).
- Per node: **RAID disks** + **dual power/UPS** + redundant networking.
- One dedicated **backup storage (NAS/SAN)**.

### 6.5 Orchestration: docker-compose → Lightweight Kubernetes
- docker-compose is fine for development; **do not use compose for production HA** (single host, no self-healing).
- Use **k3s / RKE2** (lightweight K8s, suitable for a few factory machines):
  - Stateless app services → multi-replica (replicas≥2) + automatic rescheduling on node failure, **HA nearly for free**.
  - Stateful stores → StatefulSet + PersistentVolume, or run on dedicated machines outside the cluster.

### 6.6 MySQL — the Focus of this Part (T1)
- **HA**: MySQL InnoDB Cluster (Group Replication) + MySQL Router auto-failover; or Galera / Percona XtraDB Cluster (3 nodes).
- **Backup**: daily `mysqldump` (logical) + periodic Percona XtraBackup (physical) + **enable binlog** for point-in-time recovery (PITR); store backups on NAS and **keep an offsite/cloud copy** (3-2-1 rule).
- **Nacos config** lives in MySQL and is backed up together; **additionally**, export Nacos config as files into git (GitOps) for an extra safety layer.

### 6.7 Other Components
- **Nacos**: 3-node cluster mode, backend pointing to the HA MySQL.
- **Redis**: for HA use Sentinel (3 sentinels); often just a cache, so single node + RDB/AOF snapshot usually suffices.
- **Kafka**: for HA use 3 brokers + replication factor ≥3 (KRaft, no ZooKeeper); otherwise single node relying on edge re-send.
- **InfluxDB**: OSS has no clustering (clustering is Enterprise) → single node + scheduled `influxd backup`; the source of truth is at Litmus.

### 6.8 Backup Strategy (3-2-1)

| Data | Backup method | Frequency | Retention/Offsite |
|------|---------------|-----------|-------------------|
| MySQL (business + Nacos config) | mysqldump + XtraBackup + binlog | Daily full + continuous binlog | NAS + offsite/cloud |
| Nacos config (extra) | Export to yaml into git | On every change | git remote |
| Redis | RDB/AOF snapshot | Daily | NAS |
| InfluxDB (downsampled) | influxd backup | Daily | NAS |
| Kafka | Rely on replication + retention (usually not separately backed up) | - | - |

> 3-2-1 rule: at least 3 copies, 2 media types, 1 offsite.

### 6.9 Minimum Viable HA Blueprint (pragmatic)
1. **3 machines** + RAID + UPS + one NAS.
2. **k3s cluster** running stateless app services (multi-replica self-healing).
3. **MySQL primary-replica + auto-failover**, daily backup to NAS + offsite.
4. **Nacos 3 nodes** on the HA MySQL.
5. **Redis / Kafka / InfluxDB single node + scheduled backup**, relying on the Litmus edge to backfill.
6. **Grafana + Prometheus** to monitor component health, disk, replication lag, with alerts.

> Goal: survive any single-point failure without downtime + recoverable data, without over-clustering every component — cost-controlled.

### 6.10 To Be Confirmed (to fix the HA level)
1. **RTO** (tolerable downtime) and **RPO** (tolerable data-loss window) targets.
2. Number of machines/nodes the factory can provide.
3. Whether MySQL uses **primary-replica (sufficient)** or **InnoDB Cluster (stronger)** — depends on 1 and 2.

---

*This document is a reconstruction design draft focusing on the "data source", "data processing/alarm architecture", and "minimal HA & backup for the AWS→local migration" parts.
Once the open decisions are confirmed, it will be refined into an executable phased implementation plan (with interface contracts, schema DDL, config inventory, and migration steps).*
