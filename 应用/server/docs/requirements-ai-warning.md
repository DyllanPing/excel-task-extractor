# AI 预警市监局推送 —— 需求标准化文档

> 版本：1.8.1（延后子迭代） | 生成日期：2026-07-01
>
> 本文档承接 `docs/1.8.1需求相关` 中**延后至后续版本**的市监局推送相关功能（原 US-05 ~ US-12、F-05 ~ F-12）。
> 账号管理、设备分享组、屏幕缓存、AI报表等已在 1.8.1 主体迭代完成，本文档不重复涉及。

---

## 0 迭代范围与背景

### 0.1 范围

本子迭代仅实现 1.8.1 中**延后的 AI 预警市监局推送**相关功能：

| 原功能编号 | 功能点 | 优先级 |
|-----------|--------|--------|
| F-05 | AI 预警实时推送 | P0 |
| F-06 | 推送状态管理 | P1 |
| F-07 | 市监局同步字段 | P1 |
| F-08 | 预警导出（含同步字段） | P2 |
| F-09 | 预警删除同步 | P1 |
| F-10 | 删除同步状态管理 | P2 |
| F-11 | 推送方式设置 | P1 |
| F-12 | 地市范围选择 | P1 |

### 0.2 既有技术上下文（[AI推断] 已核对代码）

| 上下文项 | 现状 | 位置 |
|---------|------|------|
| 告警实体 | `AiAlarmInfoEntity` 无推送/同步/推送方式/删除同步/告警内容/区域字段 | `video_server/.../entity/AiAlarmInfoEntity.java` |
| 告警产生入口 | `KafkaClient.createAlarm()` 调用 `aiAlarmInfoService.save()` 落库 | `video_server/.../component/KafkaClient.java#L104` |
| 市监局对接模式 | `ApiAuthServiceImpl.postApi(url, body)` + `ApiUrlConstants` 常量 | `video_server/.../service/impl/ApiAuthServiceImpl.java`、`.../constant/ApiUrlConstants.java` |
| 市监局AI预警推送API | `ADD_UPDATE_RISK_IDENTITY_INFO` = `/addOrUpdateRiskIdentityInfo`（违法违规行为识别信息 新增/更新） | `ApiUrlConstants.java#L62` |
| 市监局AI预警删除API | `DELETE_RISK_IDENTITY_INFO` = `/deleteRiskIdentityInfo` | `ApiUrlConstants.java#L67` |
| 市监局图片固证API | `ADD_UPDATE_RISK_FILE_PIC` = `/addOrUpdateRiskFilePic` | `ApiUrlConstants.java#L72` |
| 设备行政区划 | `equipment_camera.area_code` + `area_name` 字段，设备注册时已写入（6位编码） | `EquipmentCameraEntity.java#L120` |
| 告警行政区划来源 | **取自设备 `area_code`**（非用户 `region_id`）；告警列表/推送方式配置按区域筛选时 JOIN `equipment_camera` 取 `area_code`，不冗余到告警表 | `EquipmentCameraEntity`、`AiAlarmInfoEntity` |
| **设备市监局映射** | `mclz_device_push_mapping` 表提供 `platform_device_id`(devID)、`platform_channel_id`(channelID)、`lic_no`(licNo)，通过 `internal_device_id` 关联 `equipment_camera.id` | `DevicePushMapping.java`、`mclz_device_push_mapping.sql` |
| 市监局接口请求体 | `RiskIdentityInfoDTO` 已定义 9 个字段；`RiskFilePicDTO` 已定义 11 个字段；`RiskIdentityInfoDeleteDTO` 3 个字段 | `video_server/.../dto/RiskIdentityInfoDTO.java` 等 |
| 告警图片地址 | `OssUtil.getObjectUrl(imageName, bucketName)` —— 即 `/alarm/page` 接口返回的图片URL | `AiAlarmInfoServiceImpl.java#L48` |
| 区域权限 | `RegionService` 提供下属区域ID列表（含 4位/6位双格式）；`SessionUserUtils.getUser()` 取当前用户 | `role_right_shiro` 模块 |
| 已有异步推送范例 | `DevicePushAsyncTask`（设备推送，`@Async` + 重试） | `video_server/.../task/DevicePushAsyncTask.java` |

### 0.3 关键设计决策

