# v2.2.0 P08 资源包绑定/解绑前端对接文档

## 2026-10-14 联调修复

- 新增覆盖设备详情入口：`GET /resource/listResourceDevice?resourceId={id}&pageNum=1&pageSize=10`。管理角色沿用 P08 资源所属账号辖区校验，返回设备按 `areaCode` 在 SQL 分页前过滤；普通用户仍仅查询自己的资源。返回结构保持 `records/total/totalCount/usedCount/resourceRemain`。
- `pageNum/pageSize` 必须大于 0，`pageSize` 最大 100。非法 ID、资源缺失/删除、越权返回业务失败。
- 前端打开设备详情时重置页码及筛选；查询开始时清空列表和额度，忽略其他资源包的迟到响应。绑定弹窗允许选择已绑定其他云存包的设备，由后端执行换绑及额度校验，并阻止加载期间重复提交。
- 管理员页面隐藏 AI 配置和删除配置操作：算法列表、配置详情和保存入口尚未统一管理账号代操作权限。普通用户页面保留原入口。本次未扩展这些 AI 接口权限。
- 后端需重启，无 DDL。此次自动化检查通过，重启后的真实接口和数据库验收仍待执行。

## 1. 范围

P08 为资源包设备绑定和解绑增加管理账号代操作权限。

- 超级管理员：可按平台授权范围操作。
- 地市管理员：可操作本市及所属区县范围内的资源和设备。
- 区县管理员：只能操作本区县范围内的资源和设备。
- 普通用户：继续只能操作自己的资源和设备。

服务端根据登录会话、资源所属账号和设备 `areaCode` 做最终校验。前端菜单权限不能代替接口权限。

## 2. 公共约定

- 服务地址：按环境配置，例如 `http://localhost:9900`。
- 认证请求头：`authToken: <登录返回的Token>`。
- Long 类型 ID 在 JSON 中按字符串处理。
- 成功判断同时检查 HTTP 状态和响应 `code === 200`，不能只判断 HTTP 200。
- 权限及输入校验失败不会执行绑定/解绑；本地事务失败按事务回滚。外部平台成功但本地失败仍有补偿限制，不能视为外部事务已回滚；失败后应刷新资源包和设备列表。
- `operatorUserId` 不需要前端传递。即使传递，服务端也以当前登录身份为准。

统一响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

## 3. 查询可绑定设备

### 请求

```http
GET /resource/listBindableDevices?resourceId={resourceId}
authToken: {token}
```

`resourceId` 必填，使用资源包 ID。不要使用用户 ID、设备 ID 或资源包类型 ID 替代。

### 成功响应

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "equipmentId": "2012085508531765249",
      "deviceName": "H264111",
      "deviceId": "43011105991327127691",
      "channelId": "43011105991327127691",
      "bindStatus": 0,
      "boundResourceId": null,
      "boundCloudRecordDays": null
    }
  ]
}
```

字段说明：

| 字段 | 类型 | 说明 |
|---|---|---|
| `equipmentId` | string | 设备主键 ID，后续绑定时使用此值 |
| `deviceName` | string | 设备名称 |
| `deviceId` | string | 外部设备编号，仅用于展示 |
| `channelId` | string | 通道编号，仅用于展示 |
| `bindStatus` | integer | `0` 未绑定，`1` 已绑定其他资源包 |
| `boundResourceId` | string/null | 已绑定资源包 ID |
| `boundCloudRecordDays` | integer/null | 已绑定云存天数 |

当前实现通常已经排除了目标资源包内设备。绑定前仍应以服务端校验结果为准，不要在前端自行推断辖区。

## 4. 绑定设备

### 请求

```http
POST /resource/bindDevices
Content-Type: application/json
authToken: {token}
```

```json
{
  "resourceId": "2108473088102801409",
  "equipmentIds": [
    "2012085508531765249"
  ]
}
```

`equipmentIds` 必须是非空数组。建议前端在提交前去重，但不要依赖前端去重，服务端会再次处理。

### 成功响应

```json
{
  "code": 200,
  "message": "success",
  "data": "绑定成功"
}
```

绑定成功后重新查询资源包详情和可绑定设备列表。重复提交同一设备不会重复占用额度。

## 5. 解绑设备

### 请求

```http
POST /resource/unbindDevices
Content-Type: application/json
authToken: {token}
```

```json
{
  "resourceId": "2108473088102801409",
  "equipmentIds": [
    "2012085508531765249"
  ]
}
```

设备必须实际绑定在指定资源包中。不能使用其他资源包的设备 ID 直接解绑。

### 成功响应

```json
{
  "code": 200,
  "message": "success",
  "data": "解绑成功"
}
```

解绑成功后重新查询资源包和设备列表。云存、AI、平台推送的后端分支不同，前端统一按接口结果处理，不自行修改额度或绑定状态。

## 6. 错误处理

| 场景 | 典型结果 | 前端处理 |
|---|---|---|
| 未登录或 Token 失效 | `code=401` | 清理本地 Token，跳转登录 |
| 无权操作资源或设备 | `code=500`，通常为“权限不足” | 提示无权限，不重试同一请求 |
| 资源或设备不存在/已删除 | `code=500` | 刷新列表，提示数据已失效 |
| 混合合法和非法设备 | `code=500` | 整批失败，保留当前页面状态并刷新 |
| 额度不足 | `code=500` | 展示服务端错误信息，不修改前端额度 |
| 重复绑定 | `code=200` 或按服务端业务结果返回 | 成功后刷新列表，不能重复累加本地额度 |
| 外部平台取消失败 | `code=500` | 保留资源页面，提示稍后重试；不要循环高频重试 |

错误响应示例：

```json
{
  "code": 500,
  "message": "权限不足"
}
```

## 7. 推荐页面流程

1. 打开资源包详情页，取得真实 `resourceId`。
2. 调用 `GET /resource/listBindableDevices` 展示可选设备。
3. 用户勾选设备后调用 `POST /resource/bindDevices`。
4. 成功后重新调用资源包详情和可绑定设备接口，显示最新额度及绑定状态。
5. 用户在已绑定列表选择设备，调用 `POST /resource/unbindDevices`。
6. 成功后再次刷新详情、可绑定设备和已绑定设备列表。

提交期间应禁用当前操作按钮，防止重复提交。切换资源包时取消或丢弃旧请求结果，避免把旧资源的设备列表显示到新资源页面。

## 8. 本版本不需要前端处理的内容

- 不新增接口。
- 不新增请求字段。
- 不传递或维护 `operatorUserId`。
- 不在前端计算或修改 `usedCount`、`totalCount`。
- 不直接调用云存、AI 或监管平台接口。
- 不需要数据库 DDL 或前端路由变更。
