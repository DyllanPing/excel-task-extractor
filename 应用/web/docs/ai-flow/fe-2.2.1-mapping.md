# 前端对齐文档 · AI商企视界 V2.2.1

## 1. 基本信息

| 项 | 内容 |
| --- | --- |
| 仓库 | `video-business-web`（PC 前端） |
| 分支 | `dev-v2.2.1`，HEAD `8b03aa0`（2026-11-23 16:55:43 +0800） |
| 取数时间 | 2026-12-01 |
| 需求清单 | `产品/2.2.1/AI商企视界V2.2.1功能清单.xlsx`，sheet「功能清单」，表头第 1 行，数据 R3–R33 共 31 条（合并单元格已向下填充） |
| 原型副本 | `src/views/prototype/`（`pc/` 6 页、`app/` 23 页，共 58 个文件，4.1 MB） |
| 后端对照口径 | 以 `origin/develop-2.2.1`（HEAD `3818d9b4`）为准，仅用 `git show` / `git grep` 只读核对；工作区当前检出的是试作分支（AI 试作、非正式、未测试），不能用工作区代码判断后端能力 |
| 用途 | 把 31 条需求落到页面/组件，标注接口字段消费与缺失项，用于联调前对齐与漏改检查 |

说明：工作区存在未提交的 `vue.config.js` 改动（仅调整图片压缩开关），不影响本文结论。

## 2. 需求 ↔ 页面/组件映射表

