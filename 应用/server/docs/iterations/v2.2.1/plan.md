# v2.2.1 后端版本计划

版本摘要：围绕《AI商企视界 V2.2.1 功能清单》规划视频设备、设备二维码、市监局推送、资源包代绑和散包过期处理的后端增量。前端页面布局、菜单入口、宫格交互和按钮位置不纳入本次后端编码范围；后端仅提供并约束其所需的数据、权限、状态和兼容接口。

计划确认状态：待用户确认本计划后，按任务包单独授权编码。用户已确认：宫格/按钮冲突按前端处理；企业用户允许主动推送市监局，推送成功后不可手动取消；散包指算法包和推送包，按到期日结束后失效，释放该包占用，保留设备及其他有效包，市监推送允许系统到期自动撤回；设备二维码参考明厨旧版生成/预览/撤销流程，按最新修正“是否分享绑定到设备字段”，分享状态及拟定凭证按设备独立保存，不采用企业级分享集合。

用户进一步明确：保留 `enterprise_device_shares` 及 `view_number`，仅移除表中的 `enterprise_id`；通过 `equipment_id` 关联设备。是否分享仍以设备字段为准，分享记录与设备状态同事务维护，观看次数继续使用。

按用户指定模板形成的详细设计：[V2.2.1后端开发设计文档](../../../video_server/docs/V2.2.1后端开发设计文档.md)，包含 D01–D05 流程、接口、建议DDL及测试用例。本文共享契约与该设计保持一致，实施结果仍记录在各任务包内。

## 任务包索引

| 包 | 独立业务闭环 | 清单需求 | 前置依赖 |
|---|---|---|---|
| [P01](P01.md) | 视频设备查询、角色数据范围与操作权限契约 | 3–11（后端部分） | 无 |
| [P02](P02.md) | 企业指定设备二维码生成、分享访问与撤销 | 19 | P01 的设备权限契约 |
| [P03](P03.md) | 市监局推送成功后不可人工取消 | 20；关联 7–10 | P01 |
| [P04](P04.md) | 管理账号选择目标用户并代绑资源包 | 22 | P01；复用 v2.2.0-P06/P08 的辖区契约 |
| [P05](P05.md) | 算法包/推送包到期失效、释放占用与自动撤回 | 23 | P03、P04 的资源绑定契约 |

## 1. 需求理解与范围

### 1.1 用户故事与验收目标

| 用户 | 目标 | 后端验收 |
|---|---|---|
| 平台管理员/地市管理员 | 查询辖区设备、列表/宫格共用设备数据、执行管理操作 | 查询与导出使用同一服务端授权范围；地市按本市含区县，区县按本区；客户端传入的 userId/regionId 不得扩大范围 |
| 企业普通用户 | 查看本企业及分支门店设备，筛选、播放、轮巡、算法和音频操作 | 设备读取与播放按当前账号/分组访问权限；不开放新增、删除、解绑等设备管理入口；保留已存在的资源包模块能力，除非接口本身违反本版推送规则 |
| 企业普通用户/管理账号 | 推送设备到市监局 | 推送前校验设备、企业和推送包；成功后状态为终态，人工取消接口拒绝；到期任务可按 `isExpired=true` 自动撤回并释放额度 |
| 管理账号 | 代目标用户绑定资源包 | 目标用户只用于选择资源包；写操作以服务端读取的资源包归属、设备归属和辖区为准；完整校验后原子写入并留痕 |
| 企业用户/访客 | 分享指定设备二维码 | 设备字段控制是否分享，凭证仅对该设备有效；只授予播放读取，撤销后后续请求拒绝，同企业其他设备不受影响 |
| 系统定时任务 | 处理散包到期 | 算法包和推送包在到期日结束后失效，释放对应 `device_resource` 占用；设备、企业及其他有效资源包保留；市监推送可自动撤回 |

### 1.2 需求覆盖表

