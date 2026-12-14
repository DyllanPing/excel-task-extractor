# 2.2.0 项目扫描报告

扫描日期：2026-10-10。依据当前源码、POM、Mapper XML 和配置进行静态核对，未连接数据库，未启动应用，未运行编译或测试。数据库项表示实体映射，不能据此保证目标环境已执行 DDL。

## 1. 规则与工程边界

- 已读取 `AGENTS.md`、`.trae/user_rules/global-constitution.md`、`.trae/rules/constitution.md`、`docs/project-snapshot.md`。
- 本次相关规范：architecture、coding-standards、api-standards、sql-guidelines、database-conventions、serialization-logging。
- 业务参考：`docs/ai-knowledge-base.md`、`docs/用户权限与角色说明.md`。文档与源码冲突时以源码为准。
- 使用用户指定的 `C:/Users/nyhdkf666/.codex/skills/back-iteration/SKILL.md`；仓库 `.trae/skills/back-iteration/SKILL.md` 流程一致。
- 当前仓库为后端工程，未找到受 Git 跟踪的 Vue/React 源码或 package.json。桌面 HTML 是原型，不能视为生产 APP/PC 前端。
- 本报告和需求文档为版本分析产物。用户已回复角色走查问题，确认内容见需求文档第6节；任务清单已生成，业务编码尚未开始。
- 后续已于 2026-10-10 登录并读取在线 `2.2.0` 工作表 A1:AD80，范围从本地 27 项补齐至 31 项；新增清单及来源映射见 requirements_v2.2.0.md。

## 2. 技术栈与模块

| 类别 | 当前事实 |
|---|---|
| 语言 / 构建 | Java 8，Maven；本机 `mvn -v` 为 Maven 3.8.6 / JDK 1.8.0_281 |
| Spring Boot | 父 POM 2.2.0.RELEASE；构建插件 2.3.0.RELEASE，二者不同 |
| ORM | MyBatis-Plus 3.3.1、MyBatis 3.5.5、mybatis-spring-boot-starter 2.1.3 |
| 数据库 / 连接池 | MySQL connector 8.0.30、Druid 1.1.21 |
| 权限 | Apache Shiro 1.5.3 |
| 缓存 | Spring Data Redis，lettuce.version=6.1.10.RELEASE |
| 消息 / Binlog | Kafka clients 2.8.0、Canal client 1.1.4 |
| JSON / 映射 | Fastjson2 2.0.9、Gson 2.9.0、MapStruct 1.5.2.Final、Lombok |
| 文件 / API | EasyExcel 2.1.7、AWS S3 SDK 1.11.24、Springfox 3.0.0、Knife4j 3.0.3 |
| 测试 | Spring Boot test、JUnit、Mockito 4.3.1，JaCoCo 插件 0.8.7 |

模块为 `unicom_common`、`role_right_shiro`、`video_server`。依赖方向：`video_server -> role_right_shiro -> unicom_common`，video_server 同时直接依赖 unicom_common。业务增量应留在 video_server；登录与日志位于 role_right_shiro，已有公共短信工具位于 unicom_common。

## 3. Entity / 表映射清单

共 42 个 entity 包内 Java 文件：41 个表映射类和 1 个基类。另有 7 个 PO 表映射，不能将这些数字当作数据库真实表总数。

“手动”表示有删除字段但无 `@TableLogic`；“无”表示该实体无删除字段。未显式主键策略不推断为 AUTO。

