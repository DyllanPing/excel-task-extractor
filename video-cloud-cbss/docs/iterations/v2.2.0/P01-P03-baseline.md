# P01–P03 实施基线与审查说明

- 基线提交：`e6b6f3d292676a502feb64600b9099ff8c11c1ef`。
- 开始时已有修改：`.trae/skills/back-iteration/SKILL.md`、`AGENTS.md`；未跟踪 `docs/iterations/`、`docs/project-analysis_v2.2.0.md`、`docs/requirements_v2.2.0.md`、`docs/tasks_v2.2.0.md`。这些既有内容不计入业务代码增量。
- 业务代码、Mapper、SQL和测试在本轮起始时无工作区修改。
- 修改前已保存 `video_server/src/` 与版本计划目录的起始内容至 `%TEMP%/cbss-v2.2.0-p01-p03-baseline/`，保留到用户审查完成。没有暂存、提交、覆盖或回滚已有工作。
- 用户同时授权 P01/P02/P03，依赖顺序为 P01 → P02 → P03，本轮共同交付，三个包均为“已实现待审查”；不冒充前置包已经通过用户审查。
- `P01.patch`、`P02.patch`、`P03.patch` 包含各包业务文件的起始状态至最终状态增量及新增文件；共用文件列在首次所属包，跨包使用在包记录中注明。计划确认变化单独见 `plan.patch`，不把原有未跟踪计划全文算作本次新增。
- 补充实现标记 `inspection_template.score_version`：识别 D01 的首次整体转换，不向 VO 暴露；不是新增客户端契约。
- 迁移顺序 P01 → P02 → P03，先核对实际表字段与已有等价索引；P03 的 `deducted_count` 仅在缺列时执行。已连接真实测试库做只读核对，未执行迁移。

## 测试环境只读检查（2026-10-12）

- TCP `116.162.100.247:3308` 连通；数据库为 `ai_video`，主机 `server-19-199`，MySQL `8.4.8`。
- `ai_video` 中已存在本包依赖的旧表；`inspection_record.deducted_count` 已存在。
- P01 的 `is_default`、`score_version`、分类 `total_score`，P02 的 `inspection_camera_item_relation`，以及 P03 的设备快照字段尚不存在，说明迁移未执行。
- 账号有 `ai_video_copy` 权限，但该库只有基础平台表、无点检业务表，不能直接作为本包端到端隔离库。
- 未执行任何 `ALTER/CREATE/INSERT/UPDATE/DELETE`，未调用 Redis、视频中台、Kafka 或真实 HTTP 业务接口；真实事务回滚、并发初始化和 API 联调仍未覆盖。

## 本轮测试补充与归属

更正：此前将“員工/员工”差异报告为业务问题不成立。设计文档与源码均为“员工”，测试误录为“員工”，已修正测试预期，不修改业务实现。旧26项结果保留为历史执行记录，但不能当作业务缺陷证据；修正后结果另记。

修正后执行原聚焦命令仅指定 `InspectionTemplateTest`，4项通过、0失败/0错误，BUILD SUCCESS；此前其余22项结果没有重新执行，不能说本次完整重跑26项。

## 实际 API、DDL 核对与专用身份准备

- 2026-10-12 本地使用当前 `target/classes` 启动HTTP服务，测试源码为 `InspectionApiReadOnlyLauncher` 与 `InspectionApiReadOnlyClient`；只调整测试代码，无业务实现修改。启动器名称中的ReadOnly表示业务GET验证；允许项目登录必需的登录时间/审计写入，未强制MySQL事务只读。手工数据库操作全部只读。关闭定时任务、DevTools重启、Kafka/Canal；最终已停止本次服务。
- 最初默认启动未成功进入应用；随后DevTools重启导致连接拒绝。错误RSA公钥、验证码误识别、强制只读连接阻止 `UserRealm.updateLogin` 的尝试均不能作为密码错误或P01–P03业务缺陷证据。
- 管理员账号已实际登录成功；更正后的用户2059469104633810945也登录成功，其默认身份为自身企业admin，在目标企业1872105601396310018的身份是store_manager（多个门店），并非inspector。首次所给巡检员账号正常认证未成功；不记录真实密码/token。
- 用户随后明确授权调用既有 `POST /inspectionUser/saveInspector`。测试数据：登录名19900001012，名称标识 `codex-api-p01p03-20261012`，密码由进程环境传入。创建前按加密username和标识只读查询均0行；接口HTTP200/code200，返回roleId1197、userId2109565732560269314、enterpriseId1872105601396310018、role=inspector。
- 创建后只读查询验证该用户与角色各1行、delete_status=0，store_id=NULL；sys_user.last_time为空。源码UserRealm对普通新账号要求首次短信登录，新账号密码登录尚未执行，不绕过认证、不直接改last_time、不发送短信。此账号与角色为后续补验保留；完成后可通过 `/inspectionUser/delete?id=1197` 删除角色，该接口不删除sys_user，不能宣称账号已完全清理。
- 当前真实库已存在deducted_count，但缺P01新增两列、分类total_score、P02关联表、P03设备快照两列及全部新增索引（相关旧表只有主键）。已生成 `docs/sql/v2.2.0_P01-P03_ai_video_pending.sql`，只含缺项，不包含deducted_count；用户自行执行，未执行DDL。
- 六张业务表调用前/后行数均为 template34、category34、item49、record193、record_item1342、photo452。行数相同只能证明未增删行，不能独立证明所有字段未更新；本轮业务调用均GET，无点检修改/提交请求。
- 核验SQL：`SELECT id,real_name,delete_status,(last_time IS NULL) FROM sys_user WHERE id=2109565732560269314`；`SELECT id,user_id,enterprise_id,inspection_role,store_id,delete_status FROM user_inspection_role WHERE id=1197`；摄像头前两行通过 `store_device_relation JOIN equipment_camera` 按具体store_id筛选，核对门店绑定、user_id和delete_status；结构核对只查information_schema.COLUMNS/TABLES/STATISTICS。未读取用户密码或修改数据库数据。
- 本轮新增/修改仅测试启动器、客户端、种子测试纠正、P01–P03/基线执行记录及待执行DDL合并文件；原P01–P03业务改动和其他用户工作区变更不归入本轮改动。继续验收需迁移完成及可正常认证的巡检员会话。