| 需求ID | 清单内容 | 任务包 | 处理结论/验收条目 |
|---|---|---|---|
| F03 | 统一视频设备入口与页面框架 | P01 | 页面入口属于前端；后端保留现有 `/admin/pageDevice`、`/video/*`、`/groupInfo/tree` 等兼容接口并统一权限语义 |
| F04 | 管理员/地市行政区划组织树 | P01 | 复用 `/region/regionTree`；核验地市根节点和查询辖区一致 |
| F05 | 企业分组设备树 | P01 | 复用 `/groupInfo/tree`；核验只返回当前用户可访问的分组设备 |
| F06 | 统一筛选字段 | P01 | 后端补齐设备编号、状态、资源包、宽带/接入号、通道、MAC 的兼容查询；`username` 响应字段及旧筛选参数兼容保留 |
| F07 | 角色按钮、算法/音频及推送能力 | P01/P03 | 后端校验能力边界；不因前端隐藏按钮而放弃服务端校验 |
| F08 | 1/4/9 宫格、轮巡 | P01 | 现有 `/video/screenConfig`、`/video/saveScreenConfig`、轮巡接口可复用；本版只验证设备权限与单画面轮巡禁止条件 |
| F09 | 列表视图与操作列 | P01/P03 | 列表数据、状态、操作能力保持兼容；市监推送状态按 P03 终态规则返回 |
| F10 | 单路播放 | P01 | 复用 `EquipmentCameraService.checkCameraPermission` 和现有播放接口；单路播放不改变资源写权限 |
| F11 | 企业只读权限及算法/音频例外 | P01 | 设备管理写操作拒绝；算法和音频继续按设备访问权限执行；资源包模块既有绑定链路不因本条自动删除 |
| F19 | 设备二维码生成、打印分享 | P02 | 生成、设备token访问、撤销、越权拒绝、只读播放与view_number观看次数 |
| F20 | 市监推送成功后不可取消 | P03 | 成功状态人工取消拒绝；重复推送幂等/拒绝；到期自动撤回走独立过期路径 |
| F22 | 管理账号代用户绑定资源包 | P04 | 管理账号选择目标用户后按资源包归属代绑；记录操作人和目标账号；普通用户规则不变 |
| F23 | 散包过期处理 | P05 | 算法/推送包到期次日任务处理，释放额度、标记过期删除方式、保留设备与其他有效包；市监自动撤回 |

需求ID沿用工作簿 A 列序号并加 F 前缀，原表未出现的序号不补造。来源为 `C:/Users/nyhdkf666/Desktop/2.2.0/2.2.1/AI商企视界V2.2.1功能清单.xlsx`，工作表“功能清单”第 2–14 行（共 13 条）；对应包内验收：F03→P01-A01，F04→P01-A01/A03，F05→P01-A03，F06→P01-A02，F07→P01-A04/P03-A01，F08→P01-A05，F09→P01-A01/A02/P03-A02，F10→P01-A04，F11→P01-A04，F19→P02-A01–A05，F20→P03-A01–A05，F22→P04-A01–A05，F23→P05-A01–A05。F03 的纯入口框架、F07–F10 的按钮/播放器交互、F19 的打印和分享 UI 均按用户“只管后端”排除。

### 1.3 排除项

- 不改前端仓库的路由、Vue 页面、按钮、布局、播放器视觉交互和原型文件。
- 不新增设备录入、资源包产品定义、企业归属重构或全量权限框架。
- 不改变美团、淘宝闪购、京东推送的取消规则，除非它们复用到期回收公共代码时必须保持兼容。
- 不执行数据库迁移、生产部署或真实视频中台/市监局请求；实施包中仅设计隔离 Mock 和真实联调步骤。

## 2. 当前代码与可复用能力

