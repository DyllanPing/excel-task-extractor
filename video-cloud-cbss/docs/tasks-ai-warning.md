# AI 预警市监局推送 —— 任务拆分

> 生成日期：2026-07-01
>
> 任务顺序：数据库变更 → 后端 Entity/Enum/Mapper → 后端 DTO/VO → 后端 Service → 后端 Controller → Shiro 配置 → 前端
>
> 每项任务完成后确保编译通过。
>
> 本迭代承接 `docs/1.8.1需求相关` 中延后的市监局推送相关功能（原 T-01/T-02/T-04/T-05/T-07~T-11/T-13~T-19/T-22/T-23）。
> 任务编号以 `A-` 前缀重新编排，避免与原 T 编号混淆。对应原编号在每项末尾标注。

---

## 阶段一：数据库变更

### A-01 新增 `alarm_push_config` 表 〖原 T-01〗

**目标**：存储 AI 预警推送方式配置（**设备 × 算法维度**，同一设备不同算法可独立配置）

**SQL 变更**：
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

**产出文件**：
- `docs/sql/v1.8.1/01_alarm_push_config.sql`

---

### A-02 新增 `alarm_push_log` 表 〖原 T-02〗

**目标**：存储 AI 预警推送/删除同步日志

**SQL 变更**：
```sql
CREATE TABLE `alarm_push_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `alarm_id` bigint NOT NULL COMMENT '告警ID',
  `log_type` tinyint NOT NULL DEFAULT 1 COMMENT '日志类型: 1-推送, 2-删除同步',
  `push_status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-待处理, 1-处理中, 2-成功, 3-失败',
  `push_time` datetime DEFAULT NULL COMMENT '处理时间',
  `retry_count` int NOT NULL DEFAULT 0 COMMENT '重试次数',
  `error_message` varchar(500) DEFAULT NULL COMMENT '错误信息',
  `request_body` text DEFAULT NULL COMMENT '请求体',
  `response_body` text DEFAULT NULL COMMENT '响应体',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_alarm_id` (`alarm_id`),
  KEY `idx_push_status` (`push_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI预警推送日志表';
```

**产出文件**：
- `docs/sql/v1.8.1/02_alarm_push_log.sql`

**[AI推断]**：在原 T-02 基础上新增 `log_type` 字段区分推送日志与删除同步日志，复用一张日志表。

---

### A-03 修改 `ai_alarm_info` 表新增推送相关字段 〖原 T-04〗

**目标**：在告警表中增加推送状态、同步状态、推送方式等字段

**SQL 变更**：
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

**影响范围**：
- `AiAlarmInfoEntity` 新增5个字段（无 regionId/regionName）
- `KafkaClient.createAlarm()` 需在创建告警时设置 `pushMethod`、`pushStatus`（regionId 走实时查 camera.areaCode，不冗余落库）
- 预警列表 VO 需包含新字段
- 区域筛选 SQL 通过 JOIN `equipment_camera` 取 `area_code`，命中 `idx_area_code` 索引

**产出文件**：
- `docs/sql/v1.8.1/03_ai_alarm_info_add_push_fields.sql`

---

## 阶段二：后端 Entity / Enum 层

### A-04 新增推送相关枚举类 〖原 T-05〗

**目标**：定义推送相关业务枚举

**产出文件**（`video_server/.../enums/`）：
- `AlarmPushStatusEnum.java` — `PENDING(0,"待推送")`, `PUSHING(1,"推送中")`, `PUSH_SUCCESS(2,"推送成功")`, `PUSH_FAILED(3,"推送失败")`
- `AlarmSyncStatusEnum.java` — `NOT_SYNCED(0,"未同步")`, `SYNCED(1,"已同步")`
- `AlarmPushMethodEnum.java` — `NOT_CONFIGURED(0,"未配置")`, `IMMEDIATE(1,"立刻推送")`, `MANUAL(2,"人工多选")`
- `AlarmDeleteSyncStatusEnum.java` — `PENDING(0,"待同步")`, `SYNCING(1,"同步中")`, `SYNC_SUCCESS(2,"同步成功")`, `SYNC_FAILED(3,"同步失败")`
- `AlarmPushLogTypeEnum.java` — `PUSH(1,"推送")`, `DELETE_SYNC(2,"删除同步")` 〖[AI推断] 新增〗

**规范**：遵循 `PushStatusEnum` 风格 —— `@Getter` + `@EnumValue` 注解 code + `@JsonValue` 注解 description + `getByCode(Integer)` 静态方法。

---

### A-05 修改 `AiAlarmInfoEntity` 新增推送相关字段 〖原 T-07〗

**目标**：在 `AiAlarmInfoEntity` 中新增6个字段

**修改文件**：
- `video_server/.../entity/AiAlarmInfoEntity.java`

**新增字段**：
```java
@TableField(value = "push_status")
private Integer pushStatus;

@TableField(value = "sync_status")
private Integer syncStatus;

@TableField(value = "push_method")
private Integer pushMethod;

@TableField(value = "delete_sync_status")
private Integer deleteSyncStatus;

@TableField(value = "alarm_content")
private String alarmContent;
```

**不新增 `regionId`/`regionName`**：行政区划走实时 JOIN 设备表 `area_code` 取值，不冗余到告警表。

---

### A-06 新增 `AlarmPushConfigEntity` 〖原 T-08〗

**目标**：新建推送方式配置实体（**设备 × 算法维度**）

**产出文件**：
- `video_server/.../entity/AlarmPushConfigEntity.java`
  - `id`(Long, `IdType.AUTO`)
  - `equipmentId`(Long) — 设备ID
  - `algorithmId`(Integer) — 算法ID
  - `pushMethod`(Integer) — 1:立刻推送, 2:人工多选
  - `createUser`(Long)
  - `createTime`(Date)
  - `updateUser`(Long)
  - `updateTime`(Date)
  - `isDeleted`(Integer) — `@TableLogic`

---

### A-07 新增 `AlarmPushLogEntity` 〖原 T-09〗

**目标**：新建预警推送日志实体

**产出文件**：
- `video_server/.../entity/AlarmPushLogEntity.java`
  - `id`(Long, `IdType.AUTO`)
  - `alarmId`(Long)
  - `logType`(Integer) — 1:推送, 2:删除同步 〖[AI推断] 新增〗
  - `pushStatus`(Integer)
  - `pushTime`(Date)
  - `retryCount`(Integer)
  - `errorMessage`(String)
  - `requestBody`(String)
  - `responseBody`(String)
  - `createTime`(Date)
  - `updateTime`(Date)

---

### A-08 新增 Mapper 接口 〖原 T-10〗

**目标**：新建 Mapper 接口与扩展 `AiAlarmInfoMapper`

**产出文件**：
- `video_server/.../mapper/AlarmPushConfigMapper.java` — 继承 `BaseMapper<AlarmPushConfigEntity>`，加 `@Mapper`
- `video_server/.../mapper/AlarmPushLogMapper.java` — 继承 `BaseMapper<AlarmPushLogEntity>`， 加 `@Mapper`

**修改文件**：
- `video_server/.../mapper/AiAlarmInfoMapper.java` — 新增方法：
  ```java
  IPage<SupervisorAlarmVO> pageSupervisorAlarm(
      Page<SupervisorAlarmVO> page,
      @Param("regionIds") List<String> regionIds,
      @Param("equipmentName") String equipmentName,
      @Param("algorithmId") Integer algorithmId,
      @Param("pushStatus") Integer pushStatus,
      @Param("startTime") LocalDateTime startTime,
      @Param("endTime") LocalDateTime endTime,
      @Param("alarmStatus") List<Integer> alarmStatus);
  ```
- `video_server/.../mapper/AlarmPushConfigMapper.java` — 新增方法：
  ```java
  IPage<PushConfigVO> pagePushConfig(
      Page<PushConfigVO> page,
      @Param("regionIds") List<String> regionIds,
      @Param("equipmentName") String equipmentName,
      @Param("algorithmId") Integer algorithmId,
      @Param("pushMethod") Integer pushMethod);
  ```

---

### A-09 新增 Mapper XML 〖原 T-11〗

**目标**：编写自定义 SQL

**产出文件**：
- `video_server/src/main/resources/mapper/AlarmPushConfigMapper.xml`
- `video_server/src/main/resources/mapper/AlarmPushLogMapper.xml`

**修改文件**：
- `video_server/src/main/resources/mapper/AiAlarmInfoMapper.xml` — 新增 `pageSupervisorAlarm` SQL：
  - 关联 `equipment_camera`（取 `name` 设备名称、`channel_id` 设备编号、`area_code` 行政区划、`area_name` 区划名称）
  - 关联 `ai_algorithm`（取算法名称）
  - WHERE `ai.delete_status = 0`（未删除的预警）
  - **区域筛选走 `ec.area_code IN (regionIds)`**（命中 `equipment_camera.idx_area_code` 索引，无冗余字段）
  - 支持设备名称模糊、算法ID、推送状态、时间区间、告警状态多选
  - ORDER BY `ai.alarm_time DESC`
- `video_server/src/main/resources/mapper/AlarmPushConfigMapper.xml` — 新增 `pagePushConfig` SQL：
  - 关联 `equipment_camera`（取设备名称、`area_code`、`area_name`）
  - 关联 `ai_algorithm`（取算法名称）
  - 关联 `mclz_device_push_mapping`（`internal_device_id = ec.id` AND `push_status = 1`）—— **仅返回已推送市监局的设备**
  - 关联 `ai_device_config`（`equipment_id = ec.id` AND `algorithm_id = aa.id` AND `delete_status = 0`）—— **仅返回已配置算法的**
  - 区域筛选走 `ec.area_code IN (regionIds)`
  - 支持设备名称模糊、算法ID、推送方式筛选

---

## 阶段三：后端 DTO / VO 层

### A-10 新增 AI 预警 DTO/VO 〖原 T-13〗

**目标**：新建管理员/地市视角的预警查询和操作 DTO/VO

**产出文件**（`video_server/.../dto/`、`video_server/.../vo/`）：
- `SupervisorAlarmQueryDTO.java` extends `BasePageDTO`
  - `regionId`(String) — 区域ID筛选
  - `equipmentName`(String) — 设备名称模糊搜索
  - `algorithmId`(Integer) — 告警类型
  - `pushStatus`(Integer) — 推送状态
  - `startTime` / `endTime`(String) — 时间区间 `yyyy-MM-dd HH:mm:ss`
  - `alarmStatus`(List<Integer>) — 告警状态（多选）
- `SupervisorAlarmPushDTO.java`
  - `alarmIds`(List<Long>) `@NotEmpty` — 预警ID列表
- `SupervisorAlarmDeleteDTO.java`
  - `alarmIds`(List<Long>) `@NotEmpty` — 预警ID列表
- `SupervisorAlarmRetryDTO.java` 〖[AI推断] 新增〗
  - `alarmId`(Long) `@NotNull` — 单条预警ID
- `SupervisorAlarmVO.java`
  - `id`(Long) — 主键
  - `equipmentName`(String) — 设备名称
  - `equipmentCode`(String) — 设备编号（channelId）
  - `imageUrl`(String) — 告警图片
  - `algorithmName`(String) — 告警类型
  - `algorithmId`(Integer)
  - `alarmContent`(String) — 告警内容
  - `alarmTime`(LocalDateTime) — 发生时间
  - `pushMethod`(Integer) / `pushMethodDesc`(String)
  - `syncStatus`(Integer) / `syncStatusDesc`(String)
  - `pushStatus`(Integer) / `pushStatusDesc`(String)
  - `deleteSyncStatus`(Integer) / `deleteSyncStatusDesc`(String)

** imageUrl 拼装 [AI推断]**：由 `bucketName` + `imageName` 拼成 OSS 访问 URL，参考现有告警图片 URL 拼装逻辑。

---

### A-11 新增推送方式配置 DTO/VO 〖原 T-14〗

**目标**：新建推送方式配置相关 DTO 和 VO（设备×算法维度，复用 `ai_device_config` 表）

**产出文件**（`video_server/.../dto/`、`video_server/.../vo/`）：
- `PushConfigQueryDTO.java` extends `BasePageDTO`
  - `regionId`(String) — 区域ID筛选
  - `equipmentName`(String) — 设备名称
  - `algorithmId`(Integer) — 算法ID筛选
  - `pushMethod`(Integer) — 推送方式
- `PushConfigUpdateDTO.java`
  - `configs`(List<ConfigItem>) — 批量变更（支持多个设备+算法组合）
    - `ConfigItem`: `equipmentId`(Long) + `algorithmId`(Integer) + `pushMethod`(Integer)
  - `equipmentId`(Long) — 单条变更时设备ID
  - `algorithmId`(Integer) — 单条变更时算法ID
  - `pushMethod`(Integer) `@NotNull` — 推送方式：1-立刻推送, 2-人工多选
- `PushConfigVO.java`
  - `id`(Long) — `ai_device_config.id`
  - `equipmentId`(Long) — 设备ID
  - `equipmentName`(String) — 设备名称
  - `algorithmId`(Integer) — 算法ID
  - `algorithmName`(String) — 告警类型
  - `regionName`(String) — 区县（JOIN 设备表取）
  - `pushMethod`(Integer) / `pushMethodDesc`(String)

**说明**：推送方式配置页以**设备×算法组合**为粒度展示，数据来自 `ai_device_config` 表（仅展示已推送市监局 `mclz_device_push_mapping.push_status=1` 且 `delete_status=0` 的记录）。

---

## 阶段四：后端 Service 层

### A-12 新增 `AlarmPushConfigService` 〖原 T-15〗

**目标**：推送方式配置 CRUD（设备×算法维度） + 区域权限校验

**产出文件**：
- `video_server/.../service/AlarmPushConfigService.java`
- `video_server/.../service/impl/AlarmPushConfigServiceImpl.java`（继承 `ServiceImpl<AlarmPushConfigMapper, AlarmPushConfigEntity>`）

**核心方法**：
- `IPage<PushConfigVO> pageConfig(PushConfigQueryDTO dto, UserInfo currentUser)` — 分页查询
  - 仅返回**已推送市监局（`mclz_device_push_mapping.push_status=1`）且已配置算法（`ai_device_config.delete_status=0`）**的设备+算法组合
  - 按区域权限筛选（JOIN `equipment_camera` 取 `area_code`）
- `void updatePushMethod(PushConfigUpdateDTO dto, UserInfo currentUser)` — 变更推送方式（支持单条/批量）
  - 单条：更新 `alarm_push_config.push_method`（按 `equipmentId+algorithmId` 唯一键定位）+ 同步更新该设备+算法下未推送告警的 `ai_alarm_info.push_method`
  - 批量：批量更新选中告警对应设备+算法的 `alarm_push_config.push_method`
- `AlarmPushConfigEntity getByEquipmentAndAlgorithm(Long equipmentId, Integer algorithmId)` — 按设备+算法查询配置（不存在时返回 null，视为 pushMethod=0）

**配置前提校验**（在 `updatePushMethod` 内）：
- 设备必须已推送市监局：`mclz_device_push_mapping` 中存在 `internal_device_id = equipmentId` 且 `push_status = 1` 的记录
- 设备必须配置了该算法：`ai_device_config` 表中存在 `equipment_id = equipmentId` 且 `algorithm_id = algorithmId` 且 `delete_status = 0` 的记录

**权限校验逻辑**：
- Admin（`isCityAccount == null`）：可操作所有区域
- 地市管理员（`isCityAccount == 1`）：仅可操作 `currentUser.regionId` 下属区县（用 `RegionService` 校验 `equipment_camera.area_code`）
- 区县管理员：仅可操作 `currentUser.regionId` 对应区县

**区域权限参考**：`AiAlarmReportServiceImpl.resolveRegionIdsForQuery()` 的实现模式（`regionService.getRegionIdVariantsForMatch` + 查 `RegionEntity.pid` 子节点）。

---

### A-13 新增 `AlarmPushLogService` 〖原 T-16〗

**目标**：推送日志记录和查询

**产出文件**：
- `video_server/.../service/AlarmPushLogService.java`
- `video_server/.../service/impl/AlarmPushLogServiceImpl.java`（继承 `ServiceImpl<AlarmPushLogMapper, AlarmPushLogEntity>`）

**核心方法**：
- `void saveLog(AlarmPushLogEntity log)` — 保存日志
- `List<AlarmPushLogEntity> getByAlarmId(Long alarmId)` — 按告警ID查询日志
- `void updateStatus(Long id, Integer pushStatus, String errorMessage, String responseBody)` — 更新日志状态

---

### A-14 新增 `SupervisorAlarmService` 〖原 T-17〗

**目标**：管理员/地市视角的 AI 预警管理（分页查询、推送、删除同步、导出）

**产出文件**：
- `video_server/.../service/SupervisorAlarmService.java`
- `video_server/.../service/impl/SupervisorAlarmServiceImpl.java`

**核心方法**：
- `IPage<SupervisorAlarmVO> pageSupervisorAlarm(SupervisorAlarmQueryDTO dto, UserInfo currentUser)` — 分页（区域权限筛选，关联设备名称、算法名称）
- `void pushAlarm(SupervisorAlarmPushDTO dto, UserInfo currentUser)` — 手动推送预警到市监局（异步，调用 `AlarmPushAsyncTask`）
- `void deleteAlarm(SupervisorAlarmDeleteDTO dto, UserInfo currentUser)` — 删除预警并触发删除同步
- `void retryPush(Long alarmId, UserInfo currentUser)` — 重新推送失败的预警
- `void retryDeleteSync(Long alarmId, UserInfo currentUser)` — 重新同步删除
- `void exportAlarm(SupervisorAlarmQueryDTO dto, HttpServletResponse response, UserInfo currentUser)` — 导出 Excel

**区域权限筛选逻辑**（复用 `AiAlarmReportServiceImpl.resolveRegionIdsForQuery` 模式）：
- Admin：查询所有区域（regionIds 传 null，SQL 不带 `ec.area_code IN` 条件）
- 地市管理员：`regionService.getRegionIdVariantsForMatch(currentUser.regionId)` → 得到 `[430100, 4301]` 双格式 → 查 `sys_region.pid IN (variants)` 得下属区县 → 汇总所有 4位/6位 ID 列表 → 用 `ec.area_code IN (regionIds)` 筛选告警（**走设备表 `area_code` 字段，命中 `idx_area_code` 索引**）
- 区县管理员：`regionIds = [currentUser.regionId]`（单元素，必要时双格式化）

**删除流程**：
1. 校验权限（操作预警需在当前用户管辖区域内 —— 通过 JOIN 设备表取 `ec.area_code` 校验）
2. 本地逻辑删除：`ai_alarm_info.delete_status = 1`，同时设置 `delete_sync_status = 1`（同步中）
3. 异步触发删除同步（`AlarmPushAsyncTask.deleteSync`）
4. 删除同步成功：`delete_sync_status = 2`；失败：`delete_sync_status = 3`，记录日志，支持手动重试

---

### A-15 新增 `AlarmPushAsyncTask` 〖原 T-18〗

**目标**：AI 预警异步推送到市监局（含自动重试）+ 删除同步

**产出文件**：
- `video_server/.../task/AlarmPushAsyncTask.java`

**核心方法**：
- `@Async void pushToSupervisor(Long alarmId)` — 异步推送单条预警到市监局
- `@Async void deleteSyncToSupervisor(Long alarmId)` — 异步删除同步单条预警

**推送逻辑**：
1. 查询告警 + 设备 + 算法 + **市监局设备映射（`mclz_device_push_mapping`）**信息
2. 设置 `push_status = 1`（推送中），写日志（log_type=1, push_status=1）
3. 按 `addOrUpdateRiskIdentityInfo` 格式构造请求体，字段映射如下：
   - `riskID` ← `ai_alarm_info.id`（转 String）
   - `devID` ← `mclz_device_push_mapping.platform_device_id`
   - `channelID` ← `mclz_device_push_mapping.platform_channel_id`
   - `unisCID` ← `equipment_camera.credit_code`（[AI推断]）
   - `licNo` ← `mclz_device_push_mapping.lic_no`
   - `riskTypeCode` ← `ai_algorithm.algorithm_code`（[AI推断]）
   - `riskTypeMemo` ← `ai_alarm_info.alarm_content`
   - `identifyTime` ← `ai_alarm_info.alarm_time`（格式化 `yyyy-MM-dd HH:mm:ss`）
   - `timestamp` ← `LocalDateTime.now()`（格式化 `yyyy-MM-dd HH:mm:ss`）
4. 同时调用 `addOrUpdateRiskFilePic` 推送图片固证，`picFilePath` ← `OssUtil.getObjectUrl(imageName, bucketName)`（即 `/alarm/page` 接口图片地址）
5. 成功：`push_status = 2`，`sync_status = 1`，更新日志 push_status=2
6. 失败：重试最多3次，间隔 5s/15s/30s（参考 `DevicePushAsyncTask` 重试模式）
7. 最终失败：`push_status = 3`，日志 push_status=3 + errorMessage

**删除同步逻辑**：
1. 设置 `delete_sync_status = 1`（同步中），写日志（log_type=2, push_status=1）
2. 调用 `deleteRiskIdentityInfo` 通知市监局删除
3. 成功：`delete_sync_status = 2`；失败重试3次后 `delete_sync_status = 3`

**参考**：`DevicePushAsyncTask` 的 `@Async` + 重试实现；`RegulatoryPlatformDataService` 的 `apiAuthServiceImpl.postApi()` 调用与 `ApiUrlConstants` 用法。

---

### A-16 修改 `KafkaClient.createAlarm()` 增加推送触发 〖原 T-19〗

**目标**：预警产生时根据推送方式配置决定是否自动推送

**修改文件**：
- `video_server/.../component/KafkaClient.java#createAlarm`

**修改逻辑**：
1. 在 `aiAlarmInfoService.save(aiAlarmInfoEntity)` **且仅对有效告警**（`deleteStatus == false`）后执行：
2. **行政区划来源**：直接从 `camera.getAreaCode()` 取设备行政区划编码（不冗余落库到 `ai_alarm_info`）。**不再走 `camera.getUserId() → sys_user.region_id`**。
3. 设置 `alarmContent`（由算法名称生成，[AI推断] 如"`{算法名称}`告警"）
4. **查询设备+算法推送方式配置**：`alarmPushConfigService.getByEquipmentAndAlgorithm(camera.getId(), algorithmId)`，设置 `pushMethod`
   - 配置不存在时 `pushMethod = 0`（未配置）
5. 若 `pushMethod == 1`（立刻推送）：
   - 设置 `pushStatus = 1`（推送中），更新告警
   - 触发 `AlarmPushAsyncTask.pushToSupervisor(alarmId)` 异步推送
6. 若 `pushMethod == 2`（人工多选）或 `0`（未配置）：
   - 设置 `pushStatus = 0`（待推送），不触发推送
7. **重要**：仅对 `deleteStatus == false` 的告警触发；被频率间隔过滤掉的告警（`deleteStatus == true`）不触发推送。

---

## 阶段五：后端 Controller 层

### A-17 新增 `SupervisorWarningController` 〖原 T-22〗

**目标**：管理员/地市 AI 预警管理接口

**产出文件**：
- `video_server/.../controller/SupervisorWarningController.java`

**路径**：`/supervisor/warning`，`@RestController`

**接口**：
| 方法 | 路径 | 说明 | 入参 | 权限 |
|------|------|------|------|------|
| GET | /supervisor/warning/page | 预警分页列表 | `SupervisorAlarmQueryDTO`（@Valid） | Admin/地市/区县 |
| POST | /supervisor/warning/push | 手动推送预警 | `SupervisorAlarmPushDTO`（@Valid） | Admin/地市 |
| DELETE | /supervisor/warning/delete | 删除预警并同步 | `SupervisorAlarmDeleteDTO`（@Valid） | Admin/地市 |
| POST | /supervisor/warning/retryPush | 重新推送 | `SupervisorAlarmRetryDTO`（@Valid） | Admin/地市 |
| POST | /supervisor/warning/retryDeleteSync | 重新同步删除 | `SupervisorAlarmRetryDTO`（@Valid） | Admin/地市 |
| GET | /supervisor/warning/export | 导出 Excel | `SupervisorAlarmQueryDTO` | Admin/地市 |

**规范**：
- 通过 `SessionUserUtils.getUser()` 获取当前用户传入 Service
- 返回 `ResponseResult<T>`
- 参数校验用 `@Valid`
- 导出接口注入 `HttpServletResponse`

---

### A-18 新增 `AlarmPushConfigController` 〖原 T-23〗

**目标**：推送方式配置接口

**产出文件**：
- `video_server/.../controller/AlarmPushConfigController.java`

**路径**：`/admin/push-config`，`@RestController`

**接口**：
| 方法 | 路径 | 说明 | 入参 | 权限 |
|------|------|------|------|------|
| GET | /admin/push-config/page | 推送方式配置分页列表 | `PushConfigQueryDTO` | Admin/地市/区县 |
| POST | /admin/push-config/updatePushMethod | 变更推送方式 | `PushConfigUpdateDTO`（@Valid） | Admin/地市/区县 |

---

## 阶段六：Shiro 权限配置

### A-19 配置新接口的 Shiro 权限 〖原 T-24 衍生〗

**目标**：确保新接口需要 token 认证（非 anon）

**修改文件**：
- `role_right_shiro/.../shiro/ShiroConfig.java`

**修改逻辑**：
- 确认 `/supervisor/warning/**` 与 `/admin/push-config/**` 不在 anon 路径列表中（默认需认证）
- 若现有 anon 配置使用白名单方式，则无需新增（默认拦截即可）
- 验证 `CustomerTokenFilter` 正常处理新接口的 token 校验

---

## 阶段七：前端（本次后端迭代不实现，列出供前端对接）

> 前端按 `docs/1.8.1需求相关/V1.8.1-前端对接接口文档.md` 与 `V1.8.1原型功能标注.md` 对接，本次后端迭代不包含前端任务。

| 页面 | 功能 |
|------|------|
| /supervisor/warning AI预警 | 列表、推送状态、同步字段、删除同步、导出、批量操作 |
| /admin/push-config 推送方式配置 | 地市树、列表、推送变更弹窗 |

---

## 任务总览

| 阶段 | 任务数 |
|------|--------|
| 一、数据库变更 | 3（A-01 ~ A-03） |
| 二、Entity/Enum | 4（A-04 ~ A-07） |
| 三、Mapper | 2（A-08 ~ A-09） |
| 四、DTO/VO | 2（A-10 ~ A-11） |
| 五、Service | 5（A-12 ~ A-16） |
| 六、Controller | 2（A-17 ~ A-18） |
| 七、Shiro | 1（A-19） |
| **后端合计** | **19** |