| Entity | 表 | 主键策略 | 逻辑删除 |
|---|---|---|---|
| OpenApiOperationLogEntity | open_api_operation_log | AUTO | 无 |
| OperationEntity | sys_operation | AUTO | 无 |
| RegionEntity | sys_region | String id，未显式策略 | deleteStatus，手动 |
| RegionMappingEntity | sys_region_mapping | 未声明 @TableId | 无 |
| UserEntity | sys_user | ASSIGN_ID | deleteStatus，手动 |
| AiAlarmDailyStatEntity | ai_alarm_daily_stat | AUTO | 无 |
| AiAlarmInfoEntity | ai_alarm_info | AUTO | deleteStatus，手动；兼作告警过滤标记 |
| AiAlgorithmEntity | ai_algorithm | AUTO | deleteStatus，@TableLogic |
| AiDeviceConfigEntity | ai_device_config | AUTO | deleteStatus，@TableLogic |
| AiPlanEntity | ai_plan | AUTO | deleteStatus，@TableLogic |
| AlarmPushConfigEntity | alarm_push_config | AUTO | isDeleted，@TableLogic |
| AlarmPushLogEntity | alarm_push_log | AUTO | 无 |
| BaseEntity | 无，基类 | 无 | isDeleted，@TableLogic |
| CbssServiceResourceMappingEntity | cbss_service_resource_mapping | AUTO | 无 |
| DeviceEntity | devices | AUTO | 无 |
| DevicePushMapping | mclz_device_push_mapping | AUTO | 继承 BaseEntity.isDeleted |
| DevicePushTaskTrace | mclz_device_push_task_trace | AUTO | 无 |
| DeviceResourceEntity | device_resource | AUTO | deleteStatus，手动 |
| ElemePushRecord | mclz_eleme_push_record | AUTO | deleteStatus，手动 |
| EnterpriseEntity | enterprise | ASSIGN_ID | deleteStatus，@TableLogic |
| EnterprisePhoneLogEntity | enterprise_phone_log | AUTO | 无 |
| EquipmentCameraAvConfigEntity | equipment_camera_av_config | INPUT，equipmentId | 无 |
| EquipmentCameraEntity | equipment_camera | ASSIGN_ID | deleteStatus，手动 |
| GroupCameraRelationEntity | group_camera_relation | AUTO | deleteStatus，@TableLogic |
| GroupInfoEntity | group_info | AUTO | deleteStatus，@TableLogic |
| InspectionCategoryEntity | inspection_category | ASSIGN_ID | deleteStatus，@TableLogic |
| InspectionItemEntity | inspection_item | ASSIGN_ID | deleteStatus，@TableLogic |
| InspectionPhotoEntity | inspection_photo | ASSIGN_ID | deleteStatus，@TableLogic |
| InspectionRecordEntity | inspection_record | ASSIGN_ID | deleteStatus，@TableLogic |
| InspectionRecordItemEntity | inspection_record_item | ASSIGN_ID | deleteStatus，@TableLogic |
| InspectionTemplateEntity | inspection_template | ASSIGN_ID | deleteStatus，@TableLogic |
| OssServersEntity | oss_servers | AUTO | 无 |
| ResourcePackageEntity | resource_package | ASSIGN_ID | deleteStatus，手动 |
| StoreDeviceRelationEntity | store_device_relation | AUTO | deleteStatus，@TableLogic |
| StoreEntity | store | ASSIGN_ID | deleteStatus，@TableLogic |
| TrafficDeviceHourlyEntity | traffic_device_hourly | String deviceId，@TableId 未显式策略 | 无 |
| UserCameraPollingEntity | user_camera_polling | AUTO | deleteStatus，@TableLogic |
| UserGroupRelationEntity | user_group_relation | AUTO | deleteStatus，@TableLogic |
| UserInspectionRoleEntity | user_inspection_role | AUTO | deleteStatus，@TableLogic |
| UserScreenConfigEntity | user_screen_config | AUTO | 无 |
| WorkOrderEntity | work_order | ASSIGN_ID | deleteStatus，@TableLogic |
| WorkOrderOperationLogEntity | work_order_operation_log | AUTO | deleteStatus，@TableLogic |

PO 映射均显式 AUTO：CbssAttrInfoPO / cbss_attr_info、CbssOrderInfoPO / cbss_order_info、CbssRegionPO / cbss_region、CbssServiceInfoPO / cbss_service_info、CbssServiceResourceMapppingPO / cbss_service_resource_mappping、CbssUserInfoPO / cbss_user_info、CloudNetworkAiOrderPO / cloud_network_ai_orders。保留源码中 mappping 拼写。

## 4. API、权限、日志