1. **推送目标API**：AI预警推送到市监局使用「违法违规行为识别信息」接口（`addOrUpdateRiskIdentityInfo`），并附带「违法违规识别图片固证」（`addOrUpdateRiskFilePic`）。[AI推断] 因产品文档要求"按市监局要求的格式转换"，且市监局平台已具备该违法违规识别接口，复用既有 API 体系。
2. **推送触发点**：在 `KafkaClient.createAlarm()` 落库有效告警时，通过 `camera.getAreaCode()` 获取设备行政区划，查询该区域（设备+算法维度）的推送方式配置决定是否异步推送。仅对**真正落库的有效告警**（`deleteStatus=false`）触发。
   - **行政区划来源**：取自设备 `equipment_camera.area_code`（非用户 `region_id`），不冗余到告警表。区域筛选时 JOIN 设备表取 `area_code`，给 `equipment_camera.area_code` 加索引。
3. **重试机制**：参考 `DevicePushAsyncTask`，最多3次，间隔递增（5s → 15s → 30s），失败记录到 `alarm_push_log`。
4. **删除同步**：本地逻辑删除告警后，异步调用 `deleteRiskIdentityInfo` 通知市监局删除。
5. **推送方式配置粒度**：**按 设备 × 算法 维度配置**（一设备一算法一条配置），仅对**已推送市监局的设备（`mclz_device_push_mapping.push_status=1`）且配置了该算法（`ai_device_config` 中存在 `equipment_id+algorithm_id` 且 `delete_status=0` 的记录）**的设备/算法组合可配置推送方式。推送配置存储于 `alarm_push_config` 表。
6. **市监局接口字段映射**：
   - `devID` ← `mclz_device_push_mapping.platform_device_id`
   - `channelID` ← `mclz_device_push_mapping.platform_channel_id`
   - `licNo` ← `mclz_device_push_mapping.lic_no`
   - `unisCID` ← `equipment_camera.credit_code`（[AI推断] 暂取设备表统一社会信用代码，如另有来源请告知）
   - `riskID` ← `ai_alarm_info.id`（转 String）
   - `riskTypeCode` ← `ai_algorithm.algorithm_code`（[AI推断] 暂用算法编码，如需市监局专用类型代码请告知）
   - `riskTypeMemo` ← `ai_alarm_info.alarm_content`
   - `identifyTime` ← `ai_alarm_info.alarm_time`（格式化 `yyyy-MM-dd HH:mm:ss`）
   - `timestamp` ← `LocalDateTime.now()`
   - `picFilePath` ← `OssUtil.getObjectUrl(ai_alarm_info.image_name, ai_alarm_info.bucket_name)`（即 `/alarm/page` 接口图片地址）
   - `ESIG`（图片哈希）← [待确认] 哈希算法（MD5/SHA256）

---

## 1 用户故事

### US-05 AI 预警实时推送

**作为** 管理员/地市管理员，**我希望** AI 预警产生时按配置自动推送到市监局平台，**以便** 监管部门及时获取预警信息。

**业务规则**：
- 预警产生时，根据设备所属区域的推送方式配置决定是否自动推送
- 推送方式为"立刻推送"（pushMethod=1）时，自动触发异步推送
- 推送方式为"人工多选"（pushMethod=2）时，不自动推送，等待人工勾选
- 推送方式未配置（pushMethod=0）时，不推送
- 将预警信息按市监局「违法违规行为识别信息」格式转换后通过 API 推送，同时推送图片固证
- 推送失败时自动重试（最多3次，间隔 5s/15s/30s）
- 记录推送状态和结果到 `alarm_push_log`

### US-06 推送状态管理

**作为** 管理员/地市管理员，**我希望** 在预警列表中查看推送状态并支持手动重新推送，**以便** 了解推送进展并处理失败预警。

**业务规则**：
- 推送状态：待推送(0)、推送中(1)、推送成功(2)、推送失败(3)
- 推送失败的预警支持手动重新推送（单条）
- 支持人工多选模式下批量推送（将待推送的预警批量推送）
- 推送日志可按告警ID查询

### US-07 市监局同步字段

**作为** 管理员/地市管理员，**我希望** 在预警列表中看到"市监局同步"字段，**以便** 快速判断预警是否已同步到市监局。

**业务规则**：
- 同步状态：未同步(0)、已同步(1)
- 成功推送到市监局的预警显示"已同步"

