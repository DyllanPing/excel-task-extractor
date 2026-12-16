# 移动端 V2.2.1 需求 ↔ 页面/组件对齐映射

## 1. 基本信息与限制

| 项 | 值 |
|---|---|
| 仓库 | `e:\Desktop\项目代码\AI商企视界\video-business-app` |
| 当前分支 | `feature-hexinan-app` |
| HEAD | `e4a219f7d3deed2576771255e9c18e69da8cf183`，2026-11-23 14:30:22 +0800，提交信息 `fix(config): update publicPlayUrl to correct endpoint and add commented alternative URL` |
| 取数时间 | 2026-12-01（Asia/Shanghai） |
| 需求清单 | `e:\Desktop\项目代码\AI商企视界\产品\2.2.1\AI商企视界V2.2.1功能清单.xlsx`，sheet `功能清单`，表头第 1 行，数据行 R3-R33 共 31 条 |
| 合并单元格处理 | 读取时对 `A3:A15`、`B3:B15`、`C3:C12`、`C13:C15`、`A23:A28`、`B23:B28`、`C23:C27`、`A29:A33`、`B29:B33`、`C29:C33`、`B18:B19`、`C18:C19` 向下填充 |
| 移动端页面域 | `src/pages` 下仅 `ai-warning`、`device`、`login`、`mine`、`patrol`、`serve`、`statistics`；路由注册见 `src/pages.json` |

### 1.1 结论统计

31 条需求中：`已实现` 1 条（序号 20），`部分实现` 1 条（序号 15），`未实现` 0 条，`不在移动端` 29 条（序号 1-14、16-19、21-31）。

另有重点核对项「设备关闭音频」不在 31 条移动端条目内（清单中 R10、R31 归属 PC），按移动端设备级音频能力核对，结论为 `未实现`，见 2.1.3。

### 1.2 版本基线限制

- 远端分支中没有按 2.2.1 命名的版本基线分支。`git branch -a` 可见 `origin/develop`、`origin/develop-h5`、`origin/develop-program`、`origin/release`、`origin/release-h5`、`origin/release-program` 及个人 `feature-*` 分支。
- 标签中没有 2.2.1 版本。`git tag --list --sort=-v:refname` 最新为 `v1.4.0`。
- 因此本表是「当前分支 ↔ 2.2.1 需求清单」的单点映射，不代表 2.2.1 的完整改动集，也无法用版本差异反推漏改。
- 当前工作区存在未提交改动：`git status -sb` 显示 `M babel.config.js`、`M src/manifest.json`；这些改动不是本文档产生的。本文结论基于当前工作区文件。
- 当前本地分支落后远端同名分支 2 个提交：`git rev-list --left-right --count origin/feature-hexinan-app...HEAD` 输出 `2	0`。远端领先提交为 `8c6ed3f`、`6e9d947`，改动集中在 `src/pages/device/monitor/**`。
- 当前分支领先 `origin/develop` 43 个提交、落后 0 个：`git rev-list --left-right --count origin/develop...HEAD` 输出 `0	43`。本地分支未合并到 `develop`。

### 1.3 核对命令与依据