- 本轮仅新增 `video_server/src/test/java/com/unicom/video_server/service/InspectionTemplateTest.java` 的需求驱动种子核对用例，以及 P01/P02/P03 测试用例矩阵和执行记录；未修改业务 Java、Mapper、SQL 或配置。
- 通过 `git diff --name-only` 对照 P04–P12 相关实现范围，未发现后续包修改 P01/P02/P03 业务逻辑，因此没有额外的后续包回归用例可补。
- 工作区中其余业务文件和既有文档修改属于本轮测试补充前已存在的工作区变更，未将其归入本轮测试改动。

## 构建环境与命令

仓库默认 `mvn -pl video_server -am test` 在 `unicom_common` 的87个测试均因 Mockito inline 无 Attach provider 报错；默认 `D:/workapp/jdk` 缺 `lib/tools.jar`。通过仅设置当前进程环境使用完整 JDK：

```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk1.8.0_281'
$env:PATH = "$env:JAVA_HOME/bin;$env:PATH"
mvn -pl video_server -am test -DskipTests
mvn -pl video_server -am test '-Dtest=InspectionTemplateTest,InspectionCameraTest,InspectionSubmissionTest,InspectionAccessTest,InspectionWorkOrderPhotoTest' '-Dsurefire.failIfNoSpecifiedTests=false' '-Dmaven.test.dependency.excludes=org.springframework:spring-test'
```

第一条依赖构建成功，但跳过测试，不计为测试通过。补充测试后聚焦命令实际运行26项：25项通过、1项失败（P01默认种子第15项名称与确认设计文档的“員工仪容仪表”不一致，实际代码为“员工仪容仪表”）；P02/P03及共享权限相关用例全部通过。排除 spring-test 仅影响测试运行 classpath，因为现有 `spring-test:RELEASE` 解析到 `7.1.0-M2`（Java 17 classfile 61），新增测试用标准 JDK 反射，未改 POM 或依赖版本。

另外执行完整测试（同 JDK、同测试 classpath 排除参数）：`mvn -pl video_server -am test '-Dmaven.test.dependency.excludes=org.springframework:spring-test'`。unicom_common 87项通过；role_right_shiro 20项中1失败、12错误，video_server 未运行。包含既有 Login/Region mock 参数不匹配、登录期望值问题，以及因排除 spring-test 导致既有 MockMultipartFile 缺失。未改这些范围外测试或认证逻辑，不能宣称全量测试通过。

数据库事务真实回滚、并发初始化与API联调未执行：当前候选隔离库无点检基础表，主库又未执行迁移。Mock验证异常传播和事务注解不等同于数据库回滚证据。

## 增量审查

已自行审查共享调用方、权限和数据写入顺序：模板 CRUD 调用位于 InspectionTemplateController；企业初始化两分支位于 CBSS 服务；两种巡店入口统一调用提交服务；工单问题/整改图使用关联记录快照。

已修正行锁等待后旧事务快照风险：相关写事务 READ_COMMITTED，企业行锁协调模板编辑/切换与提交，摄像头行锁串行关联替换。模板编辑等待锁后重读点检项/分类；零关联、未知状态、重复项与跨企业数据在写记录前拒绝。企业锁牺牲同企业写吞吐，已标明未来升级方向。

历史记录和历史图片不推测来源、不批量重算。P03 将记录与照片摄像头快照字段返回，整改图片无可靠关联时保留 null。用户审查仍待进行。
## 2026-10-13 DDL后 API 验收补记

- 用户执行合并 DDL 后，P01 字段、P02 关联表、P03 快照字段均已通过只读结构核验。
- 管理员真实 GET 验收：模板、摄像头、记录、照片、remote/onsite 模板均 HTTP200/code200；摄像头 total=10、记录 total=56、照片 total=126。外企业门店读取正确拒绝。
- P01 CRUD、P02 关联写入、P03 提交均未执行。重启后身份切换返回 code500；打包恢复尝试又暴露既有 `UserMapper.pageAdminUserFilters` XML 重复片段错误，未发写请求。
- `mvn -pl video_server -am package -DskipTests` 失败于已有 `ResourcePackageServiceImpl`/`ResourcePackageMapper` 参数不匹配（范围外）；未修复。缺少 equipmentId 的请求仍返回通用服务器繁忙，作为业务问题记录。
