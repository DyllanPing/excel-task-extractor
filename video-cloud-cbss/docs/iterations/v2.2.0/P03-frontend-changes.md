# v2.2.0 巡店变更：前端对接说明

日期：2026-10-16。范围：现场按门店巡店、远程多摄像头共用 sessionId、历史与计次调整。本文依据当前工作区实际接口编写；请求/响应中的 ID、URL、时间和分值均为示例，不代表真实环境数据。

联调状态：代码已编译，38 项相关单元测试通过；真实 API 与数据库落库验收尚未完成。最近一次只读检查发现测试库缺少 `inspection_record.session_id`，需后端完成字段迁移并运行新版服务后联调。迁移文件见 [v2.2.0_inspection_session.sql](../../sql/v2.2.0_inspection_session.sql)。

## 1. 前端需要改什么

| 位置 | 变更 |
|---|---|
| 两种巡店的提交参数 | 新增必填 `sessionId`，单摄像头也要传 |
| 现场巡店 | 选门店后直接签到、加载完整模板；取消选摄像头、视频区和“关联点检类型”入口 |
| 现场提交页 | 总结、店长签名、巡店人签名、签退照片四项齐全；同时必须已有签到照片 |
| 远程巡店 | 同一次可选择同店多台摄像头；各自加载关联项、各调用一次原提交接口，共用 `sessionId` |
| 未检查提示 | 提交前显示“未检查 N 项，按合格计分”，不强制逐项填写 |
| 不适用记忆（2026-10-22 补充） | 模板项新增 `lastStatus`；不适用项排到所属类型末尾，远程按门店+摄像头、现场按门店记忆 |
| 记录列表/详情 | 接收新增 `sessionId`；现场 `equipmentId`、`equipmentName` 为 `null`，展示门店来源 |
| 次数与评分 | 使用统计接口返回值，不能用摄像头明细条数代替巡店次数 |

继续使用现有模板、提交、历史接口。当前没有 `/start`、`/preview` 或独立的巡店分组列表/详情接口。

## 2. 公共约定和 sessionId

- 请求携带既有 `authToken` 请求头；POST JSON 使用 `Content-Type: application/json`。仍按响应体 `code` 判断结果，`200` 为成功，业务错误通常为 `500`，认证失效按既有 `401` 流程处理，不能只看 HTTP 200。
- 企业管理员 `admin` 和巡检员 `inspector` 可提交；门店员工 `store_manager` 不展示巡店入口。巡检员可巡本企业所有门店，不等于可查看他人的完整历史记录。
- 需要切换身份时，先 `GET /identity/list`，取目标身份记录的 `id`，再 `POST /identity/switch`，JSON 为 `{"roleRecordId":"该身份记录ID"}`。身份应在开始巡店前确定，中途不要切换企业或操作人后继续使用原分组。
- `sessionId` 由客户端在进入一次新巡店时生成，类型为**正整数 Long，使用十进制字符串传输**，范围 `1` 至 `9223372036854775807`。不能直接传 UUID、带字母的字符串或小数；所有 ID 均按字符串保存和传递。
- 优先复用前端已有的唯一数字 ID 生成能力。若没有，需前后端约定可用的数字生成方式；单独使用 `Date.now()` 无法保证多客户端唯一，不把它当作保证唯一的方案。
- 同一次远程巡店：同企业、同操作人、同门店、`type=remote`，多个摄像头共用一个 `sessionId`。新一次巡店生成新 ID；重新渲染、切换摄像头和重试明确失败的请求时保留原 ID。
- 一次现场巡店只提交一条记录，使用独立 `sessionId`，不能和远程巡店共用。相同现场 `sessionId` 再次提交会被拒绝。
- 返回的 `data.id` 是**单条记录 ID**，`data.sessionId` 是**巡店分组 ID**。原记录详情、照片、工单仍使用各自原有的记录/点检项 ID，不能改传 `sessionId`。

## 3. 接口对照

路径为 Controller 路径，部署域名和既有网关前缀沿用前端现有配置。