| 目的 | 命令或文件 | 关键输出 |
|---|---|---|
| 分支与提交 | `git branch --show-current`、`git log -1 --format="%H %ci %s"` | `feature-hexinan-app`、`e4a219f...` |
| 工作区状态 | `git status -sb` | `## feature-hexinan-app...origin/feature-hexinan-app [behind 2]`；`M babel.config.js`；`M src/manifest.json` |
| 与 develop 关系 | `git rev-list --left-right --count origin/develop...HEAD` | `0	43` |
| 版本标签 | `git tag --list --sort=-v:refname` | 最新 `v1.4.0` |
| 清单读取 | `python` + `openpyxl` 临时脚本（脚本位于 `%TEMP%`，用后删除） | sheet 1 个；最大行 33、最大列 6；数据行 31 条 |
| 后端接口定义交叉核对 | 同工作区 `e:\Desktop\video-cloud-workspace\video-cloud-cbss` 的正式分支 `origin/develop-2.2.1`（HEAD `3818d9b4`），以 `git show`/`git grep` 只读核对，未修改后端仓库 | 仅用于接口路径与字段对照，不代表部署环境事实。下文后端简写文件均相对于 `video_server\src\main\java\com\unicom\video_server\`，按 `controller`、`vo`、`dto` 子目录查找；后端 docs 相对于 `video-cloud-cbss\`。 |

## 2. 需求 ↔ 页面/组件映射表

| 序号 | 功能点 | 前端页面/组件路径 | 结论 |
|---:|---|---|---|
| 1 | 统一模块入口与页面框架 | 无前端落点（清单平台 PC；移动端无视频设备统一框架页面） | 不在移动端 |
| 2 | 管理员左侧：行政区划组织树 | 无前端落点（清单平台 PC；移动端设备页使用分组，不是行政区划树） | 不在移动端 |
| 3 | 企业左侧：分组设备树 | 无前端落点（清单平台 PC；移动端设备页为 `src/pages/device/index.vue` 分组切换，不是该需求页面） | 不在移动端 |
| 4 | 筛选栏字段统一 | 无前端落点（清单平台 PC；移动端无同口径筛选栏） | 不在移动端 |
| 5 | 按钮区按角色区分 | 无前端落点（清单平台 PC；移动端无该按钮区） | 不在移动端 |
| 6 | 宫格视图 | 无前端落点（清单平台 PC；移动端设备页为卡片列表） | 不在移动端 |
| 7 | 列表视图 | 无前端落点（清单平台 PC；移动端无 14 列列表视图） | 不在移动端 |
| 8 | 单路播放器 | 无前端落点（清单平台 PC；移动端监控页为 `src/pages/device/monitor/index.vue`，不包含该 PC 播放器结构） | 不在移动端 |
| 9 | 企业只读权限 | 无前端落点（清单平台 PC；移动端权限控制另见 `src/pages/device/index.vue:309-315`，不属于本需求） | 不在移动端 |
| 10 | 地市管理员数据范围 | 无前端落点（清单平台 PC；移动端无地市管理员列表/宫格切换） | 不在移动端 |
| 11 | 列表行内入口 + 右侧抽屉 | 无前端落点（清单平台 PC；移动端算法配置入口在 `src/pages/device/deploy/index.vue`，不是右侧抽屉） | 不在移动端 |
| 12 | 排队超时开关 | 无前端落点（清单平台 PC；移动端无该抽屉） | 不在移动端 |
| 13 | 开关交互与保存 | 无前端落点（清单平台 PC；移动端无该抽屉） | 不在移动端 |
| 14 | 算法开关下发与状态回读 | 无前端落点（清单平台 后端；移动端无下发调用） | 不在移动端 |
| 15 | 设备二维码生成与打印分享 | `src/pages/device/components/share-qr-modal/index.vue`（弹窗）；`src/pages/device/components/operate-popup/index.vue:31-40`（入口）；`src/pages/device/index.vue:327-330`（打开） | 部分实现（缺打印；入口不在设备详情） |
| 16 | 推送市监局且推送后不可取消 | 无前端落点（清单平台 Web；移动端无推送市监局操作） | 不在移动端 |
| 17 | 经营许可证号禁止输入空格 | 无前端落点（清单平台 PC；移动端无该弹窗） | 不在移动端 |
| 18 | 管理账号代用户绑定资源包 | 无前端落点（清单平台 Web；移动端无代绑定页面） | 不在移动端 |
| 19 | 散包过期处理 | 无前端落点（清单平台 后端；移动端无对应页面） | 不在移动端 |
| 20 | 记住密码 | `src/pages/login/captcha/index.vue:44-66`（勾选项）；`src/pages/login/captcha/index.vue:163-165`、`207-230`（回填与保存）；`src/utils/cryption/index.js:79-88`（AES）；`src/utils/storage/index.js:23-61`（未被该功能使用） | 已实现 |
| 21 | 新增一级导航「巡店管家」 | 无前端落点（清单平台 PC；移动端巡店入口为 `src/pages/patrol/index.vue`，不是顶部一级导航） | 不在移动端 |
| 22 | 二级导航收纳点检配置 | 无前端落点（清单平台 PC；移动端巡店菜单无「点检配置」，见 `src/pages/patrol/index.vue:161-192`） | 不在移动端 |
| 23 | 二级导航收纳门店管理 | 无前端落点（清单平台 PC；移动端巡店菜单无「门店管理」，见 `src/pages/patrol/index.vue:161-192`） | 不在移动端 |
| 24 | 二级导航收纳用户列表 | 无前端落点（清单平台 PC；移动端巡店菜单无「用户列表」，见 `src/pages/patrol/index.vue:161-192`） | 不在移动端 |
| 25 | 原顶部并列入口下线 | 无前端落点（清单平台 PC；移动端无这些顶部入口） | 不在移动端 |
| 26 | 首页快捷卡片归组 | 无前端落点（清单平台 PC；移动端首页为 `src/pages/device/index.vue`，无这些快捷卡片） | 不在移动端 |
| 27 | 播放器叠加控件对比度 | 无前端落点（清单平台 PC；移动端播放器控件在 `src/pages/device/monitor/sub-nvue/video/index.nvue`，不属于该 PC 样式调整） | 不在移动端 |
| 28 | 平台推送按钮收敛为下拉 | 无前端落点（清单平台 PC；移动端推送入口为 `src/pages/device/monitor/components/realtime-monitor/index.vue:103-129`，不是下拉） | 不在移动端 |
| 29 | 操作区按钮归置 | 无前端落点（清单平台 PC；移动端无该操作区结构） | 不在移动端 |
| 30 | 列表列结构统一 | 无前端落点（清单平台 PC；移动端无 14 列表格） | 不在移动端 |
| 31 | 工具栏分组与轮巡设置显隐 | 无前端落点（清单平台 PC；移动端无轮巡工具栏） | 不在移动端 |

### 2.1 重点核对项

#### 2.1.1 设备分享二维码

- 入口：设备卡片展开后的「更多」菜单中「分享二维码」，`src/pages/device/components/operate-popup/index.vue:31-40`；由 `src/pages/device/index.vue:327-330` 调用 `share-qr-modal` 的 `open`。
- 弹窗能力：读取设备信息中的 `shareStatus`，已开启时生成并展示二维码，支持复制链接、取消分享；未开启时展示「开启分享」。实现位于 `src/pages/device/components/share-qr-modal/index.vue:132-171`、`189-192`、`205-239`、`259-285`。
- 缺口：移动端没有打印能力；在 `src` 中搜索「打印」「printQr」「printQR」无相关业务实现（仅播放器日志注释命中）。入口在设备卡片的「更多」菜单，不在设备详情弹窗；设备详情组件 `src/pages/device/components/device-detail-modal/index.vue` 未包含二维码入口。
- 状态回写：弹窗通过 `status-change` 事件把 `shareStatus` 写回列表内存，`src/pages/device/mixins/device-list.js:94-101`；列表卡片不展示该状态。

#### 2.1.2 登录记住密码

- 勾选项位于账号密码登录页 `src/pages/login/captcha/index.vue:44-66`；页面创建时回填 `src/pages/login/captcha/index.vue:163-165`、`207-219`；登录成功后按勾选状态保存或清除 `223-230`。
- 本地存储键为 `login_remember_password`，值为 AES 加密后的 JSON；AES 实现来自 `src/utils/cryption/index.js:79-88`。该功能直接使用 `uni.getStorageSync`/`uni.setStorageSync`，未使用 `src/utils/storage/index.js` 的封装。
- 手机验证码登录页 `src/pages/login/index.vue` 不涉及密码，未增加该勾选项；与需求「不改变现有验证码/账号密码登录方式」一致。

#### 2.1.3 设备关闭音频

- 移动端监控页没有设备级「关闭音频/开启音频」开关。`src/pages/device/monitor/**` 中的音频能力是本机播放静音：`src/pages/device/monitor/components/realtime-monitor/index.vue:207`、`313-315` 触发 `muteControl`，`src/pages/device/monitor/sub-nvue/video/index.nvue:455-460` 调用 `videoContext.controlMute(this.isMute)`。该操作不改变设备侧音频状态。
- `src` 全量搜索 `audioEnabled` 无匹配；仅存在 `audioEnable`（无末尾 d）作为播放器/WebRTC 本地参数，例如 `src/pages/device/monitor/index.vue:568`、`src/pages/device/monitor/video-replay/index.vue:403`。这些不是设备音频字段。
- `src` 中没有调用后端 `GET /video/updateAudio`。正式分支上该接口位于 `EquipmentCameraController.java:527-574`，`audioEnabled` 字段位于 `EquipmentCameraInfoVO.java:44-45`、`EquipmentCameraVO.java:45-46`，`PageDeviceVO` 也含该字段（`EquipmentCameraMapper.xml:262-275` 结果映射）。
- 结论：若 V2.2.1 要求移动端支持设备级关闭音频，移动端为 `未实现`；若严格按清单归属（R10、R31 为 PC），则该能力不在本次移动端需求范围。两种口径下的代码事实相同：移动端未消费 `audioEnabled`，未调用 `updateAudio`。

#### 2.1.4 巡店相关页面是否需要跟随

- R23-R28 为 PC 顶部导航结构改造，移动端 `src/pages/patrol/index.vue:161-192` 的菜单为「远程巡店、现场巡店、待办单、巡店记录、图片中心」，没有「点检配置」「门店管理」「用户列表」入口。
- 移动端没有与 R23-R28 对应的页面或导航结构，不需要跟随该组需求；`src/pages/patrol/**` 现有页面保持独立入口。

## 3. 接口字段消费清单

| 接口路径 | 调用文件 | 用到的字段 | 状态 |
|---|---|---|---|
| `GET /groupInfo/list-app` | `src/pages/device/mixins/device-list.js:20-24` | `data[].id`、`data[].deviceCount`、`data[].groupName`、`data[].permissionLevel` | 已对接 |
| `GET /groupCameraRelation/group` | `src/pages/device/mixins/device-list.js:27-48` | `data[].ecId`、`data[].name`、`data[].online`、`data[].regStatus`、`data[].snapshot`、`data[].resourceId`、`data[].networkType`、`data[].isActivation`、`data[].activationPssword`、`data[].deviceId` | 已对接 |
| `GET /video/getSnap` | `src/pages/device/mixins/device-list.js:49-55` | `data`（base64 图片字符串） | 已对接 |
| `GET /video/syncStatus` | `src/pages/device/mixins/device-list.js:72-89` | `data.online` | 已对接 |
| `GET /video/getDeviceInfo`（分享二维码/设备详情） | `src/pages/device/components/share-qr-modal/index.vue:152-164`；`src/pages/device/components/device-detail-modal/index.vue:205-228` | `data.shareStatus`、`data.name`、`data.deviceId`、`data.online`、`data.cloudRecordSaveDays`、`data.algorithmSceneName`、`data.channelId`、`data.sipConfig`、`data.accessMethod`、`data.id`、`data.pushStatus`、`data.pushMclz` | 已对接 |
| `GET /video/getDeviceInfo`（监控页） | `src/pages/device/monitor/index.vue:337-373` | `data.name`、`data.deviceId`、`data.channelId`、`data.cloudRecordSaveDays`、`data.macAddress`、`data.meiTuan`、`data.isOverTime`、`data.pushMclz`、`data.isMeituan`、`data.pushStatus`、`data.taobaoFlashResourceId`、`data.reminder`；未读取 `data.audioEnabled` | 接口有字段但前端未用 |
| `POST /video/generateQRCode` | `src/pages/device/components/share-qr-modal/index.vue:205-239`；API 定义 `src/api/device/index.js:102-115` | 前端读取 `data.equipmentId`、`data.token`；正式分支仅返回这两个字段 | 已对接 |
| `GET /video/generateQR` | `src/pages/device/components/share-qr-modal/index.vue:220-228`；API 定义 `src/api/device/index.js:133-139` | `data`（二维码 base64 字符串） | 已对接 |
| `GET /video/cancelQRCode/{equipmentId}` | `src/pages/device/components/share-qr-modal/index.vue:270-276`；API 定义 `src/api/device/index.js:121-126` | 仅判断请求成功；响应 `data` 未读取 | 已对接 |

### 3.1 `shareStatus` 消费结论

- 已消费。`src/pages/device/components/share-qr-modal/index.vue:159-161` 读取 `data.shareStatus`，用于判断「已开启分享」并决定是否生成二维码；`src/pages/device/mixins/device-list.js:94-101` 把状态写回列表内存。
- 接口来源为 `GET /video/getDeviceInfo`。正式分支 `EquipmentCameraInfoVO.java:27-28` 含 `shareStatus`；`EquipmentCameraMapper.xml` 的 `getDeviceInfo` 查询列包含 `ec.share_status`（`EquipmentCameraMapper.xml:196-206`），值来自 `equipment_camera.share_status`（迁移脚本 `video_server/docs/sql/v2.2.1-P02-device-share.sql:5`）。
- 列表接口 `GET /groupCameraRelation/group` 的返回对象 `GroupCameraDTO.java:12-32` 不含 `shareStatus`，移动端列表不展示分享状态。

### 3.2 `audioEnabled` 消费结论

- 未消费。`src` 全量搜索 `audioEnabled` 无匹配；`src/pages/device/monitor/index.vue:337-373` 读取设备详情时没有取该字段，`src/pages/device/components/device-detail-modal/index.vue:205-228` 也没有取该字段。
- 接口提供该字段：正式分支 `EquipmentCameraInfoVO.java:44-45`、`EquipmentCameraVO.java:45-46`，`PageDeviceVO` 亦含该字段（`EquipmentCameraMapper.xml:262-275`）；`docs/frontend-audio-switch-integration.md:116-132`（正式分支同文件，blob 一致）说明该字段用于设备列表和详情回显，设置接口为 `GET /video/updateAudio`。
- 移动端没有调用 `GET /video/updateAudio`，也没有设备级音频开关 UI；现有静音仅作用于本机播放，见 2.1.3。

### 3.3 `publicPlay` 地址拼接与后端接口定义

- 当前地址：`src/config.js:17` 的 `publicPlayUrl` 指向测试环境 H5 分享页；`src/config.js:29` 的正式环境地址处于注释状态。
- 拼接方式：`src/pages/device/components/share-qr-modal/index.vue:189-192` 使用 `${config.publicPlayUrl}?equipmentId=<设备主键>&token=<分享凭证>`。
- 依赖条件一：`POST /video/generateQRCode` 必须返回 `equipmentId` 与 `token`。移动端在 `src/pages/device/components/share-qr-modal/index.vue:212-218` 读取这两个字段，缺失时提示「分享信息生成失败」。
- 依赖条件二：H5 分享页 `pages/public-play/index` 必须接受 `equipmentId`、`token` 两个查询参数。当前分支未包含该页面；同一仓库的 H5 分支 `origin/feature-hexinan-0529-h5` 中存在 `src/pages/public-play/index.vue`，其 `readQuery` 只读取 `equipmentId`、`token`，并由 `src/api/public-play/index.js` 匿名调用 `GET /video/previewQRCode?equipmentId=&token=`。
- 按正式分支 `origin/develop-2.2.1` 核对：`POST /video/generateQRCode`（`EquipmentCameraController.java:1712-1718`）与 `GET /video/deviceQRCode`（`EquipmentCameraController.java:1704-1710`）均返回 `DeviceShareVO`，字段只有 `equipmentId`、`token`（`DeviceShareVO.java:9-12`）；正式分支不返回 `qrCodeBase64`、`shareUrl`，也不在后端拼接分享地址，二维码与分享链接由前端生成。移动端读取 `equipmentId`、`token` 后自行拼接 URL 并调用 `/video/generateQR` 生成二维码，与正式分支接口定义一致。
- PC 端同样按 `equipmentId`、`token` 拼接：`video-business-web/src/views/user/monitor/components/monitor-device-info/index.vue:466-486`。移动端、PC 端、仓库 H5 分支分享页三处拼参与读取参数统一为 `equipmentId`/`token`，未发现 `code`/`shareToken`。
- 待确认：公开播放页线上实际读取的参数名（本工作区可核对的三处均为 `equipmentId`/`token`；若线上分享页按 `code`/`shareToken` 读取，会与三处拼参不一致），以及 `previewQRCode` 的匿名调用在生产环境是否生效（正式分支已在 Shiro 白名单放行 `/video/previewQRCode`，`role_right_shiro/src/main/java/com/unicom/role_right_shiro/shiro/ShiroConfig.java:107`）。

## 4. 多端一致性

`src/pages.json` 未出现 `#ifdef`/`#ifndef` 条件编译；平台差异主要来自 `app-plus.subNVues` 与页面内条件编译。监控页与回放页在 `src/pages.json:65-131` 注册了仅 app 使用的 `subNVues`，对应文件为 `src/pages/device/monitor/sub-nvue/**/*.nvue`。

| 功能 | app | h5 | 小程序 | 差异说明 |
|---|---|---|---|---|
| 设备列表 | `src/pages/device/index.vue` | 同一文件 | 同一文件 | `pages.json` 无平台分支，三端同一实现，未区分 |
| 设备详情 | `src/pages/device/components/device-detail-modal/index.vue` | 同一文件 | 同一文件 | 未区分 |
| 分享二维码弹窗 | `src/pages/device/components/share-qr-modal/index.vue` | 同一文件 | 同一文件 | 未区分；复制链接使用 `uni.setClipboardData`（`src/pages/device/components/share-qr-modal/index.vue:246-257`），三端走同一 API |
| 记住密码 | `src/pages/login/captcha/index.vue` | 同一文件 | 同一文件 | 未区分；本地 AES 存储使用 `uni.getStorageSync`/`uni.setStorageSync`（`src/pages/login/captcha/index.vue:209`、`229`） |
| 实时监控与本机静音 | `pages.json` 的 `app-plus.subNVues` + `src/pages/device/monitor/sub-nvue/video/index.nvue` | `src/pages/device/monitor/index.vue`，喊话有 `#ifdef H5` 分支（`408-410`），另有 renderjs 模块（`src/pages/device/monitor/index.vue:542` 起） | 未找到平台分支或独立播放实现 | app 使用原生 subNVue 播放和 `videoContext.controlMute`；H5 无 subNVue，使用页面与 renderjs；小程序端未区分 |
| 登录验证码输入框定位 | 非 H5 分支使用 `uni.createSelectorQuery`（`src/pages/login/code/index.vue:130-139`） | 使用 `document.querySelectorAll`（`src/pages/login/code/index.vue:140-147`） | 走非 H5 分支 | 两套 DOM 查询实现；影响验证码光标定位，不影响记住密码 |
| 巡店入口 | `src/pages/patrol/index.vue` | 同一文件 | 同一文件 | 未区分 |