| 能力 | 当前事实 | 规划处理 |
|---|---|---|
| 管理设备分页/导出 | `AdminPageController.pageDevice/exportDevice` → `EquipmentCameraServiceImpl.pageDevice/listDeviceForExport` → `EquipmentCameraMapper.xml` | P01 复用并统一授权/筛选口径 |
| 管理组织树 | `RegionController.regionTree`，地市账号按 `regionId` 返回子树 | P01 只补验证或必要的服务端边界，不替换为企业分组树 |
| 企业设备树 | `GroupInfoController.tree` → `GroupInfoServiceImpl.getGroupsWithDevices`，现实现保留 online=0/1 的未删除设备，基于账号分组关系 | P01 保留离线设备及分组载体；补齐本企业分支设备范围时仍以服务端关系为准 |
| 播放/音频/算法 | `EquipmentCameraService.checkCameraPermission`、`EquipmentCameraController` 播放和 `updateAudio`、`AiConfigureController` | P01 逐接口核验设备权限；P03 处理市监推送状态；不新造播放器接口 |
| 轮巡/宫格 | `/video/screenConfig`、`/video/saveScreenConfig`、`/groupInfo/pollingList`、`savePollingList` | P01 保留路径和响应结构，补单画面轮巡非法状态验证 |
| 二维码 | 当前 `EquipmentCameraController.deviceQRCode`、`/video/generateQR` 只生成播放地址二维码，设备Entity未映射分享字段 | P02状态绑定设备字段，凭证按设备独立；保留不含enterprise_id的enterprise_device_shares及观看次数 |
| 市监推送 | `RegulatoryPlatformController.pushDeviceDataBatch/pushDeviceDetail/cancelDeviceDataBatch`，资源绑定在 `device_resource` | P03 保留成功推送状态，人工取消改为明确拒绝；到期撤回复用 `cancelDevicePushAndRelease(..., isExpired=true, ...)` |
| 资源包代绑 | `ResourceController` 与 `ResourcePackageServiceImpl.requireBindingResource/requireBindingDevices/bindDevicesToResource` 已有辖区、归属、额度校验 | P04 以资源包服务端归属为目标账号来源，避免信任客户端 operator/target user |
| 到期任务 | `VideoPlatformAsyncTask.resourceSync` 当前主要处理云存包及其设备；`resource_package`/`device_resource` 已有到期字段和 `deleteMethod=1` | P05 增加算法/推送独立包查询与幂等回收，不把设备整体删除当作散包过期 |

核查日期 2026-11-12，后端 HEAD=`229f06ba`；参考 mclz-server HEAD=`2d8df83a`。代码定位均以当前仓库根目录为基准：业务类在 `video_server/src/main/java/com/unicom/video_server/`，SQL 在 `video_server/src/main/resources/mapper/`，区划控制器在 `role_right_shiro/src/main/java/com/unicom/role_right_shiro/controller/RegionController.java`。仅静态读取相关实现，未连接数据库或调用外部平台。

已核实的实施缺口：

- `EquipmentCameraServiceImpl.pageDevice` 调用 `currentResourceRegion()`，该方法拒绝普通用户，企业不能直接复用管理列表路径；P01 需提供企业分页入口，不能只在前端换调用。
- `checkCameraPermission` 已支持设备 owner、分组设备和当前企业巡店角色下门店设备，但未见平台超管/地市辖区直接放行；不能因管理员能列出设备就声称其播放/算法权限已完成。
- `updateAudio` 按设备编号+通道查询后直接调用中台，`changeConfigStatus` 直接按设备 ID 读取；这两个入口需补服务端操作授权。轮巡读取未限定当前账号，轮巡保存也需整批校验设备。
- 管理分页的 `enterpriseName` 实际取成功市监推送追踪名称；与 v2.2.0 旧计划中的企业表描述不同，本版保留当前字段语义，不擅自变更企业名称来源。
- `ResourcePackageMapper.getTodayEnd` 仅查 resource_type=1 且 end_date 等于昨日；`EquipmentCameraMapper.getTodayEnd` 也是昨日等值。独立算法/推送包、漏跑后的补偿不被完整覆盖。
- `removeDeviceAiConfigAndRelease(...,true)` 的中台关闭与本地配置回收不能直接等同完整失效；`cancelDevicePushAndRelease` 会先释放本地占用再尝试外部撤回，P05 必须保留失败后的补偿依据，不能只靠活跃关联表再次扫描。

明厨参考路径为 `C:/Users/nyhdkf666/IdeaProjects/mclz-server/src/main/java/com/unicom/mclz/modules/develop/controller/VideoController.java`：`generateQRCode` 替换企业指定设备集合并设置企业 token，`previewQRCode`/`previewQRCodeList` 校验 token 与分享状态，`cancelQRCode` 使分享记录失效并清除 token。该代码用于确认分享语义，CBSS 需遵守自己的分层规范，不直接复制其中 Controller 写库或先取流后检查分享记录的顺序。

用户后续明确分享状态绑定设备字段、分享表保留且只去enterprise_id，因此上述企业集合/token是参考项目事实，不作为CBSS本版授权模型；本版以C05及详细设计1.2版为准。

## 3. 角色×数据范围隔离矩阵

