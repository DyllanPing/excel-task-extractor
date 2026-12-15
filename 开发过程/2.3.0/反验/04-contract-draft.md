# V2.3.0 后端契约草案（编码前门禁）

> 性质：**草案**，用于编码前契约评审，不是最终接口文档，也不是 DDL 执行单。
> 适用范围：V2.3.0 的 37 条需求（序号 1–38，缺 17）。
> 输入依据：`00-baseline.md`、`01-requirement-map.md`、`03-phase1-conclusion.md`、`产品/v2.3.0/02-需求/AI商企视界V2.3.0功能清单.xlsx`、`报表参考值口径变更说明.md`、`产品/v2.3.0/02-需求/AI配置重构设计/AI配置重构设计方案.md`、`产品/DATA-CONTRACT.md`、`开发过程/2.3.0/调研/算法调研/算法实现细节完整探查-后端.md`。
> 时间：2026-12-02（Asia/Shanghai）

**本文档的硬约束**

1. 表名、字段名、接口路径凡未经现有代码或 `产品/DATA-CONTRACT.md` 证实的，一律标注「待技术设计确认」，不杜撰。
2. 已证实的表与接口，来源限定为 `产品/DATA-CONTRACT.md` 与后端代码探查（`开发过程/2.3.0/调研/算法调研/算法实现细节完整探查-后端.md`），并在文中给出证据引用。
3. 与 `AI配置重构设计方案.md`（V3.0 对话式向导口径）冲突之处只标注冲突，不替产品二选一。
4. 本文档不执行 DDL、不改任何代码、不写任何永久数据。

---

## 1. 契约范围与前提

### 1.1 逐条归属（37 条）

口径说明：「进契约」= 该条产生或约束后端接口 / 字段 / 数据；「部分进契约」= 主体是前端或规范，但后端需确认字段或提供数据；「不进契约」= 纯前端 / 纯规范 / 后续规划，后端不产出。

| 序号 | 功能点（简） | 平台 | 归属 | 说明 |
|---|---|---|---|---|
| 1 | 客流统计算法数据对接 | 后端 | 进契约 | 数据入库 + 查询，见第 2/3/5 章 |
| 2 | 排队预警告警对接 | 后端 | 进契约 | 告警入库，见第 2/3/5 章 |
| 3 | 重点区域防护告警对接 | 后端 | 进契约 | 告警入库 + 类型分组，见第 2/3/5 章 |
| 4 | 报表总览页 | PC | 进契约 | 总览聚合接口 |
| 5 | 日报表页 | PC | 进契约 | 日报聚合接口 |
| 6 | 周报表页 | PC | 进契约 | 周报聚合接口 |
| 7 | 月报表页 | PC | 进契约 | 月报聚合接口（告警模块做不做待确认，见第 6 章） |
| 8 | 年报表页 | PC | 进契约 | 年报聚合接口（告警模块做不做待确认） |
| 9 | 店铺对比报表页 | PC | 进契约 | 店铺对比接口 + 数据权限 |
| 10 | 区域对比报表页（规划占位） | PC | 部分进契约 | 区域级数据不提供接口，仅复用「入口分时客流」；区域范围口径待确认 |
| 11 | 节假日报表页 | PC | 进契约 | 节假日 / 工作日聚合接口 + 节假日配置 |
| 12 | 综合评分（系统固定规则） | PC | 进契约 | 评分计算与分级，见第 3 章 |
| 13 | 面向客户展示文案规范 | PC | 不进契约 | 纯前端文案，后端不产出；但「不得出现表名/字段名/算法编码」约束接口出参命名 |
| 14 | 后续智能能力占位 | PC | 不进契约 | 纯前端占位；对应字段多为 D3（见 DATA-CONTRACT §五） |
| 15 | 数据解读与重新分析 | PC | 进契约 | 标准情况语句 code + params，见接口 14 |
| 16 | 顶栏导航项调整 | PC | 不进契约 | 纯前端路由 |
| 18 | 算法配置抽屉重构 | PC | 进契约 | 资源包前置 + 算法列表 + 配置详情（沿用） |
| 19 | 一句话规则构造器 | PC | 部分进契约 | 规则句为前端渲染；检测区域/时长/时段为既有 `points / frequency / aiPlanList`，本版是否新增参数字段契约见第 6 章冲突项 |
| 20 | 二级算法详情（覆盖式滑入） | PC | 部分进契约 | 交互为前端；数据来自配置详情接口（沿用） |
| 21 | 检测范围设置 | PC | 部分进契约 | `points` 沿用；客流统计为 2 点参考线（既有） |
| 22 | 生效时间（日历式组件） | PC | 部分进契约 | `aiPlanList`（weekDay + cron）沿用 |
| 23 | 保存与启停确认 | PC | 进契约 | 保存下发（沿用）+ 启停 `isStarted`；本版契约层面仅承诺启停（见 1.2 前提 B） |
| 24 | APP 端经营报表页同步 | 移动端 | 进契约 | 与 PC 同源接口，双端字段一致 |
| 25 | 报表分析语句标准化（标准情况字典） | 通用 | 进契约 | 后端按 code + params 返回结构化语句 |
| 26 | 日报数据综合分析卡 | 移动端 | 进契约 | 复用 DAY_SUM_* 结构化数据；解读按钮/动效为前端 |
| 27 | 数据统计维度定义 | 通用 | 进契约 | 约束后端聚合维度（时间/组织/指标/节假日） |
| 28 | 数据比对维度定义 | 通用 | 进契约 | 约束后端环比/比对基准取数 |
| 29 | 数据存储范围定义 | 后端 | 进契约 | 见第 5 章数据库五项 |
| 30 | 报表参考值计算规则 | 后端 | 进契约 | ref30 / histPeak / 月度目标，见第 3 章 |
| 31 | 客流统计字段定义 | 通用 | 进契约 | 见第 3 章客流字段 |
| 32 | 告警数据字段定义 | 通用 | 进契约 | 见第 3 章告警字段 |
| 33 | 数值格式与单位规范 | 通用 | 部分进契约 | 格式为前端；后端需保证数值类型（整数/1 位小数）与单位不写死在字符串里 |
| 34 | 空值与无数据展示规范 | 通用 | 部分进契约 | 后端定义空值语义（`null` ≠ 0），「—」展示由前端实现 |
| 35 | 分析判定阈值规则清单（13 条） | 通用 | 进契约 | 评分与分档公式，见第 3 章 |
| 36 | 大屏模式隐藏公告 | PC | 部分进契约 | 前端为主；后端仅确认现有公告字段/接口是否可复用（待确认，见接口 20） |
| 37 | 全局字体切换思源黑体 | 通用 | 不进契约 | 纯前端字体资源 |
| 38 | 算法配置前置选择资源包 | PC | 进契约 | 资源包列表 + 选择随保存提交（沿用 `resourceId`） |

### 1.2 前提与口径约定