| 方法与路径 | 用途与参数 | 本次变化 |
|---|---|---|
| `GET /inspection/remote/stores` | 获取远程巡店门店 | 沿用 |
| `GET /inspection/onsite/nearbyStores?lat=30.1&lng=120.1` | 按 GPS 距离排序门店；经纬度 WGS84，返回距离单位公里 | 仅管理员/巡检员可用；无经纬度门店不会出现在此列表中 |
| `GET /store/page?pageNum=1&pageSize=10` | 沿用门店分页选择；可用于无定位门店的选择 | 非本次新增；权限仍按既有身份处理 |
| `GET /store/pageInspectionCameras?storeId=20&pageNum=1&pageSize=10` | 获取该店可巡摄像头，`data.records[].equipmentId` 为摄像头 ID | 远程继续使用；现场不依赖此接口 |
| `GET /inspection/onsite/template?storeId=20` | 读取现场完整企业模板 | 只需 `storeId`，不再需要 `equipmentId` |
| `GET /inspection/remote/template?storeId=20&equipmentId=30` | 读取单摄像头关联模板 | 参数不变；多摄像头分别请求 |
| `POST /inspection/onsite/submit` | 保存一次现场巡店 | 新增必填 `sessionId`，不传 `equipmentId` |
| `POST /inspection/remote/submit` | 保存一台摄像头的巡店明细 | 新增必填 `sessionId`，仍传单个 `equipmentId`，不传摄像头数组 |
| `GET /inspectionRecord/page` | 记录分页，支持 `storeId`、`equipmentId`、`type`、`dateRange` 和分页参数 | 每条新增 `sessionId`；带 `equipmentId` 时只返回远程 |
| `GET /inspectionRecord/detail?id=50` | 单条巡店记录详情 | 新增 `sessionId`；现场设备字段为空；`id` 仍为记录 ID |
| `GET /inspectionRecord/homeStats` | 今日统计及最近记录 | `todayCount` 按分组去重；`recentRecords` 仍是最近 5 条明细 |
| `GET /inspectionRecord/pageStoreMonthly?month=2026-10&storeId=20&pageNum=1&pageSize=10` | 门店月评分 | `recordCount` 按分组去重；分值继续合计加权 |

现场无设备、设备未安装/未激活/已解绑均不影响现场巡店。附近门店列表缺少某门店时，不应据此认定该门店禁止现场巡店。

## 4. 现场巡店调用顺序

1. 确定管理员/巡检员身份，选择本企业门店，生成并保存本次 `sessionId`。
2. 拍照签到：照片包含时间、GPS、门店名称水印，沿用已有上传能力取得照片 URL，保存为 `signInPhotoUrl`。当前没有单独的后端签到保存接口，签到资料保存在本地草稿，最终一起提交。
3. 调用 `GET /inspection/onsite/template?storeId=20`。使用 `data.categories[].items[]` 渲染全部有效点检项，显示全屏列表，不展示视频区或摄像头关联配置。空模板或接口提示无有效项时阻止提交，并提示配置模板。
4. 现场点检：记录显式操作过的结果；尚未操作的项不放入 `items`，不要预先为所有项生成 `qualified`，否则会被后端计为“已检查”。
5. 进入确认页，显示未检查提示，完成巡店总结、店长签名、巡店人签名、拍照签退。上传照片及签名后获取 URL；四项齐全且已签到才允许提交。
6. `POST /inspection/onsite/submit`，成功后保存 `data.id` 和 `data.sessionId`，清理草稿，刷新门店历史/统计。

```json
{
  "sessionId": "202610160001",
  "storeId": "20",
  "type": "onsite",
  "duration": 125,
  "summary": "完成现场巡店，发现一项待整改",
  "signInPhotoUrl": "https://example.test/sign-in.jpg",
  "signOutPhotoUrl": "https://example.test/sign-out.jpg",
  "storeManagerSignUrl": "https://example.test/manager-sign.png",
  "inspectorSignUrl": "https://example.test/inspector-sign.png",
  "items": [
    {
      "itemId": "100",
      "status": "unqualified",
      "remark": "货架清洁需整改",
      "photoUrls": ["https://example.test/problem.jpg"]
    }
  ]
}
```