| 序号 | 功能点 | 平台 | 前端页面/组件路径 | 结论 |
| --- | --- | --- | --- | --- |
| 3 | 统一模块入口与页面框架 | PC | `src/layout/components/layout-header/index.vue`、`src/router/index.js`、`src/views/admin/device/index.vue`、`src/views/user/monitor/index.vue` | 已实现（顶栏一级入口，管理员与企业仍为两套页面组件） |
| 4 | 管理员左侧：行政区划组织树 | PC | `src/views/admin/device/components/device-tree/index.vue` | 已实现（`getRegionTree` + 名称搜索 + 懒加载） |
| 5 | 企业左侧：分组设备树 | PC | `src/views/user/monitor/components/monitor-tree/index.vue`、`src/views/user/monitor/components/monitor-multiplayer/index.vue` | 已实现（分组显示设备数，拖拽落到宫格 `onDrop`） |
| 6 | 筛选栏字段统一 | PC | `src/views/admin/device/components/device-list/index.vue`、`src/views/user/monitor/components/monitor-list/index.vue` | 部分实现（管理员多「用户账号」「产品类型」，两端缺「暂无匹配设备」提示） |
| 7 | 按钮区按角色区分 | PC | `src/views/user/monitor/components/monitor-header/index.vue`、`src/views/admin/device/index.vue` | 部分实现（管理员头部仍显示轮巡与保存配置，算法配置入口未放出） |
| 8 | 宫格视图 | PC | `src/views/user/monitor/index.vue`、`src/views/user/monitor/components/monitor-multiplayer/index.vue` | 部分实现（企业默认宫格、1/4/9、四九无悬停已实现；点击画面进单画面未实现） |
| 9 | 列表视图 | PC | `src/views/user/monitor/components/monitor-list/index.vue`、`src/views/admin/device/components/device-list/index.vue` | 部分实现（14 列一致；操作列 220px，算法配置项被注释） |
| 10 | 单路播放器 | PC | `src/views/user/monitor/components/monitor-fact/index.vue`、`monitor-header/index.vue` | 部分实现（缺算法配置入口，其余顶栏/高亮/禁轮巡提示已实现） |
| 11 | 企业只读权限 | PC | `src/views/user/monitor/components/monitor-list/index.vue`、`monitor-fact/index.vue` | 部分实现（无导出/编辑/删除；音频开关有，算法开关入口未放出） |
| 12 | 地市管理员数据范围 | PC | `src/router/index.js`、`src/views/admin/device/index.vue`、`monitor-header/index.vue` | 部分实现（固定列表、无轮巡；播放未置灰，仍可进入单画面） |
| 13 | 列表行内入口 + 右侧抽屉 | PC | `src/views/user/monitor/components/monitor-fact/AlgorithmConfigDrawer.vue` | 部分实现（抽屉已建；列表「更多」与单路操作区入口均被注释） |
| 14 | 排队超时开关 | PC | `AlgorithmConfigDrawer.vue` | 已实现（仅算法总开关，无参数字段） |
| 15 | 开关交互与保存 | PC | `AlgorithmConfigDrawer.vue` | 部分实现（本地暂存与提示有；无变更项数、无下发接口、无失败回滚） |
| 16 | 算法开关下发与状态回读 | 后端 | 无前端落点 | 不在前端 |
| 17 | 设备二维码生成与打印分享 | Web/移动 | `src/views/user/monitor/components/monitor-device-info/index.vue`、`src/api/user/monitor/index.js` | 已实现（生成/打印/复制链接/取消分享） |
| 18 | 推送市监局且推送后不可取消 | Web | `src/views/admin/device/components/comp-push-market/index.vue`、`monitor-fact/PushMarketDialog.vue` | 部分实现（无「已推送」只读按钮态，仍可再次进入「更改推送」） |
| 19 | 经营许可证号禁止输入空格 | PC | `comp-push-market/index.vue`、`comp-push-meituan/index.vue`、`comp-push-taobao/index.vue` | 已实现（输入与粘贴实时去空格，提交前再兜底） |
| 20 | 管理账号代用户绑定资源包 | Web | `src/views/admin/resource/components/resource-add/index.vue` | 已实现（输入手机号校验用户后下发） |
| 21 | 散包过期处理 | 后端 | 无前端落点 | 不在前端 |
| 22 | 记住密码 | 移动端 | PC 仓库无移动端登录页；`src/views/prototype/app/login.html` 仅有原型演示 | 不在前端 |
| 23 | 新增一级导航「巡店管家」 | PC | `src/router/index.js`、`src/layout/components/layout-header/index.vue`、`src/views/user/store-manager/index.vue` | 已实现 |
| 24 | 二级导航收纳点检配置 | PC | `src/views/user/store-manager/index.vue`、`src/router/index.js` | 已实现 |
| 25 | 二级导航收纳门店管理 | PC | `src/views/user/store-manager/index.vue`、`src/router/index.js` | 已实现 |
| 26 | 二级导航收纳用户列表 | PC | `src/views/user/store-manager/index.vue`、`src/router/index.js` | 已实现 |
| 27 | 原顶部并列入口下线 | PC | `src/router/index.js`、`src/layout/components/layout-header/index.vue` | 已实现（无面包屑组件，面包屑指向未处理） |
| 28 | 首页快捷卡片归组 | PC | `src/views/user/home/index.vue` | 未实现（当前首页仅欢迎页，无快捷卡片） |
| 29 | 播放器叠加控件对比度 | PC | `src/components/vbw-player/index.vue` | 部分实现（仅底部渐变遮罩，无深色半透明底+描边+投影） |
| 30 | 平台推送按钮收敛为下拉 | PC | `monitor-fact/index.vue`、`monitor-list/index.vue`、`device-list/index.vue` | 部分实现（单路已按绑定态换文案；两处列表下拉为固定三项） |
| 31 | 操作区按钮归置 | PC | `monitor-fact/index.vue`、`monitor-list/index.vue`、`device-list/index.vue` | 部分实现（平台推送/音频/设备信息已归置，算法配置缺） |
| 32 | 列表列结构统一 | PC | `monitor-list/index.vue`、`device-list/index.vue` | 部分实现（14 列一致；操作列 220px，非需求的 280px） |
| 33 | 工具栏分组与轮巡设置显隐 | PC | `monitor-header/index.vue` | 已实现（分组分隔线、轮巡设置随开关显隐、单画面禁用并提示） |

统计：已实现 13 条、部分实现 14 条、未实现 1 条、不在前端 3 条。

## 3. 接口字段消费清单