- **前提 A（事实单源）**：`traffic_device_hourly`、`ai_alarm_info`、`ai_alarm_daily_stat`、`ai_algorithm`、`ai_device_config`、`ai_plan`、`device_resource`、`equipment_camera` 为**已证实存在**的表（证据：`产品/DATA-CONTRACT.md` §二、§三；后端探查 §2、§7）。本文引用这些表时不标「待确认」。新增的报表汇总表与评分快照表**均未证实存在**，表名一律「待技术设计确认」。
- **前提 B（算法配置本版范围）**：按本任务口径，2.3.0 算法配置在**契约层面仅开放启停（`ai_device_config.is_started`）**，不新增参数级契约；`points / frequency / aiPlanList / resourceId` 沿用既有 `aiConfigure` 契约。清单 19–22 描述了检测区域、时长、时段的配置，与「本版仅启停」存在口径张力，**不在本文替产品定夺**，列入第 6 章待确认。
- **前提 C（门店 → 设备）**：客流按设备采集，「门店级」= 门店绑定设备聚合。门店与设备的绑定关系表当前未在契约明确（`equipment_camera` 是否含门店字段待确认），列为阻塞项。
- **前提 D（告警口径）**：所有告警数 = **可见告警数**（`delete_status=0` 且 `is_misreport=0`），不等于真实告警发生数（DATA-CONTRACT §3.2）。对外文案必须按「可见告警数」表述。
- **前提 E（外部依赖）**：客流来自华为 SDC 通道接口（`PUT /SDCAPI/V1.0/ITGT/HumanCount`、`GET /CrowdSituationalApp/HumanCount/Record`）；排队预警、重点区域防护来自视频中台经 Kafka 推送 `aiAlarm`。二者均为外部能力，是否可用不取决于本仓库代码，列为阻塞项。

---

## 2. 接口清单

> 路径均为**建议**。状态：复用 = 现有接口可直接用；扩展 = 现有接口需加参数/字段；新增 = 需新建接口；待确认 = 依赖第 6 章结论。
> 调用端：PC / APP / 后端内部。

| # | 能力 | 建议方法与路径（建议） | 入参 | 出参（字段级） | 调用端 | 依赖需求 | 状态 |
|---|---|---|---|---|---|---|---|
| 1 | 客流逐小时 / 区间查询 | `GET /device/queryOverlineStat`（既有，扩展门店维度） | `channelId` 或 `storeId`、`startTime`、`endTime`、`enterDirection` | `xAxisList[]`、`inflowList[]`、`outflowList[]`、`total`、`inflow` | PC/APP | 1、5、10、27、31 | 扩展（**禁用 total**，见 6.10） |
| 2 | 客流门店日汇总查询 | `GET /report/traffic/daily`（P1 已落地） | `storeId`、`startDate`、`endDate` | `inflowTotal`、`outflowTotal`、`netFlow`、`peakVal`、`peakHour`、`hourlyInflow[]`、`hourlyOutflow[]`、`hasData`、`emptyReason` | PC/APP | 1、4–8、29、31 | 新增（P1 已实现，待联调） |
| 3 | 告警日统计（门店×日期×类型） | `GET /aiReport/dailyStatPage`（既有，扩展类型分组） | `startDate`、`endDate`、`storeId`、`alarmType`（排队预警/重点区域防护/全部） | `statDate`、`queueAlarmCount`、`areaAlarmCount`、`alarmTotal`、`misreportCount` | PC/APP | 2、3、5–8、32 | 数据底座已实现（P2）；接口扩展在 P3 完成 |
| 4 | 报表总览聚合 | `GET /report/overview`（建议，待确认） | `storeId`、`date` | `totalScore`、`flowScore`、`alarmHealthScore`、`scoreGrade`、`todayInflow`、`todayAlarmTotal`、`lastHourInflow`、`ref30`、`histPeak`、`peakHour`、`peakVal`、`realtimeDynamics[]`、`analysis`（code+params） | PC/APP | 4、12、15、24 | 新增 |
| 5 | 日报聚合 | `GET /report/period?period=day`（建议，待确认） | `storeId`、`date` | 见第 3 章客流/告警/评分字段 + `compare`（较昨日）、`hourlySeries[]`、`analysis[]` | PC/APP | 5、12、27、28、31 | 新增 |
| 6 | 周报聚合 | `GET /report/period?period=week`（建议，待确认） | `storeId`、`weekStart` | 同上 + `dailySeries[]`、`workdayWeekendCompare`、`alarmTotal`、`alarmDailyAvg` | PC/APP | 6、27、28、32 | 新增 |
| 7 | 月报聚合 | `GET /report/period?period=month`（建议，待确认） | `storeId`、`month` | 同上 + `dailySeries[]`、`segmentRhythm`（旬度）、`monthTarget`、`monthAchieveRate` | PC/APP | 7、27、28、30 | 新增（告警模块是否本期做待确认，见 6.5） |
| 8 | 年报聚合 | `GET /report/period?period=year`（建议，待确认） | `storeId`、`year` | 同上 + `monthlySeries[]`、`quarterCompare`、`alarmDailyAvg` | PC/APP | 8、27、28、32 | 新增（告警模块待确认） |
| 9 | 店铺对比 | `GET /report/store-compare`（建议，待确认） | `storeIds[]`、`startDate`、`endDate` | 每门店：`totalScore`、`inflowTotal`、`peakHour`、`alarmTotal`、`flowScore`、`alarmHealthScore`、`compareYoY` | PC/APP | 9、28 | 新增（数据权限服务端过滤） |
| 10 | 区域对比（占位） | `GET /report/area-compare`（建议，待确认） | `storeId`、`date` | `placeholder=true`、`entryHourly[]`（复用接口 1）、`dependencies[]` | PC/APP | 10 | 复用（区域级不提供，仅入口分时） |
| 11 | 节假日报表 | `GET /report/holiday`（建议，待确认） | `storeId`、`year`、`view`（节假日/工作日） | `holidayDailyAvgInflow`、`workdayDailyAvgInflow`、`diffRate`、`holidayPeakHour`、`holidayAlarmTotal`、`hourlyCompare[]`、`holidayKeyDays[]`、`compareYoY` | PC/APP | 11、28 | 新增（依赖节假日配置，见 6.17） |
| 12 | 综合评分与分解 | 内嵌于接口 4–11 或独立 `GET /report/score`（建议，待确认） | `storeId`、`date` | `flowScore`、`alarmHealthScore`、`totalScore`、`scoreGrade`、`weightFlow=60%`、`weightAlarm=40%`、`formulaVersion` | PC/APP | 12、35 | 已实现（P4 快照可直接读取；P3 当前实时计算同源） |
| 13 | 参考值查询 | 内嵌于接口 4–11 或独立 `GET /report/reference`（建议，待确认） | `storeId`、`date` | `ref30`、`histPeak`、`monthTarget`、`monthAchieveRate`、`sampleDays30`、`sampleDays90` | PC/APP | 12、30 | 已实现（P4 快照可直接读取；P3 当前实时计算同源） |
| 14 | 分析语句标准情况 | 内嵌于报表接口的 `analysis[]`（建议） | `code`、`params`（由字典导出） | `code`、`level`（good/ok/warn/bad/info）、`text`、`basis`、`rule` | PC/APP | 15、25、26 | 新增（24 编码 + 13 规则） |
| 15 | 资源包列表 | `GET /resource/listUserAlgorithm` / 既有资源包列表接口 | `equipmentId` | `resourceId`、`resourceName`、`remain`、`total`、`algorithms[]` | PC | 18、38 | 复用 |
| 16 | 资源包下算法列表 | `GET /video/getResourceAlgorithmList`（既有） | `resourceId`、`equipmentId` | `algorithmId`、`algorithmName`、`algorithmCode`（不外露）、`configured`、`isStarted`、`inPackage`、`remain` | PC | 18、19、38 | 复用（口径见 6.9；P5 已将 `/video/getAlgorithmList` 数据源改为 `device_resource`） |
| 17 | 算法配置详情 | `GET /aiConfigure/detail`（既有） | `equipmentId`、`algorithmId` | `equipmentId`、`algorithmId`、`points`、`frequency`、`aiPlanList[]` | PC | 19、20、21、22 | 复用 |
| 18 | 算法配置保存（含资源包） | `POST /aiConfigure/set`（既有） | `equipmentId`、`algorithmId`、`points`、`aiPlanList`、`frequency`、`isStarted`、`resourceId` | 成功/失败 + 下发结果 | PC | 19、21、22、23、38 | 复用（机制沿用） |
| 19 | 算法启停 | `POST /aiConfigure/changeConfigStatus`（既有） | `equipmentId`、`algorithmId`、`isStarted` | 成功/失败 + 下发结果 | PC | 23 | 复用（P5 已补设备归属校验与未配置空保护；客流算法前端置灰，通道口径见 6.6） |
| 20 | 通知公告（大屏隐藏） | 待确认（现有公告接口/字段） | 待确认 | 待确认：`announcementList[]` 或公告开关字段 | PC | 36 | 待确认（前端为主） |

