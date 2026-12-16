# P04 门店评分卡片：前端对接说明

日期：2026-10-23。依据当前后端代码整理；示例数据仅用于说明。新增字段已完成编码，12项相关自动化测试通过，真实接口尚未复验；联调服务须运行包含本次修改的代码。

## 请求

`GET /inspectionRecord/pageStoreMonthly`

沿用项目请求封装、API基础地址和 `authToken` 请求头。GET使用查询参数，不发送JSON请求体。

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| month | string | 条件必填 | 指定月份，严格为 `yyyy-MM`；未传 dateRange 时必填 |
| dateRange | string | 否 | `month` 本月、`week` 本周、`today` 今天、`all` 全部时间 |
| storeId | string | 否 | 门店ID，不传则分页查询当前身份有权门店 |
| pageNum | number | 否 | 默认1，必须大于0 |
| pageSize | number | 否 | 默认10，范围1～100 |

指定月份：`/inspectionRecord/pageStoreMonthly?month=2026-10&pageNum=1&pageSize=10`

本月：`/inspectionRecord/pageStoreMonthly?dateRange=month&pageNum=1&pageSize=10`

历史月份选择器仅传 `month`；快捷时间选择器仅传 `dateRange`。两者同时传入时 dateRange 决定查询范围，但 month 若存在仍须通过格式校验。时间按 Asia/Shanghai 计算，本周从周一开始，结束边界不包含在内。

## 返回与卡片字段映射

统一响应 `code=200` 才是业务成功；读取 `data.records`。分页元信息为 `data.total/size/current/pages`。ID按字符串保存、传递，不能转成JavaScript Number。

| 字段 | JSON类型 | 页面展示 | 含义 |
|---|---|---|---|
| storeId | string | 门店标识 | 用于卡片key、门店筛选 |
| storeName | string/null | 门店名称 | 空值展示 `—` |
| region | string/null | 区域 | 门店区域名称，如“华中区”；空值展示 `—` |
| lastInspectionTime | string/null | 最近巡店 | 当前时间筛选和角色可见范围内，已完成巡店记录的最近创建时间；格式 `yyyy-MM-dd HH:mm:ss`，北京时间，无记录返回 `null`，展示 `—` |
| recordCount | number | 巡店次数 | 同一session的多摄像头记录只计一次；旧记录没有session时按记录ID计次 |
| targetCount | number | 规定次数 | 实际月目标配置，默认8；使用返回值，不写死8 |
| coverageRate | number | 巡店覆盖率 | 次数÷目标×100，上限100 |
| scoreRate | number | 得分率 | 累计得分÷累计满分×100，上限100，满分0时返回0 |
| scoreSum | number | 累计得分的分子 | 与 totalScoreSum 拼成 `674/704` |
| totalScoreSum | number | 累计得分的分母 | 不适用项不计入满分 |
| compositeScore | number | 综合评分 | 后端基于未舍入比例计算：得分率×70%＋覆盖率×30%，最终四舍五入到整数 |
| problemCount | number | 问题项数 | 不合格项＋扣分项，不含不适用项 |
| qualifiedRate | number | 合格率 | 合格数÷（合格数＋不合格数＋扣分数）×100，分母0返回0 |
| qualifiedCount | number | 可选辅助字段 | 适用项中的合格项合计；卡片无需额外展示 |

三个百分比已经是0～100的数值，不要再乘100；页面使用四舍五入显示整数百分比。返回最多16位小数。综合评分直接展示返回值，不要用页面已舍入的百分比重新计算。

得分、满分及项目数量汇总所有可见明细；仅巡店次数按session去重。合格项包含后端按现有提交规则将未检查项默认判为合格的部分，不能改用 checkedCount 作为合格率分母。

## 响应示例

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1792728000000,
  "data": {
    "records": [
      {
        "storeId": "20",
        "storeName": "长沙果多美",
        "region": "华中区",
        "lastInspectionTime": "2026-10-15 09:42:20",
        "recordCount": 5,
        "targetCount": 8,
        "scoreSum": 674,
        "totalScoreSum": 704,
        "qualifiedCount": 125,
        "problemCount": 8,
        "qualifiedRate": 93.9849624060150376,
        "scoreRate": 95.7386363636363636,
        "coverageRate": 62.5000000000000000,
        "compositeScore": 86
      }
    ],
    "total": 1,
    "size": 10,
    "current": 1,
    "pages": 1
  }
}
```

对应卡片：长沙果多美／华中区；巡店5次／规定8次；覆盖率63%；得分率96%；累计674/704；综合86；问题8项；合格率94%。

前端可复用以下格式化逻辑（兼容请求封装将计数字段保留为数字字符串的情况）：

```js
const percentText = value => `${Math.round(Number(value ?? 0))}%`
// percentText(row.coverageRate) / percentText(row.scoreRate) / percentText(row.qualifiedRate)
// 累计得分：`${row.scoreSum ?? 0}/${row.totalScoreSum ?? 0}`
// 综合评分：row.compositeScore，直接展示。
```

## 权限、空态与联调检查

- 企业管理员统计当前企业；巡检员只统计本人记录；门店员工只看当前身份门店、且仅统计当前获派工单关联的巡店记录。无需传企业ID、巡检员ID或员工ID，后端从登录身份取得；身份切换后刷新列表并重置页码。
- 仅统计未删除、completed状态的remote/onsite记录。有权但无记录的门店仍返回一行：次数、累计分数、问题数和各评分为0，规定次数保留配置值；`records=[]` 展示列表空态，`region=null` 仅表示没有配置区域。
- 切换月份、快捷时间或门店时回到第1页。请求失败展示既有业务错误信息；认证失效沿用登录流程，不能把错误响应当作零分数据。
- 本轮没有增加区域筛选、名称搜索或自定义排序参数，不应向此接口传入未定义筛选条件。
- 时间快捷项仍使用同一个月目标 targetCount，包括week/today/all；前端不得自行改成周目标、日目标或按月份数乘目标。
- 联调核对：截图示例的百分比及综合分；无记录门店；全不适用（合格率0、满分0）；扣分项加入问题数且降低合格率；多摄像头一次巡店仅计一次、得分和项目数仍累加；切换身份后数据范围随之变化。
