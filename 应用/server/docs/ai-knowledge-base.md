# AI视界 - 视频云标准版（CBSS）结构化知识库

```yaml
---
project_id: ai_video
project_name: AI视界-视频云商企版
artifact_id: ai_video
version: 0.1-SNAPSHOT
java_version: 1.8
spring_boot_version: 2.2.0.RELEASE
server_port: 9900
module_count: 3
api_endpoint_count: 150
db_table_count: 35
---
```

---

## 目录

- [1 术语表](#1-术语表)
- [2 项目元信息](#2-项目元信息)
- [3 数据模型](#3-数据模型)
- [4 业务规则引擎](#4-业务规则引擎)
- [5 业务流程](#5-业务流程)
- [6 系统架构](#6-系统架构)
- [7 API接口索引](#7-api接口索引)
- [8 安全机制](#8-安全机制)
- [9 定时任务](#9-定时任务)
- [10 配置与部署](#10-配置与部署)
- [11 FAQ](#11-faq)

---

## 1 术语表

| id | name | definition | aliases | related_to |
|---|---|---|---|---|
| `resource_package` | 资源包 | 系统核心计费和额度管理单元，分3种类型（云存/AI算法/平台推送），通过`resource_type`字段区分 | 资源包、套餐 | `equipment_camera`, `device_resource` |
| `equipment_camera` | 设备/摄像头 | 系统核心实体，代表一个视频监控通道，通过deviceId+channelId国标编码唯一标识 | 摄像头、设备、通道 | `resource_package`, `ai_device_config` |
| `cbss` | CBSS | 联通业务支撑系统，外部订单来源，通过OpenAPI对接 | 联通BSS | `cbss_order_info`, `cbss_service_info` |
| `gb28181` | GB28181 | 国标视频监控联网标准，用于设备注册、级联推送 | 国标 | `equipment_camera`, `video_platform` |
| `video_platform` | 视频中台 | 视频流媒体核心平台，提供点播/回放/云台/云存/AI配置等能力 | WVP、流媒体平台 | `VideoPlatformComponent` |
| `mclz` | 明厨亮灶 | 餐饮行业视频监控场景，对应platformId=3 | 明厨 | `equipment_camera.platform_id` |
| `device_resource` | 设备资源绑定 | AI算法包和平台推送包与设备的中间关联表，云存包不使用此表 | 设备资源关系 | `resource_package`, `equipment_camera` |
| `push_mapping` | 推送映射 | 内部设备与外部平台设备标识的映射关系，解决通道ID不一致问题 | 推送映射 | `equipment_camera`, `mclz_device_push_mapping` |
| `ai_config` | AI算法配置 | 设备上绑定的AI算法实例，包含区域坐标、频率、布防时段等 | 算法配置 | `ai_device_config`, `ai_plan` |
| `scene` | 场景 | AI算法的业务场景分类（聚类市场/明厨亮灶/企业办公），决定算法包数量 | 场景 | `aispUsetype74`, `resource_package_type` |
| `auth_token` | 认证令牌 | 请求头`authToken`携带的AES加密Session ID，用于无状态认证 | token | `CustomerTokenFilter`, `ShiroSession` |
| `canal` | Canal | 阿里开源的MySQL Binlog监听组件，用于实时同步视频中台数据库变更 | Canal | `CanalClient` |
| `kafka_alarm` | Kafka告警 | AI算法检测产生的告警消息，通过Kafka消费并写入本地数据库 | AI告警 | `KafkaClient`, `ai_alarm_info` |

---

## 2 项目元信息

### 2.1 技术栈

| component | version | purpose | module |
|---|---|---|---|
| Spring Boot | 2.2.0.RELEASE | 应用框架 | root |
| Java | 1.8 | 运行时 | root |
| MyBatis-Plus | 3.3.1 | ORM框架 | unicom_common |
| MyBatis | 3.5.5 | SQL映射 | root |
| Apache Shiro | 1.5.3 | 认证授权 | role_right_shiro |
| MySQL | 8.0 | 关系数据库 | - |
| Druid | 1.1.21 | 连接池 | root |
| Redis | - | 缓存/Session存储 | root |
| Kafka | 2.8.0 | AI告警消息队列 | video_server |
| Canal | 1.1.4 | Binlog监听 | video_server |
| Swagger/Knife4j | 3.0.3 | API文档 | unicom_common |
| MapStruct | 1.5.2.Final | 对象映射 | root |
| Lombok | - | 代码简化 | root |
| EasyExcel | 2.1.7 | Excel导出 | root |
| Hutool | 5.8.x | 加密/FTP工具 | video_server |
| OkHttp | - | HTTP客户端 | root |
| Forest | 1.5.31 | HTTP客户端声明式 | unicom_common |
| Jasypt | 3.0.5 | 配置文件加密 | video_server |
| Fastjson2 | 2.0.9 | JSON处理 | unicom_common |
| Guava | 23.0 | 本地缓存/工具 | unicom_common |

### 2.2 模块依赖

```mermaid
graph TD
    VS[video_server<br/>核心业务] --> RRS[role_right_shiro<br/>认证授权]
    RRS --> UC[unicom_common<br/>公共工具]
    VS --> UC
```

| module | artifact_id | depends_on | responsibility |
|---|---|---|---|
| `video_server` | video_server | role_right_shiro, unicom_common | 设备管理、AI配置、资源包、CBSS对接、监管推送 |
| `role_right_shiro` | role_right_shiro | unicom_common | 登录认证、用户管理、Shiro安全、操作日志 |
| `unicom_common` | unicom_common | 无 | 工具类、配置、枚举、异常处理、Redis封装 |

### 2.3 主键策略

| strategy | entities |
|---|---|
| `ASSIGN_ID`(雪花算法) | `equipment_camera`, `resource_package`, `sys_user` |
| `AUTO`(数据库自增) | `device_resource`, `ai_device_config`, `ai_alarm_info`, `mclz_device_push_mapping`, `mclz_device_push_task_trace`, `group_info`, `group_camera_relation`, `user_group_relation` |

### 2.4 逻辑删除策略

| entity | field | type | annotation |
|---|---|---|---|
| `ai_device_config` | deleteStatus | Integer | `@TableLogic` |
| `group_info` | deleteStatus | Integer | `@TableLogic` |
| `group_camera_relation` | deleteStatus | Integer | `@TableLogic` |
| `user_group_relation` | deleteStatus | Integer | `@TableLogic` |
| `mclz_device_push_mapping` | isDeleted | Integer | `@TableLogic`(BaseEntity) |
| `equipment_camera` | deleteStatus | Boolean | 手动逻辑删除 |
| `resource_package` | deleteStatus | Integer | 手动逻辑删除 |

---

## 3 数据模型

### 3.1 核心实体关系

```mermaid
erDiagram
    sys_user ||--o{ resource_package : "user_id"
    sys_user ||--o{ equipment_camera : "user_id"
    resource_package ||--o{ equipment_camera : "resource_id(仅云存)"
    resource_package ||--o{ device_resource : "resource_id(AI/推送)"
    equipment_camera ||--o{ device_resource : "equipment_id"
    equipment_camera ||--o{ ai_device_config : "equipment_id"
    equipment_camera ||--o{ ai_alarm_info : "equipment_id"
    equipment_camera ||--o{ mclz_device_push_mapping : "internal_device_id"
    ai_device_config ||--o{ ai_plan : "equipment_id+algorithm_id"
    group_info ||--o{ group_camera_relation : "group_id"
    group_info ||--o{ user_group_relation : "group_id"
    cbss_order_info ||--o{ cbss_service_info : "order_id"
    cbss_service_info ||--o{ cbss_attr_info : "service_id"
    cbss_service_info ||--o{ cbss_service_resource_mapping : "service_id"
```

### 3.2 entity:equipment_camera

```
table: equipment_camera
pk: id (Long, ASSIGN_ID雪花算法)
```

| field | type | comment | enum/values |
|---|---|---|---|
| id | Long | 设备主键ID | `@JsonFormat(STRING)`防精度丢失 |
| name | String | 设备名称 | |
| resourceId | Long | 资源包ID(仅云存包) | `@JsonFormat(STRING)` |
| userId | Long | 用户ID | |
| deviceId | String | 设备ID(国标编码) | |
| channelId | String | 通道ID(国标编码) | |
| macAddress | String | MAC地址 | |
| online | Integer | 设备状态 | {0:离线, 1:在线, 2:未注册} |
| platformId | Integer | 平台ID | {1:AI商企视界, 2:AI视界, 3:明厨亮灶} → `PlatformEnum` |
| isSyncCloud | Boolean | 是否开启云存 | |
| regStatus | Integer | 注册状态 | {0:未发起请求, 1:获取到配置} |
| isMeituan | Boolean | 是否同步美团 | |
| isTaobao | Boolean | 是否推送到淘宝 | |
| pushStatus | Integer | 推送状态 | {0:未推送, 1:已推送} |
| creditCode | String | 统一社会信用代码(美团) | |
| taobaoCreditCode | String | 淘宝信用代码 | |
| ssid | String | WiFi账号 | 支持emoji |
| psword | String | WiFi密码 | |
| activationPssword | String | 激活密码 | |
| isActivation | String | 是否获取过激活密码 | |
| deleteStatus | Boolean | 逻辑删除 | {false:未删除, true:已删除} |
| historyResourceId | Long | 历史资源包ID | 复机时回写 |

**core_relations:**
- N:1 → `sys_user` (userId)
- N:1 → `resource_package` (resourceId, **仅云存包**)
- 1:N → `device_resource` (id → equipmentId, **AI/推送包**)
- 1:N → `ai_device_config` (id → equipmentId)
- 1:N → `ai_alarm_info` (id → equipmentId)
- 1:N → `mclz_device_push_mapping` (id → internalDeviceId)

**business_rules:**
- `resourceId`仅用于云存包绑定；AI/推送包通过`device_resource`中间表 → [rule:resource_binding_dual_mode](#rule-resource_binding_dual_mode)
- `online=2`且`regStatus=1`时，前端显示为"注册中"(online=4)，Mapper XML中CASE WHEN逻辑
- 删除设备需先删除AI配置→解绑资源包→关闭云存→逻辑删除
- `platformId=3`的设备视频点播转发到明厨亮灶中台(index=2)

### 3.3 entity:resource_package

```
table: resource_package
pk: id (Long, ASSIGN_ID雪花算法)
```

| field | type | comment | enum/values |
|---|---|---|---|
| id | Long | 主键 | |
| orderId | String | 订单ID | |
| userId | Long | 用户ID | |
| resourceTypeId | Integer | 资源包类型ID | 关联`resource_package_type`表 |
| resourceType | Integer | 资源包类型 | {1:云存储, 2:AI算法, 3:平台推送} |
| startDate | Date | 开始时间 | |
| endDate | Date | 结束时间 | |
| serviceId | String | 服务ID(等同订单ID) | 用于CBSS变更流程 |
| userIdCbss | String | CBSS系统用户ID | |
| totalCount | Integer | 总额度 | |
| usedCount | Integer | 已用额度 | |
| meiTuan | Integer | 是否美团资源包 | {0:非, 默认0} |
| deleteStatus | Integer | 逻辑删除 | |

**business_rules:**
- AI算法包`usedCount`按"已启用算法配置条数"统计(`countAiUsedByAlgorithms`)，非按设备数
- 到期处理：`endDate <= 当天`的资源包，解绑所有设备 → [rule:resource_package_expiry](#rule-resource_package_expiry)
- 美团资源包(`meiTuan=1`)绑定/解绑需同步美团平台
- CBSS变更时通过`serviceId`匹配已有资源包进行更新

### 3.4 entity:device_resource

```
table: device_resource
pk: id (Long, AUTO自增)
purpose: AI算法/平台推送包与设备的中间绑定表
```

| field | type | comment | enum/values |
|---|---|---|---|
| id | Long | 主键 | |
| equipmentId | Long | 设备ID | → `equipment_camera.id` |
| resourceId | Long | 资源包ID | → `resource_package.id` |
| resourceTypeId | Integer | 资源类型ID | NULL=平台推送; 有值=AI算法 |
| deleteStatus | Integer | 逻辑删除 | {0:未删除, 1:已删除} |
| deleteMethod | Integer | 删除方式 | {0:正常删除, 1:过期删除} |
| pushType | Integer | 推送类型 | {0:非推送, 1:市监局, 2:美团, 3:淘宝闪购, 4:京东} → `PushTypeEnum` |
| createTime | Date | 创建时间 | |
| updateTime | Date | 更新时间 | |

**design_decision:** `resourceTypeId`为NULL表示平台推送，有值表示AI算法。此设计将两种绑定类型合并到同一张表，通过字段是否为空区分。

### 3.5 entity:ai_device_config

```
table: ai_device_config
pk: id (Long, AUTO自增)
```

| field | type | comment |
|---|---|---|
| id | Long | 主键 |
| equipmentId | Long | 设备ID |
| algorithmId | Long | 算法ID |
| points | String | 算法区域点坐标(JSON) |
| frequency | Integer | 告警频率(分钟) |
| isStarted | Boolean | 是否开启 |
| deleteStatus | Integer | 逻辑删除(`@TableLogic`) |

### 3.6 entity:ai_alarm_info

```
table: ai_alarm_info
pk: id (Long, AUTO自增)
```

| field | type | comment |
|---|---|---|
| id | Long | 主键 |
| userId | Long | 用户ID |
| equipmentId | Long | 设备ID |
| algorithmId | Integer | 算法ID |
| imageName | String | 告警图片名称 |
| alarmTime | LocalDateTime | 告警时间 |
| deleteStatus | boolean | 逻辑删除(频率过滤标记) |
| misreport | boolean | 是否误报 |
| confirmMisreport | boolean | 二次确认误报 |
| bucketName | String | OSS Bucket名称 |

**business_rules:**
- `deleteStatus=true`的记录为频率过滤后的无效告警，非真正删除 → [rule:alarm_frequency_filter](#rule-alarm_frequency_filter)
- 180天前的告警由`AlarmInfoRemoveTask`定时清理

### 3.7 entity:mclz_device_push_mapping

```
table: mclz_device_push_mapping
pk: id (Long, AUTO自增)
inherits: BaseEntity(createUser, createTime, updateUser, updateTime, status, isDeleted)
```

| field | type | comment | enum/values |
|---|---|---|---|
| id | Long | 主键 | |
| internalDeviceId | Long | 内部设备ID | → `equipment_camera.id` |
| platformType | String | 平台类型 | {00:省市场监督管理局} → `PlatformType` |
| platformDeviceId | String | 外部平台设备标识 | |
| platformChannelId | String | 外部平台通道标识 | 解决内外通道ID不一致 |
| pushStatus | Integer | 推送状态 | {0:未推送, 1:推送成功, 2:推送失败, 3:删除失败} → `PushStatusEnum` |
| pushTime | Date | 推送时间 | |
| licNo | String | 许可证号 | |
| customize | Boolean | 是否获取过明厨映射编号 | |

### 3.8 entity:mclz_device_push_task_trace

```
table: mclz_device_push_task_trace
pk: id (Long, AUTO自增)
```

| field | type | comment | enum/values |
|---|---|---|---|
| id | Long | 主键 | |
| taskTraceId | String | 任务唯一标识 | |
| licNo | String | 许可证号 | |
| unisCid | String | 社会信用代码 | |
| equipmentCameraId | Long | 设备ID | |
| taskStatus | Integer | 任务状态 | {0:待处理, 1:处理中, 2:成功, 3:失败} → `TaskStatusEnum` |
| currentStep | String | 当前执行步骤 | → `TaskStepEnum` |
| stepDetail | String | 步骤详情 | |
| errorMessage | String | 错误信息 | |
| startTime | Date | 开始时间 | |
| endTime | Date | 结束时间 | |
| duration | Long | 执行时长(ms) | |
| enterprisePerson | String | 企业联系人 | |
| enterpriseName | String | 企业名称 | |
| monitorId | String | 监控环节ID | |
| monitorName | String | 监控环节名称 | |

### 3.9 entity:group_info / group_camera_relation / user_group_relation

```
table: group_info | pk: id (Integer, AUTO)
table: group_camera_relation | pk: id (Integer, AUTO)
table: user_group_relation | pk: id (Integer, AUTO)
```

| entity | key_fields | business_rules |
|---|---|---|
| `group_info` | groupName, creator, isDefault | 每用户上限20个分组 |
| `group_camera_relation` | groupId, cameraId(channelId) | cameraId使用channelId而非equipment_camera.id |
| `user_group_relation` | userId, groupId, permissionLevel | permissionLevel控制分组内权限等级 |

### 3.10 entity:sys_user

```
table: sys_user
pk: id (Long, ASSIGN_ID雪花算法)
```

| field | type | comment | business_rule |
|---|---|---|---|
| id | Long | 主键 | |
| username | String | 用户名 | **AES加密存储**，查询需`AES_DECRYPT` |
| password | String | 密码 | SHA-1加密，迭代500次，使用salt |
| salt | String | 加密盐 | |
| regionId | String | 区域ID | |
| isCityAccount | Integer | 是否市级账号 | 市级账号只能看本地区域数据 |
| loginTime | Date | 登录时间 | |
| lastTime | Date | 最后登录时间 | 30天未登录限制 |

### 3.11 CBSS域实体

| entity | table | key_fields | purpose |
|---|---|---|---|
| `cbss_order_info` | cbss_order_info | orderId, userIdCbss, serialNumber, userStatus | CBSS订单信息 |
| `cbss_service_info` | cbss_service_info | serviceId, orderId, modifyTag, type | CBSS服务信息，type={cloud/algorithm/cascade/bundle} |
| `cbss_attr_info` | cbss_attr_info | serviceId, attrCode, attrValue | CBSS服务属性，attrCode→`CbssAttrType`枚举 |
| `cbss_user_info` | cbss_user_info | userIdCbss, serialNumber, eparchyCode | CBSS用户信息 |
| `cbss_region` | cbss_region | id, pid, deep, name | CBSS区域信息 |
| `cbss_service_resource_mapping` | cbss_service_resource_mapping | serviceId, resourceType | 散包/套包配置表 |

### 3.12 枚举索引

| enum | module | values |
|---|---|---|
| `PlatformEnum` | video_server | {1:AI商企视界, 2:AI视界, 3:明厨亮灶} |
| `PushTypeEnum` | video_server | {0:非推送, 1:市监局, 2:美团, 3:淘宝闪购, 4:京东} |
| `PushStatusEnum` | video_server | {0:未推送, 1:推送成功, 2:推送失败, 3:删除失败} |
| `TaskStatusEnum` | video_server | {0:待处理, 1:处理中, 2:成功, 3:失败} |
| `TaskStepEnum` | video_server | validatePlatform→handleSuccessPushed→handleFailed→handleReadyToPush→gbCascadeMclz→syncMclz→gbCascadeApi→pushData→updatePushStatus→updateDeviceTime |
| `CbssUserStatus` | unicom_common | {0:开户, 1:业务变更, 10:停机, 11:开机, 12:销户, 13:撤单} |
| `CbssModifyTag` | unicom_common | {0:订购, 1:取消, 2:变更} |
| `CbssAttrType` | unicom_common | {aispLink74:手机号, aispDaytype74:云存类型, aispUsetype74:场景, aispUsernm74:数量} |
| `AispDaytype74Enum` | unicom_common | {0:0天, 1:7天, 2:15天, 3:30天, 4:3天, 5:60天, 6:90天, 7:180天, 8:365天} |
| `AispUsetype74Enum` | unicom_common | {1:无场景(0), 2:聚类市场(1), 3:明厨亮灶(2), 4:企业办公(3)} |
| `OnlineStatusEnums` | unicom_common | {0:离线, 1:在线, 2:未注册, 3:停用, 4:注册中} |
| `TypeCode` | unicom_common | {111:DVR, 112:视频服务器, 118:NVR, 131:摄像机, 132:IPC, 200:中心信令控制} |

### 3.13 关键设计决策

| decision_id | title | description | impact |
|---|---|---|---|
| `dd:resource_binding_dual_mode` | 资源包绑定双模式 | 云存包用`equipment_camera.resource_id`直接关联(旧模式)；AI/推送包用`device_resource`中间表关联(新模式) | 查询设备绑定的资源包时需区分两种模式；绑定/解绑逻辑按resourceType分发 |
| `dd:username_aes_encryption` | 用户名AES加密存储 | `sys_user.username`使用AES加密存储，Mapper XML中查询需`AES_DECRYPT(FROM_BASE64(username), UNHEX(HEX(key)))` | 用户名查询必须走自定义SQL，不能直接用MyBatis-Plus条件构造器 |
| `dd:region_dual_track` | 区域双轨制 | 系统使用`sys_region`，CBSS使用`cbss_region`，通过`sys_region_mapping`映射 | CBSS订单中的区域编码需转换后才能关联系统用户 |
| `dd:alarm_soft_delete_filter` | 告警频率过滤用软删除 | 频率过滤后的无效告警`deleteStatus=true`，但记录仍保留在数据库 | 查询有效告警必须加`deleteStatus=false`条件 |
| `dd:push_channel_id_mapping` | 推送通道ID映射 | 内部channelId与外部平台channelId不一致，通过`mclz_device_push_mapping.platformChannelId`解决 | 推送/删除省监局数据时必须使用映射后的通道ID |

---

## 4 业务规则引擎

### rule:cbss_order_dispatch

```
trigger: POST /openApi/customerProductOrder
source: CbssOrderInfoServiceImpl.java
precondition:
  - HMAC签名校验通过 (before()方法, Header: appKey/timestamp/signature)
  - Redis防重: 5秒内相同请求hash不重复处理
concurrency: ConcurrentHashMap<String, Lock> LOCK_MAP, 按手机号粒度ReentrantLock
dispatch:
  - userStatus=0(ADD):
      1. 保存order → 遍历servList保存service+attr
      2. userSaveOrUpdate: 创建或更新用户
      3. resourceTrans: 创建资源包(散包/套包分支)
      4. 绑定设备(如有)
  - userStatus=1(CHANGE):
      按modifyTag分支:
        - ADD: 新增service+attr+资源包
        - CANCEL: 更新资源包endDate
        - CHANGE: 处理phone/cloud/scene/count变更
  - userStatus=10(STOP):
      1. 更新userStatus
      2. 解绑所有设备(unbindEquipment)
      3. 资源包endDate设为当天
      4. 不停账号(一个手机号可能有多条宽带)
  - userStatus=11(RESTART):
      1. 更新userStatus
      2. 资源包endDate恢复到2029-12-31
      3. historyResourceId回写到resourceId
      4. 恢复AI配置/推送/美团推送/淘宝推送(各try-catch独立)
  - userStatus=12(CANCEL): 同STOP
  - userStatus=13(REVOKE):
      清理所有关联数据(订单/服务/属性/资源包/设备绑定)
error_handling:
  - 签名校验失败: 返回401
  - 重复请求: 返回成功(幂等)
  - 资源包类型匹配失败: throw RuntimeException("未匹配到资源包类型")
  - 云存操作失败: 仅日志，不影响其他服务
  - 复机各推送恢复: try-catch独立处理，互不影响
```

### rule:resource_trans_mode

```
trigger: CbssOrderInfoServiceImpl.resourceTrans() (L715)
decision: 散包模式 vs 套包模式
logic:
  1. 查询cbss_service_resource_mapping表
  2. 若有配置 → 散包模式:
     - 按配置的resourceType分别创建资源包
     - cloud → 创建云存包
     - algorithm → 创建算法包
     - cascade → 创建推送包
     - 不支持的类型 → throw RuntimeException
  3. 若无配置 → 套包模式(resourceTransBundle):
     - sceneId=1/3: 算法数=5
     - sceneId=2: 算法数=7, 额外创建推送包(totalCount*4)
     - sceneId=0: 算法数=0, 不创建算法包
     - 始终创建云存包
```

### rule:ai_config_compensation

```
trigger: POST /aiConfigure/set
source: AiConfigureController.configureDeviceAi() (L68)
pattern: 先中台后本地(事务补偿)
steps:
  1. 校验: 设备权限 + 资源包归属 + 资源包类型(AI算法包) + 剩余额度
  2. 人流统计算法(people_counting):
     a. 坐标转换(1920x1080 → 352x288)
     b. 调用PlatformServer配置过线统计
     c. 调用AiConfigureLocalTxService.bindAndSaveAiConfig落本地库
  3. 其他算法:
     a. 校验锚点(>=3个)
     b. 调用视频中台setAiConfigByCode(先中台)
     c. 调用AiConfigureLocalTxService.bindAndSaveAiConfig(后本地)
compensation:
  - 本地事务(@Transactional)失败 → 回滚本地数据
  - 但中台配置已生效 → 需人工或定时任务补偿
  - AiConfigureLocalTxService.bindAndSaveAiConfig内部:
    a. 检查旧AI资源包绑定 → 释放旧占用
    b. 绑定新资源包
    c. 保存ai_device_config
    d. 保存ai_plan
```

### rule:resource_binding_dual_mode

```
trigger: ResourcePackageServiceImpl.bindDevicesToResource() (L1675)
dispatch_by: resourceType
  - resourceType=1(云存):
      绑定: equipment_camera.resourceId = resourcePackage.id
      解绑: 清空resourceId + 关闭云存
  - resourceType=2(AI算法):
      绑定: device_resource表插入记录(resourceTypeId有值)
      解绑: 删除AI配置 + 删除device_resource记录
  - resourceType=3(平台推送):
      绑定: device_resource表插入记录(resourceTypeId=NULL, pushType有值)
      解绑: 取消推送 + 删除device_resource记录
permission_checks:
  - 设备归属: equipment.getUserId().equals(currentUserId)
  - 额度校验: usedCount + needBindIds.size() <= totalCount
  - admin/地市账号: 跳过用户归属校验
```

### rule:resource_package_expiry

```
trigger: VideoPlatformAsyncTask.resourceSync() (L101)
cron: 0 2 0 * * ? (每天00:02)
steps:
  1. 查询今天到期的资源包(endDate <= 当天)
  2. 若资源包未绑定设备 → continue
  3. 查询今天到期的设备
  4. 调用cbssOrderInfoService.unbindEquipment(cameraEntities, isExpired=true)
  5. isExpired=true时: device_resource.deleteMethod=1(过期删除)
```

### rule:alarm_frequency_filter

```
trigger: KafkaClient.createAlarm() (L104)
source: KafkaClient.java
condition: algorithmEntity.getIsNeedIntervalTime() && algorithmEntity.getFrequency() != null
redis_key: alarm_data:{cameraId}_{algorithmCode}
redis_data: { count, firstAlarmTime, currentAlarmTime }
ttl: frequency*60+30 秒
logic:
  - 缓存已存在:
    count递增
    firstDuration = now - firstAlarmTime
    lastDuration = now - currentAlarmTime
    IF count > frequency
       AND (firstDuration >= frequency*60秒 OR frequency*60-firstDuration <= 5秒)
       AND lastDuration <= 115秒
    THEN → 有效告警: 重置count=1, 更新firstAlarmTime
    ELSE IF lastDuration > 115秒
    THEN → 重置count=1
    ELSE → 无效告警: deleteStatus=true
  - 缓存不存在:
    初始化count=1, deleteStatus=true(首次告警也标记为软删除)
```

### rule:device_push_retry

```
trigger: DevicePushAsyncTask.executePushTaskAsync() (L70)
steps_by_TaskStepEnum:
  1. validatePlatform: 校验平台信息+入参非空+设备ID非空
  2. handleSuccessPushed: 处理已推送成功的数据
  3. handleFailed: 处理推送失败数据(调用handleFailed)
  4. handleReadyToPush: 新建映射记录，生成映射编号
  5. gbCascadeMclz: 国标级联到明厨中台
  6. syncMclz: 明厨中台刷新
  7. gbCascadeApi: 国标级联到市监局
  8. pushData: 推送数据到监管平台API
  9. updatePushStatus: 更新推送状态
  10. updateDeviceTime: 更新设备时间
error_handling:
  - 推送失败: 更新映射状态PUSH_FAILED, 不抛异常, 直接return
  - 全局异常: catch Exception, 更新任务状态FAILED
  - 无自动重试: 需手动重新触发
```

### rule:login_30day_restriction

```
trigger: UserRealm.doGetAuthenticationInfo()
source: UserRealm.java
condition: 非admin AND 非地市账号 AND (当前时间 - lastTime > 30天)
action: throw LoginServiceException("您的账号已超过30天未登录，请使用手机验证码登录")
resolution: 使用手机验证码登录(PhoneRealm, 无30天限制)
```

### rule:canal_device_sync

```
trigger: CanalClient.printEntry() (L91)
source: CanalClient.java
events:
  - wvp_device_channel INSERT → register():
      1. 提取deviceId+channelId
      2. 查询本地设备(deleteStatus=0)
      3. 开启云存(setCloudRecord) → setIsSyncCloud(true)
      4. 开启音频(updateAudio)
      5. 设置online=1
  - wvp_device_channel UPDATE → syncStatus():
      仅status列变更时更新本地设备在线状态和保活时间
  - wvp_device UPDATE → syncKeepaliveTime():
      仅keepalive_time列变更时更新，且只更新online=1的设备
error_handling: 音频开启失败仅日志; protobuf解析失败仅日志
```

---

## 5 业务流程

### flow:device_lifecycle

```mermaid
flowchart TD
    A[设备注册] --> B{注册方式}
    B -->|扫码| C[POST /video/addDevice]
    B -->|手动| D[POST /video/addDeviceManual]
    B -->|CBSS| E[POST /openApi/addDevice]
    B -->|NVR| F[多通道批量注册]
    C --> G[生成国标编码<br/>MAC校验+资源包绑定]
    D --> G
    E --> G
    F --> G
    G --> H[设备入库<br/>online=2, regStatus=0]
    H --> I[Canal监听<br/>wvp_device_channel INSERT]
    I --> J[开启云存+音频<br/>online=1]
    J --> K{设备使用}
    K -->|点播| L[GET /video/play/start]
    K -->|回放| M[GET /video/playback]
    K -->|云台| N[GET /video/control]
    K -->|快照| O[GET /video/getSnap]
    K -->|AI配置| P[POST /aiConfigure/set]
    K -->|推送| Q[POST /regulatoryPlatform/pushDeviceDataBatch]
    K --> R[Canal监听状态变更<br/>在线↔离线]
    R --> S{设备删除}
    S --> T[删除AI配置]
    T --> U[解绑资源包]
    U --> V[关闭云存]
    V --> W[逻辑删除设备]
```

### flow:cbss_order

```mermaid
flowchart TD
    A[CBSS推送订单<br/>POST /openApi/customerProductOrder] --> B[HMAC签名校验]
    B -->|失败| B1[返回401]
    B -->|成功| C[Redis防重检查]
    C -->|5秒内重复| C1[返回成功-幂等]
    C -->|新请求| D{userStatus}
    D -->|0-开户| E[保存订单+服务+属性]
    E --> F[userSaveOrUpdate]
    F --> G[resourceTrans<br/>散包/套包分支]
    G --> H[绑定设备]
    D -->|1-变更| I{modifyTag}
    I -->|ADD| J[新增服务+资源包]
    I -->|CANCEL| K[更新资源包endDate]
    I -->|CHANGE| L[phone/cloud/scene/count变更]
    D -->|10-停机| M[解绑所有设备<br/>资源包endDate=当天]
    D -->|11-复机| N[恢复资源包endDate=2029-12-31<br/>恢复AI/推送/美团/淘宝]
    D -->|12-销户| M
    D -->|13-撤单| O[清理所有关联数据]
```

### flow:ai_config

```mermaid
flowchart TD
    A[POST /aiConfigure/set] --> B[校验设备权限+资源包归属+额度]
    B -->|失败| B1[返回错误]
    B -->|成功| C{算法类型}
    C -->|people_counting| D[坐标转换1920x1080→352x288]
    D --> E[PlatformServer配置过线统计]
    E --> F[AiConfigureLocalTxService<br/>本地事务落库]
    C -->|其他算法| G[校验锚点>=3个]
    G --> H[视频中台setAiConfigByCode<br/>先中台]
    H -->|失败| H1[返回错误-中台配置失败]
    H -->|成功| I[AiConfigureLocalTxService<br/>后本地落库]
    I -->|本地失败| J[事务回滚<br/>⚠️中台配置已生效需补偿]
    I -->|成功| K[配置完成]
    F --> K
```

### flow:device_push

```mermaid
flowchart TD
    A[POST /regulatoryPlatform/pushDeviceDataBatch] --> B[资源包额度校验]
    B -->|额度不足| B1[返回错误]
    B -->|额度充足| C[创建TaskTrace<br/>taskStatus=0]
    C --> D[validatePlatform<br/>校验平台信息]
    D --> E[handleSuccessPushed<br/>处理已推送数据]
    E --> F[handleFailed<br/>处理推送失败数据]
    F --> G[handleReadyToPush<br/>新建映射记录]
    G --> H[gbCascadeMclz<br/>国标级联到明厨中台]
    H --> I[syncMclz<br/>明厨中台刷新]
    I --> J[gbCascadeApi<br/>国标级联到市监局]
    J --> K[pushData<br/>推送数据到监管平台]
    K -->|成功| L[updatePushStatus<br/>PUSHED+绑定推送资源包]
    K -->|失败| M[updatePushStatus<br/>PUSH_FAILED]
    L --> N[updateDeviceTime<br/>更新设备时间]
    N --> O[taskStatus=2-成功]
    M --> P[taskStatus=3-失败<br/>需手动重新触发]
```

### flow:authentication

```mermaid
flowchart TD
    A[用户登录] --> B{登录方式}
    B -->|密码登录| C[POST /login/loginCaptcha<br/>RSA加密+验证码]
    B -->|手机登录| D[POST /login/loginPhone<br/>短信验证码]
    C --> E[UserRealm认证<br/>SHA-1+salt 500次迭代]
    D --> F[PhoneRealm认证<br/>无密码验证]
    E --> G{30天未登录?}
    G -->|是且非admin| H[抛出LoginServiceException<br/>需手机验证码登录]
    G -->|否| I[认证成功]
    F --> I
    I --> J[Session存入用户信息<br/>Redis/本地存储]
    J --> K[返回authToken<br/>AES加密的SessionID]
    K --> L[后续请求携带authToken]
    L --> M[CustomerTokenFilter验证]
    M --> N[AES解密→获取SessionID]
    N --> O[读取Session]
    O -->|无效| P[返回401]
    O -->|有效| Q{validate签名?}
    Q -->|是| R[RSA解密sign<br/>MD5篡改校验+回放校验]
    R -->|失败| P
    R -->|成功| S[Session续期]
    Q -->|否| S
    S --> T[放行请求]
```

### flow:resource_bind_unbind

```mermaid
flowchart TD
    A[资源包绑定/解绑] --> B{resourceType}
    B -->|1-云存| C[操作equipment_camera.resourceId]
    B -->|2-AI算法| D[操作device_resource表<br/>+AI配置管理]
    B -->|3-平台推送| E[操作device_resource表<br/>+推送任务管理]
    C --> C1{绑定}
    C1 -->|绑定| C2[设置resourceId<br/>开启云存录制]
    C1 -->|解绑| C3[清空resourceId<br/>关闭云存]
    D --> D1{绑定}
    D1 -->|绑定| D2[插入device_resource<br/>配置AI算法]
    D1 -->|解绑| D3[删除AI配置<br/>删除device_resource]
    E --> E1{绑定}
    E1 -->|绑定| E2[插入device_resource<br/>触发推送任务]
    E1 -->|解绑| E3[取消推送<br/>删除device_resource]
```

---

## 6 系统架构

### 6.1 arch:layered

```mermaid
graph TB
    subgraph 表现层
        C[Controller<br/>14个控制器]
        SW[Swagger/Knife4j<br/>API文档]
    end
    subgraph 业务层
        S[Service<br/>20+服务]
        TX[事务管理<br/>@Transactional]
        AOP[AOP切面<br/>操作日志+权限]
    end
    subgraph 集成层
        VP[VideoPlatformComponent<br/>视频中台]
        EC[ElemeComponent<br/>饿了么]
        MC[MeiTuanComponent<br/>美团]
        PS[PlatformServer<br/>华为摄像头]
        CC[CanalClient<br/>Binlog监听]
        KC[KafkaClient<br/>告警消费]
    end
    subgraph 数据层
        MP[MyBatis-Plus<br/>ORM]
        RD[Redis<br/>缓存/Session]
        OSS[OSS<br/>对象存储]
    end
    subgraph 基础设施
        DB[(MySQL 8.0)]
        KF[Kafka]
        CN[Canal]
    end
    C --> S
    S --> TX
    S --> AOP
    S --> VP
    S --> EC
    S --> MC
    S --> PS
    S --> MP
    S --> RD
    S --> OSS
    CC --> S
    KC --> S
    MP --> DB
    CN --> CC
    KF --> KC
```

### 6.2 arch:external_integration

| component | file | protocol | auth | multi_instance | key_apis |
|---|---|---|---|---|---|
| `VideoPlatformComponent` | video_server/.../VideoPlatformComponent.java | HTTPS REST | accessId+accessSecret | true(逗号分隔, index=0主平台, index=2明厨亮灶) | play/start, play/stop, ptz/control, ossCloudRecord, setAiConfigByCode, update_channel_for_gb |
| `ElemeComponent` | video_server/.../ElemeComponent.java | HTTPS REST | appKey+appSecret+签名 | false | validateShopVideoStatus, syncShopVideoDevices, setVideoStatus |
| `MeiTuanComponent` | video_server/.../MeiTuanComponent.java | HTTPS REST | RSA签名+HMAC-SHA256 | false | syncBind, syncUnbind |
| `PlatformServer` | video_server/.../PlatformServer.java | TCP Socket(9022) | HTTP Digest | false | 设备注册, 过线统计配置/查询 |
| `CanalClient` | video_server/.../CanalClient.java | Canal Protocol | - | false | 监听wvp_device_channel INSERT/UPDATE |
| `KafkaClient` | video_server/.../KafkaClient.java | Kafka Protocol | SASL_PLAINTEXT | false | 消费key=aiAlarm的消息 |
| `RegulatoryPlatformDataService` | video_server/.../RegulatoryPlatformDataServiceImpl.java | HTTPS REST | clientId+clientSecret+token | false | 许可证校验, 设备推送, 国标级联 |

### 6.3 arch:data_flow

```mermaid
graph LR
    CBSS[CBSS系统] -->|HMAC签名| OA[OpenAPI]
    OA --> OI[订单处理<br/>CbssOrderInfoServiceImpl]
    OI --> RP[资源包<br/>resource_package]
    OI --> EC[设备<br/>equipment_camera]
    RP -->|绑定| DR[device_resource]
    DR --> EC
    EC -->|AI配置| ADC[ai_device_config]
    EC -->|推送| DPM[mclz_device_push_mapping]
    VP[视频中台] -->|Canal| CC[CanalClient]
    CC -->|状态同步| EC
    AI[AI算法引擎] -->|Kafka| KC[KafkaClient]
    KC -->|频率过滤| AAI[ai_alarm_info]
    EC -->|点播/回放/云台| VP
    ADC -->|配置下发| VP
    DPM -->|国标级联| VP
    DPM -->|数据推送| RP_API[省市场监管局API]
    EC -->|设备同步| ELM[饿了么]
    EC -->|绑定/解绑| MT[美团]
```

---

## 7 API接口索引

### 7.1 统一响应格式

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1234567890,
  "data": {}
}
```

| code | 含义 | 前端行为 |
|---|---|---|
| 200 | 成功 | 正常处理 |
| 401 | 未认证/登录失效 | 跳转登录页 |
| 500 | 失败 | 弹窗提示message |
| 505 | 失败(不弹窗) | 静默处理 |
| 0 | 美团接口成功 | 美团专用 |

### 7.2 鉴权方式

| auth_type | 适用路径 | 机制 |
|---|---|---|
| `anon` | /login/**, /openApi/**, /misreport/**, /video/api/play, /region/regionTree | Shiro免认证 |
| `token` | /**(其余所有) | Header: authToken(AES加密SessionID) |
| `hmac` | /openApi内部分接口 | Header: appKey+timestamp+signature(HMAC-SHA256) |
| `meituan_sign` | /openApi/play, /openApi/shop/sync | Header: Accept-AccessKey+Accept-Time+Accept-Nonce+Accept-Sign |
| `secret_key` | /misreport/** | Param: secretKey参数 |

### 7.3 接口索引表

#### /login (anon, 11个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /login/loginCaptcha | LoginCaptchaDTO{username,password,key,captcha} | 密码登录 |
| POST | /login/loginPhone | LoginPhoneDTO{username,code} | 手机验证码登录 |
| GET | /login/captcha | - | 获取图形验证码 |
| GET | /login/getLoginMessageCode | phoneNumber(RSA加密) | 获取登录短信验证码 |
| GET | /login/getUpdateMessageCode | phoneNumber | 获取修改密码短信验证码 |
| POST | /login/updatePassword | UserUpdatePasswordDTO | 修改密码 |
| GET | /login/getInfo | - | 获取当前用户信息 |
| POST | /login/logout | - | 登出 |
| GET | /login/getAppUrl | - | 获取APP下载链接 |
| GET | /login/getNewVersion | - | 获取最新版本信息 |
| POST | /login/checkCode | UserUpdatePasswordDTO | 校验验证码 |

#### /video (token, 41个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /video/page | pageNum, pageSize, name | 设备分页列表 |
| POST | /video/list | - | 设备列表(含快照) |
| GET | /video/nvrDeviceIds | - | NVR设备信息列表 |
| GET | /video/syncStatus | id | 同步设备状态 |
| GET | /video/play/start | id | 视频点播 |
| GET | /video/play/stop | id | 视频断流 |
| GET | /video/control | id, command, horizonSpeed, verticalSpeed, zoomSpeed | 云台控制 |
| GET | /video/getSnap | id | 获取快照(Base64) |
| GET | /video/getSnapOss | id | 获取快照(OSS URL) |
| GET | /video/getTimeRealSnap | id, playUrl | 实时流截图 |
| GET | /video/getOssSnapBySnapServer | videoUrl(加密), timeSec | 云存录像截图(中台) |
| GET | /video/getOssSnap | videoUrl(加密), timeSec | 云存录像截图(FFmpeg) |
| GET | /video/getAudioStream | id, timeout, broadcastMode | 获取音频流(广播) |
| GET | /video/stopAudioStream | id | 停止音频流 |
| POST | /video/getUserInfo | - | 获取pushKey |
| POST | /video/getOssList | CloudRecordDTO | 云端录像列表 |
| GET | /video/restartRecord | deviceId, channelId | 重启设备录像(5分钟限制) |
| POST | /video/addDevice | EquipmentChannelDTO | 扫码添加设备 |
| POST | /video/addDeviceManual | EquipmentChannelManualDTO | 手动添加设备 |
| POST | /video/updateDevice | EquipmentChannelManualDTO | 修改设备 |
| GET | /video/detail | resourceId, equipmentId | 设备详情 |
| POST | /video/generateDeviceId | GenerateCodeDTO | 生成国标设备ID |
| GET | /video/generateChannelId | deviceId, channelCount | 批量生成通道ID |
| GET | /video/deleteDevice | videoId | 删除设备 |
| GET | /video/macAddressCheck | macAddress | MAC地址重复校验 |
| GET | /video/updateReminder | videoId, reminder | 修改推送提醒 |
| GET | /video/updateDeviceName | videoId, name | 修改设备名称 |
| GET | /video/updateWifi | videoId, ssid, psword | 修改WiFi密码 |
| GET | /video/getDeviceInfo | videoId | 获取设备详情信息 |
| GET | /video/getAlgorithmList | equipmentId | 设备算法列表 |
| GET | /video/getSelectableAlgorithmList | equipmentId | 可选算法列表 |
| GET | /video/getResourceAlgorithmList | equipmentId, resourceId | 资源包下算法列表 |
| GET | /video/generateSign | appKey, appSecret, appId | 生成签名(调试) |
| GET | /video/resourceSync | - | 手动触发资源同步 |
| POST | /video/sync/bind | BodyStr, resourceId | 美团绑定设备 |
| POST | /video/sync/unbind | BodyStr, resourceId, isExpired | 美团解绑设备 |
| POST | /video/api/play | EncryptedDataRequest | 美团视频点播(RSA加密) |
| GET | /video/getRecord/{deviceId}/{channelId} | startTime, endTime | 获取本地录像 |
| GET | /video/playback/{deviceId}/{channelId} | startTime, endTime | 录像回放 |
| GET | /video/seek/{streamId}/{seekTime} | - | 回放拖动 |
| GET | /video/generateQR | data | 生成二维码 |

#### /resource (token, 18个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /resource/listEquipmentAlgorithm | equipmentId | 设备下算法列表 |
| GET | /resource/listUserAlgorithm | - | 用户下算法列表 |
| GET | /resource/queryService | - | 用户设备服务 |
| GET | /resource/getEquipmentConfigured | equipmentId | 设备已配置资源包 |
| GET | /resource/listAlgorithmConfiguration | equipmentId | 设备算法配置情况 |
| GET | /resource/sceneRemain | - | 按场景统计资源包余量 |
| GET | /resource/page | pageNum, pageSize, resourceInfo, startTime, endTime, resourceType | 资源包分页 |
| GET | /resource/listResourceAlgorithm | resourceId | 资源包下算法列表 |
| GET | /resource/getById | resourceId | 资源包详情 |
| GET | /resource/getFreeResourceAdd | resourceId(可选) | 可用资源包列表(含AI) |
| GET | /resource/getFreeResource | resourceId(可选) | 可用云存资源包列表 |
| GET | /resource/listAvailablePushResource | userId(可选) | 可用推送资源包列表 |
| GET | /resource/listResourceDevice | pageNum, pageSize, resourceId, deviceName, channelId | 资源包下设备列表 |
| POST | /resource/removeAiDeviceConfig | resourceId, equipmentId | 删除AI配置并释放额度 |
| POST | /resource/cancelDevicePush | resourceId, equipmentId | 取消推送并释放额度 |
| GET | /resource/listBindableDevices | resourceId | 可绑定设备列表 |
| POST | /resource/bindDevices | BindDeviceDTO | 绑定设备到资源包 |
| POST | /resource/unbindDevices | UnbindDeviceDTO | 解绑设备 |

#### /openApi (anon+业务签名, 13个端点)

| method | path | auth | params | description |
|---|---|---|---|---|
| POST | /openApi/getGB28181 | HMAC | GB28181DTO{mac/deviceSN} | 设备获取国标信息 |
| POST | /openApi/getPassword | HMAC | GB28181DTO | 设备获取激活密码 |
| POST | /openApi/addDevice | HMAC | AddDeviceDTO | 覆盖新增设备 |
| POST | /openApi/updateDevice | HMAC | AddDeviceDTO | 更新设备 |
| POST | /openApi/deleteDevice | HMAC | DeleteDeviceDTO | 删除设备(按MAC) |
| POST | /openApi/customerProductOrder | HMAC | CbssOrderInfoDTO | CBSS下单(异步) |
| POST | /openApi/userMobileVerify | HMAC | CbssUserVerifyDTO | 手机号绑定校验 |
| POST | /openApi/getRegisterCheck | HMAC | RegisterCheckDTO | 公客系统回单 |
| POST | /openApi/queryActivationStatus | HMAC | QueryActivationStatusDTO | 查询设备激活状态 |
| GET | /openApi/deviceStatus/query | HMAC | DeviceStatusQueryDTO | 查询设备状态 |
| GET | /openApi/fix-history-push | - | - | 处理历史推送数据(运维) |
| POST | /openApi/play | 美团签名 | EncryptedDataRequest(RSA) | 美团视频点播 |
| POST | /openApi/shop/sync | 美团签名 | JSON body | 门店同步 |

#### /aiConfigure (token, 4个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /aiConfigure/set | AiConfigSetDTO | AI算法配置(含事务补偿) |
| GET | /aiConfigure/detail | algorithmId, equipmentId | 获取算法配置详情 |
| GET | /aiConfigure/getResourceId | equipmentId, algorithmId | 查询资源包ID |
| GET | /aiConfigure/changeConfigStatus | algorithmId, equipmentId, isStarted | 开启/关闭算法 |

#### /regulatoryPlatform (token, 9个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /regulatoryPlatform/validLicNo | licNo | 校验许可证号 |
| GET | /regulatoryPlatform/monitoring-tree | entCategoryAllLevel, entClassify | 监控环节级联树 |
| POST | /regulatoryPlatform/checkLicNoCreditCode | LicenseCreditCodeCheckDTO | 校验许可证与信用代码 |
| POST | /regulatoryPlatform/pushDeviceDataBatch | DevicePushReq | 批量推送设备数据 |
| GET | /regulatoryPlatform/pushDeviceDetail | equipmentId | 查询推送详情 |
| POST | /regulatoryPlatform/deleteDeviceDataBatch | DeviceDeleteReq | 批量删除设备数据 |
| POST | /regulatoryPlatform/cancelDeviceDataBatch | DeviceDeleteReq | 取消推送设备数据 |
| POST | /regulatoryPlatform/deleteFoodLicBatch | List\<FoodLicDeleteReq\> | 删除许可证信息 |
| POST | /regulatoryPlatform/pushDeviceInfoManual | List\<DeviceRequestDTO\> | 手动推送设备信息 |

#### /alarm (token, 3个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /alarm/pageEquipmentAi | equipmentId, pageNum, pageSize, algorithmId, startTime, endTime | AI预警分页(移动端) |
| POST | /alarm/misreport | aiAlarmInfoId | 误报标记 |
| GET | /alarm/page | pageNum, pageSize, algorithmId, startTime, endTime, equipmentName | 预警分页(PC端) |

#### /groupInfo (token, 11个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /groupInfo/add | AddGroupInfoDTO | 添加分组(上限20) |
| GET | /groupInfo/list | pageNum, pageSize, name | 分组列表(PC) |
| GET | /groupInfo/list-app | name | 分组列表(APP) |
| GET | /groupInfo/tree | - | 分组树(含设备) |
| GET | /groupInfo/deviceList | - | 用户设备列表(扁平) |
| GET | /groupInfo/detail | id | 分组详情(PC) |
| GET | /groupInfo/detail-app | id | 分组详情(APP) |
| POST | /groupInfo/update | AddGroupInfoDTO | 修改分组 |
| GET | /groupInfo/delete | id | 删除分组 |
| GET | /groupInfo/pollingList | - | 轮询列表 |
| POST | /groupInfo/savePollingList | SavePollingDTO | 保存轮询列表 |

#### /groupCameraRelation (token, 6个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /groupCameraRelation/add | groupId, channelIds | 添加关系 |
| GET | /groupCameraRelation/group | groupId, videoId | 按分组查询 |
| GET | /groupCameraRelation/list-add | groupId, name | 可添加设备列表 |
| POST | /groupCameraRelation/update | GroupCameraRelationEntity | 更新关系 |
| GET | /groupCameraRelation/delete | ids | 删除关系 |
| GET | /groupCameraRelation/camera/{cameraId} | cameraId | 按摄像头查询 |

#### /userGroupRelation (token, 8个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /userGroupRelation/add | UserGroupDTO | 添加用户到分组 |
| GET | /userGroupRelation/users | pageNum, pageSize, name | 分组用户列表 |
| POST | /userGroupRelation/update | GroupUserDTO | 更新关系 |
| GET | /userGroupRelation/user/{userId} | userId | 按用户查询 |
| GET | /userGroupRelation/group/{groupId} | groupId | 按分组查询 |
| GET | /userGroupRelation/delete | id | 删除关系 |
| GET | /userGroupRelation/delete-batch | ids | 批量删除 |
| GET | /userGroupRelation/permissionLevel | typeCode | 权限级别字典 |

#### /api/eleme (token, 4个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /api/eleme/validateShopVideoStatus | licenseNo | 查询门店是否入驻 |
| POST | /api/eleme/syncShopVideoDevices | SyncElemeDeviceDTO | 同步设备信息 |
| POST | /api/eleme/setVideoStatus | SetVideoStatusDTO | 变更设备状态 |
| GET | /api/eleme/elemePushDetail | equipmentId | 淘宝推送详情 |

#### /admin (token+admin权限, 14个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /admin/getDeviceCount | - | 设备在线/离线统计 |
| GET | /admin/getAlarmCount | - | 今日告警统计 |
| GET | /admin/getUserResourceCount | - | 用户资源包统计 |
| GET | /admin/getRegionResourceCount | - | 市级区域资源统计 |
| GET | /admin/showWeekResourceCount | - | 每周资源统计 |
| GET | /admin/getCountryRegionResourceCount | regionCode | 区县资源统计 |
| POST | /admin/pageDevice | PageDeviceDTO | 设备列表查询 |
| POST | /admin/exportDevice | PageDeviceDTO | 设备列表导出 |
| GET | /admin/pageAlgorithm | pageNum, pageSize, resourceName, orderStart, orderEnd, username, serialNumber, resourceId, resourceType | 资源包分页查询 |
| GET | /admin/getAlgorithmData | resourceName, orderStart, orderEnd, username, serialNumber, resourceId | 资源包统计信息 |
| GET | /admin/getUserByRegion | regionId | 按区域获取用户 |
| POST | /admin/addResourcePackage | AddResourceVO | 手动下发资源包 |
| GET | /admin/resourceInfoDict | - | 资源包字典值 |
| GET | /admin/judgeUserExist | username | 判断用户是否存在 |

#### /misreport (secretKey鉴权, 3个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /misreport/page | secretKey, FalseAlarmDTO | 误报分页查询 |
| GET | /misreport/update | secretKey, id, setConfirmMisreport | 修改误报状态 |
| GET | /misreport/listAlgorithm | secretKey | 算法包配置列表 |

#### /device (token, 2个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /device/configureOverlineStat | channelId, HumanCountConfigRequest | 过线统计参数配置 |
| GET | /device/queryOverlineStat | channelId, timeFlag, startTime, endTime | 查询过线统计 |

#### /user (token, 2个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /user/update | UserUpdateDTO | 修改用户信息 |
| POST | /user/uploadProfilePic | MultipartFile | 上传头像 |

#### /region (anon, 1个端点)

| method | path | params | description |
|---|---|---|---|
| GET | /region/regionTree | - | 获取地区树 |

#### /operationLog (token+admin, 1个端点)

| method | path | params | description |
|---|---|---|---|
| POST | /operationLog/page | LogVO | 操作日志分页 |

### 7.4 核心接口详述

#### POST /openApi/customerProductOrder

```
auth: HMAC签名(Header: appKey, timestamp, signature)
request_body: CbssOrderInfoDTO
  └─ body: CbssOrderInfoBodyDTO
       ├─ userId: String (CBSS用户ID)
       ├─ serialNumber: String (宽带号码)
       ├─ userStatus: String (0开户/1变更/10停机/11复机/12销户/13撤单)
       ├─ provinceCode: String
       ├─ eparchyCode: String
       └─ servList: List<CbssServiceInfoDTO>
            ├─ serviceId: String
            ├─ modifyTag: String (0订购/1取消/2变更)
            └─ attrList: List<CbssAttrInfoDTO>
                 ├─ attrCode: String (aispLink74/aispDaytype74/aispUsetype74/aispUsernm74)
                 └─ attrValue: String
response: ResponseResult<String>
business_rules: [rule:cbss_order_dispatch], [rule:resource_trans_mode]
async: true (@Async)
```

#### POST /aiConfigure/set

```
auth: token
request_body: AiConfigSetDTO
  ├─ equipmentId: Long
  ├─ resourceId: Long
  ├─ resourceTypeId: Integer
  ├─ aiDeviceConfigDTO: AiDeviceConfigDTO
  │    ├─ algorithmId: Long
  │    ├─ points: String (区域坐标JSON)
  │    ├─ frequency: Integer
  │    └─ isStarted: Boolean
  └─ aiPlanDTOList: List<AiPlanDTO>
       ├─ cron: String
       └─ weekDay: Integer
response: ResponseResult<String>
business_rules: [rule:ai_config_compensation]
permission: checkCameraPermission + 资源包归属校验 + 额度校验
```

#### POST /resource/bindDevices

```
auth: token
request_body: BindDeviceDTO
  ├─ resourceId: Long
  └─ equipmentIds: List<Long>
response: ResponseResult<String>
business_rules: [rule:resource_binding_dual_mode]
permission: 设备归属校验 + 额度校验
```

---

## 8 安全机制

### 8.1 security:request_flow

```
1. OPTIONS请求 → 放行(设置CORS头)
2. 匹配anon路径 → 放行
   - /login/**
   - /openApi/**
   - /misreport/**
   - /video/api/play
   - /region/regionTree
   - /401
3. 获取authToken头 → 无token → 返回401
4. AES解密token → 获取sessionId → 读取Session
5. Session无效 → 返回401
6. validate=true时 → 验证签名:
   a. 从请求头获取authToken和sign
   b. RSA私钥解密sign → 提取MD5(token+timestamp)和时间戳
   c. 篡改校验: MD5(token+timestamp) == sign → 不匹配 → 返回401
   d. 回放校验: sign在缓存中不存在 AND 时间差<replayTimeOut → 不满足 → 返回401
7. Session续期(session.touch())
8. 放行请求
```

### 8.2 security:shiro_realms

| realm | auth_type | credential_matcher | special_logic |
|---|---|---|---|
| `UserRealm` | 用户名+密码 | SHA-1(salt, 500次迭代) | 30天未登录限制 → [rule:login_30day_restriction] |
| `PhoneRealm` | 手机号+验证码 | 始终返回true | 无密码验证，仅校验手机号存在 |

### 8.3 security:encryption

| algorithm | usage | key_source |
|---|---|---|
| AES(ECB/PKCS5Padding) | authToken加解密、用户名加密存储 | 固定密钥`191d4744c55dc749e3e22ad61c9c8c6b` |
| RSA(2048bit) | 登录密码加密、请求签名验证 | `key.properties`文件 |
| SHA-1 | 用户密码哈希 | 用户salt |
| HMAC-SHA256 | OpenAPI接口签名 | appKey对应的appSecret |
| SM4(CBC/ECB) | 国密加解密 | BouncyCastle提供者 |
| MD5 | 签名篡改校验 | - |

### 8.4 security:anti_replay

```
mechanism: Redis/本地缓存双模式
config: unicom.session.replayTimeOut=120(秒)
flow:
  1. 请求签名sign = MD5(authToken + timestamp)
  2. 检查sign是否在缓存中 → 存在 → 拒绝(回放攻击)
  3. 检查timestamp与当前时间差 → >replayTimeOut → 拒绝(过期请求)
  4. 将sign存入缓存，TTL=replayTimeOut
```

---

## 9 定时任务

| task_class | method | cron | frequency | purpose | key_logic |
|---|---|---|---|---|---|
| `VideoPlatformAsyncTask` | statusAsync() | `${videoPlatform.statusSync}` | 可配置(默认20分钟) | 同步设备在线状态+开启未同步云存 | 调用视频中台queryOnline→更新本地状态；查询isSyncCloud=false且resourceId非空的在线设备→开启云存 |
| `VideoPlatformAsyncTask` | resourceSync() | `0 2 0 * * ?` | 每天00:02 | 处理到期资源包+解绑到期设备 | 查询endDate<=当天的资源包→解绑设备(isExpired=true) |
| `AlarmInfoRemoveTask` | - | `0 2 0 * * ?` | 每天00:02 | 清理180天前的告警信息 | 物理删除alarmTime<180天前的记录 |
| `UserResourceTask` | createUserResource() | `0 58 23 ? * SUN` | 每周日23:58 | 统计周用户资源包信息 | 统计各用户资源包数量写入sys_week_count |
| `UserResourceTask` | removeResourcePackage() | `0 2 0 * * ?` | 每天00:02 | 清理180天前的过期资源包 | 物理删除endDate<180天前的资源包 |
| `PeopleCountingTask` | - | `0 0 * * * ?` | 每小时 | 向华为摄像头请求人流数据+同步配置 | 调用PlatformServer查询过线统计→写入traffic_device_hourly |
| `PushStreamAcceptanceTask` | - | `${enterpriseDigital.async}` | 可配置(默认每天0点) | 企业推流表+受理表数据上传FTP | 从数据库读取数据→上传到SFTP服务器 |
| `ResetSnapshotTask` | - | 已注释 | - | 重置设备快照(已禁用) | - |

---

## 10 配置与部署

### 10.1 环境要求

| requirement | version |
|---|---|
| JDK | 1.8+ |
| Maven | 3.6+ |
| MySQL | 8.0+ |
| Redis | 5.0+ |
| FFmpeg | 6.1.1(截图服务) |

### 10.2 核心配置项

| config_key | type | default | module | description |
|---|---|---|---|---|
| `server.port` | int | 9900 | root | 服务端口 |
| `spring.datasource.url` | string | - | root | MySQL连接URL |
| `spring.datasource.username` | string | - | root | 数据库用户名 |
| `spring.datasource.password` | string | - | root | 数据库密码(ENC加密) |
| `spring.redis.host` | string | - | root | Redis主机 |
| `spring.redis.password` | string | - | root | Redis密码(ENC加密) |
| `spring.redis.port` | int | 6399 | root | Redis端口 |
| `unicom.session.cacheType` | string | redis | shiro | Session存储类型(redis/local) |
| `unicom.session.timeOut` | int | 900 | shiro | Session超时(秒) |
| `unicom.session.replayTimeOut` | int | 120 | shiro | 防回放超时(秒) |
| `unicom.session.validate` | boolean | false | shiro | 是否开启签名验证 |
| `unicom.oss.endPoint` | string | - | common | OSS端点 |
| `unicom.oss.accessKey` | string | - | common | OSS访问密钥 |
| `unicom.oss.bucketName` | string | ai-video | common | OSS Bucket名称 |
| `videoPlatform.url` | string | - | video | 视频中台URL(逗号分隔多平台) |
| `videoPlatform.accessId` | string | - | video | 视频中台访问ID(逗号分隔) |
| `videoPlatform.accessSecret` | string | - | video | 视频中台访问密钥(逗号分隔) |
| `videoPlatform.statusSync` | string | 0 0/20 * * * ? | video | 设备状态同步Cron |
| `canal.enabled` | boolean | false | video | Canal开关 |
| `canal.ip` | string | - | video | Canal服务器IP |
| `canal.table` | string | - | video | Canal监听表(逗号分隔) |
| `kafka.enabled` | boolean | false | video | Kafka开关 |
| `kafka.topic` | string | - | video | Kafka Topic |
| `eleme.appKey` | string | - | video | 饿了么AppKey |
| `eleme.appSecret` | string | - | video | 饿了么AppSecret |
| `eleme.supplyId` | string | - | video | 饿了么供应商ID |
| `mclz.api.base-url` | string | - | video | 市监局API基础URL |
| `mclz.api.client-id` | string | - | video | 市监局客户端ID |
| `mclz.api.client-secret` | string | - | video | 市监局客户端密钥 |
| `gbCascade.mclz.catalogId` | string | - | video | 明厨亮灶级联目录ID |
| `gbCascade.mclz.platformId` | string | - | video | 明厨亮灶级联平台ID |
| `gbCascade.api.catalogId` | string | - | video | 市监局级联目录ID |
| `gbCascade.api.platformId` | string | - | video | 市监局级联平台ID |
| `ffmpeg.path` | string | - | video | FFmpeg可执行文件路径 |
| `ffmpeg.snapFilePath` | string | - | video | 截图暂存路径 |
| `ffmpeg.area` | string | - | video | 服务器所属区域 |
| `ffmpeg.internal` | string | - | video | 内网地址标识 |
| `cbss.verification-disable` | boolean | false | video | CBSS校验禁用(调试用) |
| `jasypt.encryptor.bean` | string | stringEncryptor | video | Jasypt加密Bean名称 |

### 10.3 构建与部署

```bash
# 构建命令
mvn clean package -P release    # 生产环境
mvn clean package -P dev        # 开发环境

# 启动命令
java -jar video_server.jar --spring.profiles.active=release

# Jar包瘦身结构
# video_server.jar (仅含项目代码)
# lib/            (依赖包，通过maven-dependency-plugin拷贝)
```

### 10.4 Maven Profiles

| profile | activeByDefault | spring.profile | description |
|---|---|---|---|
| `dev` | false | default | 开发环境 |
| `release` | true | release | 生产环境 |

---

## 11 FAQ

| id | question | cause | solution |
|---|---|---|---|
| `faq:30day_login` | 30天未登录无法密码登录 | UserRealm中检查lastTime，超过30天抛LoginServiceException | 使用手机验证码登录(PhoneRealm无此限制)，登录后lastTime更新 |
| `faq:cbss_duplicate` | CBSS订单重复提交 | 网络重试或CBSS系统重发 | Redis防重：5秒内相同请求hash返回成功(幂等)；ConcurrentHashMap按手机号加锁 |
| `faq:ai_rollback` | AI算法配置失败如何回滚 | "先中台后本地"模式，本地失败时中台配置已生效 | 本地事务回滚；中台配置需人工调用删除API或等待定时任务补偿 |
| `faq:push_retry` | 设备推送失败如何重试 | DevicePushAsyncTask无自动重试机制 | 手动重新调用POST /regulatoryPlatform/pushDeviceDataBatch触发 |
| `faq:resource_expiry` | 资源包到期后设备如何处理 | VideoPlatformAsyncTask.resourceSync每天00:02执行 | 自动解绑到期资源包下的所有设备(isExpired=true)；设备保留但失去云存/AI/推送能力 |
| `faq:multi_platform` | 多平台视频中台如何切换 | videoPlatform.url逗号分隔配置 | index=0为主平台(AI商企视界/AI视界)，index=2为明厨亮灶平台；platformId=3的设备自动路由到index=2 |
| `faq:alarm_filter` | 告警频率过滤机制 | KafkaClient.createAlarm()中Redis缓存实现 | Redis Key: alarm_data:{cameraId}_{algorithmCode}；count>frequency且时间窗口内才为有效告警；无效告警deleteStatus=true |
| `faq:hmac_fail` | HMAC签名校验失败 | appKey/timestamp/signature不匹配或时间差超限 | 检查appKey对应的appSecret；确保timestamp与服务器时间差<5分钟；signature=HMAC-SHA256(appId+timestamp+appSecret) |
| `faq:session_switch` | Redis Session与本地Session切换 | unicom.session.cacheType配置 | 设置`unicom.session.cacheType=redis`使用Redis(生产推荐)；设置`local`使用本机内存(开发用) |
| `faq:device_status` | 设备状态不同步 | Canal未启用或延迟 | 确认canal.enabled=true；手动调用GET /video/syncStatus触发同步；VideoPlatformAsyncTask定时同步(默认20分钟) |
