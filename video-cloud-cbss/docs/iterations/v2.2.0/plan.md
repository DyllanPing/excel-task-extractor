# v2.2.0 后端版本计划

2026-10-16 调整：现场按门店完整模板、无需摄像头；远程沿用原提交接口，以新增 sessionId 关联多摄像头记录，次数去重。新约定与本页旧单摄像头约定冲突时，以 [P03-session.md](P03-session.md) 为准；不新增会话表或开始/预览接口。

版本摘要：完善模板分值与单摄像头巡店闭环，支持工单改派、平台辖区资源管理、设备信息增强、公告、登录审计和告警短信模拟。

计划确认状态：2026-10-12 用户明确按已确认 v2.2.0 授权 P01/P02/P03 编码，并在解释后回复“接受 D01–D03”。其余包未获得本轮编码授权。既有需求确认沿用 `../../requirements_v2.2.0.md` 第 6 节；历史企业批量补建暂缓，公告两种确认按钮按用户+版本停止自动弹出。

2026-10-15 补充授权：用户明确要求“P04 月评分 + P07 设备查询增强 + P12 短信模拟 一起执行”，本次仅实施三个指定包，分别记录测试、审查及剩余验收。P07 企业名称细化确认：固定按 `enterprise.id = equipment_camera.user_id` 读取，忽略企业管理员换绑，不使用 `admin_user_id` 或任意巡店角色选择企业。

2026-10-15 补充授权：用户明确要求实施 P05 工单改派与 P09 密码保持及名称长度；D04 同 MAC 历史密码无法确定时拒绝自动恢复已确认。本次仅实施两个指定包，分别记录测试、审查及剩余验收。

实施状态：P01/P02/P03及其他包已有记录按各包文件为准；P04/P07/P12及本轮P05/P09已实现待审查。P04/P07真实验收仍有未覆盖项，P12隔离模拟通过；P05/P09真实验收待专用环境。数据库迁移未执行，用户审查状态与测试结果分别记录。

任务包粒度：按用户要求保留当前12包及其范围，不进一步拆分P03/P09。各包实施时补充必要走查和本包差异材料，供逐包审查。

## 任务包索引

| 包 | 独立业务闭环 | 需求 | 前置依赖 |
|---|---|---|---|
| [P01](P01.md) | 默认模板与分值自动分配 | R17/R18 | 无 |
| [P02](P02.md) | 门店摄像头查询与共享点检项关联 | R06/R28/R29 | P01 |
| [P03](P03.md) | 单摄像头巡店提交、计分及照片来源 | R04/R05/R07/U02 | P01/P02 |
| [P04](P04.md) | 门店月评分与摄像头历史查询 | R13 | P03 |
| [P05](P05.md) | 工单改派与责任人操作隔离 | R10 | 无 |
| [P06](P06.md) | 辖区资源包查询权限 | R22 | 无 |
| [P07](P07.md) | 设备企业名称与产品类型精准多选 | R23/R24 | P06 |
| [P08](P08.md) | 管理账号资源包绑定与解绑 | R31 | P06 |
| [P09](P09.md) | 首次激活密码保持与设备名称50字符 | R20/R25 | 无 |
| [P10](P10.md) | 公告维护、公开预告与用户版本确认 | R14/R15/R16 | 无 |
| [P11](P11.md) | 所有客户端成功登录与主动登出审计 | R21 | 无 |
| [P12](P12.md) | 有效告警短信模拟 | R19 | 无 |

R26 仅处理各包触及接口的业务错误文案，响应结构不变。所有包均包含必要的数据库、接口、业务和验证修改，不采用旧清单的数据库先行、接口先行分层拆包。

## 1. 需求与范围

来源：现有 `../../requirements_v2.2.0.md` 的 R01-R31、U01-U12；旧清单 `../../tasks_v2.2.0.md` 仅作需求追溯。原始资料位于 `C:/Users/nyhdkf666/Desktop/2.2.0/`。本轮读取默认模板文件，未重新访问在线工作表或执行原型。

用户故事与验收：