| 角色 | 设备列表/组织树 | 播放/音频/算法 | 市监推送 | 资源包绑定 | 二维码分享 |
|---|---|---|---|---|---|
| 平台超管 | 全平台既有范围 | P01补齐真实平台身份授权，不以列表可见代替操作校验 | 可发起；成功后不可人工取消 | 可代目标用户，按目标资源/设备辖区校验 | 需目标设备分享管理权及实际归属校验 |
| 地市管理员 | 本市含区县 | 辖区设备且不越权 | 可发起；成功后不可人工取消 | 可代目标用户，资源和设备均需本市 | 需目标设备分享管理权及辖区/归属校验 |
| 区县管理员 | 本区县 | 辖区设备且不越权 | 可发起；成功后不可人工取消 | 可代目标用户，资源和设备均需本区 | 需目标设备分享管理权及辖区/归属校验 |
| 企业普通用户 | 自身企业及分支门店；已有有效分组关系继续作为读取来源 | 自有/本企业设备可算法和音频操作；分享 token 不授予写权 | 允许推送本企业有权设备；不能凭分享 token 推送 | 保留现有资源包模块自助链路，服务端仍校验归属/额度 | 可生成自己企业设备分享；收到分享的访客只获得观看权 |
| 未登录/无关联用户 | 无后台设备数据 | 无后台播放权限 | 无 | 无 | 仅设备已开启分享且持该设备有效token时可观看 |

平台超管的 admin 账号、`isCityAccount` 与巡店角色名 `admin` 不是同一权限。行政权限从数据库真实账号和辖区读取；企业权限复用有效 `SessionRoleUtils` 上下文与 `store`、`store_device_relation`，不随机选择多企业角色，也不采信请求 enterpriseId 替代授权。现有分组成员关系不等同二维码匿名访客权限。

### 3.1 具体操作走查（以下均为示例数据，非真实测试账号）

| 主体和数据 | 正向操作及字段变化 | 越权/非法操作与读取写入边界 |
|---|---|---|
| 地市 M1=4301；设备 D1=430101、D2=430201 | 查询/导出/播放 D1；只读请求不改资源额度 | 查询加 D2 的 userId 不能扩大范围；用 D2 的设备编号+通道调用音频/算法，在中台调用前拒绝 |
| 企业 U1/E1；门店 S1/S2 属 E1；U2/E2、S3 属 E2 | U1 读取自有设备及 E1 下有效关联门店设备；对有写权限的 D1 改音频/算法，仅更改该设备对应字段 | 无效身份/已删除门店关系不授权；替换 enterpriseId=E2、equipmentId=D3 拒绝；收到分享 token 不获得 E2 后台管理权 |
| U1/E1分享D1；访客V持token T | 持久化D1状态/token及equipment_id关联分享行；成功预览view_number原子加1；撤销D1清空token并软删除分享行，保留次数、不影响D2 | T+D2、已撤销T、伪造token取流前拒绝且不计数；访客写算法/推送/资源包无权限 |
| M1 代 U1 绑定包 R1，total=3、used=1，设备 D1 未绑定 | 资源和设备均属 U1 且在4301；绑定后 used=2，云存写 resource_id，AI/推送写 device_resource；日志 operator=M1、owner=U1 | 混入 U2 的 D2 整批拒绝，关系和 used=1 不变；伪造 operatorUserId 无效 |
| U1 推送 D1 使用有效推送包 R2 | 成功后设备 push_status=1、有效推送关系占额一次；手动取消拒绝且 used 不变 | 推送任务处理中不重复提交；不能通过 `/resource/unbindDevices` 或旧删除入口绕过成功终态 |
| 算法包 R3、推送包 R2 于 11月12日到期；D1 另有有效云存 R4 | 11月13日起拒绝新绑定/启用；00:02任务回收 R2/R3 的关联，delete_method=1、used 仅释放一次；R4 与 D1 保留 | 11月12日当天仍有效；漏跑数日后能补收；不调用整台设备解绑来清空 R4 或其他有效算法；外部撤回失败留补偿依据 |

## 4. 状态契约

### 4.1 市监推送

| 操作 | 允许角色 | 前状态 | 后状态 | 说明 |
|---|---|---|---|---|
| 发起推送 | 企业用户、平台/地市/区县管理员 | 未推送/失败 | 处理中→成功或失败 | 设备、企业、推送包归属和额度先校验；重复处理中拒绝 |
| 人工取消 | 任意后台角色 | 成功 | 禁止转换 | 返回业务错误，保持映射和额度不变 |
| 到期自动撤回 | 系统任务 | 成功/绑定中 | 过期删除、未推送状态 | 仅由到期任务触发，允许调用外部删除；失败需日志和重试/待处理状态 |