| 接口路径 | 前端调用文件 | 用到的字段 | 字段来源 | 状态 |
| --- | --- | --- | --- | --- |
| `POST /admin/pageDevice` | `src/views/admin/device/components/device-list/index.vue`、`src/views/admin/device/index.vue` | id、deviceId、enterpriseName、name、deviceDept、username、online、resource、serialNumber、channelId、macAddress、meituanPushStatus、mclzPushStatus、taobaoPushStatus、createTime、pushMclz | `PageDeviceVO`（含 audioEnabled、shareStatus，映射见 `EquipmentCameraMapper.xml` 的 `pageDeviceTrans`） | 已对接（shareStatus 前端列表未使用） |
| `GET /video/getDeviceInfo` | `monitor-device-info/index.vue`、`monitor-fact/index.vue`、`monitor-list/index.vue` | id、deviceId、channelId、name、online、cloudRecordSaveDays、algorithmSceneName、sipConfig、shareStatus、audioEnabled、meiTuan、isMeituan、pushMclz、pushStatus、taobaoFlashResourceId | `EquipmentCameraInfoVO` | 已对接 |
| `GET /groupInfo/tree` | `src/views/user/monitor/index.vue`、`monitor-tree/index.vue` | id、name、type、deviceCount、permissionLevel、children、online、parentId、channelId、keepAliveTime | `GroupWithDevicesDTO` / `DeviceDTO` | 已对接（`DeviceDTO` 含 audioEnabled，但无 enterpriseName、username、MAC、推送状态、创建时间等列字段） |
| `GET /groupInfo/deviceList` | `src/views/user/monitor/components/monitor-list/index.vue` | deviceId、enterpriseName、name、username、resource、serialNumber、channelId、macAddress、online、createTime、meituanPushStatus、mclzPushStatus、taobaoPushStatus | `GroupInfoController.java:105` → `GroupInfoServiceImpl.listUserDevices` → `PageDeviceVO` | 已对接（返回 `List<PageDeviceVO>`，14 列字段核对见第 6 节） |
| `GET /video/updateAudio` | `monitor-fact/index.vue`、`monitor-list/index.vue`、`device-list/index.vue` | deviceId[]、channelId[]、isOpen | 前端入参 | 已对接 |
| `POST /video/generateQRCode`、`GET /video/deviceQRCode`、`GET /video/cancelQRCode` | `monitor-device-info/index.vue` | equipmentId、token | `DeviceShareVO` | 已对接 |
| `GET /video/screenConfig`、`POST /video/saveScreenConfig` | `monitor-header/index.vue`、`user/monitor/index.vue`、`admin/device/index.vue` | videoGridCount、pollingEnabled | 前端入参 | 已对接 |
| `GET /groupInfo/pollingList`、`POST /groupInfo/savePollingList` | `monitor-header/index.vue` | cameraId、pollingTime、list | 前端入参 | 已对接 |
| `GET /regulatoryPlatform/validLicNo`、`POST /regulatoryPlatform/pushDeviceDataBatch`、`GET /regulatoryPlatform/pushDeviceDetail` | `comp-push-market/index.vue` | licNo、operName、unisCID、etpsPerson、monitorLink、resourceId、data[] | 前端入参 | 已对接 |
| `POST /api/eleme/syncShopVideoDevices`、`GET /api/eleme/elemePushDetail` | `comp-push-taobao/index.vue` | licenseNo、supplyId、operateType、shopId、resourceId、equipmentCameraId、subType | 前端入参 | 已对接 |
| `POST /admin/addResourcePackage`、`GET /admin/judgeUserExist` | `src/views/admin/resource/components/resource-add/index.vue` | username、resources[] | 前端入参 | 已对接 |
| `POST /video/getOssList`、`GET /video/playback/{deviceId}/{channelId}/`、`GET /video/getRecord/{deviceId}/{channelId}/` | `user/monitor/index.vue`、`admin/device/index.vue`、`monitor-fact/index.vue` | id、name、recordUrl、startTime、endTime、total、stream | 前端入参 | 已对接 |
| shareStatus（设备分享状态） | `src/views/user/monitor/components/monitor-device-info/index.vue`（`applyShareStatus` 380、二维码区 152/427） | shareStatus | `EquipmentCameraInfoVO.shareStatus`、`DeviceShareVO.shareStatus`、`PageDeviceVO.shareStatus` | 已对接（详情接口提供；正式分支列表 `PageDeviceVO` 也含该字段，前端列表未使用） |
| audioEnabled（音频是否开启） | `monitor-fact/index.vue`（434-439）、`monitor-list/index.vue`（581）、`device-list/index.vue`（560/593） | audioEnabled | `EquipmentCameraInfoVO.audioEnabled`；`PageDeviceVO` 含 `audioEnabled`（`EquipmentCameraMapper.xml` 结果映射亦有） | 详情已对接；管理端列表行已读到该字段，若线上恒显示「打开音频」，需核对部署版本是否包含该字段，而不是断言后端缺字段 |

