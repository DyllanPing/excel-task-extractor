# AI 预警市监局推送 —— 前端对接接口文档

> **生成日期**：2026-07-01
> **服务地址**：`http://localhost:9900`
> **所属迭代**：1.8.1 延后子迭代（AI 预警市监局推送）
> **依据**：`docs/requirements-ai-warning.md`、`docs/tasks-ai-warning.md`（A-17 / A-18）

---

## 通用规范

### 统一响应格式 `ResponseResult<T>`

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1721468800,
  "data": {}
}
```

| code | 含义 |
|:---:|------|
| 200 | 成功 |
| 401 | 未认证/登录失效，跳转登录页 |
| 500 | 失败，弹窗提示 message |

### 基础约定

- 除 `/login/**`、`/misreport/**`、`/openApi/**`、`/region/regionTree` 外，所有接口需在请求头携带 `token`（由 `/login/loginCaptcha` 返回值获得，Shiro `CustomerTokenFilter` 处理）。
- 前后端同域部署，前端无需拼接域名，接口路径以 `/` 开头即可。
- 所有 Long 类型 ID（雪花算法）在 JSON 响应中已通过 `@JsonFormat(shape = STRING)` 转字符串，前端按字符串处理。
- 时间字段统一格式 `yyyy-MM-dd HH:mm:ss`。
- 接口分页统一使用 `pageNum` / `pageSize`，响应统一返回 `records` / `total` / `size` / `current` / `pages`。

### 枚举值速查

| 枚举字段 | 含义 | 可选值 |
|---------|------|--------|
| `pushStatus` | 推送状态 | `0`-待推送 / `1`-推送中 / `2`-推送成功 / `3`-推送失败 |
| `syncStatus` | 市监局同步状态 | `0`-未同步 / `1`-已同步 |
| `pushMethod` | 推送方式 | `0`-未配置 / `1`-立刻推送 / `2`-人工多选 |
| `deleteSyncStatus` | 删除同步状态 | `0`-待同步 / `1`-同步中 / `2`-同步成功 / `3`-同步失败 |
| `logType` | 日志类型（仅日志接口） | `1`-推送 / `2`-删除同步 |

> 列表渲染时优先使用响应中的 `xxxDesc` 字段（已国际化文案），避免前端硬编码。

### 权限模型

| 角色 | AI 预警 (`/supervisor/warning`) | 推送方式配置 (`/admin/push-config`) |
|------|------|------|
| Admin（管理员） | 全量数据 | 全量地市区县 |
| 地市管理员 | 仅下属区县数据 | 仅下属区县 |
| 区县管理员 | 仅本区县数据 | 仅本区县 |
| 巡检员/门店员工 | 不可访问 | 不可访问 |

后端通过 `SessionUserUtils.getUser()` 取当前用户，依据 `regionId` + `RegionService` 解析下属区县，对 `equipment_camera.area_code` 做权限筛选（前端无需传区域权限标识）。

---

## 一、AI 预警管理 `/supervisor/warning`

> 对应需求 F-05 ~ F-10，前端页面路径 `/supervisor/warning`。

### 1.1 预警分页列表

| 项目 | 内容 |
|------|------|
| 说明 | 管理员/地市视角的 AI 预警分页查询，含推送状态、同步状态、删除同步状态、设备/算法名称 |
| 方法 | **GET** |
| 路径 | `/supervisor/warning/page` |
| 权限 | Admin / 地市 / 区县 |

**Query 参数**：

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|:---:|--------|------|
| pageNum | Integer | 否 | 1 | 页码 |
| pageSize | Integer | 否 | 10 | 每页条数 |
| regionId | String | 否 | - | 区域ID筛选（点击地市树节点时传入，6位编码，支持4位/6位双格式匹配） |
| equipmentName | String | 否 | - | 设备名称模糊搜索 |
| algorithmId | Integer | 否 | - | 告警类型（算法ID） |
| pushStatus | Integer | 否 | - | 推送状态：0/1/2/3 |
| startTime | String | 否 | - | 起始时间 `yyyy-MM-dd HH:mm:ss` |
| endTime | String | 否 | - | 结束时间 `yyyy-MM-dd HH:mm:ss` |
| alarmStatus | List&lt;Integer&gt; | 否 | - | 告警状态多选，可传多个，如 `alarmStatus=0&alarmStatus=1` |

**响应 data**：

```json
{
  "records": [
    {
      "id": "1234567890",
      "equipmentName": "朝阳旗舰店-门口摄像头",
      "equipmentCode": "34020000001110000001",
      "imageUrl": "https://oss.xxx.com/alarm/2026/07/01/xxx.jpg",
      "algorithmId": 5,
      "algorithmName": "厨师帽检测",
      "alarmContent": "厨师帽检测告警",
      "alarmTime": "2026-07-01 10:23:45",
      "pushMethod": 1,
      "pushMethodDesc": "立刻推送",
      "syncStatus": 1,
      "syncStatusDesc": "已同步",
      "pushStatus": 2,
      "pushStatusDesc": "推送成功",
      "deleteSyncStatus": 0,
      "deleteSyncStatusDesc": "待同步"
    }
  ],
  "total": 100,
  "size": 10,
  "current": 1,
  "pages": 10
}
```

**字段说明**：

| 字段 | 类型 | 说明 |
|------|------|------|
| id | String | 告警主键（雪花ID转字符串） |
| equipmentName | String | 设备名称（JOIN `equipment_camera.name`） |
| equipmentCode | String | 设备编号（`equipment_camera.channel_id`） |
| imageUrl | String | 告警图片URL（由 `bucketName` + `imageName` 拼装，等价于 `/alarm/page` 接口返回的图片地址） |
| algorithmId | Integer | 算法ID |
| algorithmName | String | 告警类型名称（JOIN `ai_algorithm.algorithm_name`） |
| alarmContent | String | 告警内容描述 |
| alarmTime | String | 告警发生时间 |
| pushMethod | Integer | 推送方式：0-未配置 / 1-立刻推送 / 2-人工多选 |
| pushMethodDesc | String | 推送方式文案 |
| syncStatus | Integer | 市监局同步状态：0-未同步 / 1-已同步 |
| syncStatusDesc | String | 同步状态文案 |
| pushStatus | Integer | 推送状态：0/1/2/3 |
| pushStatusDesc | String | 推送状态文案 |
| deleteSyncStatus | Integer | 删除同步状态：0/1/2/3 |
| deleteSyncStatusDesc | String | 删除同步状态文案 |

> **区域筛选说明**：后端通过 `equipment_camera.area_code IN (regionIds)` 筛选（命中 `idx_area_code` 索引），不冗余字段到告警表。前端传 `regionId` 即可，后端自动解析双格式（4位/6位）。

---

### 1.2 手动推送预警（单条/批量）

| 项目 | 内容 |
|------|------|
| 说明 | 将待推送预警手动推送到市监局。支持单条和批量。**人工多选模式（pushMethod=2）** 下使用 |
| 方法 | **POST** |
| 路径 | `/supervisor/warning/push` |
| Content-Type | `application/json` |
| 权限 | Admin / 地市 |

**请求体**：

```json
{
  "alarmIds": ["1234567890", "1234567891"]
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| alarmIds | List&lt;String&gt; | 是 | 预警ID列表，不能为空 |

**响应**：

```json
{ "code": 200, "message": "success", "data": "推送任务已提交" }
```

**业务规则**：
- 异步执行，调用 `AlarmPushAsyncTask.pushToSupervisor(alarmId)`。
- 推送失败自动重试（最多3次，间隔 5s/15s/30s）。
- 推送过程中实时更新 `pushStatus`：0→1→2/3。
- 推送成功后 `syncStatus` 更新为 `1`。
- 推送日志写入 `alarm_push_log`（`log_type=1`）。

---

### 1.3 删除预警并同步市监局（单条/批量）

| 项目 | 内容 |
|------|------|
| 说明 | 删除预警，同时异步调用市监局 `deleteRiskIdentityInfo` 同步删除 |
| 方法 | **DELETE** |
| 路径 | `/supervisor/warning/delete` |
| Content-Type | `application/json` |
| 权限 | Admin / 地市 |

**请求体**：

```json
{
  "alarmIds": ["1234567890", "1234567891"]
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| alarmIds | List&lt;String&gt; | 是 | 预警ID列表，不能为空 |

**响应**：

```json
{ "code": 200, "message": "success", "data": "删除任务已提交" }
```

**业务规则**：
- **本地逻辑删除先执行**：`ai_alarm_info.delete_status = 1`，同时设置 `delete_sync_status = 1`（同步中）。
- **删除同步异步执行不阻塞**：调用 `AlarmPushAsyncTask.deleteSyncToSupervisor(alarmId)`。
- 删除失败自动重试（最多3次，间隔 5s/15s/30s）。
- 成功：`delete_sync_status = 2`；失败：`delete_sync_status = 3`，写日志（`log_type=2`）。
- **批量删除前端需二次确认弹窗**。
- **权限校验**：操作预警需在当前用户管辖区域内（通过 JOIN 设备表 `area_code` 校验）。

---

### 1.4 重新推送失败的预警

| 项目 | 内容 |
|------|------|
| 说明 | 对 `pushStatus=3`（推送失败）的预警手动重新推送 |
| 方法 | **POST** |
| 路径 | `/supervisor/warning/retryPush` |
| Content-Type | `application/json` |
| 权限 | Admin / 地市 |

**请求体**：

```json
{
  "alarmId": "1234567890"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| alarmId | String | 是 | 单条预警ID，不能为空 |

**响应**：

```json
{ "code": 200, "message": "success", "data": "重新推送任务已提交" }
```

**业务规则**：
- 仅 `pushStatus=3` 的预警可重新推送（前端按状态控制按钮显隐）。
- 重置 `pushStatus=1`（推送中）后异步执行。

---

### 1.5 重新同步删除失败的预警

| 项目 | 内容 |
|------|------|
| 说明 | 对 `deleteSyncStatus=3`（删除同步失败）的预警手动重新同步 |
| 方法 | **POST** |
| 路径 | `/supervisor/warning/retryDeleteSync` |
| Content-Type | `application/json` |
| 权限 | Admin / 地市 |

**请求体**：

```json
{
  "alarmId": "1234567890"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| alarmId | String | 是 | 单条预警ID，不能为空 |

**响应**：

```json
{ "code": 200, "message": "success", "data": "重新同步任务已提交" }
```

**业务规则**：
- 仅 `deleteSyncStatus=3` 的预警可重新同步（前端按状态控制按钮显隐）。
- 重置 `deleteSync_status=1`（同步中）后异步执行。

---

### 1.6 导出预警 Excel

| 项目 | 内容 |
|------|------|
| 说明 | 按当前筛选条件导出 Excel，用于线下分析存档 |
| 方法 | **GET** |
| 路径 | `/supervisor/warning/export` |
| 权限 | Admin / 地市 |
| 响应类型 | `application/vnd.ms-excel`（流式下载） |

**Query 参数**：同 [1.1 预警分页列表](#11-预警分页列表)（无需 `pageNum` / `pageSize`，导出上限 10000 条）。

**响应**：二进制流，前端触发浏览器下载。建议文件名：`AI预警列表_yyyyMMddHHmmss.xlsx`。

**导出字段**：设备名称、设备编号、告警类型、告警内容、发生时间、推送方式、市监局同步、推送状态。

> **依赖**：EasyExcel 实现，嵌套对象已扁平化为字符串列。

---

### 1.7 推送日志查询（按告警ID）

> **[AI推断]**：需求 F-06 "推送日志可按告警ID查询" 未在 tasks-ai-warning.md 中独立列任务，前端如需展示日志详情，可调用以下接口（若后端未实现，请联系后端补全）。

| 项目 | 内容 |
|------|------|
| 说明 | 按告警ID查询推送/删除同步日志 |
| 方法 | **GET** |
| 路径 | `/supervisor/warning/pushLog` |
| 权限 | Admin / 地市 |

**Query 参数**：

| 参数 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| alarmId | String | 是 | 告警ID |

**响应 data**（List）：

```json
[
  {
    "id": "9990001",
    "alarmId": "1234567890",
    "logType": 1,
    "pushStatus": 2,
    "pushTime": "2026-07-01 10:23:50",
    "retryCount": 0,
    "errorMessage": null,
    "requestBody": "{...}",
    "responseBody": "{...}",
    "createTime": "2026-07-01 10:23:46"
  }
]
```

---

## 二、推送方式配置 `/admin/push-config`

> 对应需求 F-11、F-12，前端页面路径 `/admin/push-config`。

### 2.1 推送方式配置分页列表

| 项目 | 内容 |
|------|------|
| 说明 | 设备×算法维度的推送方式配置列表。仅返回**已推送市监局（`mclz_device_push_mapping.push_status=1`）且已配置算法（`ai_device_config.delete_status=0`）**的设备+算法组合 |
| 方法 | **GET** |
| 路径 | `/admin/push-config/page` |
| 权限 | Admin / 地市 / 区县 |

**Query 参数**：

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|:---:|--------|------|
| pageNum | Integer | 否 | 1 | 页码 |
| pageSize | Integer | 否 | 10 | 每页条数 |
| regionId | String | 否 | - | 区域ID筛选（地市树节点ID，6位编码） |
| equipmentName | String | 否 | - | 设备名称模糊搜索 |
| algorithmId | Integer | 否 | - | 算法ID筛选 |
| pushMethod | Integer | 否 | - | 推送方式筛选：1-立刻推送 / 2-人工多选 |

**响应 data**：

```json
{
  "records": [
    {
      "id": "8880001",
      "equipmentId": "501",
      "equipmentName": "朝阳旗舰店-门口摄像头",
      "algorithmId": 5,
      "algorithmName": "厨师帽检测",
      "regionName": "长沙市",
      "pushMethod": 1,
      "pushMethodDesc": "立刻推送"
    }
  ],
  "total": 50,
  "size": 10,
  "current": 1,
  "pages": 5
}
```

**字段说明**：

| 字段 | 类型 | 说明 |
|------|------|------|
| id | String | `ai_device_config.id`（雪花ID转字符串） |
| equipmentId | String | 设备ID |
| equipmentName | String | 设备名称（JOIN `equipment_camera.name`） |
| algorithmId | Integer | 算法ID |
| algorithmName | String | 算法名称（JOIN `ai_algorithm.algorithm_name`） |
| regionName | String | 区县名称（JOIN `equipment_camera.area_name`） |
| pushMethod | Integer | 推送方式：1-立刻推送 / 2-人工多选 |
| pushMethodDesc | String | 推送方式文案 |

> **列表数据前提**：行数据来自 `ai_device_config`，仅展示满足以下条件的设备+算法组合：
> 1. 设备已推送市监局：`mclz_device_push_mapping.push_status=1`
> 2. 算法配置未删除：`ai_device_config.delete_status=0`

---

### 2.2 变更推送方式（单条/批量）

| 项目 | 内容 |
|------|------|
| 说明 | 变更设备×算法组合的推送方式。**变更需二次确认** |
| 方法 | **POST** |
| 路径 | `/admin/push-config/updatePushMethod` |
| Content-Type | `application/json` |
| 权限 | Admin / 地市 / 区县 |

**请求体（单条变更）**：

```json
{
  "equipmentId": "501",
  "algorithmId": 5,
  "pushMethod": 2
}
```

**请求体（批量变更）**：

```json
{
  "configs": [
    { "equipmentId": "501", "algorithmId": 5, "pushMethod": 2 },
    { "equipmentId": "502", "algorithmId": 6, "pushMethod": 1 }
  ]
}
```

**字段说明**：

| 字段 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| equipmentId | String | 单条必填 | 设备ID（单条变更时使用） |
| algorithmId | Integer | 单条必填 | 算法ID（单条变更时使用） |
| pushMethod | Integer | 是 | 推送方式：1-立刻推送 / 2-人工多选（不能为 0） |
| configs | List&lt;ConfigItem&gt; | 批量必填 | 批量变更列表（与单条字段二选一） |

**ConfigItem 结构**：

| 字段 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| equipmentId | String | 是 | 设备ID |
| algorithmId | Integer | 是 | 算法ID |
| pushMethod | Integer | 是 | 推送方式：1 / 2 |

**响应**：

```json
{ "code": 200, "message": "success", "data": "变更成功" }
```

**业务规则**：
- **配置前提校验**（后端 `updatePushMethod` 内执行）：
  - 设备必须已推送市监局：`mclz_device_push_mapping` 中存在 `internal_device_id = equipmentId` 且 `push_status = 1` 的记录。
  - 设备必须配置了该算法：`ai_device_config` 表中存在 `equipment_id = equipmentId` AND `algorithm_id = algorithmId` AND `delete_status = 0` 的记录。
  - 不满足前提时返回 500，message 含具体原因（如"设备未推送市监局"或"设备未配置该算法"）。
- **同步更新告警**：变更后同步更新该设备+算法组合下**未推送告警**（`push_status=0`）的 `ai_alarm_info.push_method`。
- **权限校验**：Admin 全量；地市仅下属区县；区县仅本区县（通过 `equipment_camera.area_code` 校验）。
- 选择"人工多选"（`pushMethod=2`）后，该设备+算法组合下的预警需手动勾选推送。

---

## 三、辅助接口（复用现有）

### 3.1 地区树

| 项目 | 内容 |
|------|------|
| 说明 | 推送方式配置页左侧地市树，支持按地市名称模糊搜索 |
| 方法 | **GET** |
| 路径 | `/region/regionTree` |
| 权限 | anon（无需 token） |

> 复用现有接口，前端按需缓存。点击区域节点时取 `id` 作为 `regionId` 传给 [2.1](#21-推送方式配置分页列表) 或 [1.1](#11-预警分页列表)。

### 3.2 算法下拉列表

> **[AI推断]**：若现有 `/aiAlgorithm/list` 或类似接口存在则复用；若无请联系后端补全。用于预警列表/推送配置页的"告警类型"筛选下拉。

---

## 四、前端页面与接口映射

| 页面 | 功能模块 | 涉及接口 |
|------|---------|---------|
| `/supervisor/warning` | 预警列表 | 1.1 |
| | 行内：重新推送 | 1.4（仅 pushStatus=3 显示按钮） |
| | 行内：重新同步 | 1.5（仅 deleteSyncStatus=3 显示按钮） |
| | 顶部：批量推送 | 1.2（人工多选模式） |
| | 顶部：批量删除 | 1.3（二次确认） |
| | 顶部：导出 | 1.6 |
| | 行内：查看日志 | 1.7 |
| `/admin/push-config` | 左侧地市树 | 3.1 |
| | 配置列表 | 2.1 |
| | 行内：推送变更弹窗 | 2.2（单条） |
| | 顶部：批量推送变更 | 2.2（批量） |

---

## 五、状态流转图

### 5.1 推送状态 pushStatus

```
[新告警产生]
   │
   ├─ pushMethod=1（立刻推送）→ 1 推送中 ─┬─成功─→ 2 推送成功
   │                                      └─失败─→ 3 推送失败 ──[手动重推]─→ 1 推送中
   │
   ├─ pushMethod=2（人工多选）→ 0 待推送 ──[手动推送]──→ 1 推送中
   │
   └─ pushMethod=0（未配置）→ 0 待推送（不自动推送）
```

### 5.2 删除同步状态 deleteSyncStatus

```
[删除预警]
   │
   └─→ 1 同步中 ─┬─成功─→ 2 同步成功
                 └─失败─→ 3 同步失败 ──[手动重同步]──→ 1 同步中
```

### 5.3 市监局同步状态 syncStatus

```
[推送成功] ──→ syncStatus=1（已同步）
[其他]     ──→ syncStatus=0（未同步）
```

---

## 六、注意事项

1. **雪花ID前端按字符串处理**，避免精度丢失。
2. **批量操作前端需二次确认**：批量删除、批量推送变更均需弹窗二次确认。
3. **按钮显隐规则**：
   - "重新推送"按钮：仅 `pushStatus=3` 显示
   - "重新同步"按钮：仅 `deleteSyncStatus=3` 显示
   - "批量推送"按钮：仅当前列表存在 `pushStatus=0` 的记录时启用
4. **导出上限**：10000 条，超出时前端提示"导出数据量过大，请缩小筛选范围"。
5. **人工多选模式**：`pushMethod=2` 下，预警需手动勾选后通过 [1.2](#12-手动推送预警单条批量) 批量推送。
6. **区域权限**：前端无需传区域权限标识，后端依据 token 自动解析；地市树仅展示当前用户可见区域。
7. **异步任务**：所有推送/删除同步/重试接口均为异步提交，立即返回任务已提交，前端需轮询列表或手动刷新查看最终状态。