### US-08 预警导出

**作为** 管理员/地市管理员，**我希望** 导出预警数据为 Excel，**以便** 线下分析和存档。

**业务规则**：
- 导出字段：设备名称、设备编号、告警类型、告警内容、发生时间、推送方式、市监局同步、推送状态
- 支持按当前筛选条件导出，上限 10000 条

### US-09 预警删除同步

**作为** 管理员/地市管理员，**我希望** 删除预警时同步通知市监局删除对应预警，**以便** 保持双方数据一致。

**业务规则**：
- 删除预警时触发删除同步流程，调用市监局 `deleteRiskIdentityInfo` API
- 支持单个和批量删除同步
- 删除失败时自动重试（最多3次）
- 批量删除需二次确认
- 本地逻辑删除不阻塞，删除同步异步执行

### US-10 删除同步状态管理

**作为** 管理员/地市管理员，**我希望** 在预警列表中查看删除同步状态并支持手动重新同步，**以便** 处理删除同步失败的情况。

**业务规则**：
- 删除同步状态：待同步(0)、同步中(1)、同步成功(2)、同步失败(3)
- 删除同步失败时支持手动重新同步
- 记录删除同步日志

### US-11 推送方式设置

**作为** 管理员/地市管理员，**我希望** 设置 AI 预警推送给市监局的方式，**以便** 选择自动或人工推送模式。

**业务规则**：
- 推送方式：立刻推送(1)、人工多选(2)
- **配置粒度：设备 × 算法**（同一设备不同算法可独立配置推送方式）
- **配置前提**：仅对**已推送市监局的设备（`mclz_device_push_mapping.push_status=1`）且配置了该算法（`ai_device_config` 存在 `equipment_id+algorithm_id` 且 `delete_status=0`）**的设备/算法组合可配置
- 单个变更：点击行内"推送变更"按钮（弹窗显示"设备：XXX"）
- 批量变更：勾选后点击"批量推送变更"
- 变更需二次确认
- 选择"人工多选"后，该设备+算法组合下的预警需手动勾选推送

### US-12 地市范围选择

**作为** 管理员/地市管理员，**我希望** 选择推送方式配置的地市区县范围，**以便** 配置只对选中范围内的 AI 预警生效。

**业务规则**：
- 推送方式配置页左侧展示地市树，支持按地市名称模糊搜索
- 点击区域节点筛选该区域的预警数据
- Admin 可配置所有地市区县
- 地市管理员仅可配置其下属区县
- 区县管理员可配置当前区县的

---

## 2 功能清单

### 2.1 模块一：AI 预警（/supervisor/warning）

| 编号 | 功能点 | 优先级 | 页面区域 | 涉及用户故事 |
|------|--------|--------|---------|-------------|
| F-05 | 实时推送 | P0 | 后端自动触发 | US-05 |
| F-06 | 推送状态管理 | P1 | 预警列表 + 行内操作 | US-06 |
| F-07 | 市监局同步字段 | P1 | 预警列表 | US-07 |
| F-08 | 导出功能 | P2 | 顶部操作区 | US-08 |
| F-09 | 删除同步 | P1 | 行内操作 + 批量操作 | US-09 |
| F-10 | 删除同步状态管理 | P2 | 预警列表 | US-10 |

### 2.2 模块二：推送方式配置（/admin/push-config）

| 编号 | 功能点 | 优先级 | 页面区域 | 涉及用户故事 |
|------|--------|--------|---------|-------------|
| F-11 | 推送方式设置 | P1 | 推送变更弹窗 | US-11 |
| F-12 | 地市范围选择 | P1 | 左侧地市列表 + 搜索栏 | US-12 |

---

## 3 验收标准

### F-05 实时推送

- [ ] `ai_alarm_info` 表新增 `push_status`、`sync_status`、`push_method`、`delete_sync_status`、`alarm_content` 字段
- [ ] `equipment_camera.area_code` 加普通索引 `idx_area_code`
- [ ] 新增 `alarm_push_config` 表（按区域配置推送方式）
- [ ] 新增 `alarm_push_log` 表（推送日志）
- [ ] `KafkaClient.createAlarm()` 落库有效告警后，根据区域推送方式配置决定是否异步推送
- [ ] 推送方式=立刻推送时，自动触发 `AlarmPushAsyncTask` 异步推送
- [ ] 推送信息按市监局 `addOrUpdateRiskIdentityInfo` 格式转换并调用
- [ ] 推送失败自动重试（最多3次，间隔 5s/15s/30s）
- [ ] 推送状态实时更新：待推送 → 推送中 → 推送成功/推送失败
- [ ] 推送成功后 `sync_status` 更新为"已同步"
- [ ] 推送日志写入 `alarm_push_log`