---

## 3. 字段契约

> 字段列：含义 | 类型 | 单位 | 空值语义 | 来源（算法/计算）。类型为后端 JSON 类型。
> 「空值语义」统一遵循需求 34：无数据返回 `null`（或 `hasData=false` + `emptyReason`），**不得用 0 冒充**；前端负责把 `null` 渲染为「—」。这与 DATA-CONTRACT §4.6、需求 34 一致。

### 3.1 客流字段

| 字段 | 含义 | 类型 | 单位 | 空值语义 | 来源 |
|---|---|---|---|---|---|
| `inflowTotal` | 统计周期内进入人次累计（按次不去重） | integer | 人次 | 无设备/无数据返回 `null`（`hasData=false`），不得填 0 | 计算：`traffic_device_hourly.inflow` 区间求和 |
| `outflowTotal` | 统计周期内离开人次累计 | integer | 人次 | 同上；`outflow` 存在赋值缺陷，**不得用 queryOverlineStat 的 total** | 计算：`traffic_device_hourly.outflow` 区间求和 |
| `netFlow` | 净客流 = 进入 − 离开，**可为负** | integer（有符号） | 人次 | 任一源为空则 `null`，不得按 0 计算 | 计算：`inflowTotal − outflowTotal` |
| `hourlyInflow[]` | 逐小时进入分布 | integer[]（长度 24） | 人次/时 | 某小时无数据该位为 `null`（不得填 0） | 计算：按小时对齐 `traffic_device_hourly.inflow` |
| `hourlyOutflow[]` | 逐小时离开分布 | integer[]（长度 24） | 人次/时 | 同上 | 计算：按小时对齐 `traffic_device_hourly.outflow` |
| `peakVal` | 区间内单小时进入最大值 | integer | 人次/时 | 无数据为 `null`，不得填 0 | 计算：`max(hourlyInflow)` |
| `peakHour` | 峰值所在小时（起点） | string（`HH:00`） | 时 | `peakVal` 为 `null` 时为 `null` | 计算：`peakVal` 对应小时 |

**净客流展示规则（针对原型「+-2 人」缺陷）**

- 后端 `netFlow` 返回**原始有符号整数**，不带任何符号修饰。
- 前端展示前先取符号：正值前缀 `+`、负值 `-`、零值不带符号（显示 `0`）；先取绝对值再拼符号，**禁止对已含负号的数值再拼 `+`**，不得出现「+-2」。
- 后端不得返回已带符号的字符串（避免与前端二次拼接）。

### 3.2 告警字段

| 字段 | 含义 | 类型 | 单位 | 空值语义 | 来源 |
|---|---|---|---|---|---|
| `queueAlarmCount` | 排队预警（人员聚集）告警条数 | integer | 条 | 无数据/该算法未接入为 `null`，不得填 0 | 计算：`ai_alarm_info` / `ai_alarm_daily_stat` 按算法类型聚合 |
| `areaAlarmCount` | 重点区域防护告警条数 | integer | 条 | 同上 | 计算：同上 |
| `alarmTotal` | 告警总数 = 两类合计 | integer | 条 | 全空为 `null` | 计算：`queueAlarmCount + areaAlarmCount`（可见告警口径） |
| `alarmPeriodDailyAvg` | 周期报表日均告警条数 | number(保留 1 位) | 条/日 | 无数据为 `null` | 计算：区间可见告警数 ÷ 有效天数（需求 32④） |

**告警口径约束**

- 条数 = 当日累计触发次数，按算法事件计次，非按人（需求 32①）。
- 只计**可见告警**：`delete_status=0` 且 `is_misreport=0`（DATA-CONTRACT §3.2）。
- 类型分组依赖 `algorithm_id → 排队预警 / 重点区域防护` 的映射，该映射当前未证实（算法种子数据缺失，DX-01），为阻塞项。

### 3.3 评分字段

公式以需求 12 与附录 35（阈值规则①–③）为准，与 DATA-CONTRACT §4.4 一致。

| 字段 | 含义 | 类型 | 单位 | 空值语义 | 来源 |
|---|---|---|---|---|---|
| `flowScore` | 客流规模分 = `clamp(round(75 + (当日进入 ÷ ref30 − 1) × 30), 50, 100)` | integer | 分 | `ref30` 为空时整卡「数据不足」，此字段 `null`，不得按 0 或 75 兜底 | 计算 |
| `alarmHealthScore` | 告警健康分 = `clamp(round(100 − (告警总数 ÷ 10) × 50), 40, 100)` | integer | 分 | 告警数据为空时 `null` | 计算 |
| `totalScore` | 综合评分 = `round(flowScore × 60% + alarmHealthScore × 40%)` | integer | 分 | 任一分为空时 `null` | 计算 |
| `scoreGrade` | 评分分级：≥85 良好 / 75–84 达标 / 65–74 偏低 / <65 需改善 | string enum | — | `totalScore` 为空时 `null` | 计算（规则 SCORE_GRADE） |
| `alarmGrade` | 告警分级：0 良好 / 1–3 达标 / 4–6 偏多 / >6 偏多需关注（周期按日均） | string enum | — | 无数据 `null` | 计算（规则 ALARM_GRADE） |

> 注：需求 35 第④项表述为「<65 需改善」，`数据分析字典`/`报表参考值口径变更说明` 表述为「<65 偏弱」。两处文案不一致，取哪一版列入待确认（不影响数值阈值 65）。

### 3.4 参考值字段（需求 30）

| 字段 | 含义 | 类型 | 单位 | 空值语义 | 来源 |
|---|---|---|---|---|---|
| `ref30` | 门店日常水平 = 近 30 天日均进入人次，窗口 `[查询日−30, 查询日−1]` 不含当日 | integer | 人次/日 | 不足 30 天按已有天数；0 天返回 `null`，前端显示「—」 | 计算（DATA-CONTRACT §4.1） |
| `histPeak` | 历史高峰 = 近 90 天单小时进入最大值，窗口 `[查询日−90, 查询日−1]` 不含当日 | integer | 人次/时 | 不足 90 天按已有天数；0 天 `null` | 计算（§4.2） |
| `monthTarget` | 月度目标 = `ref30(门店, 当月1日) × 当月天数` | integer | 人次 | 当月 1 日 ref30 为空则 `null` | 计算（§4.3） |
| `monthAchieveRate` | 达成率 = 当月累计进入 ÷ 月度目标 × 100% | number(1 位小数) | % | 目标为空则 `null` | 计算 |