## 4. 状态矩阵（本版关键页面）

| 页面 | 加载 | 空 | 错误 | 无权限 | 特殊状态（离线 / 单画面禁轮巡 / 已推送只读） |
| --- | --- | --- | --- | --- | --- |
| 视频设备列表（企业） | 有实现（`monitor-list/index.vue:6` v-loading） | 有实现（`monitor-list/index.vue:255-259`，文案「暂无设备」） | 未处理（`monitor-list/index.vue:423` 静默 catch） | 未处理（音频不校验；设备信息有拦截） | 离线有实现（`statusText` 437）；已推送仅用美/市/淘图标着色（163-196） |
| 宫格 | 有实现（`vbw-player/index.vue:10` isLoading） | 有实现（`vbw-player` isEmpty；`device-player/index.vue:56` 空态） | 有实现（`vbw-player/index.vue:28-40` 加载失败可重试） | 未处理 | 离线有实现（`monitor-multiplayer/index.vue:20` id 置空 + vbw-tag）；单画面禁轮巡不适用 |
| 单路播放 | 有实现（`vbw-player/index.vue:10`） | 有实现（`vbw-player` 暂无视频） | 有实现（`vbw-player` 重新加载） | 部分（`monitor-header/index.vue:20` 地市隐藏工具栏，但列表播放未拦截） | 离线有实现（`monitor-fact/index.vue:39-43` 离线时间）；单画面禁轮巡有实现（`monitor-header/index.vue:27-43` tooltip） |
| 算法配置抽屉 | 未处理（无接口请求） | 未处理（固定两组六项） | 未处理（`AlgorithmConfigDrawer.vue:211-215` 仅本地提示） | 未处理（`open()` 不校验 isEditPermission） | 仅启停有实现（`AlgorithmConfigDrawer.vue:76-79` 说明文案） |
| 平台推送弹窗 | 有实现（`comp-push-market/index.vue` validateLoading/submitLoading；资源区 loading） | 有实现（`comp-push-resource-section/index.vue:16` 暂无可用资源包） | 有实现（提交失败 `$message.error`，466-477） | 部分（市监局在单路需 `isEditPermission`，`monitor-fact/index.vue:90`） | 已推送只读部分实现（`isUpdate` 使许可证与资源区只读，`comp-push-market/index.vue:83-84`；无「已推送」按钮态） |
| 设备二维码 | 有实现（`monitor-device-info/index.vue:149` qrLoading） | 有实现（152-190，未开启分享 + 开启分享按钮） | 有实现（`showRequestError` 404-407） | 有实现（`onOpen` 358-362 无权限提示） | 分享状态三态有实现（`applyShareStatus` 380-390） |
| 巡店管家下三页（点检配置/门店管理/用户列表） | 未处理（三页均无 v-loading） | 有实现（`Inspection-configuration/index.vue:156`、`shop-management/index.vue:79`、`user-list/index.vue:150`） | 未处理（仅 console.error，如 `shop-management/index.vue:164`） | 未处理 | 不涉及 |

## 5. 回归面

