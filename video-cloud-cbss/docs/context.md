# 项目全局技术上下文 —— 视频云标准版（CBSS）

> **此文件是项目全局技术上下文，AI 在涉及架构修改时必须参考。**
> 
> 本文档解释"项目为什么这样设计"，供 AI 在修改核心逻辑时保持设计一致性。
> 代码规范请参考 `.trae/rules.md`，本文档不重复规范内容。

---

## 1 系统架构概览

### 1.1 分层架构

```
┌─────────────────────────────────────────────────────────┐
│  表现层                                                  │
│  · Controller（14个控制器）                              │
│  · Swagger/Knife4j API文档                              │
├─────────────────────────────────────────────────────────┤
│  业务层                                                  │
│  · Service（20+服务）                                    │
│  · 事务管理 @Transactional                              │
│  · AOP切面（操作日志 + 权限）                            │
├─────────────────────────────────────────────────────────┤
│  集成层                                                  │
│  · VideoPlatformComponent（视频中台）                    │
│  · ElemeComponent（饿了么）                              │
│  · MeiTuanComponent（美团）                              │
│  · PlatformServer（华为摄像头）                          │
│  · CanalClient（Binlog监听）                             │
│  · KafkaClient（告警消费）                               │
│  · RegulatoryPlatformDataService（市监局）               │
├─────────────────────────────────────────────────────────┤
│  数据层                                                  │
│  · MyBatis-Plus ORM                                     │
│  · Redis（缓存/Session）                                │
│  · OSS（对象存储）                                       │
├─────────────────────────────────────────────────────────┤
│  基础设施                                                │
│  · MySQL 8.0                                            │
│  · Kafka 2.8.0                                          │
│  · Canal 1.1.4                                          │
└─────────────────────────────────────────────────────────┘
```

### 1.2 数据流向

```
外部系统                    本系统                      外部平台
┌─────────┐              ┌─────────┐               ┌─────────┐
│  CBSS   │──HMAC──→     │ OpenAPI │               │ 视频中台 │
│         │              │    ↓    │←──Canal──→    │  (WVP)  │
└─────────┘              │ 订单处理 │               └─────────┘
                         │    ↓    │               ┌─────────┐
┌─────────┐              │ 资源包  │──级联──→      │ 明厨亮灶 │
│ AI引擎  │──Kafka──→    │   ↓     │               │  中台   │
│         │              │ 设备    │──推送──→      └─────────┘
└─────────┘              │   ↓     │               ┌─────────┐
                         │ AI配置  │──同步──→      │ 市监局  │
                         │   ↓     │               │  API    │
                         │ 告警    │               └─────────┘
                         └─────────┘               ┌─────────┐
                                                   │  美团   │
                                                   │ 饿了么  │
                                                   └─────────┘
```

---

## 2 模块职责说明

### 2.1 三模块依赖链

```
video_server（核心业务）
    ↓ 依赖
role_right_shiro（认证授权）
    ↓ 依赖
unicom_common（公共工具）
    ↓ 无依赖
```

**依赖原则**：详见宪法 §1.1，严禁反向依赖。

### 2.2 各模块职责边界

| 模块 | artifactId | 职责 | 禁止 |
|---|---|---|---|
| `unicom_common` | unicom_common | 工具类、全局配置、枚举、异常处理、Redis封装 | 业务逻辑、外部集成、数据库实体 |
| `role_right_shiro` | role_right_shiro | 登录认证、用户管理、Shiro安全、操作日志、Session管理 | 设备管理、资源包、AI配置 |
| `video_server` | video_server | 设备管理、AI配置、资源包、CBSS对接、监管推送、告警处理 | 认证逻辑（调用 role_right_shiro） |

### 2.3 模块间协作方式

- **video_server → role_right_shiro**：通过 `SessionUserUtils.getUser()` 获取当前用户，不直接操作用户表
- **video_server → unicom_common**：使用 `ResponseResult`、`ServiceException`、`RedisComponent` 等公共能力
- **role_right_shiro → unicom_common**：继承 `BaseExceptionHandler`，使用公共异常处理

---

## 3 架构决策记录（ADR）