| 用户 | 目标 | 版本验收 |
|---|---|---|
| 巡店管理员 | 企业启用即有模板，增删分类/项自动计分 | 新企业4类20项，总分100，两级末项补差，历史记录不重算 |
| 有摄像头访问权的登录用户 | 列表/详情共享维护具体点检项 | 同摄像头跨账号一致，空关联返回零项，不能关联其他企业项 |
| 巡检员 | 单摄像头检查、服务端计分、查询月评分 | 两种提交同一规则；5分项扣2得3；320/400、4次、目标8次得71 |
| 门店员工及工单管理者 | 改派后由新责任人继续整改 | assigned/processing 状态不变，有前后责任人日志，旧员工不能继续操作 |
| 地市/区县管理员 | 查看并操作辖区资源 | 列表、统计、详情、选项及绑定/解绑均拒绝跨辖区参数 |
| 设备用户 | 删除重加密码保持、名称可达50字符 | 同一设备恢复不覆盖原密码；50接受、51拒绝 |
| 平台运营及登录用户 | 发布公告、按版本确认、记录登录登出 | 匿名只读公开预告；确认隔离用户；专用审计表无凭证 |
| 告警接收人 | 验证告警短信参数 | 仅模拟有效告警，未配模板不发送，失败不影响落库 |

排除：所有生产前端、桌面原型修改、R30 账户长度/登录规则、跨端不适用记忆、横幅已读系统、播放器静音实现、真实短信、Kafka启用、历史企业批量补模板、模板复制、无关重构/依赖升级。R01/R02/R03/R08/R09/R11/R12/R27 只保留需求来源，不拆实施包。

## 2. 当前代码基线与复用

核对日期：2026-10-12。代码路径以下以仓库根目录为基准，业务 Java 包为 `video_server/src/main/java/com/unicom/video_server/`。

| 能力 | 当前事实与定位 | 计划 |
|---|---|---|
| 企业创建 | `service/impl/CbssOrderInfoServiceImpl.java:userSaveOrUpdate` 新用户及重新激活补企业分支 | 接入模板初始化，不假设存在注册接口 |
| 模板 | `service/impl/InspectionTemplateServiceImpl.java` 项默认4分、可传分值、排序仅 sortOrder；无默认标识/分类总分 | 复用 CRUD，补重算与稳定排序 |
| 门店设备 | `service/impl/StoreServiceImpl.java`、`StoreController`、`store_device_relation` 已有绑定与设备名 | 复用归属与返回模型；当前 availableDevices 是自有设备挑选，不能直接当全部巡店设备列表 |
| 巡店提交 | `controller/RemoteInspectionController.java`、`OnsiteInspectionController.java` 在 Controller 写多表，score/totalScore/actualScore 来自 DTO；`InspectionRecordSubmitDTO` 无设备字段 | 两入口共用业务提交事务及校验 |
| 记录/照片 | `InspectionRecordEntity`、`InspectionPhotoEntity` 无摄像头字段；`InspectionRecordController`、`InspectionPhotoController` 有角色过滤 | 新增快照并保留历史可见范围 |
| 工单 | `service/impl/WorkOrderServiceImpl.java:assign` 仅 pending_assign；已有 start/submit/approve/reject、操作日志 | 改派复用日志和业务流，补并发及责任人保护 |
| 资源查询 | `ResourcePackageServiceImpl.pageAlgorithm/getAlgorithmData` 未传辖区限制；`ResourceController.getById` 有管理账号归属豁免 | 服务端统一约束相关读入口 |
| 设备后台 | `AdminPageController.pageDevice/exportDevice`、`PageDeviceDTO.resource`、`mapper/EquipmentCameraMapper.xml` 两条 SQL 使用资源展示文本 like | 增量字段，分页/导出同一匹配语义 |
| 绑定/解绑 | `ResourceController` 三入口校验资源所属当前用户；`ResourcePackageServiceImpl` 已支持云存/AI/推送类型与额度 | 复用原流程，增加授权范围，保留设备归属约束 |
| 激活密码 | `EquipmentCameraMapper.xml:getByMacAddress` 仅活跃设备；`EquipmentCameraServiceImpl.saveDevice` 恢复时覆盖 activationPssword | 恢复专用历史查询，保留普通查询语义 |
| 名称 | `EquipmentCameraController` 新增/手动/编辑限制10，改名限制21 | 覆盖全部相关调用及开放保存入口 |
| 登录 | `role_right_shiro/.../LoginController` 密码/短信入口，`LoginServiceImpl.getToken` 共享认证；logout 清除主体 | 专用审计能力留在认证模块，不能反向依赖 video_server |
| 短信 | `component/KafkaClient.createAlarm` 频率过滤后保存；application.yml 的 kafka.enabled=false | 保存成功且有效时模拟，复用已有组件模式 |