### 4.2 设备二维码分享

| 操作 | 前置条件 | 结果 |
|---|---|---|
| 生成 | 操作人有目标设备分享管理权 | 设备开启并保存随机token，创建/恢复设备分享行；重复生成不重复建行、不重置次数 |
| 访问单设备 | 设备及归属有效、分享开启、该设备token匹配、分享行有效 | 返回最小播放数据及viewNumber，成功预览原子计数；D1凭证不能访问D2 |
| 撤销/重开 | 操作人有目标设备分享管理权 | 撤销关闭设备分享、清空token并软删除分享行；重开恢复该行且换新token，其他设备不变，累计次数保留（建议口径） |
| 资源包/设备管理写操作 | 任意分享访客 | 始终禁止 |

### 4.3 散包与执行状态

“资源已失效”按时间判断，不与 `delete_status` 混为一谈。例：end_date 落在 2026-11-12 任意时刻，2026-11-12 当天有效，2026-11-13 00:00 起不能新绑定、启用算法或推送。任务默认复用每日 00:02 调度；已失效但尚未回收是可观察的过渡状态，不能等待任务才在写接口判失效。

| 操作 | 允许主体 | 前状态 | 后状态/禁止转换 |
|---|---|---|---|
| 绑定/开启算法/首次推送 | 有权限后台用户 | 未开始/有效/已到期 | 仅已开始且当天有效允许；未开始或已到期拒绝 |
| 到期本地回收 | 系统任务 | 到期且存在活跃关联 | 该关联逻辑删除、delete_method=1、释放一次占用 |
| 外部停用/撤回 | 系统任务 | 到期待停用 | 成功完成；失败保留可重试依据；不能宣称外部已撤回 |
| 任务重入/并发绑定 | 系统/有权限用户 | 已回收或日期失效 | 重入不再次减额度；并发写在锁内复核日期后拒绝 |

设备推送状态枚举为 0未推送/1已推送/2推送失败/3删除失败；异步任务状态另为 0待处理/1处理中/2成功/3失败，两者不可混用。成功终态只针对人工撤销，系统回收的实际状态需与外部结果区分。

## 5. 共享契约与依赖

以下“拟新增”和 [建议] 均是规划方案，不表示接口/表已经存在。内部响应继续用 `ResponseResult<T>`，ID 返回字符串，分页按 IPage，未认证沿401、业务失败沿现有错误结构；不新增业务错误码体系。

### C01 设备查询

保留 `POST /admin/pageDevice`、`POST /admin/exportDevice` 的 `PageDeviceDTO/VO` 请求响应。企业分页 [建议] 拟新增 `POST /video/pageDevice`，复用查询数据映射，独立应用企业范围，不能取消现有管理入口中的角色校验。请求字段为 `deviceId`、`online`、`resource`（兼容）、`resourceTypeIds`（非空优先）、`serialNumber`、`channelId`、`macAddress`、`pageNum/pageSize`；企业端不得用 `userId/regionId/enterpriseId` 改写授权。分页默认1/10、上限100，排序稳定、设备去重。

响应列映射：设备主键`id`、设备编号`deviceId`、企业名称`enterpriseName`、设备名`name`、组织`deviceDept`、账号`username`、状态`online`、资源`resource`、宽带/接入号`serialNumber`、通道`channelId`、MAC`macAddress`、推送状态`mclzPushStatus/meituanPushStatus/taobaoPushStatus`、创建时间`createTime`，序号由分页计算。去掉账号筛选是前端要求，不删响应账号列或旧查询参数。状态兼容现有0/1/2及派生状态4，不擅自缩减枚举。新增企业查询与既有树统一授权来源，但不改变企业名称当前取值来源。

### C02 设备访问与配置

`GET /video/play/start?id=`、`GET /video/getDeviceInfo?videoId=`、`GET /video/updateAudio?deviceId=…&channelId=…&isOpen=`、`/aiConfigure/set`、`/aiConfigure/changeConfigStatus` 复用现有字段。编号+通道必须解析为真实设备再整批校验，不能仅验证其存在；只读访问与管理写权限分别校验，不把共享可观看等同于设备管理。