`equipmentId` 可以省略或传 `null`；不能传设备 ID。`duration` 传非负整数秒，展示时转为“X分X秒”，例如 `125` → `2分5秒`；后端未新增格式化时长字段。`summary` 及四个照片/签名 URL 不能为空或全空格。GPS、时间和门店名水印由前端生成，当前提交 DTO 没有独立 GPS 字段，后端只保存 URL，不验证图片水印内容。

## 5. 远程多摄像头调用顺序

1. 选择本企业门店 `20`，调用 `/store/pageInspectionCameras`，选择设备 `30`、`31`。一次巡店仅选同一门店的设备。
2. 为这一次巡店生成一个 `sessionId`，例如 `202610160002`，将各摄像头点检结果按 `equipmentId` 分开保存。
3. 对设备 `30` 调用 `/inspection/remote/template?storeId=20&equipmentId=30`；对设备 `31` 同样调用。每台只使用自己返回的有效项，不能把两台设备的项混成同一请求。
4. 完成点检/确认后，建议按设备逐个提交原接口，共用 `sessionId`。前端只在所有选中设备均提交成功后显示整次完成；这属于前端判断，没有后端“结束巡店”接口。

第一个请求：`POST /inspection/remote/submit`。

```json
{
  "sessionId": "202610160002",
  "storeId": "20",
  "equipmentId": "30",
  "type": "remote",
  "duration": 90,
  "items": [{"itemId": "100", "status": "qualified"}]
}
```

第二个请求：仍为 `POST /inspection/remote/submit`。

```json
{
  "sessionId": "202610160002",
  "storeId": "20",
  "equipmentId": "31",
  "type": "remote",
  "duration": 120,
  "items": []
}
```

上述示例假设设备 `30` 关联项 `100`；应替换成模板真实返回的 ID。`items: []` 合法，普通遗漏项按合格计分，上次为不适用的遗漏项继续保持不适用。两条请求分别返回不同记录 ID，共享同一个分组 ID。

**部分失败与重试：** 每台设备独立事务，设备 `30` 成功后，设备 `31` 失败不会撤销设备 `30`。保留已成功结果，重试明确失败的设备时使用原 `sessionId`。第一台成功后，统计已计入这次巡店，不会等待剩余设备完成。

**超时不等于失败：** 超时或断网时保留原分组 ID，不要生成新 ID整组重发。通过门店/摄像头记录分页核对 `sessionId`、`equipmentId` 和真实记录 ID，注意加载后续页；确认已有记录后按已保存处理。相同分组、相同摄像头重发会返回“该摄像头已提交，请勿重复提交”，不会返回原成功结果。现场重复提交也会拒绝，需核对门店历史。

## 6. 点检项、预览和上次结果

| 字段 | 提交规则 |
|---|---|
| `items` | 必传数组，可为空；每项只出现一次 |
| `items[].itemId` | 取模板项的 `id`，字符串传递 |
| `items[].status` | 必填，取下表四个状态之一 |
| `items[].remark` | 可选问题描述 |
| `items[].photoUrls` | 可选 URL 数组；每个元素不能是 `null` 或空白 |

| status | 含义 | 后端计分 |
|---|---|---|
| `qualified` | 合格 | 本项满分 |
| `unqualified` | 不合格 | 0 分，仍计入满分 |
| `deducted` | 减分 | 满分减去满分的一半（扣除数向下取整）；5 分项得 3，1 分项得 1 |
| `not_applicable` | 不适用 | 不计入得分与满分 |

前端提交前可依据模板预览分数，最终以提交响应为准。不要依赖上传 `score`、`totalScore`、`checkedCount`、`totalCount`、`itemScore`、`actualScore`、`itemName`、`itemStandard` 等字段决定结果，后端会按模板和状态计算并保存快照。

提示中按合格处理的未检查数 = 当前模板有效项数 − 显式结果项数 − 未改选的记忆不适用项数（这三部分不重复计算）。远程先按每台计算，再汇总提示；相同点检项出现在两台摄像头时属于两份检查，不能按 `itemId` 全局去重。提交前显示“未检查 N 项，按合格计分”。普通遗漏项保存为合格，记忆不适用项保存为不适用；两者都不增加 `checkedCount`。