**参考值边界约定（待后端确认，见 6.11）**

- 窗口不含当日（防止「自己和自己比」）。
- 数据不足窗口长度时按已有天数计算，并在出参带 `sampleDays30` / `sampleDays90` 明示实际样本天数。
- 0 天返回 `null` 而非 0。

### 3.5 其他字段约定

| 字段 | 含义 | 类型 | 单位 | 空值语义 | 来源 |
|---|---|---|---|---|---|
| `peakGrade` | 高峰判定：`newHigh`（创近期新高） / `stable`（客流平稳） | string enum | — | `histPeak` 为 `null` 时 `null` | 计算（PEAK_CAPACITY） |
| `compare` | 环比：日报较昨日/周报较上周同日/月报较上月同日/年报较上年同期 | object{`diff`,`rate`} | 人 / %（1 位） | 基准无数据为 `null`，前端「—」，不伪造 | 计算（需求 28） |
| `analysis[]` | 标准情况条目数组 | array<object> | — | 无符合情况时为空数组 | 字典 code + params |

---

## 4. 权限与数据范围

### 4.1 角色与能力矩阵

> 「只读」= 仅可查询，不可配置/写入。数据范围以服务端过滤为准，前端隐藏不作为权限边界。

| 角色 | 报表查看 | 店铺对比 | 算法配置 | 导出（若提供，见 6.15） |
|---|---|---|---|---|
| 管理员（admin） | 全部门店可读 | 全部门店可对比 | 全部设备可配置 | 全部门店可导出 |
| 地市管理员（`isCityAccount=1`） | 辖区（`ec.area_code IN (...)`）可读 | 辖区内门店可对比 | 辖区内设备可配置 | 辖区可导出 |
| 企业用户（普通用户） | 仅本人门店（`ec.user_id=当前用户`）**只读** | 仅本人门店可对比 | 仅本人名下设备（沿用 `checkCameraPermission`），是否只读待确认 | 仅本人门店可导出 |

### 4.2 数据范围口径

- 报表、对比、导出一律按**门店**限定；地市按**辖区区域码**限定；企业用户按 `equipment_camera.user_id` 限定。
- 门店 → 设备 → 区域的多级过滤沿用现有告警查询口径（后端探查 §5.2）：`delete_status=0`、`is_misreport=0`、`sys_user.delete_status=0`；区域 ID 的 4/6 位变体、子区域、补 `00` 兼容处理沿用现有实现。

### 4.3 服务端校验点（不只依赖前端隐藏）

1. **报表/对比接口**：入参 `storeId`/`storeIds` 必须与当前账号可管辖门店集合求交集，越权门店直接拒绝或返回空集并带 `forbidden` 标记，不得回退为「全部」。
2. **算法配置接口**（`/aiConfigure/*`）：沿用 `checkCameraPermission`，校验设备归属；`resourceId` 归属与 `resource_type=2` 校验沿用（后端探查 §3.1）。
3. **导出接口**：导出数据范围与查询范围同源过滤，禁止导出越权门店。
4. **企业用户写操作**：算法配置是否允许企业用户写入（还是整体只读）需产品确认（见 6.14）。

---

## 5. 数据库五项（草案，不执行）

> 本节仅为契约草案，不写 DDL、不执行迁移。表名凡未证实者标「待技术设计确认」。

### 5.1 逻辑实体与关键字段

**实体 1：客流逐小时明细（复用，已证实）**

- 表：`traffic_device_hourly`（D1，证据 DATA-CONTRACT §3.1）
- 关键字段：`device_id`、`start_time`、`end_time`、`inflow`、`outflow`
- 粒度：设备 × 小时。设备离线该小时无行（非 0）。

**实体 2：客流门店日汇总（新增，表名待技术设计确认）**

- 逻辑粒度：门店 × 日期
- 建议关键字段：`store_id`、`stat_date`、`inflow_total`、`outflow_total`、`net_flow`、`peak_val`、`peak_hour`、`hourly_inflow`、`hourly_outflow`、`has_data`、`create_time`、`update_time`
- P1 实施补充：新增 `hourly_inflow` / `hourly_outflow`（JSON 数组，长度 24，无数据位 `null`），用于支撑接口 2 的逐小时分布且避免历史日期回扫源表
- 说明：由 `traffic_device_hourly` 按门店绑定设备聚合生成，T+1 落库；是否落表还是实时聚合待确认（见 6.10）。

**实体 3：告警事实（复用，已证实）**

- 表：`ai_alarm_info`（D1，证据 §3.2）
- 关键字段：`equipment_id`、`algorithm_id`、`alarm_time`、`is_misreport`、`is_confirm_misreport`、`delete_status`

**实体 4：告警日聚合（复用，已证实）**

- 表：`ai_alarm_daily_stat`（D1，证据 §3.3）
- 关键字段：`stat_date`、`region_id`、`equipment_id`、`algorithm_id`、`alarm_count`、`misreport_count`
- 现状粒度：区域×设备×算法；**缺少「门店×类型」直接维度**，需经设备→门店、算法→类型的映射派生（见 6.6）。
- P2 实施：新建门店维度日汇总 `report_store_alarm_daily`（`store_id`、`stat_date`、`queue_alarm_count`、`area_alarm_count`、`alarm_total`、`misreport_count`、`has_data`），唯一键 `(store_id, stat_date)`；上线日后读新表，上线日前查询时从本表按当前设备绑定聚合，上限 180 天。

**实体 5：评分日快照（新增，表名待技术设计确认）**

- 逻辑粒度：门店 × 日期
- 建议关键字段：`store_id`、`stat_date`、`flow_score`、`alarm_health_score`、`total_score`、`score_grade`、`alarm_grade`、`formula_version`、`create_time`
- 说明：评分与分级按日快照；阈值规则调整需产品确认后按当日重算（需求 29④）。

**实体 6：节假日年度配置（新增或既有，待技术设计确认）**

- 逻辑粒度：年度 × 节假日区间
- 建议关键字段：`year`、`holiday_name`、`start_date`、`end_date`、`is_workday_adjust`（调休标记）
- 说明：2024/2025/2026 已内置（需求 29③），是否已有配置表待确认。

### 5.2 索引建议

| 表 | 建议索引 | 依据查询特征 | 备注 |
|---|---|---|---|
| `traffic_device_hourly` | (`device_id`, `start_time`) | 按设备 + 区间查逐小时 | 执行前 `SHOW INDEX` 核查是否已存在 |
| 门店日汇总（待确认表名） | (`store_id`, `stat_date`) 唯一 | 门店 × 日期唯一 | 支撑 upsert |
| `ai_alarm_info` | (`equipment_id`, `alarm_time`)、(`algorithm_id`, `alarm_time`) | 按设备/算法 + 区间统计 | 执行前核查 |
| `ai_alarm_daily_stat` | (`stat_date`, `equipment_id`, `algorithm_id`) | 按日 + 设备 + 算法 | 唯一键已有（§3.3），核查 |
| 评分日快照（待确认表名） | (`store_id`, `stat_date`) 唯一 | 门店 × 日期 | — |

> 所有索引在执行前必须先 `SHOW INDEX FROM <表>` 核查，避免重复建索引。

### 5.3 迁移脚本约定