### F-06 推送状态管理

- [ ] 预警列表显示推送状态列：待推送、推送中、推送成功、推送失败
- [ ] 推送失败的预警行内显示"重新推送"按钮
- [ ] 点击"重新推送"可手动重新推送该条预警
- [ ] 人工多选模式下，"同步市监局"按钮可批量推送选中的待推送预警
- [ ] 推送日志可按告警ID查询

### F-07 市监局同步字段

- [ ] 预警列表显示"市监局同步"列
- [ ] 值为"未同步"或"已同步"
- [ ] 成功推送到市监局的预警显示"已同步"

### F-08 导出功能

- [ ] 点击导出按钮可导出当前筛选条件下的预警列表
- [ ] 导出格式为 Excel
- [ ] 导出字段：设备名称、设备编号、告警类型、告警内容、发生时间、推送方式、市监局同步、推送状态
- [ ] 导出上限 10000 条

### F-09 预警删除同步

- [ ] 删除预警时触发删除同步流程，调用市监局 `deleteRiskIdentityInfo` API
- [ ] 支持单个删除同步
- [ ] 支持批量删除同步（勾选后批量删除）
- [ ] 删除失败时自动重试（最多3次）
- [ ] 批量删除需二次确认弹窗
- [ ] 本地逻辑删除先执行，删除同步异步执行不阻塞

### F-10 删除同步状态管理

- [ ] 预警列表显示删除同步状态列：待同步、同步中、同步成功、同步失败
- [ ] 删除同步失败时行内显示"重新同步"按钮
- [ ] 点击"重新同步"可手动重新执行删除同步

### F-11 推送方式设置

- [ ] 管理员/地市账号可设置推送方式：立刻推送、人工多选
- [ ] **配置粒度：设备 × 算法**（同一设备不同算法独立配置）
- [ ] **配置前提**：仅对已推送市监局（`mclz_device_push_mapping.push_status=1`）且配置了该算法（`ai_device_config` 存在 `equipment_id+algorithm_id` 且 `delete_status=0`）的设备/算法组合可配置
- [ ] 单个变更：点击行内"推送变更"按钮，弹出推送变更弹窗
- [ ] 批量变更：勾选后点击"批量推送变更"按钮
- [ ] 变更需二次确认
- [ ] 选择"人工多选"后，该设备+算法组合下的预警需手动勾选推送
- [ ] 权限：Admin 全量、地市仅下属区县、区县仅自身区县

### F-12 地市范围选择

- [ ] 推送方式配置页左侧展示地市树
- [ ] 支持按地市名称模糊搜索
- [ ] 点击区域节点筛选该区域的预警数据
- [ ] Admin 可配置所有地市区县
- [ ] 地市管理员仅可配置其下属区县
- [ ] 区县管理员可配置当前区县的

---

## 4 数据模型变更概要

### 4.1 新增表

| 表名 | 说明 |
|------|------|
| `alarm_push_config` | AI预警推送方式配置表（**设备 × 算法维度**） |
| `alarm_push_log` | AI预警推送日志表 |

### 4.2 修改表

| 表名 | 变更 |
|------|------|
| `ai_alarm_info` | 新增 `push_status`、`sync_status`、`push_method`、`delete_sync_status`、`alarm_content` 字段 |
| `equipment_camera` | 给 `area_code` 字段加普通索引 `idx_area_code`（用于区域筛选 JOIN 性能） |

### 4.3 新增表 SQL

