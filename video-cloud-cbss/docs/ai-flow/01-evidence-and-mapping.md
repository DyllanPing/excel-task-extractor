# 01 证据基线与需求→后端能力映射（V2.2.0 / V2.2.1）

> 本文为「从需求与代码差异反推 AI 主导后端交付流程」的取证与映射底稿，只记录事实与判定，不含建议（建议见 03 报告）。
>
> 分析范围为 2.2.0 与 2.2.1 正式后端实现；试作分支已按负责人确认移除。
>
> 仓库：`e:\Desktop\项目代码\AI商企视界\video-cloud-cbss`（分析对象 `origin/develop-2.2.1`）。
>
> 路径约定：代码路径相对仓库根；行号区间、类名/方法名、commit hash 为证据。无落点者显式标注「无代码落点」并给原因分类（纯前端 / 未实施 / 范围外）。

---

## 第 1 节 证据基线

### 1.1 分支与锚点表

| 项 | 值 | 说明 |
|---|---|---|
| 合并基点 merge-base | `76a121418882d9761c0ccfb144f6fd84d8c759db`（`76a12141`） | `76a12141` 本身为 develop-2.2.0 顶端合并提交 |
| 正式分支 | `origin/develop-2.2.1` | 独有提交数 31 |
| 正式分支顶端 | `3818d9b4d4368170ef011c2529d8a6f3aae3a007`（`3818d9b4`） | `fix: 删除设备后同步清除激活缓存` |
| 取数时间 | 2026-12-01 | 本文 git 命令与数据库只读实测的取数日期 |

> 与任务给定数字的差异：任务称 2.2.1 分支独有提交 34 个，实测为 31 个（`git rev-list --count 76a12141..origin/develop-2.2.1`）。以实测 31 为准。

### 1.2 改动规模表

以 merge-base `76a12141` 为基线统计。

| 类别 | 正式分支（`origin/develop-2.2.1`） |
|---|---|
| 生产 Java（`*/src/main/*.java`） | 45 文件 +1661 / −184 |
| 测试（`*/src/test/*`） | 18 文件 +2220 / −2 |
| 文档 / SQL / patch | 19 文件 +4615 / −1 |
| 合计 | 88 文件 +8672 / −200 |

上表三类合计 82 文件；其余 6 文件为 Mapper XML 4 份（+164 / −8）、`video_server/src/main/resources/application.yml`（+11 / −4）、`video_server/pom.xml`（+1 / −1）。

正式分支测试 18 文件明细（`git diff --numstat` 逐文件）：

`LoginServiceImplTest` +43、`CustomerTokenFilterTest` +38、`ResponseResultTest` +31、`EquipmentCameraControllerTest` +2/−2、`OpenApiControllerTest` +223、`ResourceCancelDevicePushPermissionTest` +77、`ResourceExpiryLockServiceTest` +75、`ResourceExpiryServiceTest` +277、`ResourceExpirySqlCheck` +138、`ApiAuthServiceImplTest` +161、`CameraPlayPermissionTest` +103、`CbssOrderResourceMigrationTest` +321、`DeviceShareDatabaseProbe` +41、`DeviceShareServiceTest` +288、`EquipmentCameraServiceImplTest` +90、`GroupInfoServiceTest` +82、`MeituanUnbindTest` +220、`ResourceBindingAccessTest` +10。

### 1.3 数据侧变更清单

| 项 | 正式分支（`origin/develop-2.2.1`） |
|---|---|
| SQL 脚本 | 3 份：`video_server/docs/sql/v2.2.1-P02-device-share.sql`、`video_server/docs/sql/v2.2.1-P05-resource-expiry.sql`、`docs/sql/2026-11-26_getGB28181_perf_index.sql` |
| Mapper XML 变更 | 4 份：`EquipmentCameraMapper.xml`（+40/−4，补 `share_status`、`audio_enabled` 查询与映射，新增 `listDeviceByIds`、`lockShareDevice`、`findShareDevice`、`updateShare`）、`GroupInfoMapper.xml`（+2/−1）、`ResourceExpiryMapper.xml`（新增 +89，回收候选/算法查询）、`ResourcePackageMapper.xml`（+33/−3，新增 `findRevokeReplacement`、`getCloudDays` 等） |
| Entity 新增 | 2 个：`entity/EnterpriseDeviceShareEntity.java`（表 `enterprise_device_shares`）、`entity/ResourceExpiryBindingEntity.java`（继承 `DeviceResourceEntity`，承载 4 个到期补偿字段） |
| Entity 修改 | 1 个：`entity/EquipmentCameraEntity.java`（+`shareStatus`、`shareToken`；`shareStatus` 的 insert/update 策略为 `NEVER`，`shareToken` 标 `select=false` 并被 Jackson、Fastjson、Fastjson2 三套序列化忽略） |
| DTO 新增 | 1 个：`dto/DeviceShareDTO.java`（+14） |
| DTO 修改 | `dto/DeviceDTO.java`（+2，+`audioEnabled`）、`dto/GroupDeviceDTO.java`（+1，+`audioEnabled`） |
| VO 新增 | 2 个：`vo/DeviceShareVO.java`（+13）、`vo/DeviceSharePreviewVO.java`（+17） |
| VO 修改 | `vo/PageDeviceVO.java`（+5，+`shareStatus`、`audioEnabled`）、`vo/EquipmentCameraVO.java`（+2，+`shareStatus`）、`vo/EquipmentCameraInfoVO.java`（+2，+`shareStatus`） |
| 数据源/连接池配置 | `application.yml` +11/−4：① mclz `generate-code-url` / `delete-code-url` 由生产 `https://mclz2.5gweilaixilie.cn:8085/prod-api/mclz-develop/...` 改为测试 `http://116.162.216.149:8088/mclz-develop/...`（+2/−2）；② 新增 `logging.level`，将 `EnterpriseDeviceShareMapper`、`EquipmentCameraMapper.lockShareDevice`/`findShareDevice`/`updateShare` 置 `'OFF'`（+8/−1）；③ MyBatis `log-impl` 由 `StdOutImpl` 改为 `Slf4jImpl`（+1/−1） |

> 数据结构事实来源：除上表脚本与代码差异外，已补充测试库只读实测（列、索引与行数），见 §4.6。

### 1.4 需求侧快照