- 文件命名：`V2.3.0_<序号>_<动作>_<对象>.sql`，例如 `V2.3.0_01_create_report_store_traffic_daily.sql`（表名待定，仅示意命名）。
- 幂等要求：建表用 `CREATE TABLE IF NOT EXISTS`；数据变更用 `INSERT ... ON DUPLICATE KEY UPDATE`；**不得包含无条件 `DROP` / `TRUNCATE` / 无 `WHERE` 的 `UPDATE`/`DELETE`**。
- 执行方式：脚本只提交评审，**不得自动执行**；由后端在部署窗口人工执行并留存执行回执。

### 5.4 历史兼容

- 查询起始：2025-01-01（需求 29②，原型日期控件下限同步）。
- 2025-01-01 之前：不提供数据，前端按超出范围处理。
- 历史缺失（无设备、设备离线、告警被 180 天清理）：返回 `null` + `hasData=false` + `emptyReason`，展示「—」，**不伪造、不补 0、不估算**。
- 历史回补：**不做历史回补**（DEC-03）；客流日汇总与评分快照从上线日（`report.data.start-date`）开始；上线日前区间返回空态。

### 5.5 部署与回滚

- 顺序：**先 DDL（建表/加列/建索引），后发布代码**；代码不得在 DDL 之前引用新表新列。
- 回滚：只回滚代码，**保留已新增的表 / 列 / 索引**（新表新列对新代码无副作用，回滚代码不删数据结构）。
- 新旧并存：新增列一律可空或带默认值，保证老代码不受影响（向后兼容）。

---

## 6. 待确认项（阻塞编码的）

> 每条：问题 | 影响需求序号 | 需要谁确认 | 不确认的后果。
> 前 5 条为 Phase 1 结论中的待产品确认项，其后为本次分析新增。

| # | 问题 | 影响需求 | 需要谁确认 | 不确认的后果 |
|---|---|---|---|---|
| 6.1 | 区域对比页三个「区域范围」选项（全部区域 / 入口+主展区 / 收银+休息区）是否需要联动数据？还是明确只做占位说明？ | 10 | 产品 | 接口 10 出参无法定稿；若要求联动则需区域级客流数据源（当前 D1 不可得） |
| 6.2 | 算法配置以清单 18–23 为准，还是以 `AI配置重构设计方案.md`（V3.0 对话式向导、离岗/口罩/抽烟算法）为准？ | 18–23、38 | 产品 + 技术 | 两套口径并存，原型/接口/验收基线不一致 |
| 6.3 | 规范类 9 条（25、27–35）如何验收：以 `analysis-dict.js` 24 编码 13 规则逐条断言，还是抽查？ | 25、27–35 | 产品 + QA | 规范类无验收载体，契约无法判定通过 |
| 6.4 | APP 总览「建议…」文案是否删除？若保留，需求 15/26「无建议」表述需同步修改 | 15、24、26 | 产品 | 双端口径冲突，接口 `analysis` 是否含建议字段无法定 |
| 6.5 | 月报 / 年报的独立告警模块本期做还是不做？（现状月报正文零告警，年报仅依据句） | 7、8 | 产品 | 接口 7/8 是否返回告警字段无法定稿 |
| 6.6 | 排队预警、重点区域防护的 `algorithm_id` / `algorithm_code` 与算法类型的映射关系（`ai_algorithm` 种子数据不在仓库，DX-01）；同时 `changeConfigStatus` 对 people_counting 走中台与 `/set` 走 SDC 不一致 | 2、3、32、23 | 后端 + 产品 | 告警按类型分组、启停可能出错，评分健康分口径无法闭合 |
| 6.7 | 生产环境 `kafka.enabled`、topic、consumer group 真实值（仓库为 `false` / `snapKafkaTest1`，DX-02） | 2、3 | 后端 + 运维 | 告警链路是否工作未知，告警类需求可能全为 0 |
| 6.8 | 频率过滤「首条丢弃 + 需两次才出告警」是否为设计预期（DX-03） | 2、3、32、35 | 产品 + 后端 | 告警口径「可见告警数」是否可对外，需产品背书 |
| 6.9 | `getAlgorithmList` 用 `equipment_camera.resource_id` 关联 AI 资源包，而 AI 实际绑定在 `device_resource`（DX-05） | 18、38 | 产品 + 后端 | 资源包前置选择的算法列表可能不正确 |
| 6.10 | 门店 → 设备的绑定关系表与门店级聚合口径（`equipment_camera` 是否含门店字段、是否新建门店日汇总表）；`queryOverlineStat` 的 `total` 赋值缺陷（DeviceController:93） | 1、4–11、29、31 | 后端 | 门店级客流无法聚合；若误用 total 会导致向外数据错误 |
| 6.11 | ref30 / histPeak 数据不足窗口（不足 30 / 90 天）与 0 天的返回边界（返回 null 还是按已有天数），以及是否落日级缓存 | 12、30 | 产品 + 后端 | 新店参考值不可计算，评分口径无法定 |
| 6.12 | 外部华为 SDC 通道接口可用性、设备长连接存活与离线补偿；排队预警/重点区域防护算法在中台是否已开通并产生 `aiAlarm` | 1、2、3 | 后端 + 算法/中台 | 客流与告警原始数据可能缺失，报表为空 |
| 6.13 | 双端店铺对比默认统计窗口不一致（PC 近 31 天 vs APP 19 天），契约默认窗口取哪个 | 9、24 | 产品 | 同店两端评分不一致，接口默认区间无法定 |
| 6.14 | 企业用户是否允许写算法配置，还是整体只读 | 9、18、23、38 | 产品 | 权限矩阵无法定稿 |
| 6.15 | 本版是否需要报表导出能力（清单 37 条未提导出，但存在 `/aiReport/exportDailyStat`） | 4–11 | 产品 | 导出能力与权限范围无法定 |
| 6.16 | 大屏公告隐藏（需求 36）是否只是前端行为，后端是否需下发公告字段/接口 | 36 | 前端 + 后端 | 接口 20 无法定稿 |
| 6.17 | 节假日年度配置（2024–2026 内置）是否已有配置表、由谁维护、调休如何处理 | 11、29 | 后端 + 产品 | 节假日报表与同比无法取数 |
| 6.18 | 评分分级文案「<65 偏弱」还是「<65 需改善」（需求 35 与参考值说明不一致） | 12、35 | 产品 | 出参 `scoreGrade` 文案无法统一 |
| 6.19 | 模拟字段与 D3 字段不得进入契约：`base` / `capacity`（已删）、`queuePeak` / `waitMin` / `timeout` / `envEvents` / `clean` / `regions` / `enter` 等 | 4、5、14 | 产品 + 前端 | 若误带入，接口会输出不可得数据，违反 DATA-CONTRACT §五 |

**必须优先闭环的 3 项**（阻塞面最大）：6.6（算法类型映射）、6.10（门店→设备与门店日汇总）、6.12（外部华为/中台数据可用性）。

---

## 7. 契约门禁结论（已被 §9 更新，冲突以 §9 为准）

### 7.1 可立即进入编码（契约已闭合）

| 能力 | 依据 |
|---|---|
| 算法配置：资源包列表、资源包下算法列表、配置详情、保存下发、启停 | 复用既有 `/aiConfigure/*`、`/video/getResourceAlgorithmList`、`/resource/*`，字段契约明确（前提 B）；仅 6.9、6.2 影响算法集合与口径，不阻塞主体开发 |
| 客流逐小时查询（设备维度） | 复用 `/device/queryOverlineStat`；`total` 赋值缺陷仅为代码清理，不影响响应（见 §9.5） |
| 标准情况字典（24 编码 + 13 规则）的结构与阈值 | `analysis-dict.js` 与需求 35 已一致，`code + params` 结构可定稿（6.3 只影响验收方式，不影响开发） |