旧清单第8节称关联、改派、公告、审计、模拟短信等已实现；当前相关源文件和检索结果未支持这些声明。模板和提交代码亦未体现其所述增量。本计划不沿用“已编译通过”状态，也不推断这些改动曾在哪个分支存在。旧文件原样保留。

## 3. 角色操作与状态走查

| 角色/步骤 | 数据边界 | 正向流程 | 反向验收 |
|---|---|---|---|
| 企业初始化 | 真实 enterpriseId | 创建企业 -> 默认启用模板 -> 后续编辑 | 重复调用/并发不重复模板；失败不留下半套模板 |
| 巡店管理员 | SessionRoleUtils 当前企业 | 编辑模板 -> 摄像头关联 -> 查看记录/月汇总 | 客户端 enterpriseId、其他企业模板/设备不可扩大范围 |
| 巡检员 | 当前企业；记录仅本人 | 门店筛选 -> 摄像头 -> 关联模板 -> remote/onsite 提交 -> 月汇总 | 外企/外店设备、重复项、未关联项、伪造分值拒绝或不采信 |
| 有访问权登录用户 | 企业、门店、摄像头均需授权 | 查询/替换共享关联 -> 列表和详情均读取同一集合 | 不按维护人隔离；无巡店上下文或无设备访问权不能默认放行 |
| 门店员工 | 当前门店、获派工单关联记录 | 看工单 -> 开始 -> 提交 -> 验收/退回 | 不能提交巡店或管理模板；改派后不能继续 start/submit |
| 工单管理员/创建巡检员 | 当前企业与本店有效员工 | assigned/processing -> 改派 -> 原状态继续处理 | pending_assign 沿首次指派；audit/rejected/closed 不新增改派 |
| 平台超管 | 原平台范围，不自动获得巡店身份 | 公告维护、资源查询/绑定/解绑 | 平台权限与巡店权限分别判断 |
| 地市/区县管理员 | 账号真实辖区 | 查询资源 -> 选择设备 -> 绑定/解绑 | 外市/外区资源、设备、筛选 regionIds/userId 等不能绕过 |
| 匿名/登录用户 | 公共预告/本人确认 | 公开预告；登录后按版本确认 | 匿名不读管理字段、不写确认；伪造 userId 无效 |

工单既有主链：pending_assign -> assigned -> processing -> audit -> closed；audit -> rejected -> processing。本次仅在 assigned/processing 增加不改变状态的改派动作，不扩展其他状态。

## 4. 共享契约

以下新增路径、字段和表名是本次规划设计，不代表已存在。计划确认后作为各包边界；实施若需改变跨包契约，先同步计划及受影响包。内部使用 ResponseResult，Long ID 字符串序列化；分页 pageNum/pageSize，IPage，pageSize 上限100。新分页 DTO 按规范补最小 BasePageDTO，禁止迁移无关旧 DTO。

### C01 模板与分值（P01/P02/P03）

- 沿用 `/inspectionTemplate` 既有 CRUD/current 入口。模板新增 `isDefault`，分类新增 `totalScore`，项沿用 `score`；默认标识与 isCurrent 独立。
- 所有模板总分100。分类排序 `sortOrder ASC, id ASC`；分类内项同序。前 N-1 个取 floor(总分/N)，最后一个补差。增删分类重算全模板，增删项重算所属分类；编辑排序时依同序重算。请求分值不再作为可编辑值。
- 空分类不除零，允许0分项；只有非空分类中的项能参与巡店，总分取实际参与项，不能强补100。历史 record/item 快照不更新。
- 默认模板“默认模板”、通用零售、启用，4类20项；分类为环境卫生8项、店铺环境4项、服务接待4项、安全管理4项，各25分。名称/标准来自 `C:/Users/nyhdkf666/Desktop/2.2.0/默认模板(1).md`，分值以本契约算法覆盖源表错误余数位置。
- 新建企业及重新激活补建企业时事务化初始化，重复调用不重复创建。历史企业批量补建不在本版；既有模板的首次分值转换策略列 D01，不能暗中全库重算。

### C02 摄像头共享关联（P02/P03）