模板项中的 `lastQualified` 保持兼容：上次为 `unqualified` 时返回 `false`，其他状态或无历史时返回 `true`。完整的上次状态使用新增 `lastStatus`，不要用 `lastQualified=true` 判断上次为合格。

### 6.1 不适用项排序与默认选中（2026-10-22）

接口仍为 `GET /inspection/remote/template?storeId=20&equipmentId=30` 和 `GET /inspection/onsite/template?storeId=20`，`data.categories[].items[]` 新增字段：

| 字段 | 类型 | 含义 |
|---|---|---|
| `lastStatus` | String/null | 最近一次已完成巡店中该项的状态，取 `qualified/unqualified/deducted/not_applicable`；无记录或该项无历史为 `null` |

- 远程：按当前企业、门店、摄像头、`remote` 查询最近记录；现场：按当前企业、门店、`onsite` 查询，不带摄像头维度。均不按巡店人隔离，时间相同按记录 ID 倒序取最新一条，两种巡店互不影响。
- `lastStatus=not_applicable` 时，下次巡店默认选中“不适用”。其他历史状态仅用于上次结果展示，不自动选中为本次结果。
- 后端已将上次不适用项移至各自 `categories[].items` 末尾，同组内保持原模板顺序，不移动分类、不修改模板 `sortOrder` 或分值。前端直接按返回数组顺序展示，不能再单独按 `sortOrder` 覆盖它。
- 本次点击“不适用”时，前端即时将该项移至所属类型末尾；改选其他状态后，按原模板 `sortOrder`、`id` 恢复其在普通项中的顺序。不跨类型移动。
- 仅默认继承、未被用户改选的不适用项可从提交 `items` 中省略，后端会保留 `not_applicable`，不计入得分、满分或本次 `checkedCount`。用户显式改选后传对应状态，最新提交会覆盖原记忆。不要为默认继承项批量构造显式结果，否则会增加已检查数。
- 记忆以成功提交记录为准；未提交草稿不会影响下一次巡店。模板新增项无历史时不默认选中；已失效/未关联项不返回。

模板项局部示例：

```json
{
  "id": "100",
  "categoryId": "10",
  "score": 5,
  "sortOrder": 1,
  "lastQualified": true,
  "lastStatus": "not_applicable"
}
```

当前没有开始时模板冻结：读取模板后若管理员改动模板，提交按提交时有效模板校验。收到项失效错误后重新获取模板、提示用户核对，保留仍有效的草稿结果。

## 7. 返回字段、历史与统计