### ADR-001：资源包绑定双模式

| 属性 | 内容 |
|---|---|
| **决策ID** | `dd:resource_binding_dual_mode` |
| **现状** | 云存包用 `equipment_camera.resourceId` 直接关联（旧模式）；AI/推送包用 `device_resource` 中间表关联（新模式） |
| **决策原因** | [推断] 旧系统云存包绑定设计较早，后续新增AI/推送包时采用更灵活的中间表设计，支持多资源包绑定同一设备 |
| **违反风险** | 查询设备绑定的资源包时遗漏某种模式，导致数据不一致；绑定/解绑逻辑未按 resourceType 分发，操作错误表 |

**实现要点**：
- `ResourcePackageServiceImpl.bindDevicesToResource()` 按 `resourceType` 分发
- 查询设备资源包时需 UNION 两种模式或分别查询

### ADR-002：用户名AES加密存储

| 属性 | 内容 |
|---|---|
| **决策ID** | `dd:username_aes_encryption` |
| **现状** | `sys_user.username` 使用 AES 加密存储，Mapper XML 查询需 `AES_DECRYPT(FROM_BASE64(username), UNHEX(HEX(key)))` |
| **决策原因** | [推断] 用户名（手机号）属于敏感个人信息，需加密存储以满足数据安全合规要求 |
| **违反风险** | 用户名查询直接用 MyBatis-Plus 条件构造器，查询失败返回空结果；泄露明文手机号 |

**实现要点**：
- 用户名查询必须走自定义 XML SQL
- 新增用户相关查询接口时需使用解密函数

### ADR-003：区域双轨制

| 属性 | 内容 |
|---|---|
| **决策ID** | `dd:region_dual_track` |
| **现状** | 系统使用 `sys_region`，CBSS 使用 `cbss_region`，通过 `sys_region_mapping` 映射 |
| **决策原因** | [推断] CBSS 系统的区域编码体系与本项目不同，需维护两套区域数据并建立映射关系 |
| **违反风险** | CBSS 订单中的区域编码直接关联系统用户，查询失败；区域统计数据来源混淆 |

**实现要点**：
- CBSS 订单处理时需通过映射表转换区域编码
- 区域相关查询需明确数据来源

### ADR-004：告警频率过滤用软删除

| 属性 | 内容 |
|---|---|
| **决策ID** | `dd:alarm_soft_delete_filter` |
| **现状** | 频率过滤后的无效告警 `deleteStatus=true`，但记录仍保留在数据库 |
| **决策原因** | [推断] 保留无效告警用于统计分析、误报标记、频率算法优化，避免物理删除丢失数据 |
| **违反风险** | 查询有效告警未加 `deleteStatus=false` 条件，返回无效告警污染结果；告警统计数据不准确 |

**实现要点**：
- 所有告警查询必须加 `deleteStatus=false` 条件
- 告警统计需区分有效/无效

### ADR-005：推送通道ID映射

| 属性 | 内容 |
|---|---|
| **决策ID** | `dd:push_channel_id_mapping` |
| **现状** | 内部 channelId 与外部平台 channelId 不一致，通过 `mclz_device_push_mapping.platformChannelId` 解决 |
| **决策原因** | [推断] 不同平台（明厨亮灶、市监局）对设备通道的编码规则不同，需维护映射关系 |
| **违反风险** | 推送/删除省监局数据时使用内部 channelId，操作失败或操作错误设备 |

**实现要点**：
- 推送前查询映射表获取外部 channelId
- 删除推送数据时使用映射后的通道ID

---

## 4 核心业务流程

### 4.1 设备生命周期流程

```
注册 → 入库 → Canal监听 → 开启云存 → 使用 → 删除
```

| 步骤 | 模块 | 关键操作 |
|---|---|---|
| 设备注册 | video_server | 扫码/手动/CBSS/NVR 多种入口，生成国标编码 |
| 设备入库 | video_server | `online=2, regStatus=0`，等待视频中台注册 |
| Canal监听 | video_server | 监听 `wvp_device_channel INSERT`，触发云存+音频开启 |
| 设备使用 | video_server | 点播、回放、云台、AI配置、推送等 |
| Canal状态同步 | video_server | 监听 `UPDATE`，同步在线/离线状态 |
| 设备删除 | video_server | 删除AI配置 → 解绑资源包 → 关闭云存 → 逻辑删除 |