### 7.2 必须等确认（阻塞，不可先编码）

| 能力 | 阻塞项 |
|---|---|
| 客流门店日汇总入库 | 6.10（门店→设备、是否建表） |
| 告警按类型分组入库 | 6.6（算法类型映射）、6.7（Kafka）、6.8（口径） |
| 报表总览 / 日 / 周 / 月 / 年 / 节假日 / 店铺对比 / 区域对比 | 依赖客流、告警入库；另 6.1、6.5、6.13、6.17 |
| 评分与参考值 | 6.11（参考值边界）、6.6（告警口径） |
| 月报/年报告警模块 | 6.5 |
| 导出 | 6.15 |
| 大屏通知公告 | 6.16 |

### 7.3 建议任务包切分（按业务闭环，不按文件）

| 任务包 | 业务闭环 | 主要交付 | 前置确认 |
|---|---|---|---|
| P1 客流数据入库 | 设备逐小时采集 → 门店日汇总 | 实体 1 复用、实体 2 建表与 T+1 聚合、total 缺陷修 | 6.10、6.12 |
| P2 告警数据入库与类型分组 | 中台 aiAlarm → 可见告警 → 门店×日期×类型 | 实体 3/4 复用、类型映射、类型分组聚合 | 6.6、6.7、6.8 |
| P3 报表查询 | 总览/日/周/月/年/节假日/店铺对比/区域占位 | 接口 2–11、14（分析语句内嵌） | 6.1、6.5、6.13、6.17 |
| P4 评分与参考值 | ref30/histPeak/月度目标 → 评分 → 日快照 | 接口 12–13、实体 5、实体 6 | 6.11 |
| P5 算法配置 | 资源包前置 → 算法列表 → 详情 → 启停/保存 | 接口 15–19（沿用既有契约） | 6.2、6.9、6.14 |
| P6 双端展示联调 | PC/APP 同源接口接入与字段对齐 | 双端字段一致性、空值与净客流展示规则落地 | 6.4、6.13、6.18 |

> P1、P2 为数据底座，应先行；P3、P4 依赖 P1、P2；P5 可与 P1–P4 并行；P6 最后联调。P5 的主体接口为既有能力复用，是本版**唯一不受数据底座阻塞**的后端工作包。

---

## 附：契约自检

- 表名：已证实的 8 张表来自 DATA-CONTRACT / 后端探查；新增表均标「待技术设计确认」，未杜撰。
- 接口路径：复用项均标注既有真实路径；新增项均标「建议 / 待确认」。
- 与设计文档冲突：`AI配置重构设计方案.md`（V3.0 对话式向导）与清单 18–23 冲突已标（6.2），未二选一。

---

## 8. 取证更新（2026-12-02，测试库只读核验 + 产品决策）

### 8.1 决策记录

| 编号 | 决策 | 决策人 | 时间 | 影响 |
|---|---|---|---|---|
| DEC-01 | 算法配置采用「抽屉 + 仅启停」，不做独立配置页、不开放参数 | 产品负责人 | 2026-12-02 | 6.2 关闭；清单 19–22 的槽位编辑降级为后续版本；P5 可立即开工 |

### 8.2 测试库实测（只读：information_schema / SELECT）

| 表 | 行数 | 关键字段 | 结论 |
|---|---|---|---|
| `ai_algorithm` | 16 | id / algorithm_name / algorithm_code | 算法映射可得，见 8.3 |
| `store_device_relation` | 274 | store_id / equipment_id / delete_status | 门店→设备关系表存在，可支撑门店聚合 |
| `traffic_device_hourly` | 356 | device_id / start_time / end_time / inflow / outflow | 有主键 `(device_id, start_time)` 与索引 `idx_start_time`、`idx_device_time`；**无 store_id、无 stat_date**；仅 3 个设备有数据，且存在 1970 年异常时间戳 |
| `ai_alarm_info` | 145 | equipment_id / algorithm_id / alarm_time | 原始告警可用，但 algorithm_id=21 无数据 |
| `ai_alarm_daily_stat` | 49 | stat_date / region_id / equipment_id / algorithm_id / alarm_count | 已有日汇总，但按区域而非门店 |
| `ai_device_config` | 27 | equipment_id / algorithm_id / is_started / frequency | 启停状态可复用 |

### 8.3 算法映射（关闭 6.6 的映射部分）

| 需求 | 算法 | `ai_algorithm.id` | `algorithm_code` |
|---|---|---|---|
| 需求 1 客流统计 | 人流统计 | 18 | `people_counting` |
| 需求 2 排队预警 | 人员聚集识别 | 3 | `person_gather` |
| 需求 3 重点区域防护 | 重点区域防护 | 21 | `invade` |

遗留：`changeConfigStatus` 对 `people_counting` 走中台、`/set` 走 SDC 的不一致仍需后端确认（不阻塞报表开发，阻塞启停一致性）。

### 8.4 阻塞项状态更新

| 原编号 | 新状态 | 说明 |
|---|---|---|
| 6.2 算法配置口径 | **已关闭** | DEC-01 定为抽屉 + 仅启停 |
| 6.6 算法类型映射 | **映射部分已关闭** | 3 / 21 / 18 已实测确认；仅剩启停通道不一致 |
| 6.10 门店→设备与日汇总 | **基本解决** | 关系表有效数据 52 行（覆盖 19 门店 / 52 设备，JOIN 设备成功 50 台）；剩余一个决策：是否新建门店日汇总表（建议建，T+1 聚合） |
| 6.12 外部数据可用性 | **部分解决** | 告警原始表有 145 行；但 `invade`（21）为 0 行，重点区域防护需中台开通；Kafka 生产配置仍待确认 |
| 6.14 企业是否可写算法配置 | **已关闭** | 与 DEC-01 一致：企业只读，仅管理员/地市可操作 |

### 8.5 新增发现

1. `traffic_device_hourly` 有主键与两个索引，但缺门店维度：门店聚合必须 JOIN `store_device_relation`；表中存在 1970 年异常 `start_time`，入库时需过滤脏数据。
2. `store_device_relation` 共 274 行，其中 `delete_status=0` 有效 52 行（19 门店 / 52 设备），`delete_status=1` 已删除 222 行；查询必须带 `delete_status = 0`，否则会把已解绑关系算进门店。
3. 测试库 `ai_alarm_info` 中 `algorithm_id=21`（重点区域防护）0 行，需求 3 的报表数据在测试环境不可验证。
4. `ai_alarm_daily_stat` 按 `region_id + equipment_id + algorithm_id` 汇总，不满足「按门店×日期×类型」的报表口径，需二次聚合。
5. `traffic_device_hourly` 仅 3 个设备有数据（日期至 2026-11-30），门店级报表在测试环境只能验证链路，不能验证业务量。

### 8.6 门禁结论更新

- **P5 算法配置（抽屉 + 仅启停）已具备开工条件**，是当前唯一不被数据底座阻塞的工作包。
- P1 客流入库只需一个决策：**是否新建门店日汇总表**（建议建，T+1 聚合）；主键与索引已具备，无需额外补索引。
- P2 告警入库需中台确认 `invade` 是否开通；P3/P4 依赖 P1/P2。
- D3/模拟字段：已集中列入 6.19，禁止进入契约。

