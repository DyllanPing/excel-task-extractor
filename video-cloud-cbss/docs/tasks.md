# V1.8.1 任务拆分

> 生成日期：2026-06-16
>
> 任务顺序：数据库变更 → 后端接口 → 后端业务逻辑 → 前端
>
> 每项任务完成后确保编译通过。

> ⚠️ **延后任务（市监局推送相关，后续版本实现）**
>
> 以下任务延后至后续版本：
> - T-01 `alarm_push_config` 表、T-02 `alarm_push_log` 表
> - T-04 `ai_alarm_info` 新增推送相关字段（push_status/sync_status/push_method/delete_sync_status）
> - T-05 推送相关枚举（AlarmPushStatusEnum/AlarmSyncStatusEnum/AlarmPushMethodEnum/AlarmDeleteSyncStatusEnum）
> - T-07 `AiAlarmInfoEntity` 新增推送字段
> - T-08 `AlarmPushConfigEntity`、T-09 `AlarmPushLogEntity`
> - T-10 `AiAlarmInfoMapper.pageSupervisorAlarm`、T-11 对应XML
> - T-13 AI预警DTO/VO（SupervisorAlarmQueryDTO/PushDTO/DeleteDTO/SupervisorAlarmVO）
> - T-14 推送方式配置DTO/VO
> - T-15 `AlarmPushConfigService`、T-16 `AlarmPushLogService`
> - T-17 `SupervisorAlarmService`、T-18 `AlarmPushAsyncTask`
> - T-19 `KafkaClient.createAlarm()` 推送触发改造
> - T-22 `SupervisorWarningController`、T-23 `AlarmPushConfigController`
>
> **当前优先实现**：T-03/06/10/11/12/20/21（账号管理）+ T-24~T-40（补充需求，不含T-31/T-37/T-40）

> ⚠️ **本期不实现的任务**
>
> 以下任务本期不实现：
> - T-31 修改 `EquipmentCameraController.deleteDevice()` 增加明厨同步删除（后续版本实现）
> - T-37 新增公开视频流访问接口 `PublicVideoController`（后续版本实现）
> - T-40 配置公开视频流 anon 路径（依赖T-37，后续版本实现）

---

## 阶段一：数据库变更

### T-01 新增 `alarm_push_config` 表

**目标**：存储 AI 预警推送方式配置（按区域范围）