**涉及模块**：`EquipmentCameraService`, `CanalClient`, `VideoPlatformComponent`

### 4.2 CBSS订单处理流程

```
HMAC校验 → Redis防重 → userStatus分发 → 资源包创建/更新 → 设备绑定/解绑
```

| userStatus | 处理逻辑 | 模块 |
|---|---|---|
| 0（开户） | 保存订单 → 创建用户 → 创建资源包 → 绑定设备 | `CbssOrderInfoServiceImpl` |
| 1（变更） | 按 modifyTag 分发：ADD/CANCEL/CHANGE | `CbssOrderInfoServiceImpl` |
| 10（停机） | 解绑设备 → 资源包 endDate=当天 | `CbssOrderInfoServiceImpl` |
| 11（复机） | 恢复 endDate → 恢复 AI/推送/美团/淘宝 | `CbssOrderInfoServiceImpl` |
| 12（销户） | 同停机 | `CbssOrderInfoServiceImpl` |
| 13（撤单） | 清理所有关联数据 | `CbssOrderInfoServiceImpl` |

**并发控制**：`ConcurrentHashMap<String, Lock>` 按手机号粒度加锁，防止同一用户订单并发冲突。

**幂等设计**：Redis 防重，5秒内相同请求 hash 返回成功。

### 4.3 AI算法配置流程

```
校验 → 先中台配置 → 后本地落库（事务补偿）
```

| 步骤 | 模块 | 说明 |
|---|---|---|
| 权限校验 | video_server | 设备权限 + 资源包归属 + 资源包类型 + 额度 |
| 中台配置 | VideoPlatformComponent | 调用 `setAiConfigByCode`，人流统计算法走 `PlatformServer` |
| 本地落库 | video_server | `AiConfigureLocalTxService.bindAndSaveAiConfig`，`@Transactional` |

**补偿机制**：
- 本地事务失败 → 回滚本地数据
- 中台配置已生效 → 需人工或定时任务补偿
- **风险**：中台与本地数据不一致，需监控补偿

### 4.4 设备推送监管平台流程

```
额度校验 → 创建TaskTrace → 国标级联 → 推送数据 → 更新状态
```

| 步骤 | 模块 | 说明 |
|---|---|---|
| 额度校验 | video_server | 推送资源包额度检查 |
| 国标级联 | VideoPlatformComponent | 级联到明厨中台 + 市监局 |
| 数据推送 | RegulatoryPlatformDataService | 推送到市监局 API |
| 状态更新 | video_server | 更新 `mclz_device_push_mapping.pushStatus` |

**失败处理**：无自动重试，需手动重新触发 `POST /regulatoryPlatform/pushDeviceDataBatch`。

### 4.5 用户认证流程

```
登录 → Realm认证 → Session存储 → authToken返回 → 请求验证
```

| 登录方式 | Realm | 特殊逻辑 |
|---|---|---|
| 密码登录 | UserRealm | SHA-1 + salt 500次迭代；30天未登录限制 |
| 手机验证码登录 | PhoneRealm | 无密码验证，无30天限制 |

**Session存储**：Redis（生产）或本地内存（开发），通过 `unicom.session.cacheType` 配置。

---

## 5 外部集成说明

### 5.1 外部组件清单

| 组件 | 协议 | 认证方式 | 多实例 | 关键API |
|---|---|---|---|---|
| `VideoPlatformComponent` | HTTPS REST | accessId + accessSecret | 是（逗号分隔，index=0主平台，index=2明厨亮灶） | play/start, setAiConfigByCode, ossCloudRecord |
| `ElemeComponent` | HTTPS REST | appKey + appSecret + 签名 | 否 | validateShopVideoStatus, syncShopVideoDevices |
| `MeiTuanComponent` | HTTPS REST | RSA签名 + HMAC-SHA256 | 否 | syncBind, syncUnbind |
| `PlatformServer` | TCP Socket(9022) | HTTP Digest | 否 | 设备注册, 过线统计配置 |
| `CanalClient` | Canal Protocol | 无 | 否 | 监听 wvp_device_channel INSERT/UPDATE |
| `KafkaClient` | Kafka Protocol | SASL_PLAINTEXT | 否 | 消费 key=aiAlarm 的消息 |
| `RegulatoryPlatformDataService` | HTTPS REST | clientId + clientSecret + token | 否 | 许可证校验, 设备推送, 国标级联 |