## 5. 状态矩阵

| 页面 | 加载 | 空 | 错误 | 无权限 | 特殊状态（离线 / 已开启分享 / 已取消分享） |
|---|---|---|---|---|---|
| 设备列表 `src/pages/device/index.vue` | `u-loading-page` 绑定 `videoListIsLoading`（`145-149`）；快照异步加载（`src/pages/device/mixins/device-list.js:38-41`） | 显示「暂无设备」（`47-56`） | 请求失败由 `src/utils/request/index.js:31-57` 统一 toast；无页面级错误态 | 仅「更多」菜单校验 `currentGroupInfo.permissionLevel` 并提示权限不足（`309-315`）；设备详情、绑定资源包、同步状态入口未做同样拦截 | 离线按 `onlineStatus` 字典展示（`212-213`、`src/pages/device/components/device-card/index.vue:180-183`）；未注册/注册中拦截进入播放（`334-343`）；已开启/已取消分享状态只写入内存，不展示（`src/pages/device/mixins/device-list.js:94-101`） |
| 设备详情 `src/pages/device/components/device-detail-modal/index.vue` | 无 loading 占位，弹窗先展示传入项，再异步请求（`201-204`） | 请求无数据时保留空对象并回退列表项（`230-237`） | `catch` 中 `console.error` 并回退列表项，无 toast（`230-238`） | 无权限校验；详情入口对用户可见（`src/pages/device/components/device-card/index.vue:79-89`） | 设备状态文案 `onlineText`（`175-177`）；推送状态 `pushStatusText`（`178-181`）；无分享状态、无音频状态 |
| 分享二维码弹窗 `src/pages/device/components/share-qr-modal/index.vue` | `shareInfoReady=false` 显示「正在获取分享状态」（`54-56`）；提交时 loading「生成中...」（`208`） | 无二维码且 `shareStatus=0` 时显示「开启分享」（`68-78`） | 设备详情失败仍允许开启（`165-170`）；缺少 `token` 提示「分享信息生成失败」（`215-217`）；二维码为空提示「二维码生成失败」（`223-225`） | 无前端权限校验；后端权限错误按 `src/utils/request/index.js:44-48` toast | 已开启且有二维码：展示二维码、复制链接、取消分享（`26-46`）；已开启但二维码为空：提示「分享已开启，二维码加载失败」并提供「查看二维码」（`57-67`）；取消成功后清空链接与二维码、状态置 0（`270-276`） |
| 登录页 `src/pages/login/captcha/index.vue` | 登录按钮 `loading` 绑定 `isLoading`（`61-66`） | 表单校验提示（`125-154`） | 登录失败后刷新图形验证码并关闭协议弹窗（`194-199`）；请求错误由 `request` 统一 toast | 不适用（登录失败提示由接口返回） | 记住密码回填（`163-165`、`207-219`）；存储损坏时删除本地键（`216-218`）；未勾选时登录成功清除本地记录（`223-227`） |