---

## 9. 决策定稿（2026-12-02，访谈三轮）

> 本节是编码前最终口径；与前文冲突时以本节为准。

### 9.1 决策总表

| 编号 | 决策 | 影响需求 | 影响契约章节 |
|---|---|---|---|
| DEC-02 | 门店归属：汇总时快照 `store_id`，旧日期不回溯；换绑不影响历史 | 1、4–11、29、31 | 5.1 实体 2 |
| DEC-03 | **不做历史回补**：客流日汇总与评分快照从上线日开始；上线日由配置项 `report.data.start-date` 设定；早于上线日的客流区间返回空态 | 4–8、11、29、30 | 5.3、5.4 |
| DEC-04 | 今日数据实时查 `traffic_device_hourly`；昨日及以前读门店日汇总 | 4、5、24 | 2 接口 1/2 |
| DEC-05 | 历史告警允许查询时从 `ai_alarm_daily_stat` 聚合到门店（按当前绑定，注明归属可能随换绑变化） | 2、3、7、8、32 | 2 接口 3、5.1 实体 4 |
| DEC-06 | 参考值按汇总表已有天数计算并标注 `sampleDays`；一个历史日都没有时显示“数据不足”；不做临时大范围计算 | 12、30 | 3.4 |
| DEC-07 | 跨设备重复不去重：门店客流 = 设备口径合计，对外注明“未去重” | 1、31 | 3.1 |
| DEC-08 | 告警口径保持“首条丢弃 + 需两次”，对外统一称“系统识别告警数” | 2、3、32 | 3.2 |
| DEC-09 | 月/年告警只读日汇总；日汇总保留 ≥3 年；原始告警 180 天清理不动 | 7、8、29、32 | 5.4 |
| DEC-10 | P5 算法列表以 `device_resource` 为准；不再用 `equipment_camera.resource_id` 关联 AI | 18、38 | 2 接口 16 |
| DEC-11 | P5 仅非客流算法开放启停；客流算法置灰；后端补 `checkCameraPermission` 与未配置空指针保护 | 18、23、38 | 2 接口 19、4.3 |
| DEC-12 | P5 三入口恢复；`equipmentId = equipment_camera.id`；保存二次确认、顺序下发、失败重载回滚 | 18、23 | 2 接口 18/19 |
| DEC-13 | 新建 `/report` 模块；PC 一级菜单“经营报表”8 项 | 4–11 | 2 接口 4–11 |
| DEC-14 | 区域对比只占位；店铺对比 A vs B 1:1；默认区间近 31 天 | 9、10、24 | 2 接口 9/10 |
| DEC-15 | 月/年报含告警：总数、日均、排队/重点区域两类计数与占比、日趋势 | 7、8、32 | 2 接口 7/8 |
| DEC-16 | APP 合并 5 页：总览、周期报表、店铺对比、区域占位、节假日 | 24、26 | 2 接口 4–11 |
| DEC-17 | 分析语句后端返回 `code + text`；24 编码 / 13 规则 | 15、25、26、35 | 2 接口 14 |
| DEC-18 | 大屏模式隐藏公告条 + 公告弹窗，三个首页统一 | 36 | 2 接口 20 |
| DEC-19 | 思源黑体 Regular / Medium 两个 WOFF2 子集，PC + APP 全局，保留 PingFang 兜底 | 37 | — |
| DEC-20 | 本期不做导出；评分 <65 统一用“偏弱” | 12、35 | 3.3 |

### 9.2 阻塞项状态更新

| 原编号 | 新状态 | 依据 |
|---|---|---|
| 6.1 区域对比 | **已关闭** | 仅占位（DEC-14） |
| 6.3 规范类验收 | **部分关闭** | 24 编码 / 13 规则逐条断言；文案由后端 `text` 统一 |
| 6.4 APP 建议文案 | **已关闭** | 不出现“建议…”；真实 APP 本无该文案 |
| 6.5 月/年告警模块 | **已关闭** | 本期含告警（DEC-15） |
| 6.7 Kafka 生产配置 | **仍开放** | 需运维确认，仅阻塞业务量验收 |
| 6.8 首条丢弃口径 | **已关闭** | 保持现状并注明（DEC-08） |
| 6.9 算法列表资源包 | **已关闭** | 改以 `device_resource` 为准（DEC-10） |
| 6.10 门店日汇总 | **已关闭（待 DDL 审批）** | 建表 + 快照 + 不回补（DEC-02/03） |
| 6.11 参考值边界 | **已关闭** | 按已有天数 + `sampleDays`（DEC-06） |
| 6.12 外部数据可用性 | **部分关闭** | 告警原始表有数据；`invade`、Kafka 生产仍待确认 |
| 6.13 对比窗口 | **已关闭** | 统一 31 天 + 1:1（DEC-14） |
| 6.14 企业写权限 | **已关闭** | 企业只读（DEC-01） |
| 6.15 报表导出 | **已关闭** | 本期不做（DEC-20） |
| 6.16 大屏公告 | **已关闭** | 隐藏条 + 弹窗（DEC-18） |
| 6.17 节假日配置 | **已关闭** | 新建年度配置表，初始化 2024–2026 |
| 6.18 分级文案 | **已关闭** | 统一“偏弱”（DEC-20） |
| 6.19 D3/模拟字段 | **已关闭** | 禁止进入出参 |

### 9.3 契约层影响

1. **P5**：接口 16 的数据源改为 `device_resource`；接口 19 仅对非客流算法开放，并补设备归属校验与 `aiConfigureDeviceVO == null` 保护。（已落实，2026-12-02）
2. **P1**：新增门店日汇总表（名称待技术设计确认）；不写历史；今日走实时查询，历史读汇总。
3. **P2**：新增门店告警日汇总表；历史查询时从 `ai_alarm_daily_stat` 聚合，受 180 天原始表清理限制。
4. **P3**：`/report/*` 由建议路径升级为确定路径；店铺对比出参改为 A/B 两店；区域对比仅占位；月/年报含告警。
5. **P4**：评分公式以 §3.3 定稿；不做历史回补；参考值按已有天数计算；`scoreGrade` 的 <65 文案统一“偏弱”。

### 9.4 门禁结论

- **P5 已实现**：抽屉 + 三入口 + 启停已落地，PC `eslint` / `build` 通过；后端 JDK8 clean compile 通过，待接口联调。
- **P1/P2 已实现**：测试库四张 report 表已创建；P3/P4 读取链路联调通过；T+1 原始数据聚合与 Kafka/`invade` 业务量待环境验收。
- **P3 已实现并完成接口联调**：`/report/overview`、`/report/period`、`/report/holiday`、`/report/store-compare`、`/report/area-compare` 在 test profile 下均 HTTP 200，overview 与 P4 快照逐字段一致。
- **P4 已实现并通过重跑实测**：同日重跑一致、上线日前/当日不生成、告警缺失不写半成品；P4 无 Controller，采用服务层探针验证，`listStoreScoreDaily` 结果与 P3 总览一致。
- **P6 依赖 P3/P4**；测试账号已具备，密码不落盘。

### 9.5 核实修正