| 来源 | 位置 | 实测条数 / 结构 |
|---|---|---|
| 2.2.1 功能清单 | `e:\Desktop\项目代码\AI商企视界\产品\2.2.1\AI商企视界V2.2.1功能清单.xlsx`，sheet「功能清单」，表头第 1 行，列=平台/一级模块/二级模块/功能点/迭代内容/备注，合并单元格 18 处 | 数据行 R3–R33，共 31 条（下级模块列存在向下填充需求） |
| 2.2.0 功能清单 | `e:\Desktop\项目代码\AI商企视界\产品\2.2.0\AI商企视界V2.2.0功能清单.xlsx`，sheet「功能清单」，列=序号/平台/一级模块/二级模块/功能点/迭代内容/备注/原型状态 | 数据行 R2–R40，共 39 条 |
| 2.2.0 PRD | `e:\Desktop\项目代码\AI商企视界\产品\2.2.0\AI商企视界-v2.2.0-产品需求规格说明书.docx` | 迭代章节 `4.8. V2.2.0 迭代需求`，子节 4.8.1–4.8.9，共 9 节 |
| 2.2.1 PRD | 实际位置 `E:\Desktop\禅道文档生成\商企视界\v2.2.1\AI商企视界-v2.2.1-产品需求规格说明书.docx`（任务给定 `产品\2.2.1\禅道文档\` 目录不存在） | 迭代章节 `4.9. V2.2.1 迭代需求`，子节 4.9.1–4.9.6，共 6 节（4.9.1 视频设备 / 4.9.2 摄像头算法配置 / 4.9.3 设备二维码与平台推送 / 4.9.4 视频资源包 / 4.9.5 巡店管家 / 4.9.6 移动端登录） |
| 2.2.1 任务书 | 实际位置 `E:\Desktop\禅道文档生成\商企视界\v2.2.1\AI商企视界V2.2.1任务书.xlsx`，sheet「任务书审批表-临时」R9 业务需求明细、R10 任务明细；sheet「原子功能点需求评估」R3–R33 共 31 行 | 业务需求明细为「需求一–需求五」共 5 条主需求（各含多项子能力）；任务明细为「任务一–任务六」共 6 项任务 |
| 2.2.1 评审报告 | 实际位置 `E:\Desktop\禅道文档生成\商企视界\v2.2.1\AI商企视界-v2.2.1-评审报告.xlsx`，sheet「评审记录表」 | 记录编号 1–31，共 31 条（R9–R39） |
| 2.2.0 任务书 | `e:\Desktop\项目代码\AI商企视界\产品\2.2.0\商企视界V2.2.0任务书.xlsx` | 业务需求明细「需求一–需求五」；sheet「原子功能点需求评估」R3–R41 共 39 行 |
| 2.2.0 评审报告 | `e:\Desktop\项目代码\AI商企视界\产品\2.2.0\AI商企视界-v2.2.0-评审报告.xlsx`，sheet「评审记录表」 | 记录编号 1–39，共 39 条（R9–R47） |
| 版本计划 | `docs/iterations/v2.2.1/plan.md` | §1.2 需求覆盖表末段（本地行 52）声明「来源…工作表第 2–14 行（共 13 条）」 |

> 与任务给定数字的差异：任务称「2.2.1 任务书 9 条需求」与「2.2.1 PRD 4.9.1–4.9.8」。实测任务书业务需求明细为 5 条主需求（需求一–五），PRD 4.9 为 4.9.1–4.9.6 共 6 节。均以实测为准。

### 1.5 取数命令表

| 数字 / 结论 | 可重跑命令（在仓库根执行） |
|---|---|
| merge-base = `76a12141` | `git merge-base 76a12141 origin/develop-2.2.1` |
| 正式分支独有提交 = 31 | `git rev-list --count 76a12141..origin/develop-2.2.1` |
| 正式分支顶端 = `3818d9b4…` | `git rev-parse origin/develop-2.2.1` |
| 合计 88 文件 +8672/−200 | `git diff --shortstat 76a12141 origin/develop-2.2.1` |
| 生产 Java 45 文件 +1661/−184 | `git diff --shortstat 76a12141 origin/develop-2.2.1 -- "*/src/main/*.java"` |
| 测试 18 文件 +2220/−2 | `git diff --shortstat 76a12141 origin/develop-2.2.1 -- "*/src/test/*"` |
| 文档/SQL 19 文件 +4615/−1 | `git diff --shortstat 76a12141 origin/develop-2.2.1 -- "docs/*" "video_server/docs/*"` |
| Mapper XML 4 文件 +164/−8 | `git diff --numstat 76a12141 origin/develop-2.2.1 -- "video_server/src/main/resources/mapper/*"` |
| 全部变更文件 = 88 | `(git diff --name-only 76a12141 origin/develop-2.2.1).Count`（PowerShell） |
| plan.md 13 条声明位置 = 行 52 | `git show origin/develop-2.2.1:docs/iterations/v2.2.1/plan.md \| Select-String "第 2–14 行"` |
| P04 状态「待计划确认」 | `git show origin/develop-2.2.1:docs/iterations/v2.2.1/P04.md \| Select-Object -First 3` |
| 2.2.1 清单数据行 = 31 | openpyxl 读 `功能清单` sheet，统计 R3–R33 非空「功能点」 |
| 2.2.0 清单数据行 = 39 | openpyxl 读 `功能清单` sheet，统计 R2–R40 非空「序号」 |

---

## 第 2 节 需求→后端能力映射

### 2.0 业务标签与 8 类能力维度对照

本文字段标签为可读性自定标签，02 的 S1 使用 8 类能力维度（接口 / 数据与持久化 / 权限与数据范围 / 定时任务 / 校验规则 / 纯前端 / 无原型纯后端 / 需外部依赖）。对照关系如下，一个条目可对应多类。

| 本文标签 | 对应 8 类维度 | 说明 |
|---|---|---|
| 后端核心 | 接口 + 数据与持久化；含定时任务或权限时追加对应类 | 新建接口并伴随落库或状态写入 |
| 后端增强 | 接口；常同时命中数据与持久化 | 对既有接口或查询增强，如补查询字段 |
| 复用后端 | 接口 | 既有入口无改动，仅确认落点 |
| 后端权限 | 权限与数据范围 | 服务端鉴权与数据范围校验 |
| 前端 + 后端权限 | 纯前端 + 权限与数据范围 | 前端显隐与后端校验并存 |
| 纯前端 | 纯前端 | 后端无落点 |
| 定时任务条目（如序号 19，本文按「后端核心」标注） | 定时任务 + 数据与持久化 | cron 触发，含扫描与补偿 |
| 依赖华为 / 市监局等外部接口的条目（如序号 14） | 需外部依赖 + 接口 | 需标注依赖方、文档状态与 Mock 边界 |
| 纯前端（入口/框架） | 纯前端 | 页面入口与页面框架属前端，后端仅保留既有接口（序号 1） |
| 复用后端（增强） | 接口 + 数据与持久化 | 复用既有入口，同时增强返回字段（序号 3） |
| 前端（复用后端） | 纯前端 + 接口 | 交互与显隐属前端，动作调用既有接口（序号 11、28、31） |
| 后端（算法总开关） | 接口 + 需外部依赖 | 复用既有算法总开关接口，下发依赖外部平台（序号 12） |
| 后端（下发与回滚） | 接口 + 需外部依赖 | 下发失败处理与回滚，依赖外部中台返回 code/message（序号 13） |
| 后端 | 接口；涉及外部回读时追加需外部依赖 | 服务层逻辑，如回读接口、推送终态校验（序号 14、16） |
| 前端 + 后端记忆 | 纯前端 + 数据与持久化 | 展示属前端，记忆口径落后端（§2.2 序号 6） |
| 前端 + 后端判断 | 纯前端 + 接口 | 展示属前端，判断口径在后端（§2.2 序号 12） |
| 前端 + 后端校验 | 纯前端 + 校验规则 | 前端输入限制，服务端兜底校验（§2.2 序号 35） |
| 后端增强 + 前端 | 校验规则 + 纯前端 | 服务端与前端同时做校验（§2.2 序号 30） |

标签与 8 类维度不是一一对应；判定以 8 类为准，业务标签只作可读性辅助。

### 2.1 V2.2.1 需求→后端能力映射（31 条逐条）

序号按清单数据行顺序（序号 N ↔ 清单第 N+2 行）。能力类型使用业务标签，标签到 8 类能力维度的对应关系见 §2.0。代码落点为空者标注原因分类。

| 序号 | 功能点 | 能力类型 | 代码落点（正式分支） | 判定说明 |
|---|---|---|---|---|
| 1 | 统一模块入口与页面框架 | 纯前端（入口/框架） | 无代码落点（纯前端） | 页面入口、左导航取消属前端；后端保留既有 `/admin/pageDevice`、`/video/*`、`/groupInfo/tree`（plan.md §1.2 F03 判定为前端），本版后端无对应改动 |
| 2 | 管理员左侧：行政区划组织树 | 复用后端 | 既有 `role_right_shiro/.../controller/RegionController.java`（`regionTree`），本版无改动 | 复用既有区划组织树接口；`RegionController` 不在本版变更文件内 |
| 3 | 企业左侧：分组设备树 | 复用后端（增强） | `GroupInfoServiceImpl`（+`audioEnabled`，新增 `listUserDevices`）、`GroupInfoMapper.xml`、`GroupInfoService`、`GroupInfoController`（`/groupInfo/deviceList`） | 树结构复用 `/groupInfo/tree`；本版在分组设备返回中补 `audioEnabled`，并新增企业设备列表查询 |
| 4 | 筛选栏字段统一 | 后端增强 | `EquipmentCameraServiceImpl.pageDevice`、`EquipmentCameraMapper.xml`、`PageDeviceVO`、`DeviceDTO` | 筛选/列表口径依赖查询 SQL 与 DTO；本版改 Mapper 查询列与 VO/DTO 字段 |
| 5 | 按钮区按角色区分 | 前端 + 后端权限 | `EquipmentCameraServiceImpl.checkCameraPlayPermission`、平台超管识别 | 按钮显隐属前端；服务端能力边界由 `checkCameraPlayPermission` 与 `checkCameraPermission` 约束（plan.md §1.1「不因前端隐藏按钮而放弃服务端校验」） |
| 6 | 宫格视图 | 复用后端 | 既有 `/video/screenConfig`、`/video/saveScreenConfig`、轮巡接口，本版无改动 | 沿用既有 1/4/9 宫格与轮巡能力 |
| 7 | 列表视图 | 后端增强 | `EquipmentCameraServiceImpl.pageDevice`、`PageDeviceVO`、`EquipmentCameraMapper.xml`（`listDeviceByIds`） | 前端表述「14 列列表」→ 后端仅提供字段：本版补 `shareStatus`、`audioEnabled` 并新增企业设备列表查询 |
| 8 | 单路播放器 | 后端权限 | `EquipmentCameraServiceImpl.checkCameraPlayPermission` | 单画面播放鉴权 |
| 9 | 企业只读权限 | 后端权限 | `EquipmentCameraServiceImpl.checkCameraPlayPermission`、`checkCameraPermission` | 服务端写权限边界；企业普通账号仅具备查看与播放路径 |
| 10 | 地市管理员数据范围 | 后端增强 | `HomePageServiceImpl`（统一辖区统计口径）、`EquipmentCameraServiceImpl`（平台超管识别） | 辖区统计一致性与越权不可见 |
| 11 | 列表行内入口 + 右侧抽屉 | 前端（复用后端） | 无代码落点（纯前端）；算法配置复用既有 `AiConfigureController`，本版无改动 | 抽屉与入口属前端，本版未改算法配置控制器 |
| 12 | 排队超时开关 | 后端（算法总开关） | 既有 `AiConfigureController`，本版无改动 | 仅复用既有算法总开关下发入口，本版未新增总开关或参数控制代码 |
| 13 | 开关交互与保存 | 后端（下发与回滚） | 既有 `AiConfigureController`，本版无改动 | 保存后统一下发依赖既有接口，失败回滚属前端；服务端无新增 |
| 14 | 算法开关下发与状态回读 | 后端 | 无代码落点（未实施） | 正式分支无回读接口：`AiConfigureController` 不在变更文件内，`git grep readbackStatus` 无命中 |
| 15 | 设备二维码生成与打印分享 | 后端核心 | `DeviceShareServiceImpl`、`EquipmentCameraController`（`generateQRCode`/`previewQRCode`/`cancelQRCode`/`deviceQRCode`）、`EnterpriseDeviceShareEntity`、`EquipmentCameraMapper`（`lockShareDevice`/`findShareDevice`/`updateShare`）、表 `enterprise_device_shares`、P02 SQL | 生成、预览、撤销、分享行与观看计数均已落库，详见 §3.1 |
| 16 | 推送市监局且推送后不可取消 | 后端 | `ResourceController.cancelDevicePush`（`isAdmin()` 或 `is_city_account=1` 才可取消） | 仅在控制层做账号类型拦截，服务层无「已推送状态不可取消」的锁，判定为降级实现，详见 §3.2 |
| 17 | 经营许可证号禁止输入空格 | 纯前端 | 无代码落点（纯前端） | 清单备注明确「仅前端输入校验，不改动弹窗结构与后端接口」 |
| 18 | 管理账号代用户绑定资源包 | 后端核心 | 无代码落点（未实施） | `ResourceController` 无代绑入口，`docs/iterations/v2.2.1/P04.md` 状态「待计划确认」，详见 §3.4 |
| 19 | 散包过期处理 | 后端核心 | `ResourceExpiryService`、`ResourceExpiryTask`、`ResourceExpiryLockService`、`ResourceExpiryLocalTxService`、`ResourceExpiryMapper.xml`、P05 SQL | 覆盖 `resource_type=2/3`，含设备锁与补偿字段，无临期提醒，详见 §3.3 |
| 20 | 记住密码 | 纯前端 | 无代码落点（纯前端） | APP 登录页本地存储回填，无后端接口 |
| 21 | 新增一级导航「巡店管家」 | 纯前端 | 无代码落点（纯前端） | PC 顶部导航属前端 |
| 22 | 二级导航收纳点检配置 | 纯前端 | 无代码落点（纯前端） | 前端导航结构 |
| 23 | 二级导航收纳门店管理 | 纯前端 | 无代码落点（纯前端） | 前端导航结构 |
| 24 | 二级导航收纳用户列表 | 纯前端 | 无代码落点（纯前端） | 前端导航结构 |
| 25 | 原顶部并列入口下线 | 纯前端 | 无代码落点（纯前端） | 前端导航结构 |
| 26 | 首页快捷卡片归组 | 纯前端 | 无代码落点（纯前端） | 前端首页卡片 |
| 27 | 播放器叠加控件对比度 | 纯前端 | 无代码落点（纯前端） | 播放器叠加控件为前端样式 |
| 28 | 平台推送按钮收敛为下拉 | 前端（复用后端） | 无代码落点（纯前端）；推送动作复用 `RegulatoryPlatformController`、美团/淘宝既有接口 | 三者共用既有推送与解绑接口；本版对 `RegulatoryPlatformController` 的改动为推送额度判定，不属于该前端交互 |
| 29 | 操作区按钮归置 | 纯前端 | 无代码落点（纯前端） | 播放器/操作列按钮布局属前端 |
| 30 | 列表列结构统一 | 后端增强 | `PageDeviceVO`（+`shareStatus`、`audioEnabled`）、`EquipmentCameraMapper.xml`、`GroupInfoServiceImpl.listUserDevices` | 前端表述「列结构统一」→ 后端仅提供字段：本版补齐企业列表同口径返回 |
| 31 | 工具栏分组与轮巡设置显隐 | 前端（复用后端） | 无代码落点（纯前端） | 工具栏分组属前端；轮巡接口复用 |

覆盖核对：1–31 全部给出落点或「无代码落点 + 原因分类」，无「应该实现了」类表述。

---

### 2.2 V2.2.0 需求→后端能力映射（39 条逐条）

序号按 2.2.0 清单「序号」1–39（序号 N ↔ 数据行 R{N+1}）。末列标注是否被 2.2.1 取代/重构。

| 序号 | 功能点 | 能力类型 | 代码落点 | 判定说明 | 是否被 2.2.1 取代/重构 |
|---|---|---|---|---|---|
| 1 | 巡店详情关联入口 | 复用后端 | `InspectionRecordController` 等巡店关联链路 | 后端已有巡检项关联能力；本条为前端入口 | 否 |
| 2 | 切换摄像头图标优化 | 纯前端 | 无代码落点（纯前端） | 图标样式 | 否 |
| 3 | 摄像头名称展示+固定区滚动分离 | 纯前端 | 无代码落点（纯前端） | 布局 | 否 |
| 4 | 巡店结果未检查提示 | 纯前端 | 无代码落点（纯前端） | 提交弹窗文案 | 否 |
| 5 | 减分功能简化 | 后端增强 | `RemoteInspectionController`/`OnsiteInspectionController` 提交计分、`InspectionRecordSubmitDTO`（v2.2.0-P03） | 服务端计分规则 | 否 |
| 6 | 不适用项排序与默认选中 | 前端 + 后端记忆 | 巡检项关联与记录（v2.2.0-P03） | 记忆口径落后端，排序展示属前端 | 否 |
| 7 | 图片增加摄像头名称 | 后端增强 | `InspectionPhotoController`、图片实体快照字段（v2.2.0-P03） | 图片来源摄像头需落记录字段 | 否 |
| 8 | 整改说明默认回填 | 纯前端 | 无代码落点（纯前端） | 输入框默认值 | 否 |
| 9 | 整改图片查看大图 | 纯前端 | 无代码落点（纯前端） | 前端预览 | 否 |
| 10 | 工单改派 | 后端核心 | `WorkOrderController.reassign` → `WorkOrderServiceImpl.reassign`（v2.2.0-P05） | 改派接口与责任人隔离 | 否 |
| 11 | 店铺维度巡店记录汇总 | 后端核心 | `InspectionRecordController`、记录/月评分链路（v2.2.0-P03/P04） | 会话/店铺维度聚合 | 否 |
| 12 | 工单列表新工单横幅提示 | 前端 + 后端判断 | `WorkOrderController.page`（未流转工单判断） | 判断口径在后端，横幅属前端 | 否 |
| 13 | 工单详情角色化提示横幅 | 后端增强 | `WorkOrderServiceImpl`（角色+状态提示文案，v2.2.0-P05） | 提示口径见实现 | 否 |
| 14 | 登录页发版预告轮播 | 后端核心 | `AnnouncementController`（公开预告，v2.2.0-P10） | 匿名只读公开预告 | 否 |
| 15 | 通知公告轮播 | 后端核心 | `AnnouncementController`（轮播开关/概要，v2.2.0-P10） | 后台控制轮播 | 否 |
| 16 | 通知公告弹窗（版本更新后） | 后端核心 | `AnnouncementController`（按版本确认，v2.2.0-P10） | 版本确认隔离用户 | 否 |
| 17 | 单项分值 PC 隐藏、APP 动态显示 | 后端核心 | `InspectionTemplateServiceImpl`（分值自动平均分配，v2.2.0-P01） | 分值由服务端分配 | 否 |
| 18 | 默认模板 | 后端核心 | `CbssOrderInfoServiceImpl` 企业初始化（v2.2.0-P01） | 企业创建/重新激活补默认模板 | 否 |
| 19 | 现场巡店入口链路修正 | 后端核心 | `OnsiteInspectionController`（v2.2.0-P03） | 记录归属签到门店 | 否 |
| 20 | 提交前置校验 | 后端核心 | `OnsiteInspectionController`（有效点检项校验，v2.2.0-P03） | 提交前服务端校验 | 否 |
| 21 | 设备名称限制 50 字符 | 后端增强 | `EquipmentCameraController`/`EquipmentCameraServiceImpl`、Mapper（v2.2.0-P09） | 名称长度校验 | 否 |
| 22 | 设备名称输入（APP 新增/编辑） | 纯前端 | 无代码落点（纯前端） | 输入校验 | 否 |
| 23 | 重命名弹窗-设备名称 | 纯前端 | 无代码落点（纯前端） | 输入校验 | 否 |
| 24 | 设备详情弹窗-设备名称 | 纯前端 | 无代码落点（纯前端） | 展示/校验 | 否 |
| 25 | 修改设备名称（PC 设备信息弹窗） | 纯前端 | 无代码落点（纯前端） | 输入校验 | 否 |
| 26 | 上美团弹窗设备名称 | 纯前端 | 无代码落点（纯前端） | 输入校验 | 否 |
| 27 | 设备列表和详情增加关闭音频 | 后端核心 | `EquipmentCameraController.updateAudio`、`equipment_camera.audio_enabled`（`docs/sql/equipment_camera_audio_enabled.sql`，v2.2.0-P07/P09） | 关闭音频接口与字段 | 部分（2.2.1 正式分支在 `DeviceDTO`/`GroupDeviceDTO`/`PageDeviceVO` 扩展 `audioEnabled`） |
| 28 | 列表操作栏-关闭音频 | 纯前端 | 无代码落点（纯前端） | 操作栏入口 | 否 |
| 29 | 详情操作栏-关闭音频 | 纯前端 | 无代码落点（纯前端） | 操作栏入口 | 否 |
| 30 | 用户账户限制 50 字符 | 后端增强 + 前端 | 登录/账号校验链路（v2.2.0-P09） | 账号长度校验 | 否 |
| 31 | APP 登录账号输入 | 纯前端 | 无代码落点（纯前端） | 输入校验 | 否 |
| 32 | 添加成员-账号输入 | 纯前端 | 无代码落点（纯前端） | 输入校验 | 否 |
| 33 | 成员信息-账号展示 | 纯前端 | 无代码落点（纯前端） | 展示口径 | 否 |
| 34 | PC 登录页账号输入 | 纯前端 | 无代码落点（纯前端） | 输入校验 | 否 |
| 35 | 新增/编辑管理员账号-账号输入 | 前端 + 后端校验 | `AdminPageController` 账号维护 | 账号长度校验 | 否 |
| 36 | 新建/编辑用户-手机号字段 | 后端增强 | 用户管理/`AdminPageController` | 手机号字段校验 | 否 |
| 37 | 管理账号绑定资源包权限扩展 | 后端核心 | `ResourceController.bindDevices` → `ResourcePackageServiceImpl` 绑定链（v2.2.0-P06/P08） | 2.2.0 在既有绑定链上扩权限范围 | 是（2.2.1 序号 18 正式分支未实施，P04 待计划确认） |
| 38 | 优化（错误提示按业务调整） | 后端增强 | 各接口错误文案（v2.2.0-P06 及 R26 口径） | 响应结构不变，仅文案 | 否 |
| 39 | 告警算法增加短信提示 | 后端核心 | `AlarmSmsService`（`send`，v2.2.0-P12） | 告警短信（模拟/真实模板） | 否（2.2.1 正式分支未新增短信能力） |

覆盖核对：1–39 全部给出落点或「无代码落点（纯前端）」，无虚构实现。

---

## 第 3 节 能力实现深度

维度固定为：状态存储、是否持久化、操作人留痕、并发控制、鉴权层级、失败补偿、计数或可遍历、是否有测试。每张表记录正式分支实现，表下给出需求要求与缺口判断。

### 3.1 设备二维码

| 维度 | 正式分支实现 |
|---|---|
| 状态存储 | `equipment_camera.share_status`、`equipment_camera.share_token` + `enterprise_device_shares` 行 |
| 是否持久化 | 是（MySQL 列 + 表） |
| 操作人留痕 | 有（`enterprise_device_shares.creator` = `requireManager` 返回的操作账号） |
| 并发控制 | 有（`lockCamera` 行锁 + `@Transactional` + `TransactionTemplate`） |
| 鉴权层级 | `requireManager` 三级（加密用户名 `admin` / 地市/区县辖区 `inRegion` / 企业 `admin` 角色）+ `requireOwner` + `requireShared`；凭证 `MessageDigest.isEqual` 常量时间比较 |
| 失败补偿 | 取流在事务外，完成后短事务二次 `lockCamera` 重验并 `incrementViews`，失败抛 `INVALID` |
| 计数或可遍历 | `incrementViews` 原子 +1，`view_number` 累计 |
| 是否有测试 | 有（`DeviceShareServiceTest` +288、`DeviceShareDatabaseProbe` +41） |

**需求要求**：2.2.1 清单序号 15「支持为指定设备生成二维码，入口在设备详情抽屉内，可打印或分享；能力可复用明厨已有实现」。

**缺口判断**：已满足。生成、预览、撤销、分享状态持久化、操作人留痕、设备级并发控制与三级鉴权均已实现，并有 `DeviceShareServiceTest` 覆盖重复生成复用 token、撤销后重新开启、跨企业越权、上游取流失败不计数、取流期间撤销等场景。观看计数（`view_number`）为超出需求的附加能力；打印与详情抽屉入口属前端，不在后端判定范围。

### 3.2 市监局推送终态

| 维度 | 正式分支实现 |
|---|---|
| 状态存储 | 不读推送状态；仅判断发起账号类型（`SessionUserUtils.isAdmin()` 或 `is_city_account=1`） |
| 是否持久化 | 复用既有字段，本版无新增 |
| 操作人留痕 | 无新增（`ResourceController.cancelDevicePush` 仅做账号类型判断，不写操作人） |
| 并发控制 | 无锁（diff 无锁相关引入） |
| 鉴权层级 | 控制层 `ResourceController.cancelDevicePush`（非管理员且非地市账号直接拒绝） |
| 失败补偿 | 无（仅账号拦截，无推送状态锁与外部调用补偿） |
| 计数或可遍历 | 不适用 |
| 是否有测试 | 有（`ResourceCancelDevicePushPermissionTest` +77，覆盖管理员放行、地市账号放行、非授权拒绝、未登录不可达服务、服务异常不返回成功） |

**需求要求**：2.2.1 清单序号 18「仅管理员可取消推送市监局；推送成功后禁止取消推送，按钮置为『已推送』只读态，二次确认后执行」。

**缺口判断**：降级实现。已做到的是控制层账号拦截；未做到的是「推送成功后禁止取消」的终态约束——服务层 `ResourcePackageServiceImpl.cancelDevicePushAndRelease` 未按推送状态加锁，`deleteDeviceDataBatch`、到期回收（`isExpired=true`）等调用链仍可取消。账号范围也放宽到 `is_city_account=1` 的地市账号，与「仅管理员可取消」存在范围差。成因：本版只在 `ResourceController` 单点加账号类型判断（diff +3/−0），终态判定未下沉到服务层。

### 3.3 散包过期

| 维度 | 正式分支实现 |
|---|---|
| 状态存储 | 按 `resource_type=2/3`、到期日期与删除状态筛选候选；`device_resource` 增 `expire_sync_status`、`expire_retry_count`、`expire_next_retry_time`、`expire_last_error` |
| 是否持久化 | 是（4 个补偿字段） |
| 操作人留痕 | 无（系统任务：`ResourceExpiryTask` 仅 cron 触发，无人工入口与操作人字段） |
| 并发控制 | `ResourceExpiryLockService.withDeviceLock`（MySQL `GET_LOCK` 设备锁，独立连接持有，释放失败即关闭物理连接） |
| 鉴权层级 | 不适用（定时任务） |
| 失败补偿 | `expire_sync_status` 标记待处理/失败，`expire_retry_count`/`expire_next_retry_time`/`expire_last_error` 记录重试依据；但 `ResourceExpiryTask.retryExpiredResources` 已被注释，当前只执行 `sweep(false)` |
| 计数或可遍历 | 以 `afterId` 游标分批扫描，`delete_status`/`expire_sync_status` 支持续扫 |
| 是否有测试 | 有（`ResourceExpiryServiceTest` +277、`ResourceExpiryLockServiceTest` +75、`ResourceExpirySqlCheck` +138） |

**需求要求**：2.2.1 清单序号 19「对散包做过期处理，到期后自动失效并释放占用；过期前按现有通知能力提醒」。

**缺口判断**：
- 到期自动失效并释放占用：已满足。算法包经 `ResourceExpiryLocalTxService.release` 本地释放后在事务外停用算法；推送包（`resource_type=3`）调用既有 `cancelDevicePushAndRelease`、`unbindMeituanDevice`、`ElemeService.syncShopVideoDevices` 自动撤回。
- 过期前提醒：未实施。`ResourceExpiryService` 与 `ResourceExpiryTask` 无短信、站内通知或临期扫描逻辑；代码中的 `reminder` 字段是既有推送提醒（`EquipmentCameraEntity.reminder`），与散包到期无关。
- 重试补偿：降级实现。补偿字段已落库、失败项会写入 `expire_sync_status=2`，但重试调度方法被注释，当前版本不会自动重试。
- 成因：本版按 P05 契约实现「本地回收 + 外部操作在事务外执行」，未纳入提醒能力；重试调度留待后续启用。

### 3.4 管理账号代绑资源包

| 维度 | 正式分支实现 |
|---|---|
| 状态存储 | 未实施（P04 状态「待计划确认」） |
| 是否持久化 | 不适用 |
| 操作人留痕 | 不适用 |
| 并发控制 | 不适用 |
| 鉴权层级 | 不适用 |
| 失败补偿 | 不适用 |
| 计数或可遍历 | 不适用 |
| 是否有测试 | 无（P04 未实施，无对应测试） |

**需求要求**：2.2.1 清单序号 20「管理账号可选择目标用户，代替用户完成资源包绑定；绑定结果与用户自行绑定一致，操作留痕」。

**缺口判断**：未实施。正式分支的 `ResourceController` 只有既有 `bindDevices`/`unbindDevices`，无代绑入口（`git grep adminBindDevices` 无命中）；`docs/iterations/v2.2.1/P04.md` 第 3 行标注「状态：待计划确认；验收：未开始」。成因：P04 停留在设计阶段，规划即要求「优先扩展现有绑定入口，不新建平行绑定链路」，但未编码。

### 3.5 权限与数据范围

| 维度 | 正式分支实现 |
|---|---|
| 状态存储 | 平台超管识别（加密用户名 `admin`）、`checkCameraPlayPermission`、缓存组件 `ActivationDeviceCacheComponent`、`Gb28181InfoCacheComponent`、`PageDeviceVO.shareStatus`/`audioEnabled` |
| 是否持久化 | 不适用（缓存组件为运行时；`shareStatus`/`audioEnabled` 为既有表字段） |
| 操作人留痕 | 不适用 |
| 并发控制 | 删除设备后同步清除激活缓存与国标信息缓存 |
| 鉴权层级 | `checkCameraPlayPermission`：系统 admin 跨用户播放；非 admin 走 `checkCameraPermission`（所有者、分组、企业角色+门店关联）；`HomePageServiceImpl` 统一辖区统计口径 |
| 失败补偿 | 不适用 |
| 计数或可遍历 | 不适用 |
| 是否有测试 | 有（`CameraPlayPermissionTest` +103、`GroupInfoServiceTest` +82、`OpenApiControllerTest` +223、`ApiAuthServiceImplTest` +161） |

**需求要求**：2.2.1 清单序号 5「管理员与企业用户均可用算法配置入口，企业仍不出现新增/解绑/导出等管理入口」、序号 8「单路播放器」、序号 9「企业仅可查看、筛选、播放、轮巡，允许开关算法与音频」、序号 10「地市管理员数据按属地市过滤，越权组织与设备不可见」、序号 11「数据范围为自身企业及分支门店」、序号 12「地市管理员不支持查看摄像头画面」。

**缺口判断**：已满足。服务端以 `checkCameraPlayPermission` 与 `checkCameraPermission` 区分播放与设备可见性：系统 admin 可跨用户查看现有设备但不扩大设备管理权限，非 admin 统一走所有者/分组/企业角色与门店关联校验，未被授予归属的地市账号无法通过播放鉴权；`HomePageServiceImpl` 将地市与区县账号统一到 `/admin/pageDevice` 的辖区口径，区县按归一化 6 位编码精确匹配。地市管理员入口置灰与轮巡隐藏属前端，后端未提供绕过路径。成因：本版按 P01 权限契约补齐服务端边界，并配套 `CameraPlayPermissionTest`、`GroupInfoServiceTest` 等测试。

---

## 第 4 节 数据库变更证据与规则

### 4.1 三份 SQL 逐份摘录

**（1）`video_server/docs/sql/v2.2.1-P02-device-share.sql`（正式分支）**

- 目标表：`equipment_camera`（新增 2 列）+ 新建 `enterprise_device_shares`。
- 变更类型：`ALTER TABLE equipment_camera ADD COLUMN share_status TINYINT NOT NULL DEFAULT 0`、`ADD COLUMN share_token VARCHAR(43) ... NULL`；`CREATE TABLE enterprise_device_shares (id, equipment_id, creator, view_number, delete_status, create_time, update_time, PRIMARY KEY(id), UNIQUE KEY uk_share_equipment(equipment_id))`。
- 是否幂等：否（裸 `ALTER ... ADD COLUMN`、`CREATE TABLE`，无 `IF NOT EXISTS`）。
- 脚本头提示：明确「仅适用于上述起始结构；执行前备份并重新核验，DDL 自动提交，不在应用启动时自动执行」「如目标库已有分享表或同义字段，停止本脚本，先核对列、唯一索引和累计次数；不得 DROP/清零存量数据」。
- 回滚或保留策略：脚本头只要求「不得 DROP/清零存量数据」，未给回滚语句。

**（2）`video_server/docs/sql/v2.2.1-P05-resource-expiry.sql`（正式分支）**

- 目标表：`device_resource`。
- 变更类型：`ADD COLUMN expire_sync_status TINYINT NULL`、`ADD COLUMN expire_retry_count INT NOT NULL DEFAULT 0`、`ADD COLUMN expire_next_retry_time DATETIME NULL`、`ADD COLUMN expire_last_error VARCHAR(255) NULL`。
- 是否幂等：否（裸 `ALTER TABLE ... ADD COLUMN`）。
- 脚本头提示：「仅交付，不自动执行；先核对 SHOW CREATE TABLE device_resource」「执行前确认同名字段不存在，备份并经正常迁移审批；不要直接重跑本 ALTER」「NULL 保留历史已删除关系的原行为」。
- 回滚或保留策略：注释给出候选索引（默认不建，需先 `EXPLAIN`）；「部署顺序：审查并执行 DDL → 部署本包；只回退代码时保留新增列，补偿未清空前不得删列」。

**（3）`docs/sql/2026-11-26_getGB28181_perf_index.sql`（正式分支）**

- 目标表：`equipment_camera`。
- 触发原因（脚本原文）：「`equipment_camera.mac_address` 缺少索引时，`WHERE mac_address = ? AND delete_status = 0` 会全表扫描」，故补 `(mac_address, delete_status)` 联合索引。
- 变更类型：`ADD INDEX idx_mac_address_delete_status (mac_address, delete_status)`。
- 是否幂等：否（裸 `ALTER TABLE ... ADD INDEX`）。
- 脚本头提示：「执行前请先确认索引是否已存在：SHOW INDEX FROM equipment_camera；若已存在以 mac_address 开头的索引，则无需重复执行本脚本」。
- 回滚或保留策略：未给回滚语句；属性能索引，可 `DROP INDEX` 回退。

### 4.2 Entity / Mapper XML 与 SQL 的对应关系

| SQL 变更 | 对应 Java 侧 | 对应 Mapper XML | 结论 |
|---|---|---|---|
| `equipment_camera.share_status` / `share_token`（P02） | `EquipmentCameraEntity.shareStatus` / `shareToken`（`shareToken` 标 `select=false` 且 JSON 忽略） | `EquipmentCameraMapper.xml` 查询列与 `<result property="shareStatus" column="share_status"/>` | 对应（Entity 字段存在，XML 列存在） |
| `enterprise_device_shares`（P02） | `EnterpriseDeviceShareEntity`（字段 id/equipmentId/creator/viewNumber/deleteStatus/createTime/updateTime） | `EnterpriseDeviceShareMapper`（`findActive`/`openShare`/`closeShare`/`incrementViews`） | 对应（表结构、Entity、Mapper 三者字段一致） |
| `device_resource.expire_*`（P05） | `ResourceExpiryBindingEntity extends DeviceResourceEntity`（expireSyncStatus/expireRetryCount/expireNextRetryTime/expireLastError） | `ResourceExpiryMapper.xml`（候选/算法查询） | 对应（补偿字段在派生实体映射）；注意 `ResourceExpiryBindingEntity` 非 `@TableName`，仅作查询结果载体，写库经 `ResourceExpiryLocalTxService`，为「结果载体 + 局部事务」错位设计而非字段错配 |
| `idx_mac_address_delete_status`（第三份 SQL） | 无 Java 字段变更 | 无 XML 变更 | 纯索引，无 Entity/Mapper 错配 |

错配检查：未发现「SQL 加了列但 Entity 未映射」或「Entity 字段无对应列」的硬错配；唯一需注意 `share_token` 在 Entity 上 `select=false`，业务读取走 `EquipmentCameraMapper` 显式列或 `lockShareDevice`，非 Mapper 默认查询（属有意设计，非错配）。

### 4.3 索引与唯一键核对

测试库只读实测（`SHOW INDEX`）：

| 表 | 实测索引 | 与脚本/代码预期 |
|---|---|---|
| `enterprise_device_shares` | `PRIMARY`(id)、`uk_share_equipment`(equipment_id, UNIQUE) | 与 P02 脚本一致 |
| `equipment_camera` | `PRIMARY`(id)、`idx_area_code`(area_code) | 缺 `idx_mac_address_delete_status(mac_address, delete_status)` |

结论：P02 的唯一键已生效；第三份脚本的联合索引未执行（见 §4.6.2、§4.6.3）。

### 4.4 历史数据兼容

- `expire_sync_status` 以 `NULL` 表示「未回收」。P05 SQL 头注释：「NULL 保留历史已删除关系的原行为，避免把它们全量当作新外部补偿任务」。即历史 `device_resource` 行执行 ALTER 后该列为 `NULL`，回收任务据此区分存量与新补偿对象，不误将历史已删除关联纳入外部撤回。
- `expire_retry_count` 默认 `0`、`expire_next_retry_time` 与 `expire_last_error` 默认 `NULL`，历史行无重试记录，语义为「未进入重试」。

### 4.5 部署与回滚顺序

- 通用要求（P05 SQL 注释）：先审查并执行 DDL，再部署代码；只回退代码时保留新增列，补偿未清空前不得删列。
- P02：DDL 自动提交，脚本要求执行前备份与结构核验，禁止 DROP/清零存量；回退代码不回退列（分享状态保留在库）。
- 索引脚本：可独立执行，回退用 `DROP INDEX idx_mac_address_delete_status`，不影响代码。
- **上线前必须核对项（正式分支 `application.yml`）**：`mclz.generate-code-url` / `delete-code-url` 已由生产 `https://mclz2.5gweilaixilie.cn:8085/prod-api/mclz-develop/...` 覆盖为测试 `http://116.162.216.149:8088/mclz-develop/...`；若随本包上线，生产二维码生成与删除会指向测试环境，必须在发布前还原生产地址或确认已切换。
- 同一配置还包含 `logging.level` 分享 SQL 置 `'OFF'` 与 MyBatis `log-impl` 改 `Slf4jImpl`，属日志行为调整，不涉及数据；回退代码即回退该行为。

### 4.6 测试环境实测（只读核验）

#### 4.6.1 核验方法与边界

- 连接目标：测试环境 `116.162.100.247:3308/ai_video`（本节只记录 host:port/db）。
- 只执行三类只读语句：`SHOW`（表与索引）、`information_schema`（列、类型、默认值与注释）、`SELECT COUNT`（行数）。
- 取数时间：2026-12-01 16:28；服务端版本 MySQL 8.4.8。
- 未执行任何写操作与 DDL，即未执行 `ALTER`、`CREATE`、`DROP`、`INSERT`、`UPDATE`、`DELETE`。
- 本节结论只代表测试环境当前状态，不代表生产环境；生产表结构仍需上线前单独核验（见 02 S6）。

#### 4.6.2 实测结果

| 对象 | 预期（脚本/代码） | 实测 | 结论 |
|---|---|---|---|
| `equipment_camera` 列总数 | P02 两列、2.2.0 `audio_enabled` 一列均已纳入 | 共 44 列，`share_status`、`share_token`、`audio_enabled` 均存在 | 一致 |
| `equipment_camera.share_status` | P02：`tinyint NOT NULL default 0`（0 关 1 开） | `tinyint NOT NULL default 0` | 一致 |
| `equipment_camera.share_token` | P02：`varchar(43) NULL` | `varchar(43) NULL` | 一致 |
| `equipment_camera.audio_enabled` | 2.2.0 `equipment_camera_audio_enabled.sql`：`tinyint(1) NOT NULL default 0` | `tinyint(1) NOT NULL default 0` | 一致 |
| `equipment_camera.push_status` | 既有字段，推送终态判定的状态来源 | `tinyint NOT NULL default 0` | 一致 |
| `enterprise_device_shares` | P02：7 列 + `PRIMARY` + `uk_share_equipment(equipment_id, unique)` | 7 列（id / equipment_id / creator / view_number / delete_status / create_time / update_time），索引 `PRIMARY` 与 `uk_share_equipment` 均存在 | 一致 |
| `device_resource.expire_last_error` | P05：`varchar(255) NULL` | `varchar(255) NULL` | 一致 |
| `device_resource.expire_next_retry_time` | P05：`datetime NULL` | `datetime NULL` | 一致 |
| `device_resource.expire_retry_count` | P05：`int NOT NULL default 0` | `int NOT NULL default 0` | 一致 |
| `device_resource.expire_sync_status` | P05：`tinyint NULL`，注释 NULL 未回收 / 0 待处理 / 1 完成 / 2 失败 | `tinyint NULL`，注释与脚本一致 | 一致 |
| `equipment_camera` 索引 `idx_mac_address_delete_status` | `2026-11-26_getGB28181_perf_index.sql`：需存在 `(mac_address, delete_status)` 联合索引 | 不存在；仅 `PRIMARY`(id) 与 `idx_area_code`(area_code) | 未执行 |

#### 4.6.3 与脚本的差异

- P02（`video_server/docs/sql/v2.2.1-P02-device-share.sql`）与 P05（`video_server/docs/sql/v2.2.1-P05-resource-expiry.sql`）的 DDL 已执行：实测列、默认值、唯一键与脚本逐项一致。
- `docs/sql/2026-11-26_getGB28181_perf_index.sql` 已交付但未执行：`SHOW INDEX FROM equipment_camera` 只返回 `PRIMARY` 与 `idx_area_code`。
- 影响：`WHERE mac_address = ? AND delete_status = 0` 的查询仍为全表扫描，脚本所述性能问题在测试环境未消除；索引缺失不影响功能正确性，只影响查询性能。

#### 4.6.4 数据侧佐证

- `equipment_camera` 455 行：`share_status=1` 11 台、`audio_enabled=0` 449 台。
- `enterprise_device_shares` 16 行。
- `device_resource` 466 行：`expire_sync_status` 为 `NULL` 462 行、`=1`（完成）4 行。
- `resource_package` 967 行，有效包 913 行；按 `resource_type` 计数：云存（`=1`）274、算法（`=2`）228、推送（`=3`）140。
- 2.2.0 巡店与工单链路表均存在且有数据：`inspection_record` 267、`inspection_record_item` 1970、`store` 86、`work_order` 142、`work_order_operation_log` 264；其余同类表 `inspection_item` 132、`inspection_photo` 526、`inspection_template` 41、`inspection_category` 53、`inspection_camera_item_relation` 68、`store_device_relation` 274、`user_inspection_role` 821。
- 判定：`share_status=1` 的 11 台与 `expire_sync_status=1` 的 4 行说明设备分享与到期回收在该测试环境已实际运行，不是空跑；`expire_sync_status` 的 462 行 `NULL` 与 §4.4「NULL 保留历史已删除关系原行为」一致。

---

## 第 5 节 偏差台账

| 编号 | 需求原文摘录 | 实际实现 | 差异类型 | 成因 | 证据 |
|---|---|---|---|---|---|
| D01 | 2.2.1 功能清单共 31 条（数据行 R3–R33） | 版本计划按「第 2–14 行（共 13 条）」规划 F03–F23 | 清单版本 / 覆盖范围 | 计划基于旧版清单路径截取前 13 行，清单后续扩至 31 条未同步 | `git show origin/develop-2.2.1:docs/iterations/v2.2.1/plan.md` 本地行 52；2.2.1 清单 R3–R33 |
| D02 | 2.2.1 序号 14「平台开关变更后下发华为侧，回读算法实际启停状态；下发失败返回明确错误并回滚前端状态」 | 无回读接口；`AiConfigureController` 本版无改动 | 未实施 | 依赖华为侧回读接口文档，本版未实现 | `git diff --name-only 76a12141 origin/develop-2.2.1 -- "*/src/main/*"` 无 `AiConfigureController.java`；`git grep -n readbackStatus origin/develop-2.2.1 -- "video_server/src/main/java"` 无命中 |
| D03 | 2.2.1 序号 19「对散包做过期处理，到期后自动失效并释放占用；过期前按现有通知能力提醒」 | 已实现 `resource_type=2/3` 回收、设备锁与 4 个补偿字段；无临期提醒；重试任务被注释 | 部分未实施（提醒） | 本版只做回收与外部撤回补偿，提醒能力未纳入；重试调度留待后续启用 | `video_server/.../service/ResourceExpiryService.java`、`task/ResourceExpiryTask.java`（`retryExpiredResources` 注释）；`ResourceExpiryService` 无短信/通知调用，`reminder` 为既有推送提醒字段（`EquipmentCameraEntity.reminder`） |
| D04 | 2.2.1 序号 18「仅管理员可取消推送市监局；推送成功后禁止取消推送，按钮置为『已推送』只读态」 | `ResourceController.cancelDevicePush` 仅校验 `isAdmin()` 或 `is_city_account=1`，服务层无推送终态锁；账号范围放宽到地市账号 | 降级实现 / 范围差 | 终态判定未下沉到服务层，`cancelDevicePushAndRelease` 仍可被其它链路调用；控制层单点拦截 | `git diff --numstat 76a12141 origin/develop-2.2.1 -- video_server/src/main/java/com/unicom/video_server/controller/ResourceController.java` 为 +3/−0；`ResourceCancelDevicePushPermissionTest` +77 仅覆盖账号类型放行/拒绝 |
| D05 | `2026-11-26_getGB28181_perf_index.sql` 原文「`equipment_camera.mac_address` 缺少索引时，`WHERE mac_address = ? AND delete_status = 0` 会全表扫描」 | 脚本已交付但未执行；测试库 `equipment_camera` 仅 `PRIMARY` 与 `idx_area_code` | 交付与执行不一致 | 索引变更需上线前单独审批执行，测试库未落地 | `docs/sql/2026-11-26_getGB28181_perf_index.sql`；`SHOW INDEX FROM equipment_camera` 实测见 §4.3、§4.6.2 |
| D06 | 2.2.1 序号 20「管理账号可选择目标用户，代替用户完成资源包绑定；绑定结果与用户自行绑定一致，操作留痕」 | 未实施；`ResourceController` 无代绑入口 | 未实施 | P04 规划阶段标记「待计划确认」，未编码 | `docs/iterations/v2.2.1/P04.md` 第 3 行「状态：待计划确认；验收：未开始」；`git grep -n adminBindDevices origin/develop-2.2.1 -- "video_server/src/main/java"` 无命中 |
| D07 | 2.2.1 序号 17「推送市监局 / 上美团 / 上淘宝弹窗中的『经营许可证号』输入框，前端限制不允许输入空格」 | 无后端改动 | 范围判定 | 清单备注「仅前端输入校验，不改动弹窗结构与后端接口」，后端无落点属预期 | 2.2.1 清单 R19 备注；`git diff --name-only 76a12141 origin/develop-2.2.1 -- "*/src/main/*"` 中 `RegulatoryPlatformController` 的改动为推送额度判定，非空格校验 |

---

（完）