屏幕配置读写保持 `{videoGridCount,pollingEnabled}`（响应还含pollingTime）；本版新界面使用1/4/9，单画面+轮巡开启是非法组合。旧16宫格配置的读取/保存兼容保留，不因本版UI不展示16而强制修改历史配置。轮巡请求 `SavePollingDTO={pollingTime,list:[设备ID字符串]}`；读取限定当前账号，保存先校验全部设备归属/访问权，再在本地事务更新当前账号时间和关联，不能清空其他账号。

### C03 市监推送与回收调用来源

复用 `POST /regulatoryPlatform/pushDeviceDataBatch`：`{unisCID,licNo,etpsPerson,etpsName,resourceId,data:[{id,deviceName,monitorId,monitorName}]}`。控制器实际要求 resourceId，不能沿用DTO注释“可选”。请求提交成功不等于外部推送成功，后续以既有任务/设备状态回显。

成功后所有人工入口统一拒绝：`POST /resource/cancelDevicePush`、`POST /regulatoryPlatform/cancelDeviceDataBatch`，并核验 `deleteDeviceDataBatch`、资源解绑及整机解绑等相关调用链不能绕过。拒绝前不能释放额度、改状态或发外部请求。保护仅针对市监(push_type=1)，不扩大到其他平台人工操作。

`cancelDevicePushAndRelease(...,isExpired=true,...)` 是现有内部复用点，HTTP客户端不得用 isExpired/admin 标记获得回收权限。P03明确服务端调用来源，P05只从到期任务授权路径调用。订单撤单/停机的既有内部调用单独回归，不能靠将用户请求伪装过期来兼容，也不能无差别阻断原订单回收。

### C04 资源绑定与日期

`GET /resource/listBindableDevices?resourceId=`、`POST /resource/bindDevices` 请求 `{resourceId,equipmentIds}` 保留。operatorUserId由Controller覆盖为会话用户，目标用户从资源包owner读取。管理资源分页 `/admin/pageAlgorithm` 已可按账号检索，[建议] 目标选择复用当前已授权资源查询；不为选择目标用户新造绑定接口或扩大无关资源详情权限。

云存包仍写 `equipment_camera.resource_id`；算法/推送包写 `device_resource`（推送resource_type_id可空，按push_type区分）。各类型关系和额度必须一起更新。P04采用C06的时间有效条件阻止失效包新绑定，P01算法/P03推送也使用同一日期语义。

### C05 设备字段控制二维码分享

参考明厨旧版生成/预览/撤销流程，按用户指示将“是否分享”绑定equipment_camera，保留enterprise_device_shares和view_number，仅删除设计中的enterprise_id。[建议]设备表新增share_status（默认0）及share_token（默认NULL），分享表保留id、equipment_id、creator、view_number、delete_status和时间字段，equipment_id唯一。不改enterprise表；实际schema实施前核验，DDL未执行。

[建议]接口契约（均为拟新增）：

| 方法/路径 | 请求 | 响应与权限 |
|---|---|---|
| POST `/video/generateQRCode` | `{equipmentId}` | `ResponseResult<{equipmentId,shareUrl,qrCodeBase64}>`；登录、有该设备分享管理权 |
| GET `/video/previewQRCode` | `equipmentId,token` | 最小设备信息、播放地址及viewNumber；设备/分享行有效且token匹配，取流前校验，成功计数 |
| GET `/video/cancelQRCode/{equipmentId}` | 设备主键 | 登录且有该设备分享管理权；仅关闭该设备分享并清空token，重复撤销幂等 |

CBSS取消路径参数是设备ID，区别于参考项目企业ID；不新增企业分享列表。开启/撤销在设备锁下同事务更新设备字段与分享行；重复生成复用token/记录，重开换新token。[建议]分享记录按设备复用，累计次数不因生成/撤销/重开清零。成功预览用条件原子增量更新view_number，失败不增，按成功请求计数而非去重人数。列表/详情VO返回shareStatus，预览VO返回viewNumber，不直接返回含凭证的Entity。token不作为后台身份、不写日志；Shiro只精确放行preview路径。