- 摄像头统一字段名 `equipmentId`，表示 equipment_camera.id，不能使用外部 deviceId/channelId 代替。服务端从当前身份解析企业，不信任传入企业。
- [建议] `/store/pageInspectionCameras` 查询：pageNum/pageSize、可选 storeId；响应 IPage 摄像头行，含 storeId/storeName/equipmentId/equipmentName/online，按门店及设备稳定排序。先分页摄像头再前端分组，不宣称单页即完整门店；门店选项使用有权门店分页查询。
- [建议] `/inspectionTemplate/getCameraItems` 输入 storeId/equipmentId，返回 itemIds；`/inspectionTemplate/saveCameraItems` 输入 `{storeId,equipmentId,itemIds}`，事务替换集合；itemIds 必须提供，空数组清空，重复 ID 归并。
- 新表拟名 `inspection_camera_item_relation`，必要字段 id/enterprise_id/equipment_id/item_id 及审计字段，有效关系唯一。不按创建人隔离。保存只接受当前企业当前模板有效项，读时排除已删项、非当前模板项及无效门店绑定。
- 两种 `/inspection/{remote,onsite}/template` 增加 equipmentId，与 storeId 一并校验。返回当前模板经关联过滤后的分类/项，空关联 items 为空，不退回全模板；项分数取完整模板分配值，不对摄像头子集再均分。
- 设备改绑企业后旧关系不能生效；同企业跨门店改绑的关系是否保留列 D02。不适用记忆不新建服务端表。

### C03 巡店提交与照片（P03/P04/P05）

- `/inspection/remote/submit` 和 `/inspection/onsite/submit` 沿用 DTO，新增必填 equipmentId；storeId 必填。type 与入口一致，不能由请求把 remote 写成 onsite。只允许当前企业有效巡店管理员/巡检员提交。
- itemId 必须属于当前摄像头在当前模板的有效关联集合；重复、越权、未知状态拒绝。项目状态沿用 qualified/unqualified/deducted/not_applicable；遗漏项按未检查合格计分，已检查数与合格数区分，不把遗漏标为已检查。
- 合格/遗漏得该项满分；不合格0；减分扣 floor(score/2)，实际得 score-floor(score/2)。[建议] 不适用得分和计分满分均不计入；全部不适用得分/满分均0。零关联是否可提交列 D03。
- score/totalScore/actualScore、计数及名称标准快照由服务端计算，不信任 DTO 中对应字段；旧字段可保留接收兼容。必填摄像头是已确认的调用方不兼容变化。
- record 新增 equipment_id/equipment_name 快照，VO 同名 camelCase；照片保存或沿关联记录读取可靠快照，整改图从关联记录传递。历史空来源返回 null，调用方显示“未关联”；无关联记录的独立工单照片不推测设备。
- 一事务写 record -> record_item -> photo，明细插入生成ID后才能写 recordItemId；任一步失败全部回滚。设备改名/删除不改变历史快照。两入口 lastQualified 查询也须按同门店+设备及可见记录范围，不混用另一设备历史。

### C04 月评分（P04）

- [建议] `/inspectionRecord/pageStoreMonthly`：month（yyyy-MM）、可选 storeId、pageNum/pageSize；响应门店行含 recordCount/scoreSum/totalScoreSum/scoreRate/coverageRate/compositeScore，含有权无记录门店。
- [建议] `/inspectionRecord/page` 增量支持 storeId/equipmentId 筛选，列表与详情返回摄像头快照；历史设备为空的记录仍可按门店查询，不归到现有摄像头。
- Asia/Shanghai 自然月，时间条件为月初 <= createTime < 次月初；仅未删除 completed 的 remote/onsite 记录，每条记录一次。角色范围沿既有 admin 当前企业、inspector 本人、store_manager 当前获派工单关联记录；聚合前过滤，工单多条关联不能重复计数。
- scoreRate=满分合计>0时 min(100,得分合计/满分合计*100)，否则0；coverageRate=min(100,记录数/目标*100)；compositeScore=round(scoreRate*0.7+coverageRate*0.3)，不先舍入分项。配置目标 `inspection.monthly-target-count` [建议] 默认8，必须>0；无记录综合分0。

### C05 工单改派（P05）

- [建议] 新增 `/workOrder/reassign` 输入 id/assigneeId，沿原响应格式。首次 `/workOrder/assign` 不承担改派语义。
- 操作者当前企业 admin 或创建该工单的 inspector；目标为同企业同店有效 store_manager 及有效账号。assigned/processing 保持原状态，其他状态拒绝。
- 日志 action=reassign，持久记录 operatorId、原/新 assigneeId、时间；并发事务/条件更新确保验权后责任人和状态没有变化。start/submit 等员工操作使用当前责任人与门店校验，防止旧员工在改派竞争中提交。
- [建议] 同责任人重复改派返回成功但不新增日志，不重复制造历史。