## 6. 已知风险

1. 无 2.2.1 版本基线分支或标签，无法用 git 差异证明「漏改」或「多改」；本表只是当前分支与需求清单的单点映射。依据：`git branch -a`、`git tag --list --sort=-v:refname`。
2. 本地分支落后远端同名分支 2 个提交，且工作区有未提交改动；本文结论不是远端最新状态。依据：`git status -sb` 输出 `[behind 2]`、`M babel.config.js`、`M src/manifest.json`。
3. 本地分支未合并到 `develop`。当前分支领先 `origin/develop` 43 个提交、落后 0 个；若从 `develop` 发版，设备分享、记住密码等改动不会包含。依据：`git rev-list --left-right --count origin/develop...HEAD`。
4. 三端条件编译与目录差异可能造成端间行为不一致：app 使用 `app-plus.subNVues` 原生播放与静音，H5 使用页面 + renderjs，小程序未找到对应播放实现或平台分支。依据：`src/pages.json:65-131`、`src/pages/device/monitor/index.vue:393-410`、`src/pages/device/monitor/index.vue:542`、`src/pages/login/code/index.vue:129-147`。
5. 分享二维码待联调确认项（不属于接口不一致）：移动端读取 `equipmentId`、`token`，与正式分支 `POST /video/generateQRCode`、`GET /video/deviceQRCode` 的返回字段一致，字段对接不存在缺口。待确认两点：一是公开播放页线上实际读取的参数名——本工作区可核对的三处拼参（移动端、PC 端、仓库 H5 分支分享页）均为 `equipmentId`/`token`，未发现 `code`/`shareToken`，若线上版本按 `code`/`shareToken` 读取则与拼参不一致；二是 `previewQRCode` 的匿名调用方式——正式分支已放行白名单，需确认生产环境生效。确认方：H5 分享页发布方（参数命名与页面地址）、后端接口负责人（匿名白名单与生产配置）。依据：`src/pages/device/components/share-qr-modal/index.vue:189-192`、`EquipmentCameraController.java:1704-1727`、`DeviceShareVO.java:9-12`、`role_right_shiro/src/main/java/com/unicom/role_right_shiro/shiro/ShiroConfig.java:107`。
6. 分享页地址环境指向风险：`src/config.js:17` 的 `publicPlayUrl` 指向测试环境 H5 页面，正式环境地址在 `src/config.js:29` 被注释；与 `src/config.js:15` 的 `baseUrl` 不是同一主机。构建时若未切换配置，二维码会指向错误环境。
7. `audioEnabled` 未消费且未调用 `GET /video/updateAudio`。若移动端需要设备级关闭音频，当前为缺口；若只验收 PC 端 R10、R31，则移动端不受影响。
8. `shareStatus` 只存在分享弹窗与列表内存，列表不展示分享标识；刷新列表后状态丢失。若产品要求列表可见「已分享/未分享」，当前没有对应 UI。依据：`src/pages/device/mixins/device-list.js:94-101`、`src/pages/device/components/device-card/index.vue` 未引用 `shareStatus`。