设备可读权不自动授予分享管理权。已有 `/video/deviceQRCode` 保留Base64结构，仅读取当前有效分享，未开启/已撤销返回业务错误，不暗中重新开启。撤销阻止后续请求，不承诺切断已建立连接。旧 `publicPlay?code=channelId` 链路与H5仍待兼容核验，不能凭通道号绕过新校验。

### C06 散包回收

本版散包范围按用户答复为 resource_type=2/3，不额外发明来源过滤。统一Asia/Shanghai业务日期，失效条件为 `end_date < 当天00:00`；不得对end_date列套DATE函数。新绑定还须start_date已开始；null日期不推断为已到期，记录数据异常。任务扫描所有已到期且有待处理关联/补偿的包，不能只查昨日等值而漏跑数天后永久遗漏。

本地回收以有效关联的条件更新/锁作为幂等依据，成功变更才减额度，不是简单将 used_count 清零。保留 `delete_method=1` 历史关联用于排查和恢复；不得调用整台 `unbindEquipment` 顺带清掉未到期云存和其他包。推送按push_type分发到已有市监、美团、淘宝链路；库中若有当前未实现的平台类型，标为待处理且不假装已外部撤回。失败后必须有持久化重试依据（优先复用既有任务追踪/过期关联），外部调用和短本地事务分离，不能仅用日志代替可恢复性。

[建议]在原 `device_resource` 关联上拟新增 `expire_sync_status`（NULL未进入回收、0待处理、1完成、2失败）、`expire_retry_count`、`expire_next_retry_time`、`expire_last_error`。本地回收事务同时写入待处理状态，外部操作在事务外执行并记录结果；任务继续扫描已逻辑删除的到期关联，避免外部失败后丢失重试依据。字段与DDL见详细设计§5，均非既有字段。算法只停用到期包实际对应能力，不能复用当前过期解绑中的 `disableAllByEquipmentId`；其他有效包支持同算法/平台时保留能力，并验证新配置并发下不会误停或误撤。

依赖顺序：P01 → P03 → P05；P01 → P02；P01 + v2.2.0-P06/P08 契约 → P04；P03/P04 的绑定状态契约 → P05。各包均独立验收，未授权不自动编码下一包。

2026-11-16 用户授权“调整边界，先开发 P05”；随后明确“不是，就是加一个过期的定时任务，你改之前的这么多东西干嘛”。按最新指令，P05仅新增过期任务和专用回收代码，撤回全部旧绑定、解绑、恢复、配置、推送入口及共享Entity/Mapper修改。原计划中的旧写接口日期门禁、旧流程与任务的完整并发协调不由本次实现，不能宣称对应原标准已满足；后续范围另行确定，不扩大本包改动。P03/P04审查状态不变。

## 6. 风险与待确认项

1. [技术待核实] 当前EquipmentCameraEntity未映射shareStatus/shareToken；P02核对真实设备/分享表后补映射与增量脚本。分享表只去设计中的enterprise_id，保留view_number，不能清空存量观看次数。
2. [技术待核实] `resource_package.end_date` 可能含时分秒；“当天结束生效”按 Asia/Shanghai 次日00:00拒绝新用、00:02任务回收，扫描所有 `end_date < 当天起点` 并支持漏跑补收，最终SQL以实际字段类型和时区配置为准。
3. [业务已确认] 企业允许市监推送，成功后不可人工取消；允许系统到期撤回。既有订单撤单/停机等可信内部回收保留原契约并单独回归，不作为人工绕过入口。
4. [业务已确认] 散包只包含算法包和推送包；释放该包对应占用，保留设备、企业及其他有效包。
5. [前端已排除] 清单中宫格按钮与模块备注冲突只交由前端处理，不影响后端接口和权限契约。

## 7. 计划确认范围

本次计划确认包括：需求覆盖、现有能力定位、角色与数据隔离矩阵、状态流转、共享 API/字段契约、任务包边界、依赖和验证方法。计划确认不等于任何包的编码授权；对应包实施可包含正式迁移脚本的编写和审查，实际执行迁移另按用户授权进行。


## 2026-11-17 P03单接口实施范围修订

用户最终授权：只在 `POST /resource/cancelDevicePush` 增加权限，admin或会话is_city_account=1（OR）放行，其他账号拒绝。此决定覆盖本次实施中此前“全部人工取消均拒绝”的旧规则；不修改其他入口、内部回收、首次推送/更新流程。P01及P03其余原验收项不自动纳入，具体用例与证据见P03.md。