### C06 平台资源范围与设备查询（P06/P07/P08）

- 平台 super admin 与地市/区县身份依据服务端账号及 regionId 识别。LoginServiceImpl.getInfo 会将区县返回身份调整为2，不能仅依旧文档或客户端传值判定。
- 地市限本市含区县，区县限本区县，超管原范围；请求 regionId/regionIds/userId/resourceId/equipmentIds 是附加筛选，不能覆盖账号授权。辖区无法确认时拒绝，不能空条件查全量。
- 资源列表、统计、详情、产品/可绑定选项等本版相关入口使用同一范围语义。资源所属账号地域与设备实际 areaCode 均校验；普通用户原自有范围保留。
- `/admin/pageDevice`、`/admin/exportDevice` 增加 enterpriseName，来自设备所属账号的企业，不选任意巡店角色企业。无企业 [建议] 返回 null，导出空白；多身份不重复设备行。
- 2026-10-15 用户明确选择：企业主键等于设备所属账号ID；即使企业管理员换绑也不改此取值规则。只读取未删除企业，未命中返回null/导出空白。
- PageDeviceDTO 新增 `resourceTypeIds` 产品类型ID集合，非资源包实例ID/展示文本。任一类型命中，空选不限制；有新集合时 [建议] 优先精准过滤，旧 resource 不叠加；只有旧字段则保留原 like 语义。匹配设备有效绑定资源产品，覆盖云存及 device_resource 关联产品，不因 JOIN 生成重复行。
- `/resource/listBindableDevices`、`bindDevices`、`unbindDevices` 复用现有参数与服务。管理账号经资源和全部设备辖区校验后代操作；仍要求设备属于资源包所属账号，保留类型/额度/重复绑定/解绑规则，不通过仅删除 userId 校验实现授权。

### C07 设备兼容（P09）

- 同物理设备历史查询专用于恢复；getByMacAddress/getByMac 普通查询仍排除删除记录。保留实体历史拼写 activationPssword，不向通用 VO/日志新增密码字段。
- 有首次激活密码时扫码及 openApi saveDevice 恢复不得被新输入/随机值覆盖；手动设备等其他接入类型行为不擅改。多个同MAC历史、空密码及首次密码已丢失见 D04，不能凭现在最新记录宣称找到首次密码。
- 所有相关新增/编辑/扫码/手动/改名/开放保存入口最大50，保留必要特殊字符校验。数据库真实列容量须在实施时核实。[建议] 保持现有 Java String.length/Bean Validation 长度口径（UTF-16单元），包括表情边界用例；若按 Unicode 字符计数须先改变契约。

### C08 公告、审计与短信（P10/P11/P12）

- 公告拟新增公告及用户确认表，版本唯一，userId+version 唯一确认；最小字段 version/releaseDate/summary/content/publishStatus/公开预告及轮播控制字段。只超管写，匿名只返回已发布公开字段。
- [建议] 新路径 `/announcement/save`、`publish`、`setCarousel`、`publicPreview`、`current`、`confirm`；公开路径只精确放行 publicPreview。写操作含公告ID/版本及对应内容或开关；确认只传 version，主体从认证上下文获取。current 返回公告及本人 confirmed，公开查询不返确认/管理数据。
- “稍后”不持久确认；“我知道了/本次不再提示”均持久确认该用户该版本。已发布版本内容更改须用新版本，避免旧确认掩盖新内容。[建议] 每次 current 返回当前最新已发布版本；发布范围/上下线和APP预告时间见 D05。
- 专用认证日志表置 role_right_shiro，含 userId/eventType(login/logout)/eventTime/IP/clientType，客户端缺失 unknown；原登录参数兼容，客户端字段仅用于记录，不授予权限。IP取真实连接信息，只在已确认可信代理时采信转发头。
- 密码/短信及实际其他成功认证入口统一覆盖；登录主体来自成功认证上下文。主动登出先捕获主体、完成登出后记事件；失败登录、会话过期不写成功事件。审计写库失败策略见 D06；不启用会原样序列化凭证的 OperationLogAspect。
- 2026-10-28用户追加授权将模拟改为真实告警短信：有效告警落库成功后，复用现有线程池及 MessageUtils 通道和发送记录，向设备所属账号手机号发送模板 `SQSJ-yichangqingkuang`。arg1设备名、arg2告警时间（`yyyy-MM-dd HH:mm:ss`）、arg3算法名；文案“【联通湖南产业互联】(AI商企视界) {设备名称}于{告警发生时间}识别到{算法名称}异常情况，请悉知！”。`alarm.sms.enabled` 默认true，可关闭；失败不影响告警，日志脱敏，不自动重试。Kafka仍默认关闭，不新增短信队列/通道。