**`alarm_push_config` 表结构**（设备×算法维度，唯一键 `equipment_id+algorithm_id`）：
```sql
CREATE TABLE `alarm_push_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `equipment_id` bigint NOT NULL COMMENT '设备ID（关联equipment_camera.id）',
  `algorithm_id` int NOT NULL COMMENT '算法ID（关联ai_algorithm.id）',
  `push_method` tinyint NOT NULL DEFAULT 1 COMMENT '推送方式: 1-立刻推送, 2-人工多选',
  `create_user` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_user` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除, 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_equipment_algorithm` (`equipment_id`, `algorithm_id`, `is_deleted`),
  KEY `idx_equipment_id` (`equipment_id`),
  KEY `idx_algorithm_id` (`algorithm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI预警推送方式配置表（设备×算法维度）';
```

**`alarm_push_log` 表结构**：
```sql
CREATE TABLE `alarm_push_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `alarm_id` bigint NOT NULL COMMENT '告警ID',
  `log_type` tinyint NOT NULL COMMENT '日志类型: 1-推送, 2-删除同步',
  `request_body` text COMMENT '请求体JSON',
  `response_body` text COMMENT '响应体JSON',
  `status` tinyint NOT NULL COMMENT '状态: 0-进行中, 1-成功, 2-失败',
  `error_msg` varchar(2000) DEFAULT NULL COMMENT '错误信息',
  `retry_count` int DEFAULT 0 COMMENT '重试次数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_alarm_id` (`alarm_id`),
  KEY `idx_log_type` (`log_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI预警推送/同步日志表';
```

### 4.3.1 修改表 SQL

**`ai_alarm_info` 表加字段**（方案A，不冗余 region_id/region_name）：
```sql
ALTER TABLE `ai_alarm_info`
  ADD COLUMN `push_status` tinyint NOT NULL DEFAULT 0 COMMENT '推送状态: 0-待推送, 1-推送中, 2-推送成功, 3-推送失败' AFTER `bucket_name`,
  ADD COLUMN `sync_status` tinyint NOT NULL DEFAULT 0 COMMENT '市监局同步状态: 0-未同步, 1-已同步' AFTER `push_status`,
  ADD COLUMN `push_method` tinyint NOT NULL DEFAULT 0 COMMENT '推送方式: 0-未配置, 1-立刻推送, 2-人工多选' AFTER `sync_status`,
  ADD COLUMN `delete_sync_status` tinyint NOT NULL DEFAULT 0 COMMENT '删除同步状态: 0-待同步, 1-同步中, 2-同步成功, 3-同步失败' AFTER `push_method`,
  ADD COLUMN `alarm_content` varchar(500) DEFAULT NULL COMMENT '告警内容描述' AFTER `delete_sync_status`;

CREATE INDEX `idx_push_status` ON `ai_alarm_info` (`push_status`);
CREATE INDEX `idx_area_code` ON `equipment_camera` (`area_code`);
```

### 4.4 新增枚举

| 枚举名 | 值 | 说明 |
|--------|-----|------|
| `AlarmPushStatusEnum` | `PENDING(0)`, `PUSHING(1)`, `PUSH_SUCCESS(2)`, `PUSH_FAILED(3)` | 推送状态 |
| `AlarmSyncStatusEnum` | `NOT_SYNCED(0)`, `SYNCED(1)` | 市监局同步状态 |
| `AlarmPushMethodEnum` | `NOT_CONFIGURED(0)`, `IMMEDIATE(1)`, `MANUAL(2)` | 推送方式 |
| `AlarmDeleteSyncStatusEnum` | `PENDING(0)`, `SYNCING(1)`, `SYNC_SUCCESS(2)`, `SYNC_FAILED(3)` | 删除同步状态 |

---

## 5 接口设计概要

### 5.1 AI 预警接口（/supervisor/warning）

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | /supervisor/warning/page | 预警分页列表（区域筛选、设备名称、告警类型、推送状态、时间区间、告警状态） | Admin/地市/区县 |
| POST | /supervisor/warning/push | 手动推送预警到市监局（单条/批量） | Admin/地市 |
| DELETE | /supervisor/warning/delete | 删除预警并同步市监局（单条/批量） | Admin/地市 |
| POST | /supervisor/warning/retryPush | 重新推送失败的预警 | Admin/地市 |
| POST | /supervisor/warning/retryDeleteSync | 重新同步删除失败的预警 | Admin/地市 |
| GET | /supervisor/warning/export | 导出预警 Excel | Admin/地市 |

### 5.2 推送方式配置接口（/admin/push-config）

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | /admin/push-config/page | 推送方式配置分页列表 | Admin/地市/区县(可配置当前区县) |
| POST | /admin/push-config/updatePushMethod | 变更推送方式（单条/批量） | Admin/地市/区县 |
