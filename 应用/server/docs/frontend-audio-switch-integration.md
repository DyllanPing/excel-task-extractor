# 音频开关前端对接说明

本文档依据当前后端代码整理。接口用于批量设置摄像头音频开关，并同步保存本地音频状态。

## 1. 接口

```text
GET /video/updateAudio
```

接口需要登录认证，并按项目现有规则携带请求头：

```text
authToken: <登录后获取的认证令牌>
sign: <按项目现有签名规则生成>
```

## 2. 请求参数

| 参数 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| `deviceId` | String[] | 是 | 设备编号列表，使用重复 query 参数传递 |
| `channelId` | String[] | 是 | 通道编号列表，使用重复 query 参数传递；必须与 `deviceId` 数量一致 |
| `isOpen` | Boolean | 是 | `true` 开启音频，`false` 关闭音频 |

`deviceId` 与 `channelId` 按下标一一对应：`deviceId[i]` 必须和 `channelId[i]` 属于同一摄像头。至少传一组设备和通道编号。

## 3. 请求示例

单个摄像头：

```bash
curl --get 'https://<服务地址>/video/updateAudio' \
  --data-urlencode 'deviceId=<设备编号>' \
  --data-urlencode 'channelId=<通道编号>' \
  --data-urlencode 'isOpen=true' \
  -H 'authToken: <登录后获取的认证令牌>' \
  -H 'sign: <按项目现有签名规则生成>'
```

多个摄像头通过重复参数传递：

```text
/video/updateAudio?deviceId=device-001&deviceId=device-002
&channelId=channel-001&channelId=channel-002&isOpen=false
```

请求中两组参数的对应关系为：

```text
deviceId[0] + channelId[0]
deviceId[1] + channelId[1]
```

## 4. 响应格式

统一响应结构：

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1761000000000,
  "data": "设置成功"
}
```

注意：`data` 是提示字符串，不是 Boolean。前端应根据 `code` 判断是否成功，再展示 `data` 或 `message`。

### 成功响应

普通设备：

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1761000000000,
  "data": "设置成功"
}
```

包含未注册设备：

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1761000000000,
  "data": "设置成功,未注册设备需上线后再次设置"
}
```

未注册设备上线后，前端需要按实际需要再次调用接口。

### 失败响应

```json
{
  "code": 500,
  "message": "设备编号与通道编号数量不一致",
  "timestamp": 1761000000000,
  "data": null
}
```

当前后端可能返回的业务错误消息：

| 场景 | `message` |
|---|---|
| 未传设备编号 | `请输入设备编号` |
| `deviceId` 与 `channelId` 数量不一致 | `设备编号与通道编号数量不一致` |
| 未传 `isOpen` | `音频开关不能为空` |
| 调用视频中台失败 | `设置音频开关失败` |

## 5. 音频状态回显

设备摄像头返回对象中包含字段 `audioEnabled`：

| 字段 | 类型 | 说明 |
|---|---|---|
| `audioEnabled` | Boolean | `true` 表示音频已开启，`false` 表示音频已关闭 |

该字段用于设备列表和设备详情的开关回显。当前设备接口包括：

```text
GET  /video/page
POST /video/list
GET  /video/getDeviceInfo
```

设置成功后，前端可更新当前行的 `audioEnabled` 为本次提交的 `isOpen`；重新查询时以服务端返回值为准。

## 6. 前端处理建议

1. 批量提交时保持 `deviceId`、`channelId` 数组顺序一致。
2. 提交前校验两数组长度相同且不为空。
3. `isOpen` 必须传 Boolean 对应的字符串 `true` 或 `false`，不能省略。
4. 不能只依据 HTTP 状态码判断成功；HTTP 200 时仍需检查业务字段 `code`。
5. `401` 按现有登录失效流程处理，`500` 展示后端 `message` 或 `data`。