- 31 个 `@RestController`，其中认证模块 3 个、业务模块 28 个。
- 主要 URL 为 camelCase 动词式，如 `/inspectionTemplate/setCurrent`、`/admin/pageDevice`；存在历史 kebab-case `/admin/push-config`，新增接口按规则沿用 camelCase。
- 内部响应复用 `ResponseResult`，外部集成有 `ApiResult`；分页使用 Page/IPage，参数 pageNum/pageSize；已存在的 PageDeviceDTO 独立声明分页字段。
- ShiroConfig 注册 CustomerTokenFilter，普通业务走 token；登录、开放 API 等路径放行，开放 API 再做业务签名校验。会话可用 Redis；当前配置 timeOut=900 秒、replayTimeOut=120 秒。
- 当前源码未检出 RequiresRoles/RequiresPermissions 等权限注解，权限主要在过滤器、切面、SessionUserUtils、SessionRoleUtils 和业务查询条件中实现。
- 巡店身份为 `user_inspection_role.inspection_role = admin / inspector / store_manager`，SessionRoleUtils 维护当前 enterpriseId/role/storeId。巡店 admin 与平台超级管理员是不同概念。
- 平台管理代码存在 `isCityAccount=1` 且依据 regionId 后两位区分地市/区县的实现，和角色文档中“区县=2”的说明不同；本次不得仅凭文档重写角色判定。
- SLF4J 为日志门面，源码检出 79 处 `@Slf4j`；已有 info/warn/error/debug 使用，部分历史代码使用拼接，不作无关整改。
- 操作日志复用 `@OperationLog` / OperationLogAspect / sys_operation；注解 `save` 默认 false。密码、短信登录虽有注解，但未指定 save=true；切面在登录执行前取用户上下文，直接打开保存也不能保证登录主体正确。登出目前无操作日志注解。
- 不应将登录密码、验证码、token、完整手机号写入新增日志；不能直接复用切面对登录参数的原样序列化。

## 5. Redis、MQ、定时任务

Redis 用于 Shiro Session、图形/短信验证码、请求去重和告警频率状态等。已有键包括 `blade:auth::captcha:`、`blade:auth::telephone:password:`、`telephone:*`、`alarm_data:{equipmentId}_{algorithmCode}`、`operation_log:gb28181:{digest}`。短信验证码 TTL 180 秒，发送频率键 60 秒，国标日志去重 60 分钟，告警频率缓存为 frequency*60+30 秒；其他 TTL 以调用点为准。

KafkaClient 使用原生 KafkaConsumer 订阅 `${kafka.topic}`，当前 application.yml 为 snapKafkaTest1，处理消息 key=aiAlarm；不是 @KafkaListener。CanalClient 监听设备变更。当前配置 kafka.enabled=false、canal.enabled=false。未在本次扫描确认活跃 KafkaProducer 发送链路，RabbitMQ 无。

Application 有 @EnableScheduling。有效定时任务如下，不包含注释掉的 @Scheduled：

| 任务方法 | Cron |
|---|---|
| AlarmDailyStatTask.executeDailyStat | 0 0 1 * * ? |
| AlarmInfoRemoveTask.removeAlarmInfo | 0 2 0 * * ? |
| DevicePushAsyncTask.retryFailedPushTask | ${video.push.retry.cron:0 0 23 * * ?} |
| PeopleCountingTask.save | 0 0 * * * ? |
| PushStreamAcceptanceTask.enterprisePushStreamAsync | ${enterpriseDigital.async} |
| PushStreamAcceptanceTask.enterpriseAcceptanceAsync | ${enterpriseDigital.async} |
| UserResourceTask.createUserResource | 0 58 23 ? * SUN |
| VideoPlatformAsyncTask.statusAsync | ${videoPlatform.statusSync} |
| VideoPlatformAsyncTask.resourceSync | 0 2 0 * * ? |
| VideoPlatformAsyncTask.cloudSyncAsync | 0 30 23 * * ? |
| WorkOrderOvertimeTask.markOvertime | 0 */5 * * * ? |

当前配置 statusSync=0 0/20 * * * ?，enterpriseDigital.async=0 0 0 * * ?。ResetSnapshotTask 的调度已注释。

## 6. 外部集成及可复用能力

component 包：VideoPlatformComponent（视频中台）、ElemeComponent（饿了么）、MeiTuanComponent（美团）、MclzOpenApiComponent（监管平台）、PlatformServer（设备 TCP）、CanalClient（Binlog）、KafkaClient（告警消费）。ElemeTestRunner 是辅助运行类，不是独立外部业务系统。

公共能力已有 MessageUtils（短信平台，现有验证码/开户模板）、OssUtil（对象存储）、AesEncryptUtil、RedisComponent、ResponseResult、ServiceException、SessionUserUtils。新告警短信不能拿登录验证码模板冒充告警模板。规范要求的 BasePageDTO 未在 unicom_common/src/main 检出，新增分页 DTO 前须解决这一实际缺口，不能假设可直接继承。