### 5.2 超时与重试策略

| 组件 | 超时配置 | 重试策略 | 降级策略 |
|---|---|---|---|
| `VideoPlatformComponent` | [建议] 连接超时5s，读取超时30s | [建议] 失败重试1次，间隔2s | 云存操作失败仅日志，不影响其他服务 |
| `ElemeComponent` | [建议] 连接超时5s，读取超时15s | [建议] 失败重试1次 | 同步失败记录日志，下次定时任务补偿 |
| `MeiTuanComponent` | [建议] 连接超时5s，读取超时15s | [建议] 失败重试1次 | 绑定/解绑失败记录日志，人工处理 |
| `PlatformServer` | [建议] Socket超时10s | [建议] 失败重试1次 | 人流数据查询失败跳过，下次定时任务获取 |
| `RegulatoryPlatformDataService` | [建议] 连接超时5s，读取超时30s | 无自动重试 | 推送失败更新状态为 PUSH_FAILED，手动触发 |

### 5.3 外部调用注意事项

- **视频中台多实例**：`videoPlatform.url` 逗号分隔配置，`platformId=3` 的设备自动路由到 `index=2`（明厨亮灶）
- **Canal 监听**：仅监听 INSERT/UPDATE，DELETE 不处理；音频开启失败仅日志
- **Kafka 消费**：告警消息需经过频率过滤（Redis 缓存），无效告警标记 `deleteStatus=true`

---

## 6 事务边界与数据一致性

### 6.1 需要事务的操作

| 操作 | 事务范围 | 模块 | 说明 |
|---|---|---|---|
| CBSS订单处理 | order + service + attr + resource_package + device_resource | `CbssOrderInfoServiceImpl` | [推断] 多表写入，需整体事务 |
| AI配置保存 | device_resource + ai_device_config + ai_plan | `AiConfigureLocalTxService.bindAndSaveAiConfig` | 明确标注 `@Transactional` |
| 资源包绑定/解绑 | equipment_camera 或 device_resource + ai_device_config | `ResourcePackageServiceImpl` | [推断] 按资源类型涉及不同表 |
| 设备删除 | ai_device_config + device_resource + equipment_camera | `EquipmentCameraServiceImpl` | [推断] 多表删除，需整体事务 |
| 推送任务 | mclz_device_push_mapping + mclz_device_push_task_trace + device_resource | `DevicePushAsyncTask` | [推断] 状态更新需事务 |

### 6.2 不需要事务的操作

| 操作 | 原因 | 模块 |
|---|---|---|
| 设备状态同步 | Canal 监听单表 UPDATE，无多表操作 | `CanalClient` |
| 告警频率过滤 | Redis 缓存操作 + 单条 INSERT，无多表操作 | `KafkaClient` |
| 视频点播/回放 | 仅调用视频中台 API，无数据库操作 | `EquipmentCameraServiceImpl` |
| 定时任务清理 | 物理删除单表历史数据 | `AlarmInfoRemoveTask`, `UserResourceTask` |

### 6.3 分布式事务风险点

| 场景 | 风险 | 补偿机制 |
|---|---|---|
| AI配置（先中台后本地） | 本地失败但中台已生效 | 人工调用删除 API 或定时任务补偿 |
| 设备推送（多步骤） | 中间步骤失败，部分数据已推送 | 更新 TaskTrace 状态为 FAILED，手动重新触发 |
| CBSS复机恢复 | 多个推送恢复独立 try-catch，部分失败 | 不影响其他恢复，失败部分需人工处理 |

---

## 7 缓存策略

### 7.1 Redis 使用场景