1. `DeviceController` 的 `outflowList.setTotal(inflowList...)` 确有赋值错误，但 `processData` 未使用 `total`，而是重算，**当前响应不受影响**。降级为代码清理项，不阻塞 P1。
2. 三端均无经营报表实现，P3/P6 为新建模块，不是改造存量页面。
3. 全仓无节假日表/配置；`prototype/js/report-data.js` 的 2024–2026 数据仅为原型数据。
4. PC 全局字体为 PingFangSC，APP 无思源黑体；需求 37 需新增字体资源。
5. 门店主数据存在（`store` + `/store/list|page|search`）；`store_device_relation` 无生效/失效时间，无法按历史区间归属，故采用“汇总快照 + 不回溯”。
6. `changeConfigStatus` 无设备归属校验；未配置算法时 `getDetail` 返回 `null`，会在取 `points` 处空指针，必须双保护。
7. 原始告警保留 180 天且只清 `ai_alarm_info`；`ai_alarm_daily_stat` 不清理，但 backfill 也受 180 天限制。

---

## 10. P3 实现回写（2026-12-02）

> 本节记录接口 2、4–14 的实际落地状态；与第 2 章草案冲突时，以本节与 §9 决策为准。

| # | 接口 | 实际路径 | 状态 | 与草案差异 |
|---|---|---|---|---|
| 2 | 客流门店日汇总 | `GET /report/traffic/daily` | P1 已实现，待联调 | 一致 |
| 3 | 告警日统计（门店×日期×类型） | P2 数据底座已实现；报表层内嵌于 P3 查询，不单独扩展 `/aiReport/dailyStatPage` | 数据底座已实现 | 报表层读取 `report_store_alarm_daily`，不改存量接口 |
| 4 | 报表总览 | `GET /report/overview` | P3 已实现，待联调 | 出参以扁平字段返回，含 `sampleDays30/90`、`realtimeDynamics[]`、`analysis[]` |
| 5 | 日报 | `GET /report/period?period=day` | P3 已实现，待联调 | 逐小时字段为 `hourlyInflow/hourlyOutflow`；比对对象 `compare` |
| 6 | 周报 | `GET /report/period?period=week` | P3 已实现，待联调 | `workdayWeekend` 对象；完整周返回，缺失日为 `null` |
| 7 | 月报 | `GET /report/period?period=month` | P3 已实现，待联调 | `segmentRhythm`、`monthTarget`、`monthAchieveRate`；含告警（DEC-15） |
| 8 | 年报 | `GET /report/period?period=year` | P3 已实现，待联调 | `monthlySeries[]`、`quarterCompare[]`；含告警（DEC-15） |
| 9 | 店铺对比 | `GET /report/store-compare` | P3 已实现，待联调 | 入参 `storeAId/storeBId`（A/B 1:1，DEC-14），默认近 31 天；每店返回 `yoyInflowTotal/yoyPct`（对应草案 `compareYoY`）；越权 `forbidden=true` |
| 10 | 区域对比（占位） | `GET /report/area-compare` | P3 已实现，待联调 | `placeholder=true` + `entryHourlyInflow/Outflow` + `dependencies[]` |
| 11 | 节假日报表 | `GET /report/holiday` | P3 已实现，待联调 | `festivals[]`、`compareYoY`、`holidayHourlyInflow/workdayHourlyInflow`；配置表 `report_holiday_config` |
| 12 | 综合评分与分解 | 内嵌于接口 4–8、9 | P3 已内嵌（实时计算）；P4 已落日快照 | `report_store_score_daily` 持久化 `flow_score/alarm_health_score/total_score/score_grade(+name)/alarm_grade(+name)/formula_version`，公式与 P3 共用 `ReportScoreCalculator` |
| 13 | 参考值查询 | 内嵌于接口 4–8 | P3 已内嵌（实时计算）；P4 已落日快照 | 快照持久化 `ref30/sampleDays30/histPeak/sampleDays90/monthTarget/monthAchieveRate`，供历史回看直接读取 |
| 14 | 分析语句 | 内嵌于各报表接口 `analysis[]` | P3 已实现 | 后端返回 `code/module/level/levelName/text/basis/rule`（DEC-17） |

> 周期接口统一入参为 `storeId + period(day/week/month/year) + date(周期锚点，缺省今天)`，不再分别使用 `weekStart/month/year`；返回的 `startDate/endDate` 为完整周期边界。

**落地文件**

- DDL：`docs/sql/V2.3.0_03_create_report_holiday_config.sql`
- 接口：`video_server/.../controller/ReportController.java`
- 服务：`ReportQueryService(Impl)`、`ReportScoreCalculator`、`ReportAnalysisService`、`ReportHolidayService(Impl)`、`ReportStoreAccessChecker`
- DTO/VO：`ReportOverviewQueryDTO`、`ReportPeriodQueryDTO`、`ReportHolidayQueryDTO`、`ReportStoreCompareQueryDTO`、`ReportAreaCompareQueryDTO` 及对应 VO

**验证状态**

- 已通过：Java 引用/方法签名人工核对、Mapper XML 结构核对、`report.data.start-date` 配置核对。
- JDK8 clean compile 已通过（修复 `ReportAnalysisService` 本地 `Grade` 与 `ReportScoreCalculator.Grade` 同名冲突）。
- 未执行：数据库联调；依赖 P1/P2 数据底座环境。

---

## 11. P4 实现回写（2026-12-02）

> 本节记录接口 12–13 的快照落地状态；与第 2 章草案冲突时，以本节与 §9 决策为准。

| # | 接口 | 实际落地 | 状态 | 与草案差异 |
|---|---|---|---|---|
| 12 | 综合评分与分解 | 内嵌于接口 4–8、9；T+1 落 `report_store_score_daily` | P3 实时计算仍保留；P4 快照已实现，待联调 | 快照除草案字段外增加 `score_grade_name/alarm_grade_name`（等级文案）与 `sample_days30/90` |
| 13 | 参考值查询 | 内嵌于接口 4–8；T+1 落 `report_store_score_daily` | P3 实时计算仍保留；P4 快照已实现，待联调 | 快照持久化 `ref30/sampleDays30/histPeak/sampleDays90/monthTarget/monthAchieveRate` |

**落地文件**

- DDL：`docs/sql/V2.3.0_04_create_report_store_score_daily.sql`
- 实体/Mapper：`ReportStoreScoreDailyEntity`、`ReportStoreScoreDailyMapper` + `resources/mapper/ReportStoreScoreDailyMapper.xml`
- 服务：`ReportScoreService(Impl)`（`aggregateByDate`、`listStoreScoreDaily`）
- 任务：`ReportStoreScoreDailyTask`（01:40，`executeRange` 支持手工重跑）
- 计算：复用 `ReportScoreCalculator`，与 P3 同源

**口径与验证**

1. 快照唯一键 `(store_id, stat_date)`，`ON DUPLICATE KEY UPDATE` 幂等；同一日期重跑结果一致。
2. 参考值窗口 `[statDate-30/90, statDate-1]`，按已有天数计算并写 `sample_days30/90`；0 天为 `null`。
3. 评分与分级：`flow_score` 50–100、`alarm_health_score` 40–100、`total_score` 60%/40%；任一依赖为空则对应字段为 `null`。
4. 月度目标取当月 1 日 `ref30 × 当月天数`；达成率为当月累计进入 ÷ 目标，保留 1 位小数；目标为空则 `null`。
5. 只处理 `[report.data.start-date, 今天-1]`，不做历史回补；`@Transactional` 保证失败不落半成品，P1/P2 当日汇总整体缺失时跳过。
6. 已通过：Java 引用/方法签名、Mapper XML 结构、配置复用静态核对；JDK8 clean compile 通过。未执行：数据库联调。