## 7. 2.2.0 相关现状与缺口

| 领域 | 代码事实 | 对需求的影响 |
|---|---|---|
| 企业初始化 | CbssOrderInfoServiceImpl.userSaveOrUpdate 两处分支创建企业及 admin 身份；企业 id 与该用户 id 相同 | 默认模板应接入真实创建/补建路径，非假设存在注册接口 |
| 模板 | InspectionTemplateServiceImpl 提供模板/分类/点检项 CRUD，点检项默认分 4；分类无 totalScore，模板无 isDefault | 缺自动分配和默认标识；历史模板策略需确认 |
| 门店创建 | StoreServiceImpl.saveStore 将 enterpriseId 设为登录 userId，查询则用 SessionRoleUtils | 身份切换场景下需核对；示例只在企业 id=管理员 userId 时与现实现相符 |
| 摄像头归属 | store_device_relation 有 storeId/equipmentId；巡店提交 DTO、record、record_item、photo 均无摄像头 ID | 无法可靠按摄像头回溯图片/巡店；不能凭当前门店绑定关系推断历史来源 |
| 分类关联 | 未发现摄像头-点检分类关系表/接口 | 原型 localStorage 演示不等同跨设备持久化 |
| 远程/现场提交 | 两个 Controller 分别直接写 record/item/photo，保存前端 score/totalScore；缺统一提交事务 | 新计分逻辑应放 Service 并覆盖两条路径，必要地保证多表提交一致性 |
| 工单 | assign 只接受 pending_assign，并改为 assigned；已有 work_order_operation_log | 改派需扩展状态范围、保留 assigned/processing，并校验操作者与新责任人归属 |
| 巡店历史/图片 | 列表按企业和角色过滤；巡检员仅本人记录/工单；员工仅获派工单关联记录 | 汇总必须复用相同过滤，不能通过聚合扩大权限 |
| 自激活密码 | /video/addDevice 用 getByMacAddress，仅查未删除记录；无记录分支生成随机密码。saveDevice 的删除恢复分支还会覆盖激活密码 | 根因是历史设备查询/恢复语义；不能改公共 getByMacAddress 使所有正常查询看到删除设备 |
| 资源包后台 | /admin/pageAlgorithm 允许管理账号进入，但 ResourcePackageServiceImpl.pageAlgorithm 和 Mapper 无地市范围条件 | 已有入口权限不等同区域隔离，统计/详情/选项也需核对 |
| 设备查询/导出 | PageDeviceDTO.resource 为 String，列表/导出 SQL 使用 like；VO 无企业名称来源链路 | 精准多选需增加兼容字段，列表与导出一致；企业归属语义需确认 |
| 设备名称 | addDevice/addDeviceManual/updateDevice 限制 10，updateDeviceName 限制 21 | 50 字符校验需覆盖全部相关入口并核对 DB 列容量 |
| 公告 | 未发现对应公告 Entity/Controller/Service | 原型 MockData 不能作为现有后端能力；若后台维护和跨端确认需新持久化能力 |
| 摄像头列表/关联双入口 | StoreController、StoreServiceImpl 已有门店及可选设备查询，store_device_relation 已有绑定关系 | 在线新增按门店分组与筛选、列表页关联分类；列表与详情需复用同一关联能力，不能重复建表/配置 |
| 用户账户 | AdminUserAddDTO.username 与 AdminUserEditDTO.username 当前 @Size(max=20)；登录解密账户后认证，手机号相关接口有 phoneCheck | 在线新增账户 50 字符与提示文案，需按明文校验；不能依据该条自行取消手机号校验或开放账号修改 |
| 管理账号绑定 | ResourceController.bindDevicesToResource 目前校验资源包 userId 等于当前用户；已有 listBindableDevices 与绑定服务 | 在线新增“管理账号”绑定权限，未定义角色、辖区、类型、解绑范围；服务端授权不能靠菜单代替 |

## 8. 测试与核验限制

检出 19 个测试 Java 文件，覆盖部分登录、设备、资源包与告警路径；本次未运行，未检出可用于本轮报告的 JaCoCo HTML，不能宣称覆盖率。后续代码阶段需按任务编译并增加计分、改派授权、区域隔离、密码恢复的必要验证。当前只验证 Maven/JDK 可用，未验证依赖解析、数据库连接或外部系统可用性。