提交响应结构仍是单条记录，下面为现场提交的局部响应示例（省略其他既有字段）：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": "50",
    "sessionId": "202610160001",
    "storeId": "20",
    "equipmentId": null,
    "equipmentName": null,
    "type": "onsite",
    "score": 95,
    "totalScore": 100,
    "checkedCount": 1,
    "totalCount": 20,
    "duration": 125,
    "status": "completed"
  }
}
```

- 门店历史：`GET /inspectionRecord/page?storeId=20&pageNum=1&pageSize=10`；不传 `type` 可查询两种类型，传 `type=onsite` 只看现场。既有角色可见范围继续有效。
- 摄像头历史：`GET /inspectionRecord/page?storeId=20&equipmentId=30&pageNum=1&pageSize=10`，只显示远程；同时传 `type=onsite` 会报错。现场记录和照片显示门店来源，不展示空摄像头占位名称。
- `/inspectionRecord/page` 的 `total` 是明细条数，多摄像头会返回多行，**没有改成一次巡店一行**。前端若在当前页面按 `sessionId` 合并，不能据此推断分组已完整加载，也不能把单页去重数量当成分页总数；当前没有按分组分页或按 `sessionId` 查询整组接口。
- `/homeStats.todayCount` 是去重巡店次数；`recentRecords` 仍为最近 5 条明细，可能多条属于同一次。`todayAvgScore` 仍为每条记录得分的整数平均值，不是门店月得分率；`todayProblemCount` 仍为明细不合格数之和。
- 月评分：`recordCount` 为去重次数；得分率 `scoreRate = scoreSum / totalScoreSum × 100`，按总满分加权；覆盖率 `coverageRate = min(recordCount / 月目标次数 × 100, 100)`，综合分 `compositeScore = 得分率 × 70% + 覆盖率 × 30%`，后端最终取整。比例字段为百分数值，例如 `80` 表示 `80%`，前端不要再乘 100；总满分为 0 时得分率按 0 处理。
- 同一远程分组两台设备合计得分 `40+90`、满分 `50+100`，这次计数为 1，合计得分率为 `130/150`，不能用两台得分率的等权平均代替。

## 8. 错误处理与联调检查

| 情况 | 实际错误消息或行为 | 前端处理 |
|---|---|---|
| 缺少 sessionId / 非正整数 | `sessionId不能为空` / `sessionId必须为正整数` | 检查分组ID生成和草稿保存 |
| 远程未选摄像头 | `摄像头不能为空` | 先完成设备选择 |
| 现场携带设备ID | `现场巡店无需摄像头` | 移除现场设备参数 |
| 现场确认资料不全 | `请完成签到、巡店总结、店长签名、巡店人签名和拍照签退` | 定位并补齐缺项 |
| 分组被其他门店/操作者/类型使用，或现场重复提交 | `sessionId已用于其他巡店，请使用新的sessionId` | 先核对历史和当前身份；仅真正发起新一次巡店时生成新ID |
| 相同分组重复摄像头 | `该摄像头已提交，请勿重复提交` | 核对真实记录，避免重复提交 |
| 无模板 / 模板无有效项 | `无有效巡店模板` / `无有效点检项，请配置模板` / `无有效点检项，请配置企业当前模板` | 禁止提交并提示管理员配置 |
| 点检项失效 / 重复 / 非法状态 | `点检项不属于本次巡店模板` / `点检项不能重复提交` / `未知点检状态` | 重取模板或修正请求，不能直接忽略失败 |
| 权限或设备失效 | 业务失败，使用服务端 message | 停止当前提交并核对身份、门店和设备权限 |

联调至少逐项核对：

1. 无摄像头门店可完成现场巡店；记录、问题照片及关联工单仍可追溯门店，设备来源为空。
2. 现场逐个缺少签到/总结/两签名/签退时均拦截；未检查提示排除默认继承的不适用项，不能直接用 `totalCount-checkedCount` 作为按合格处理的项数。
3. 同店两台摄像头使用同一 `sessionId` 提交，各有记录 ID，月/今日次数只增加 1；不同巡店使用不同分组。
4. 第二台明确失败时第一台保留成功；超时、重复点击及重复摄像头不产生重复记录，前端可恢复已成功状态。
5. 摄像头历史仅远程，门店历史可看现场；门店员工没有巡店入口，非法身份提交失败。
6. 同店不同摄像头、不同门店及不同巡店类型分别记忆；不适用项只在所属类型内后移。默认继承不增加已检查数，改选合格后下一次不再默认不适用。

2026-10-22 不适用记忆补充验证：`InspectionSubmissionTest` 共 25 项通过，包含两种巡店的分类内排序、无历史、遗漏项继承、显式覆盖及历史查询维度检查。使用本机 JDK 8，命令如下；实际前端点击交互及真实数据库联调未执行：

```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk1.8.0_281'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
mvn -o -pl video_server -am test '-Dtest=InspectionSubmissionTest' '-Dsurefire.failIfNoSpecifiedTests=false' '-Dmaven.test.dependency.excludes=org.springframework:spring-test'
```

排除 `spring-test` 仅用于兼容项目已有 `spring-test:RELEASE` 与 JDK 8 的冲突，不修改依赖。复用既有巡店记录作为记忆来源，无新增表或数据库迁移。

已知边界：当前统计仍按各记录 `createTime` 筛选日期。同一分组跨日/跨月分别提交会进入各自日期/月的统计，跨日/跨月归属未解决；不能宣称一次分组永远只进入一个统计周期。旧测试数据未重置，旧记录可能没有 `sessionId`，显示时按独立记录处理，不能把多个空 ID 合成一组。真实 API、落库回滚与并发验收仍待完成。