| 场景 | 缓存键 | TTL | 说明 |
|---|---|---|---|
| Session 存储 | Shiro Session ID | 900秒（`unicom.session.timeOut`） | 用户登录状态 |
| 防回放攻击 | sign 值 | 120秒（`unicom.session.replayTimeOut`） | 请求签名缓存 |
| CBSS防重 | 请求 hash | 5秒 | 订单重复提交防护 |
| 告警频率过滤 | `alarm_data:{cameraId}_{algorithmCode}` | `frequency*60+30` 秒 | 告警计数与时间窗口 |
| 美团签名缓存 | [建议] `meituan_sign:{requestId}` | [建议] 300秒 | 防止签名重复使用 |

### 7.2 缓存键规范 [建议]

```
{业务域}:{实体}:{标识}:{属性}

示例：
- session:{sessionId}              # Session数据
- alarm:device:{cameraId}:{algo}   # 告警频率
- cbss:order:{phone}:{hash}        # CBSS防重
- cache:user:{userId}:info         # 用户信息缓存
```

### 7.3 TTL 策略 [建议]

| 数据类型 | TTL 建议 | 原因 |
|---|---|---|
| Session | 900秒（可配置） | 与业务会话时长匹配 |
| 防重/防回放 | 5~120秒 | 短期防护，避免内存占用 |
| 业务缓存 | 5~30分钟 | 根据数据变更频率调整 |
| 告警频率 | 动态（frequency*60+30） | 与告警业务逻辑绑定 |

---

## 8 并发控制

### 8.1 已使用的并发控制方式

| 场景 | 控制方式 | 实现位置 |
|---|---|---|
| CBSS订单处理 | `ConcurrentHashMap<String, Lock>` + `ReentrantLock` | `CbssOrderInfoServiceImpl`，按手机号粒度加锁 |
| Session 防回放 | Redis 缓存 sign 值 | `CustomerTokenFilter` |
| CBSS防重 | Redis 缓存请求 hash | `CbssOrderInfoServiceImpl.before()` |

### 8.2 其他并发风险场景 [建议]

| 场景 | 风险 | 建议控制方式 |
|---|---|---|
| 资源包额度扣减 | 多设备同时绑定，额度超卖 | 数据库乐观锁（version字段）或 Redis 分布式锁 |
| AI配置并发修改 | 同一设备多用户同时配置 | 设备粒度分布式锁 |
| 推送任务并发 | 同一设备多次推送 | TaskTrace 状态检查 + 分布式锁 |
| 告警频率计数 | Kafka 并发消费 | Redis 原子操作（INCR）已实现 |

### 8.3 分布式锁建议 [建议]

```java
// 建议使用 Redisson 或 Redis SETNX 实现
String lockKey = "lock:resource:{resourceId}:bind";
try {
    if (redisComponent.tryLock(lockKey, 10, TimeUnit.SECONDS)) {
        // 执行绑定逻辑
    } else {
        throw new ServiceException("操作繁忙，请稍后重试");
    }
} finally {
    redisComponent.unlock(lockKey);
}
```

---

## 9 数据库索引与性能

### 9.1 核心表索引需求 [推断]

| 表 | 推荐索引 | 查询场景 |
|---|---|---|
| `equipment_camera` | `idx_user_id`, `idx_device_channel(deviceId, channelId)`, `idx_resource_id`, `idx_delete_status_online(deleteStatus, online)` | 用户设备列表、设备查询、资源包绑定设备、在线状态查询 |
| `resource_package` | `idx_user_id`, `idx_order_id`, `idx_end_date`, `idx_resource_type` | 用户资源包列表、订单关联、到期查询、类型筛选 |
| `device_resource` | `idx_equipment_id`, `idx_resource_id`, `idx_resource_type_id` | 设备绑定查询、资源包设备列表、类型筛选 |
| `ai_device_config` | `idx_equipment_id`, `idx_equipment_algorithm(equipmentId, algorithmId)` | 设备AI配置列表、特定算法配置查询 |
| `ai_alarm_info` | `idx_equipment_algorithm_time(equipmentId, algorithmId, alarmTime)`, `idx_user_time(userId, alarmTime)` | 设备告警列表、用户告警列表（分页） |
| `mclz_device_push_mapping` | `idx_internal_device_id`, `idx_platform_type_status(platformType, pushStatus)` | 设备推送映射查询、推送状态筛选 |
| `sys_user` | `idx_region_id`, `idx_user_id_cbss(userIdCbss)` | 区域用户查询、CBSS用户关联 |