## 5. 依赖与交付顺序

主链 P01 -> P02 -> P03 -> P04；P05 可独立实施，与P03/P04联合验证整改照片及改派后的记录可见性。平台链 P06 -> P07/P08。P09/P10/P11/P12 独立。

每包交付本包最小迁移脚本、代码、聚焦测试和实施记录，先审查DDL再由用户安排环境执行；不自动迁移。相关表先于读取新字段的应用部署，P03必填设备参数必须协调调用方上线；历史记录保留空来源。编译命令以仓库父 POM 为入口，业务包 `mvn -pl video_server -am test`，认证包 `mvn -pl role_right_shiro -am test`；聚焦测试的实际执行范围在包结果中记录，不把只编译当测试通过。

跨包验收时覆盖：企业初始化到巡店/月评分；巡检建工单、管理员改派、新员工整改、验收/退回；地市/区县查询到绑定解绑及导出；匿名公告、登录、用户确认、登出审计；有效/无效告警模拟。不得生成或执行真实短信、Kafka或视频中台请求作为单元验证。

## 6. 风险与待确认事项

已确认：历史企业批量补建暂缓；公告两种确认均停止版本自动弹出。以下业务选择不能从代码自行认定；各受影响包在实施前确认，其他包可独立进行。

确认记录规则：D01–D04 已确认（见下表），D05–D06 仍待确认。普通的计划确认或编码授权不自动接受待确认建议。用户明确接受后记录最终结论、确认依据及影响包，不重复询问。可由代码、配置或隔离数据核实的技术事实先自行核实。

| ID | 待确认内容与建议 | 影响包 |
|---|---|---|
| D01 | 已确认：旧模板仅在本版首次编辑时整模板重算，不批量转换；历史记录不重算。依据：2026-10-12 用户回复“接受 D01–D03”。 | P01 |
| D02 | 已确认：同企业跨门店重绑保留摄像头关联，每次校验当前门店；跨企业失效。依据同 D01。 | P02 |
| D03 | 已确认：不适用排除得分与满分，全部不适用允许提交且为0/0；零关联拒绝提交。依据同 D01。 | P03/P04 |
| D04 | 已确认：同MAC多条历史及首次密码为空或无法证明时拒绝自动恢复，提示人工确认，不猜测/覆盖。依据：2026-10-15 用户回复“接受：无法确定首次密码时拒绝自动恢复”。 | P09 |
| D05 | 公告轮播开关是否全局、如何确定当前版本和预告上线时间？[建议] 全局开关、发布日期排序的最新发布版本、独立预告上线时间字段 | P10 |
| D06 | 审计写库失败是否阻断登录/登出？[建议] 不阻断但记录脱敏错误；若要求不可丢失须另定可靠持久化策略 | P11 |

其他设计建议（新增接口命名、新旧筛选字段优先级、空企业名称、同人改派幂等、UTF-16长度、配置名）由本次计划审查统一确认，不视为已有事实。实际数据库列容量/索引、首次密码历史数据质量、默认模板源文件可用性属于实施核验项，不声称已查生产数据库。

本轮已完成需求范围、相关源码、角色权限链和既有DDL的只读核对；未执行构建/测试，不据旧文档宣称已有能力完成。计划经确认后，用户逐包调用 back-task 授权实施；完成本轮规划后停止。

## 7. 单包审查材料

- 实施前记录基线提交及相关文件起始内容/差异，包含未跟踪文件，保留到本包审查完成；不自动暂存或提交。
- 涉及权限、状态或多表写入时，在当前包补充具体正向和越权/非法状态走查，注明示例角色、数据ID、关键字段变化与预期读写结果；不重复全版流程。
- 交付时提供本包文件清单和可复查差异。已授权提交时记录起止提交，否则按起始内容提取增量，必要时保存Pxx.patch，含新增文件并排除原有改动，不夹带凭证或敏感运行数据。
- 在当前包记录验收条目对应的实际测试证据及未覆盖项；生成用例、构建成功、运行验证和用户审查分别记录，不互相替代。