**SQL 变更**：
```sql
CREATE TABLE `alarm_push_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `region_id` varchar(20) NOT NULL COMMENT '区域ID',
  `region_name` varchar(100) DEFAULT NULL COMMENT '区域名称',
  `push_method` tinyint NOT NULL DEFAULT 1 COMMENT '推送方式: 1-立刻推送, 2-人工多选',
  `create_user` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_user` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除, 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_region_id` (`region_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI预警推送方式配置表';
```

**产出文件**：
- `sql/v1.8.1/01_alarm_push_config.sql`

---

### T-02 新增 `alarm_push_log` 表

**目标**：存储 AI 预警推送日志

**SQL 变更**：
```sql
CREATE TABLE `alarm_push_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `alarm_id` bigint NOT NULL COMMENT '告警ID',
  `push_status` tinyint NOT NULL DEFAULT 0 COMMENT '推送状态: 0-待推送, 1-推送中, 2-推送成功, 3-推送失败',
  `push_time` datetime DEFAULT NULL COMMENT '推送时间',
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
- `sql/v1.8.1/02_alarm_push_log.sql`

---

### T-03 修改 `sys_user` 表新增 `real_name` 字段

**目标**：将"账号"和"姓名"分开存储

**SQL 变更**：
```sql
ALTER TABLE `sys_user` ADD COLUMN `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名' AFTER `username`;
```

**影响范围**：
- `UserEntity` 新增 `realName` 字段
- 管理员新增/编辑接口需处理 `realName`
- 账号列表 VO 需包含 `realName`

**产出文件**：
- `sql/v1.8.1/03_sys_user_add_real_name.sql`

---

### T-04 修改 `ai_alarm_info` 表新增推送相关字段

**目标**：在告警表中增加推送状态、同步状态、推送方式等字段

**SQL 变更**：
```sql
ALTER TABLE `ai_alarm_info`
  ADD COLUMN `push_status` tinyint NOT NULL DEFAULT 0 COMMENT '推送状态: 0-待推送, 1-推送中, 2-推送成功, 3-推送失败' AFTER `bucket_name`,
  ADD COLUMN `sync_status` tinyint NOT NULL DEFAULT 0 COMMENT '市监局同步状态: 0-未同步, 1-已同步' AFTER `push_status`,
  ADD COLUMN `push_method` tinyint NOT NULL DEFAULT 0 COMMENT '推送方式: 0-未配置, 1-立刻推送, 2-人工多选' AFTER `sync_status`,
  ADD COLUMN `delete_sync_status` tinyint NOT NULL DEFAULT 0 COMMENT '删除同步状态: 0-待同步, 1-同步中, 2-同步成功, 3-同步失败' AFTER `push_method`,
  ADD COLUMN `alarm_content` varchar(500) DEFAULT NULL COMMENT '告警内容描述' AFTER `delete_sync_status`,
  ADD COLUMN `region_id` varchar(20) DEFAULT NULL COMMENT '所属区域ID' AFTER `alarm_content`;

CREATE INDEX `idx_push_status` ON `ai_alarm_info` (`push_status`);
CREATE INDEX `idx_region_id` ON `ai_alarm_info` (`region_id`);
```

**影响范围**：
- `AiAlarmInfoEntity` 新增6个字段
- `KafkaClient.createAlarm()` 需在创建告警时设置 `pushMethod`、`regionId`、`pushStatus`
- 预警列表 VO 需包含新字段

**产出文件**：
- `sql/v1.8.1/04_ai_alarm_info_add_push_fields.sql`

---

## 阶段二：后端 Entity/Enum/Mapper 层

### T-05 新增枚举类

**目标**：定义 V1.8.1 新增的业务枚举

**产出文件**：
- `video_server/.../enums/AlarmPushStatusEnum.java` — 预警推送状态：`PENDING(0)`, `PUSHING(1)`, `PUSH_SUCCESS(2)`, `PUSH_FAILED(3)`
- `video_server/.../enums/AlarmSyncStatusEnum.java` — 市监局同步状态：`NOT_SYNCED(0)`, `SYNCED(1)`
- `video_server/.../enums/AlarmPushMethodEnum.java` — 推送方式：`NOT_CONFIGURED(0)`, `IMMEDIATE(1)`, `MANUAL(2)`
- `video_server/.../enums/AlarmDeleteSyncStatusEnum.java` — 删除同步状态：`PENDING(0)`, `SYNCING(1)`, `SYNC_SUCCESS(2)`, `SYNC_FAILED(3)`

**规范**：遵循项目枚举风格（参考 `PushStatusEnum`、`PlatformEnum`），实现 `IEnum` 接口或使用 `@EnumValue` 注解

---

### T-06 修改 `UserEntity` 新增 `realName` 字段

**目标**：在 `UserEntity` 中新增 `realName` 字段

**修改文件**：
- `role_right_shiro/.../entity/UserEntity.java` — 新增 `private String realName;` 字段

---

### T-07 修改 `AiAlarmInfoEntity` 新增推送相关字段

**目标**：在 `AiAlarmInfoEntity` 中新增6个字段

**修改文件**：
- `video_server/.../entity/AiAlarmInfoEntity.java` — 新增 `pushStatus`、`syncStatus`、`pushMethod`、`deleteSyncStatus`、`alarmContent`、`regionId` 字段

---

### T-08 新增 `AlarmPushConfigEntity`

**目标**：新建推送方式配置实体

**产出文件**：
- `video_server/.../entity/AlarmPushConfigEntity.java`
  - `id`(Long, AUTO)
  - `regionId`(String)
  - `regionName`(String)
  - `pushMethod`(Integer) — 1:立刻推送, 2:人工多选
  - `createUser`(Long)
  - `createTime`(Date)
  - `updateUser`(Long)
  - `updateTime`(Date)
  - `isDeleted`(Integer) — `@TableLogic`

---

### T-09 新增 `AlarmPushLogEntity`

**目标**：新建预警推送日志实体

**产出文件**：
- `video_server/.../entity/AlarmPushLogEntity.java`
  - `id`(Long, AUTO)
  - `alarmId`(Long)
  - `pushStatus`(Integer)
  - `pushTime`(Date)
  - `retryCount`(Integer)
  - `errorMessage`(String)
  - `requestBody`(String)
  - `responseBody`(String)
  - `createTime`(Date)
  - `updateTime`(Date)

---

### T-10 新增 Mapper 接口

**目标**：新建 V1.8.1 相关的 Mapper 接口

**产出文件**：
- `video_server/.../mapper/AlarmPushConfigMapper.java` — 继承 `BaseMapper<AlarmPushConfigEntity>`
- `video_server/.../mapper/AlarmPushLogMapper.java` — 继承 `BaseMapper<AlarmPushLogEntity>`

**修改文件**：
- `video_server/.../mapper/AiAlarmInfoMapper.java` — 新增方法：
  - `IPage<SupervisorAlarmVO> pageSupervisorAlarm(Page<SupervisorAlarmVO> page, @Param("regionIds") List<String> regionIds, @Param("equipmentName") String equipmentName, @Param("algorithmId") Integer algorithmId, @Param("pushStatus") Integer pushStatus, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime, @Param("alarmStatus") List<Integer> alarmStatus)`
- `role_right_shiro/.../mapper/UserMapper.java` — 新增方法：
  - `IPage<AdminUserVO> pageAdminUser(Page<AdminUserVO> page, @Param("regionIds") List<String> regionIds, @Param("username") String username, @Param("realName") String realName)`

---

### T-11 新增 Mapper XML

**目标**：编写自定义 SQL

**产出文件**：
- `video_server/src/main/resources/mapper/AlarmPushConfigMapper.xml`
- `video_server/src/main/resources/mapper/AlarmPushLogMapper.xml`

**修改文件**：
- `video_server/src/main/resources/mapper/AiAlarmInfoMapper.xml` — 新增 `pageSupervisorAlarm` SQL（关联 `equipment_camera`、`ai_algorithm` 表，支持区域筛选、设备名称搜索、推送状态筛选等）
- `role_right_shiro/src/main/resources/mapper/UserMapper.xml` — 新增 `pageAdminUser` SQL（AES 解密 username 查询，关联 `sys_region` 获取区域名称）

---

## 阶段三：后端 DTO/VO 层

### T-12 新增账号管理 DTO/VO

**目标**：新建管理员账号管理相关 DTO 和 VO

**产出文件**：
- `role_right_shiro/.../dto/AdminUserAddDTO.java`
  - `username`(@NotBlank, @Size(max=20)) — 账号
  - `realName`(@NotBlank, @Size(max=20)) — 姓名
  - `regionId`(@NotBlank) — 所属区域ID
  - `password`(@NotBlank) — 密码（新增时必填）
- `role_right_shiro/.../dto/AdminUserEditDTO.java`
  - `id`(@NotNull) — 主键
  - `realName`(@Size(max=20)) — 姓名
  - `regionId` — 所属区域ID
  - `password` — 密码（编辑时可选）
- `role_right_shiro/.../dto/AdminUserQueryDTO.java` extends `BasePageDTO`
  - `regionId` — 区域ID筛选
  - `username` — 账号模糊搜索
  - `realName` — 姓名模糊搜索
- `role_right_shiro/.../dto/AdminUserResetPasswordDTO.java`
  - `id`(@NotNull) — 主键
- `role_right_shiro/.../vo/AdminUserVO.java`
  - `id`(Long) — 主键
  - `username`(String) — 账号（AES 解密后的明文手机号）
  - `realName`(String) — 姓名
  - `regionName`(String) — 所属区域名称
  - `createTime`(Date) — 创建时间

---

### T-13 新增 AI 预警 DTO/VO

**目标**：新建管理员/地市视角的预警查询和操作 DTO/VO

**产出文件**：
- `video_server/.../dto/SupervisorAlarmQueryDTO.java` extends `BasePageDTO`
  - `regionId` — 区域ID筛选
  - `equipmentName` — 设备名称模糊搜索
  - `algorithmId` — 告警类型
  - `pushStatus` — 推送状态
  - `startTime` / `endTime` — 时间区间
  - `alarmStatus` — 告警状态（多选：待处理/处理中/已处理）
- `video_server/.../dto/SupervisorAlarmPushDTO.java`
  - `alarmIds`(@NotEmpty) — 预警ID列表
- `video_server/.../dto/SupervisorAlarmDeleteDTO.java`
  - `alarmIds`(@NotEmpty) — 预警ID列表
- `video_server/.../vo/SupervisorAlarmVO.java`
  - `id`(Long) — 主键
  - `equipmentName`(String) — 设备名称
  - `equipmentCode`(String) — 设备编号（channelId）
  - `imageUrl`(String) — 告警图片
  - `algorithmName`(String) — 告警类型
  - `alarmContent`(String) — 告警内容
  - `alarmTime`(LocalDateTime) — 发生时间
  - `pushMethod`(Integer) — 推送方式
  - `pushMethodDesc`(String) — 推送方式描述
  - `syncStatus`(Integer) — 市监局同步状态
  - `syncStatusDesc`(String) — 同步状态描述
  - `pushStatus`(Integer) — 推送状态
  - `pushStatusDesc`(String) — 推送状态描述
  - `deleteSyncStatus`(Integer) — 删除同步状态
  - `deleteSyncStatusDesc`(String) — 删除同步状态描述

---

### T-14 新增推送方式配置 DTO/VO

**目标**：新建推送方式配置相关 DTO 和 VO

**产出文件**：
- `video_server/.../dto/AlarmPushConfigQueryDTO.java` extends `BasePageDTO`
  - `regionId` — 区域ID筛选
  - `equipmentName` — 设备名称
  - `startTime` / `endTime` — 时间区间
  - `pushMethod` — 推送方式
- `video_server/.../dto/AlarmPushConfigUpdateDTO.java`
  - `alarmIds`(@NotEmpty) — 预警ID列表（批量变更时使用）
  - `alarmId`(Long) — 单条预警ID
  - `pushMethod`(@NotNull) — 推送方式：1-立刻推送, 2-人工多选
- `video_server/.../vo/AlarmPushConfigVO.java`
  - `id`(Long)
  - `equipmentName`(String) — 设备名称
  - `regionName`(String) — 区县
  - `algorithmName`(String) — 告警类型
  - `alarmTime`(LocalDateTime) — 发生时间
  - `pushMethod`(Integer) — 推送方式
  - `pushMethodDesc`(String) — 推送方式描述

---

## 阶段四：后端 Service 层

### T-15 新增 `AlarmPushConfigService`

**目标**：推送方式配置 CRUD + 区域权限校验

**产出文件**：
- `video_server/.../service/AlarmPushConfigService.java`
- `video_server/.../service/impl/AlarmPushConfigServiceImpl.java`

**核心方法**：
- `IPage<AlarmPushConfigVO> pageConfig(AlarmPushConfigQueryDTO dto, UserInfo currentUser)` — 分页查询（按区域权限筛选）
- `void updatePushMethod(AlarmPushConfigUpdateDTO dto, UserInfo currentUser)` — 变更推送方式（权限校验：Admin 全量、地市仅下属区县、区县不可配置）
- `AlarmPushConfigEntity getByRegionId(String regionId)` — 按区域查询配置

**权限校验逻辑**：
- Admin：可操作所有区域
- 地市管理员：仅可操作 `currentUser.regionId` 下属区县
- 区县管理员：不可操作，抛出 `ServiceException("权限不足")`

---

### T-16 新增 `AlarmPushLogService`

**目标**：推送日志记录和查询

**产出文件**：
- `video_server/.../service/AlarmPushLogService.java`
- `video_server/.../service/impl/AlarmPushLogServiceImpl.java`

**核心方法**：
- `void saveLog(AlarmPushLogEntity log)` — 保存推送日志
- `List<AlarmPushLogEntity> getByAlarmId(Long alarmId)` — 按告警ID查询日志
- `void updatePushStatus(Long alarmId, Integer pushStatus, String errorMessage)` — 更新推送状态

---

### T-17 新增 `SupervisorAlarmService`

**目标**：管理员/地市视角的 AI 预警管理（分页查询、推送、删除同步、导出）

**产出文件**：
- `video_server/.../service/SupervisorAlarmService.java`
- `video_server/.../service/impl/SupervisorAlarmServiceImpl.java`

**核心方法**：
- `IPage<SupervisorAlarmVO> pageSupervisorAlarm(SupervisorAlarmQueryDTO dto, UserInfo currentUser)` — 管理员预警分页（按区域权限筛选，关联设备名称、算法名称）
- `void pushAlarm(SupervisorAlarmPushDTO dto, UserInfo currentUser)` — 手动推送预警到市监局（异步）
- `void deleteAlarm(SupervisorAlarmDeleteDTO dto, UserInfo currentUser)` — 删除预警并同步市监局
- `void retryPush(Long alarmId, UserInfo currentUser)` — 重新推送失败的预警
- `void retryDeleteSync(Long alarmId, UserInfo currentUser)` — 重新同步删除
- `void exportAlarm(SupervisorAlarmQueryDTO dto, HttpServletResponse response, UserInfo currentUser)` — 导出 Excel

**区域权限筛选逻辑**：
- Admin：查询所有区域
- 地市管理员：查询 `currentUser.regionId` 下属区县的预警
- 区县管理员：查询 `currentUser.regionId` 对应区县的预警
- 使用 `RegionService` 获取当前用户管辖的区域ID列表

---

### T-18 新增 `AlarmPushAsyncTask`

**目标**：AI 预警异步推送到市监局（含自动重试）

**产出文件**：
- `video_server/.../task/AlarmPushAsyncTask.java`

**核心逻辑**：
- `@Async` 异步执行推送
- 将预警信息按市监局要求的格式转换
- 调用市监局 API 推送（参考 `RegulatoryPlatformDataService` 的 API 调用模式）
- 推送失败自动重试，最多3次，间隔递增（5s → 15s → 30s）
- 更新 `ai_alarm_info.pushStatus` 和 `syncStatus`
- 记录推送日志到 `alarm_push_log`

---

### T-19 修改 `KafkaClient.createAlarm()` 增加推送触发

**目标**：预警产生时根据推送方式配置决定是否自动推送

**修改文件**：
- `video_server/.../component/KafkaClient.java`

**修改逻辑**：
1. 创建告警记录后，查询设备所属区域的推送方式配置（`AlarmPushConfigService.getByRegionId()`）
2. 从 `equipment_camera` 获取 `regionId`（需通过用户关联获取）
3. 设置 `ai_alarm_info.pushMethod` = 配置的推送方式
4. 设置 `ai_alarm_info.regionId` = 设备所属区域ID
5. 若推送方式为"立刻推送"（`pushMethod=1`），设置 `pushStatus=1`（推送中），触发 `AlarmPushAsyncTask` 异步推送
6. 若推送方式为"人工多选"（`pushMethod=2`），设置 `pushStatus=0`（待推送），不触发推送

---

### T-20 扩展 `UserService` 增加管理员 CRUD

**目标**：在 `UserService` 中增加管理员账号管理方法

**修改文件**：
- `role_right_shiro/.../service/UserService.java` — 新增接口方法
- `role_right_shiro/.../service/impl/UserServiceImpl.java` — 新增实现

**新增方法**：
- `IPage<AdminUserVO> pageAdminUser(AdminUserQueryDTO dto, UserInfo currentUser)` — 管理员账号分页查询（区域权限筛选）
- `void addAdminUser(AdminUserAddDTO dto, UserInfo currentUser)` — 新增管理员账号（密码 SHA-1 加密 + salt，username AES 加密）
- `void updateAdminUser(AdminUserEditDTO dto, UserInfo currentUser)` — 编辑管理员账号
- `void deleteAdminUser(Long id, UserInfo currentUser)` — 删除管理员账号（逻辑删除）
- `void resetPassword(Long id)` — 重置密码为 `123456`

**密码处理**：
- 新增时：生成 salt → SHA-1(password + salt, 500次迭代) → 存储
- 重置时：生成新 salt → SHA-1("123456" + salt, 500次迭代) → 更新 password 和 salt
- 参考现有 `UserRealm` 的密码加密逻辑

---

## 阶段五：后端 Controller 层

### T-21 新增 `AdminAccountController`

**目标**：管理员账号管理接口

**产出文件**：
- `video_server/.../controller/AdminAccountController.java`

**路径**：`/admin/account`

**接口**：
| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | /admin/account/page | 管理员账号分页列表 | Admin/地市 |
| POST | /admin/account/add | 新增管理员账号 | Admin/地市 |
| POST | /admin/account/update | 编辑管理员账号 | Admin/地市 |
| DELETE | /admin/account/delete | 删除管理员账号 | Admin |
| POST | /admin/account/resetPassword | 重置密码 | Admin |

**注意**：
- Controller 放在 `video_server` 模块（因为需要调用 `RegionService` 和 `SessionUserUtils`）
- Admin/地市权限校验在 Service 层处理

---

### T-22 新增 `SupervisorWarningController`

**目标**：管理员/地市 AI 预警管理接口

**产出文件**：
- `video_server/.../controller/SupervisorWarningController.java`

**路径**：`/supervisor/warning`

**接口**：
| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | /supervisor/warning/page | 预警分页列表 | Admin/地市/区县 |
| POST | /supervisor/warning/push | 手动推送预警 | Admin/地市 |
| DELETE | /supervisor/warning/delete | 删除预警并同步 | Admin/地市 |
| POST | /supervisor/warning/retryPush | 重新推送 | Admin/地市 |
| POST | /supervisor/warning/retryDeleteSync | 重新同步删除 | Admin/地市 |
| GET | /supervisor/warning/export | 导出 Excel | Admin/地市 |

---

### T-23 新增 `AlarmPushConfigController`

**目标**：推送方式配置接口

**产出文件**：
- `video_server/.../controller/AlarmPushConfigController.java`

**路径**：`/admin/push-config`

**接口**：
| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | /admin/push-config/page | 推送方式配置分页列表 | Admin/地市/区县(只读) |
| POST | /admin/push-config/updatePushMethod | 变更推送方式 | Admin/地市 |

---

## 阶段六：Shiro 权限配置

### T-24 配置新接口的 Shiro 权限

**目标**：确保新接口需要 token 认证

**修改文件**：
- `role_right_shiro/.../shiro/ShiroConfig.java` — 确认 `/admin/account/**`、`/supervisor/warning/**`、`/admin/push-config/**` 走 `token` 认证过滤器（默认 `/**` 已匹配，无需额外配置，但需确认不匹配 `anon` 路径）
- 新增 `/video/publicPlay/**` 为 `anon` 路径（公开视频流免登录访问）

---

## 阶段七：补充需求 - 数据库变更

### T-25 修改 `sys_user` 表新增 `max_group_member` 字段

**目标**：设备分享组成员数量上限按账号配置

**SQL 变更**：
```sql
ALTER TABLE `sys_user` ADD COLUMN `max_group_member` int NOT NULL DEFAULT 6 COMMENT '设备分享组成员数量上限' AFTER `polling_time`;
```

**影响范围**：
- `UserEntity` 新增 `maxGroupMember` 字段
- `UserServiceImpl.createUser()` 中将硬编码的6改为读取 `maxGroupMember`

**产出文件**：
- `sql/v1.8.1/05_sys_user_add_max_group_member.sql`

---

### T-26 新增 `user_screen_config` 表

**目标**：存储用户屏幕布局缓存配置

**SQL 变更**：
```sql
CREATE TABLE `user_screen_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `video_grid_count` int NOT NULL DEFAULT 4 COMMENT '视频个数: 1/4/9/16',
  `polling_enabled` tinyint NOT NULL DEFAULT 0 COMMENT '是否轮询: 0-否, 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户屏幕布局缓存配置表';
```

**产出文件**：
- `sql/v1.8.1/06_user_screen_config.sql`

---

## 阶段八：补充需求 - Entity/Mapper 层

### T-27 修改 `UserEntity` 新增 `maxGroupMember` 字段

**目标**：在 `UserEntity` 中新增成员数量上限字段

**修改文件**：
- `role_right_shiro/.../entity/UserEntity.java` — 新增 `private Integer maxGroupMember;` 字段

---

### T-28 新增 `UserScreenConfigEntity`

**目标**：新建用户屏幕布局缓存实体

**产出文件**：
- `video_server/.../entity/UserScreenConfigEntity.java`
  - `id`(Long, AUTO)
  - `userId`(Long)
  - `videoGridCount`(Integer) — 1/4/9/16
  - `pollingEnabled`(Integer) — 0:否, 1:是
  - `createTime`(Date)
  - `updateTime`(Date)

---

### T-29 新增 `UserScreenConfigMapper`

**目标**：新建屏幕布局缓存 Mapper

**产出文件**：
- `video_server/.../mapper/UserScreenConfigMapper.java` — 继承 `BaseMapper<UserScreenConfigEntity>`
- `video_server/src/main/resources/mapper/UserScreenConfigMapper.xml`

---

## 阶段九：补充需求 - Service 层

### T-30 修改 `UserServiceImpl.createUser()` 放开成员数量限制

**目标**：将硬编码的6改为读取账号配置的 `maxGroupMember`

**修改文件**：
- `role_right_shiro/.../service/impl/UserServiceImpl.java`

**修改逻辑**：
1. 获取当前用户的 `maxGroupMember` 配置（从 `UserEntity` 中读取）
2. 将 `if(count + addCount > 6 && addCount > 0)` 改为 `if(count + addCount > maxGroupMember && addCount > 0)`
3. 若 `maxGroupMember` 为 null，使用默认值6
4. 超过限制时返回明确提示："成员数量已达上限（当前上限：X人）"

---

### T-31 修改 `EquipmentCameraController.deleteDevice()` 增加明厨同步删除

**目标**：删除设备时同步删除明厨平台数据

**修改文件**：
- `video_server/.../controller/EquipmentCameraController.java`

**修改逻辑**：
1. 在 `deleteDevice()` 方法中，逻辑删除设备之前，检查该设备是否已推送到明厨
2. 查询 `mclz_device_push_mapping` 表，条件：`internal_device_id = videoId` 且 `push_status = 1`（已推送）
3. 若存在映射记录，调用 `regulatoryPlatformDataService.deleteDeviceInfoBatch()` 同步删除
4. 明厨删除失败不阻塞本地删除，catch 异常记录日志
5. 完整流程：删除AI配置 → 解绑资源包 → 关闭云存 → **同步删除明厨映射** → 逻辑删除设备

**关键代码位置**：[EquipmentCameraController.java:1124-1150](file:///d:/workapp/Trae%20CN/workSpace/video-cloud-cbss/video_server/src/main/java/com/unicom/video_server/controller/EquipmentCameraController.java#L1124-L1150)

---

### T-32 新增 `UserScreenConfigService`

**目标**：屏幕布局缓存 CRUD

**产出文件**：
- `video_server/.../service/UserScreenConfigService.java`
- `video_server/.../service/impl/UserScreenConfigServiceImpl.java`

**核心方法**：
- `UserScreenConfigEntity getByUserId(Long userId)` — 按用户查询配置
- `void saveOrUpdate(UserScreenConfigEntity entity)` — 保存或更新配置

---

### T-33 新增 `AiAlarmReportService`

**目标**：AI算法报表业务逻辑（统计卡片、趋势图、明细列表、导出）

**产出文件**：
- `video_server/.../service/AiAlarmReportService.java`
- `video_server/.../service/impl/AiAlarmReportServiceImpl.java`

**核心方法**：
- `AlarmStatisticsVO getStatistics(UserInfo currentUser)` — 报警统计卡片（今日/本周/本月/本年 + 同比）
- `List<AlarmTrendVO> getTrend(String dimension, Integer algorithmId, UserInfo currentUser)` — 报警趋势图数据
- `IPage<AlarmDetailVO> getDetailPage(AlarmDetailQueryDTO dto, UserInfo currentUser)` — 算法明细列表分页
- `void exportReport(AlarmDetailQueryDTO dto, HttpServletResponse response, UserInfo currentUser)` — 导出Excel

**统计卡片逻辑**：
- 今日报警：`COUNT(*) WHERE DATE(alarm_time) = CURDATE()`
- 本周报警：`COUNT(*) WHERE YEARWEEK(alarm_time) = YEARWEEK(CURDATE())`
- 本月报警：`COUNT(*) WHERE DATE_FORMAT(alarm_time, '%Y-%m') = DATE_FORMAT(CURDATE(), '%Y-%m')`
- 本年报警：`COUNT(*) WHERE YEAR(alarm_time) = YEAR(CURDATE())`
- 同比：与上期对比（如今日 vs 昨日，本周 vs 上周），计算增减百分比

**趋势图逻辑**：
- 日维度：按小时聚合（0-23点）
- 周维度：按天聚合（7天）
- 月维度：按天聚合（30天）
- 季维度：按周聚合（12周）
- 年维度：按月聚合（12月）

**明细列表逻辑**：
- 按设备+算法维度聚合：`GROUP BY equipment_id, algorithm_id`
- 返回：设备名称、设备编号、算法类型、报警次数、最近报警时间、状态

---

### T-34 新增告警时间轴查询方法

**目标**：为播放器回看轴提供告警标记数据

**修改文件**：
- `video_server/.../mapper/AiAlarmInfoMapper.java` — 新增方法
- `video_server/src/main/resources/mapper/AiAlarmInfoMapper.xml` — 新增 SQL

**新增方法**：
- `List<AlarmTimelineVO> getAlarmTimeline(@Param("equipmentId") Long equipmentId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime, @Param("algorithmId") Integer algorithmId)`

**SQL 逻辑**：
```sql
SELECT id, algorithm_id, algorithm_name, alarm_time, image_name, bucket_name
FROM ai_alarm_info
WHERE equipment_id = #{equipmentId}
  AND alarm_time BETWEEN #{startTime} AND #{endTime}
  AND delete_status = 0 AND is_misreport = 0
  -- 可选按算法筛选
ORDER BY alarm_time ASC
```

---

## 阶段十：补充需求 - DTO/VO 层

### T-35 新增屏幕布局和报表相关 DTO/VO

**目标**：新建补充需求的 DTO 和 VO

**产出文件**：
- `video_server/.../dto/ScreenConfigDTO.java`
  - `videoGridCount`(@NotNull, 1/4/9/16) — 视频个数
  - `pollingEnabled`(@NotNull, 0/1) — 是否轮询
- `video_server/.../vo/ScreenConfigVO.java`
  - `videoGridCount`(Integer)
  - `pollingEnabled`(Integer)
  - `pollingTime`(Long) — 轮询间隔（来自 sys_user）
- `video_server/.../vo/AlarmStatisticsVO.java`
  - `todayCount`(Integer) + `todayYoY`(String) — 今日报警 + 同比
  - `weekCount`(Integer) + `weekYoY`(String) — 本周报警 + 同比
  - `monthCount`(Integer) + `monthYoY`(String) — 本月报警 + 同比
  - `yearCount`(Integer) + `yearYoY`(String) — 本年报警 + 同比
- `video_server/.../vo/AlarmTrendVO.java`
  - `timeLabel`(String) — 时间标签
  - `count`(Integer) — 报警数量
- `video_server/.../dto/AlarmDetailQueryDTO.java` extends `BasePageDTO`
  - `algorithmId` — 算法类型
  - `startTime` / `endTime` — 时间范围
- `video_server/.../vo/AlarmDetailVO.java`
  - `equipmentName`(String) — 设备名称
  - `channelId`(String) — 设备编号
  - `algorithmName`(String) — 算法类型
  - `alarmCount`(Integer) — 报警次数
  - `lastAlarmTime`(LocalDateTime) — 最近报警时间
  - `status`(String) — 状态
- `video_server/.../vo/AlarmTimelineVO.java`
  - `id`(Long) — 告警ID
  - `algorithmId`(Integer) — 算法ID
  - `algorithmName`(String) — 算法名称
  - `alarmTime`(LocalDateTime) — 告警时间
  - `imageUrl`(String) — 告警图片URL

---

## 阶段十一：补充需求 - Controller 层

### T-36 修改 `EquipmentCameraController` 新增补充接口

**目标**：新增告警时间轴、设备二维码、屏幕配置、镜头翻转接口

**修改文件**：
- `video_server/.../controller/EquipmentCameraController.java`

**新增接口**：
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /video/alarmTimeline | 按设备+时间范围查询告警时间轴标记 |
| GET | /video/deviceQRCode | 生成设备专属二维码 |
| GET | /video/screenConfig | 获取屏幕布局配置 |
| POST | /video/saveScreenConfig | 保存屏幕布局配置 |
| GET | /video/flip | 镜头翻转 |

**告警时间轴接口**：
- 参数：`equipmentId`, `startTime`, `endTime`, `algorithmId`(可选)
- 返回：`List<AlarmTimelineVO>`

**设备二维码接口**：
- 参数：`equipmentId`
- 逻辑：生成包含公开H5页面URL的二维码，URL格式：`{h5BaseUrl}/publicPlay?code={channelId}`
- 返回：Base64二维码图片

**镜头翻转接口**：
- 参数：`id`(设备主键ID)
- 逻辑：复用 `control()` 方法，command 传 `flip`
- 返回：操作结果

---

### T-37 新增公开视频流访问接口

**目标**：消费者扫码后免登录查看设备视频

**产出文件**：
- `video_server/.../controller/PublicVideoController.java`

**路径**：`/video/publicPlay`（Shiro anon 路径）

**接口**：
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /video/publicPlay/{deviceCode} | 公开访问设备视频流信息 |

**逻辑**：
1. 根据 `deviceCode`（channelId）查询设备信息
2. 校验设备存在且未删除
3. 返回设备名称、视频流地址（flv/hls）
4. 访问频率限制：同一IP每分钟最多30次请求（使用 Redis 计数器或 Guava RateLimiter）

---

### T-38 新增 `AiAlarmReportController`

**目标**：AI算法报表接口

**产出文件**：
- `video_server/.../controller/AiAlarmReportController.java`

**路径**：`/aiReport`

**接口**：
| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | /aiReport/statistics | 报警统计卡片 | Admin/地市/区县 |
| GET | /aiReport/trend | 报警趋势图 | Admin/地市/区县 |
| GET | /aiReport/detailPage | 算法明细列表 | Admin/地市/区县 |
| GET | /aiReport/export | 导出Excel | Admin/地市 |

---

### T-39 修改 `GroupInfoController` 新增成员数量配置接口

**目标**：设备分享组成员数量配置

**修改文件**：
- `video_server/.../controller/GroupInfoController.java`

**新增接口**：
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /groupInfo/maxMemberConfig | 获取当前账号的成员数量上限 |
| POST | /groupInfo/updateMaxMember | 更新账号的成员数量上限 |

---

## 阶段十二：补充需求 - Shiro 权限配置

### T-40 配置公开视频流 anon 路径

**目标**：公开视频流接口免登录访问

**修改文件**：
- `role_right_shiro/.../shiro/ShiroConfig.java` — 在 anon 过滤器链中添加 `/video/publicPlay/**`

---

## 任务依赖关系

```
T-01 ─┐
T-02 ─┤
T-03 ─┼──→ T-05 ──→ T-06, T-07, T-08, T-09 ──→ T-10, T-11 ──→ T-12, T-13, T-14 ──→ T-15, T-16, T-17, T-18, T-19, T-20 ──→ T-21, T-22, T-23 ──→ T-24
T-04 ─┘

T-25 ──→ T-27 ──→ T-30
T-26 ──→ T-28 ──→ T-29 ──→ T-32

T-07 ──→ T-34
T-10 ──→ T-33 ──→ T-38

T-32, T-34, T-33 ──→ T-35 ──→ T-36, T-37, T-39 ──→ T-40
T-31 (独立，可并行)
```

**关键路径**：
- 原需求：T-04 → T-07 → T-17 → T-22（AI 预警推送是核心功能，P0 优先级）
- 补充需求：T-26 → T-28 → T-29 → T-32 → T-35 → T-36（屏幕缓存 + 报表链路）
- 补充需求：T-25 → T-27 → T-30（成员数量限制放开，改动最小，可优先完成）
- 补充需求：T-31（设备删除同步，独立任务，可并行）

---

## 预计新增/修改文件统计

| 类型 | 新增 | 修改 | 合计 |
|------|------|------|------|
| SQL | 6 | 0 | 6 |
| Entity | 3 | 3 | 6 |
| Enum | 4 | 0 | 4 |
| Mapper | 3 | 2 | 5 |
| Mapper XML | 3 | 2 | 5 |
| DTO | 10 | 0 | 10 |
| VO | 8 | 0 | 8 |
| Service | 6 | 3 | 9 |
| ServiceImpl | 6 | 3 | 9 |
| Controller | 2 | 3 | 5 |
| Task | 1 | 1 | 2 |
| Config | 0 | 1 | 1 |
| **合计** | **52** | **18** | **70** |

---

## 阶段十三：需求变更 — AI报表改造（2026-06-24 追加）

> ⚠️ 本次变更影响范围：替换原有的算法明细列表和导出为每日统计模式，新增预统计表和定时任务。

### T-41 新增 `ai_alarm_daily_stat` 统计表

**目标**：创建 AI 报警日统计预聚合表，避免大表实时 JOIN

**SQL 变更**：
```sql
CREATE TABLE `ai_alarm_daily_stat` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `region_id` varchar(20) NOT NULL COMMENT '区域ID（用户所属区域）',
  `equipment_id` bigint NOT NULL COMMENT '设备ID',
  `equipment_name` varchar(100) DEFAULT NULL COMMENT '设备名称（冗余，避免设备排行 JOIN）',
  `algorithm_id` int NOT NULL COMMENT '算法ID',
  `algorithm_name` varchar(100) DEFAULT NULL COMMENT '算法名称（冗余）',
  `alarm_count` int NOT NULL DEFAULT 0 COMMENT '报警数量',
  `misreport_count` int NOT NULL DEFAULT 0 COMMENT '误报数量',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_date_region_equip_algo` (`stat_date`, `region_id`, `equipment_id`, `algorithm_id`),
  KEY `idx_stat_date` (`stat_date`),
  KEY `idx_region_id` (`region_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI报警日统计表';
```

**产出文件**：
- `sql/v1.8.1/03_ai_alarm_daily_stat.sql`

---

### T-42 新增 `AiAlarmDailyStatEntity`

**目标**：统计表实体类

**产出文件**：
- `video_server/.../entity/AiAlarmDailyStatEntity.java`

---

### T-43 新增 `AiAlarmDailyStatMapper` + XML

**目标**：统计表 Mapper，含自定义查询 SQL

**产出文件**：
- `video_server/.../mapper/AiAlarmDailyStatMapper.java`
- `video_server/src/main/resources/mapper/AiAlarmDailyStatMapper.xml`

**SQL 方法**：

1. **`selectDailyStatPage`**：按日期范围 + 区域分组查询（device_count 动态计算）
```sql
SELECT stat_date,
       SUM(alarm_count) as total_alarm_count,
       COUNT(DISTINCT equipment_id) as device_count,
       SUM(misreport_count) as misreport_count
FROM ai_alarm_daily_stat
WHERE stat_date BETWEEN #{startDate} AND #{endDate}
  AND region_id IN (...)
GROUP BY stat_date
ORDER BY stat_date DESC
```

2. **`selectAlgorithmCounts`**：按日期查询各算法报警数（嵌套查询）
```sql
SELECT algorithm_name, SUM(alarm_count) as alarm_count
FROM ai_alarm_daily_stat
WHERE stat_date = #{statDate} AND region_id IN (...)
GROUP BY algorithm_name
```

3. **`insertOrUpdateBatch`**：批量写入（INSERT ON DUPLICATE KEY UPDATE）

---

### T-44 新增 VO（AlarmDailyStatVO / AlgorithmCountVO / DailyCompareVO）

**产出文件**：
- `video_server/.../vo/AlarmDailyStatVO.java` — 列表行
  - `statDate`(String) — 日期 yyyy-MM-dd
  - `totalAlarmCount`(Integer) — 预警总量
  - `deviceCount`(Integer) — 设备数
  - `algorithmCounts`(List\<AlgorithmCountVO\>) — 各算法报警数
  - `misreportCount`(Integer) — 误报数
  - `misreportRate`(String) — 误报率 "3.3%"
  - `compare`(DailyCompareVO) — 环比（自定义筛选时为 null）
- `video_server/.../vo/AlgorithmCountVO.java`
  - `algorithmName`(String) — 算法名称
  - `alarmCount`(Integer) — 报警数
- `video_server/.../vo/DailyCompareVO.java`
  - `totalAlarmChange`(Integer) — 总量增减
  - `totalAlarmRate`(String) — 总量增减率 "25.0%"
  - `deviceChange`(Integer)
  - `deviceRate`(String)
  - `misreportChange`(Integer)
  - `misreportRateChange`(String)

---

### T-45 新增 `AlarmDailyStatQueryDTO`（替换旧查询 DTO）

**产出文件**：
- `video_server/.../dto/AlarmDailyStatQueryDTO.java`
  - `pageNum` / `pageSize` — 分页
  - `regionId` — 区域筛选
  - `algorithmId` — 算法筛选
  - `startDate` / `endDate` — 日期范围（yyyy-MM-dd）
  - `isCustomRange`(boolean) — 是否自定义筛选（决定是否返回环比）

---

### T-46 新增 Service：`AiAlarmDailyStatService` + Impl

**产出文件**：
- `video_server/.../service/AiAlarmDailyStatService.java`
- `video_server/.../service/impl/AiAlarmDailyStatServiceImpl.java`

**核心方法**：
- `IPage<AlarmDailyStatVO> getDailyStatPage(AlarmDailyStatQueryDTO dto, UserInfo currentUser)` — 分页查询每日统计
  - 查统计表获取每日汇总
  - 嵌套查各算法名称+报警数
  - 非自定义筛选时计算环比（查上期数据对比）
  - 计算误报率
- `void exportDailyStat(AlarmDailyStatQueryDTO dto, HttpServletResponse response, UserInfo currentUser)` — 导出

**环比计算逻辑**（在 Service 层实现）：
- 日环比：查 `stat_date = 当前日期 - 1天`
- 周环比：查上周对应日期范围
- 月环比：查上月对应日期范围
- 年环比：查去年对应日期范围
- 环比字段：增减量 = 本期 - 上期，增减率 = (本期 - 上期) / 上期 * 100%

---

### T-47 修改 `AiAlarmReportController`（/detailPage → /dailyStatPage, /export → /exportDailyStat）

**修改文件**：
- `video_server/.../controller/AiAlarmReportController.java`

**变更**：
- `GET /aiReport/detailPage` → `GET /aiReport/dailyStatPage`，返回 `IPage<AlarmDailyStatVO>`
- `GET /aiReport/export` → `GET /aiReport/exportDailyStat`，导出每日统计
- 入参由 `AlarmDetailQueryDTO` 改为 `AlarmDailyStatQueryDTO`

---

### T-48 新增定时任务 `AlarmDailyStatTask`

**产出文件**：
- `video_server/.../task/AlarmDailyStatTask.java`

**逻辑**：
- `@Scheduled(cron = "0 0 1 * * ?")` 每日凌晨 1:00
- 查询前一天 `ai_alarm_info`（`DATE(alarm_time) = DATE_SUB(CURDATE(), INTERVAL 1 DAY)`）
- 关联 `equipment_camera` → `sys_user` 获取 `region_id`
- 按 `region_id + equipment_id + algorithm_id` 分组统计（`alarm_count > 0` 才写记录，无告警设备不产生统计行）
  - `alarm_count` = COUNT WHERE is_misreport=0
  - `misreport_count` = COUNT WHERE is_misreport=1
- INSERT ... ON DUPLICATE KEY UPDATE（幂等），唯一键 `uk_date_region_equip_algo`
- 异常时记录 ERROR 日志，不中断

---

### T-49 标记旧 VO/DTO 为 `@Deprecated`

**修改文件**：
- `video_server/.../vo/AlarmDetailVO.java` — 加 `@Deprecated` 注释
- `video_server/.../dto/AlarmDetailQueryDTO.java` — 加 `@Deprecated` 注释
- `video_server/.../mapper/AiAlarmInfoMapper.java` — `pageAlarmDetail` 方法加 `@Deprecated`

---

## 变更任务依赖关系

```
T-41 ──→ T-42 ──→ T-43 ──→ T-44 ──→ T-45 ──→ T-46 ──→ T-47
                                                   │
                                              T-48（并行）
                                                   │
                                              T-49（收尾）
```

---

## 变更文件统计

| 类型 | 新增 | 修改 | 说明 |
|------|------|------|------|
| SQL | 1 | 0 | 03_ai_alarm_daily_stat.sql |
| Entity | 1 | 0 | AiAlarmDailyStatEntity |
| Mapper | 1 | 0 | AiAlarmDailyStatMapper |
| Mapper XML | 1 | 0 | AiAlarmDailyStatMapper.xml |
| DTO | 1 | 1 | 新增 AlarmDailyStatQueryDTO，旧 DTO 标记 @Deprecated |
| VO | 3 | 1 | 新增 AlarmDailyStatVO / AlgorithmCountVO / DailyCompareVO，旧 VO 标记 @Deprecated |
| Service | 1 | 1 | 新增 AiAlarmDailyStatService + Impl，修改 AiAlarmReportServiceImpl |
| Controller | 0 | 1 | 修改 AiAlarmReportController |
| Task | 1 | 0 | AlarmDailyStatTask |
| **合计** | **10** | **4** | |