### 9.2 查询优化建议 [建议]

| 场景 | 优化建议 |
|---|---|
| 设备分页列表 | 使用覆盖索引，避免 SELECT *；大分页使用游标分页 |
| 告警分页查询 | `alarmTime` 范围查询 + 索引；避免深分页 |
| 用户名查询 | 走自定义 SQL 使用 AES_DECRYPT，避免全表扫描 |
| 资源包到期查询 | `endDate` 索引 + 定时任务批量处理，避免实时扫描 |
| 多表关联查询 | 避免 N+1 问题，使用 JOIN 或批量查询 |

### 9.3 数据量预估 [推断]

| 表 | 预估数据量 | 增长速度 | 清理策略 |
|---|---|---|---|
| `equipment_camera` | 中等（万级） | 用户增长 | 逻辑删除，定期清理 |
| `ai_alarm_info` | 大（百万级） | 告警频率 | 180天物理删除 |
| `resource_package` | 中等（万级） | 订单增长 | 180天过期物理删除 |
| `device_resource` | 中等（万级） | 绑定操作 | 随设备删除清理 |

---

## 10 定时任务清单

| 任务 | Cron | 职责 | 模块 |
|---|---|---|---|
| `VideoPlatformAsyncTask.statusAsync()` | 可配置（默认20分钟） | 同步设备在线状态 + 开启未同步云存 | video_server |
| `VideoPlatformAsyncTask.resourceSync()` | `0 2 0 * * ?` | 处理到期资源包 + 解绑到期设备 | video_server |
| `AlarmInfoRemoveTask` | `0 2 0 * * ?` | 清理180天前告警 | video_server |
| `UserResourceTask.createUserResource()` | `0 58 23 ? * SUN` | 周用户资源包统计 | video_server |
| `UserResourceTask.removeResourcePackage()` | `0 2 0 * * ?` | 清理180天前过期资源包 | video_server |
| `PeopleCountingTask` | `0 0 * * * ?` | 人流数据采集 | video_server |
| `PushStreamAcceptanceTask` | 可配置 | 企业数据上传 FTP | video_server |

**定时任务注意事项**：
- 多个任务在 `00:02` 执行，需确保数据库连接池充足
- 清理任务使用物理删除，需确保索引优化
- 状态同步任务调用视频中台，需处理超时

---

## 11 非功能需求约束

### 11.1 安全约束

**认证鉴权**（详见知识库 §8）：

| 鉴权类型 | 适用路径 | 机制 |
|---|---|---|
| `anon` | /login/\*\*, /openApi/\*\*, /misreport/\*\*, /video/api/play, /region/regionTree | Shiro 免认证 |
| `token` | /\*\*（其余所有） | Header: authToken（AES 加密 SessionID） |
| `hmac` | /openApi 内部分接口 | Header: appKey + timestamp + signature（HMAC-SHA256） |
| `meituan_sign` | /openApi/play, /openApi/shop/sync | Header: Accept-AccessKey + Accept-Time + Accept-Nonce + Accept-Sign |
| `secret_key` | /misreport/\*\* | Param: secretKey 参数 |

**数据加密**（详见知识库 §8.3）：

| 算法 | 用途 | 密钥来源 |
|---|---|---|
| AES（ECB/PKCS5Padding） | authToken 加解密、用户名加密存储 | 固定密钥 |
| RSA（2048bit） | 登录密码加密、请求签名验证 | `key.properties` 文件 |
| SHA-1 | 用户密码哈希 | 用户 salt，500次迭代 |
| HMAC-SHA256 | OpenAPI 接口签名 | appKey 对应的 appSecret |
| SM4（CBC/ECB） | 国密加解密 | BouncyCastle 提供者 |

**配置加密**：Jasypt `ENC()` 加密覆盖 `spring.datasource.password`、`spring.redis.password` 等敏感配置项。