| 共享资产 | 被引用位置 | 改动影响 |
| --- | --- | --- |
| `src/components/vbw-player/index.vue` | `monitor-fact/index.vue:127`、`monitor-multiplayer/index.vue:19`、`views/user/resource/components/ai-dialog/index.vue:98` | 视频设备单路/宫格、企业资源包 AI 弹窗的播放与控件样式 |
| `src/components/vbw-dialog/index.vue` | `monitor-header/index.vue:142` 轮巡设置、`admin/resource/components/resource-add`、`user/shop-management/components/ShopDialog.vue`、`user/monitor/components/monitor-device-info/index.vue:138` | 轮巡设置、资源包下发、门店弹窗、二维码弹窗的尺寸与按钮行为 |
| `src/components/vbw-tag/index.vue` | `monitor-fact/index.vue:33`、`monitor-multiplayer/index.vue:32`、`device-list/index.vue:192` | 设备状态标签样式 |
| `src/components/vbw-pagination/index.vue` | `monitor-list/index.vue:265`、`device-list/index.vue:320`、`monitor-header/index.vue:214` | 列表与轮巡设置分页 |
| `src/layout/index.vue` | 全部业务路由的父容器（`router/index.js` 中 `component: () => import("@/layout")`） | 所有页面主区内边距与背景 |
| `src/layout/components/layout-header/index.vue` | 顶栏菜单、多企业身份切换弹窗 | 全部角色顶部导航与切换身份 |
| `src/assets/style/index.scss` | `main.js:12` 全局引入 | 全站字体、滚动条、播放器 video 尺寸 |
| `src/plugins/components/index.js` | `main.js:8` 全局注册 | vbw-* 全局组件注册范围 |

## 6. 已知风险

- 原型整份内嵌在 `src/views/prototype/`（含 `server.js`、`start.bat`、58 个文件）。当前代码无任何 import 引用，`public/` 中也没有副本，webpack 不会打包进 dist；但文件位于 `src/`，`npm run lint` 会扫描其中的 `.js`，且随仓库发布存在口径被误读的隐患。
- 原型与实现存在明确差异：操作列宽原型 280px（`prototype/pc/video-device.html:439`、`:598`）而实现 220px；原型多处提供「算法配置」入口（`:812`、`:1115`、`:1188`、`:1796`）而实现三处入口全部注释（`monitor-fact/index.vue:60-65`、`monitor-list/index.vue:243`、`device-list/index.vue:302`）；原型有「已推送」只读徽标（`:1179`）而实现仍可进入「更改推送」。
- 原型用单页同时承载管理员与企业双角色（`video-device.html` 两套宫格/列表），实现拆成 `admin/device` 与 `user/monitor` 两套组件，样式与状态需双份维护，回归时容易只改一端。
- 管理端列表音频状态依赖 `PageDeviceVO.audioEnabled`，正式分支 `origin/develop-2.2.1` 的 VO 与 `EquipmentCameraMapper.xml` 结果映射均已提供该字段；若实际显示异常，优先排查部署版本是否包含该字段与前端取值路径（`device-list/index.vue:560/593`），并核对企业端「先查详情」的实现差异（`monitor-list/index.vue:572-583`）。
- 企业列表视图依赖 `GET /groupInfo/deviceList`：正式分支已有该映射（`GroupInfoController.java:105` → `GroupInfoServiceImpl.listUserDevices`），返回 `List<PageDeviceVO>`，SQL 复用 `deviceListColumnsAndJoins`，14 列后端字段齐全（序号与操作列由前端生成）。逐列核对：设备编号 deviceId、企业名称 enterpriseName、设备名称 name、设备组织 deviceDept、用户账号 username、状态 online、资源包信息 resource、宽带账号 serialNumber、通道编号 channelId、MAC macAddress、推送状态 meituanPushStatus/mclzPushStatus/taobaoPushStatus、创建时间 createTime。三处需联调确认：企业名称 `enterpriseName` 仅市监局推送成功时有值（其余为空）；用户账号 `username` 走 `su.username` 原值返回密文；`deviceDept` 结果映射为 `<collection>` 而 VO 声明为 `String`，类型不一致。前端两处取值待修：「设备组织」按 `parentId` 从设备树取名（`monitor-list/index.vue:363-386`）而 `PageDeviceVO` 无 `parentId`；「用户账号」未调用 `aes.de` 解密（`monitor-list/index.vue:442-446`）。
- `src/views/city/device/index.vue` 为旧版独立列表页（无播放器、无算法抽屉），但 `src/router/index.js:304-317`、`:394-409` 的地市/区县路由实际指向 `@/views/admin/device`，该文件未被引用；同时地市管理员的列表「播放」未做置灰拦截，与需求第 12 条不一致。