**敏感数据脱敏** [建议]：日志中手机号中间4位用 `*` 替换（如 `138****5678`），身份证号保留前3后4位。可使用 Hutool 的 `DesensitizedUtil`。

**SQL注入防护** [建议]：MyBatis-Plus 的 `LambdaQueryWrapper` 已参数化查询，可防注入；自定义 XML 中禁止使用 `${}` 拼接用户输入，必须用 `#{}`。

**接口防刷** [建议]：现有防回放机制（sign 缓存120秒）仅覆盖签名验证路径；建议对 /login/\*\* 路径增加 IP 维度限流（如 Guava RateLimiter 或 Redis 滑动窗口，单IP每分钟最多10次）。

### 11.2 性能约束

| 约束项 | 要求 | 来源 |
|---|---|---|
| 接口响应时间 | 常规查询 < 200ms，复杂报表 < 2s | [建议] |
| 分页限制 | pageSize 上限 100，Service 层校验 | 宪法 §5.3 |
| 批量操作限制 | 单次批量操作上限 500 条；导出条数上限 10000 条，超出需异步处理 | [建议] |
| 数据库查询 | 禁止全表扫描，复杂查询需走索引（详见 §9） | 宪法 §7 |
| 文件处理 | 大文件上传/下载使用异步处理，避免阻塞请求线程 | [建议] |

### 11.3 可用性约束

**外部依赖超时与重试** [建议]：详见 §5.2 超时与重试策略表。

**缓存策略**（详见 §7）：Session 存储（900s）、防回放（120s）、CBSS防重（5s）、告警频率过滤（动态TTL）。

**降级方案** [建议]：视频中台不可用时，设备点播/回放返回"服务暂不可用"；Canal 断连时，定时任务 `statusAsync`（20分钟）兜底同步设备状态；Kafka 不可用时，告警数据暂存本地队列或数据库，恢复后补录。

**定时任务容错** [建议]：任务失败后记录错误日志 + 更新任务状态；连续失败3次触发告警通知运维；清理类任务需支持断点续跑（记录最后处理的ID或时间）。

### 11.4 数据完整性约束

**事务边界**（详见 §6）：CBSS订单处理、AI配置保存、资源包绑定/解绑、设备删除、推送任务状态更新需事务；设备状态同步、告警频率过滤、视频点播不需要事务。

**逻辑删除**（详见知识库 §2.4）：`ai_device_config`、`group_info`、`group_camera_relation`、`user_group_relation`、`mclz_device_push_mapping` 使用 `@TableLogic`；`equipment_camera`、`resource_package` 手动逻辑删除，查询时必须加 `deleteStatus = false / 0` 条件。

**数据归档/清理策略** [建议]：

| 数据类型 | 保留周期 | 清理方式 | 执行任务 |
|---|---|---|---|
| 告警信息 | 180天 | 物理删除 | `AlarmInfoRemoveTask`（每天00:02） |
| 过期资源包 | 180天 | 物理删除 | `UserResourceTask.removeResourcePackage()`（每天00:02） |
| 操作日志 | [建议] 365天 | [建议] 归档到历史表后物理删除 | [建议] 新增定时任务 |
| 推送任务轨迹 | [建议] 90天 | [建议] 物理删除 | [建议] 新增定时任务 |

### 11.5 可维护性约束

**日志规范**（详见宪法 §6.1）：统一使用 SLF4J（Lombok `@Slf4j`），禁止直接使用 Log4j/Log4j2；使用 `{}` 占位符禁止字符串拼接；异常日志须包含异常对象；禁止输出敏感信息。

**日志级别约定** [建议]：日志级别定义详见宪法 §6.1。补充：WARN 用于可恢复的异常或业务异常（如外部调用超时但已降级、额度不足）；ERROR 用于需关注的系统异常（如数据库连接失败、未预期的 RuntimeException）。

**接口文档** [建议]：所有 Controller 方法必须加 `@Operation(summary = "...")` 注解；所有 DTO/VO 字段必须加 `@Schema(description = "...")` 注解；新增接口必须同步更新 Swagger 分组。

---

## 附录：技术栈清单

技术栈版本详见宪法附录C。