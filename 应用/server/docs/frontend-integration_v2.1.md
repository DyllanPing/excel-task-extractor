# 前端对接文档 —— 摄像头音视频配置功能（v2.1）

> 版本：v2.1 | 更新日期：2026-09-14
> 适用功能：
> 1. 摄像头「相关功能」参数配置（夜间模式、补光灯模式、视频编码格式、码流控制、视频码率、视频分辨率、视频帧率、I帧间隔、音频编码格式、音频采样率、图像上下翻转）
> 2. 管理员账号分页新增用户身份字段（第 7 节）
> 3. 修改手机号功能（第 8 节）
> 4. 设备列表/导出新增通道编号、MAC 地址（第 9 节）
> 5. 当前用户是否云网小微用户接口（第 10 节）
> 第 1~5 节接口均挂载在 `/video` 前缀下，鉴权与管理端其他接口一致（登录态）。

---

## 1. 交互流程

```text
进入配置弹窗
  ├─ GET /video/avConfigDict   （可缓存：字典基本不变，用于渲染下拉/滑块）
  └─ GET /video/avConfig       （回显当前值，表单初始化）
        ↓ 用户修改
  POST /video/saveAvConfig     （全量提交表单值）
        ↓
  ├─ message = "配置未变化，无需重启"  → 提示后关闭弹窗即可
  └─ message = "操作成功，设备正在重启" → 提示"设备正在重启，配置稍后生效"，关闭弹窗
```

---

## 2. 通用说明

### 2.1 响应结构

所有接口统一返回：

```json
{
  "code": 200,
  "message": "success",
  "data": { },
  "timestamp": 1726041600000
}
```

| code | 含义 | 前端处理建议 |
| --- | --- | --- |
| 200 | 成功 | 正常处理 data |
| 500 | 业务错误（如"设备不存在"、参数校验失败） | 直接 toast 展示 message |
| 505 | 参数缺失类静默错误 | **不弹全局错误提示**，仅表单侧提示 |

> 参数校验失败（如"视频码率取值范围：0-8192"）返回 code=500，message 可直接展示。

### 2.2 定位参数（三选一，与既有 `/video/flip` 接口一致）

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| id | Long | 否（优先） | 摄像头主键 ID，走权限校验，推荐优先使用 |
| deviceId | String | 否 | 设备国标编号，需与 channelId 成对传入 |
| channelId | String | 否 | 通道编号，需与 deviceId 成对传入 |
| macAddress | String | 否（兜底） | 设备 MAC 地址，deviceId+channelId 不可用时使用 |

优先级：`id` → `deviceId+channelId` → `macAddress`。三者均未传返回 code=505。

---

## 3. 接口明细

### 3.1 GET /video/avConfigDict —— 配置字典

**用途**：渲染配置表单的下拉选项与数值范围。建议进入页面时请求一次并缓存。

**请求参数**：无

**响应 data 结构**：

```json
{
  "darkMode": [
    { "value": "0", "label": "自动转换" },
    { "value": "1", "label": "彩色模式" },
    { "value": "2", "label": "黑白模式" },
    { "value": "3", "label": "定时转换" }
  ],
  "lightMode": [
    { "value": "0", "label": "关闭" },
    { "value": "1", "label": "开启" },
    { "value": "2", "label": "自动" }
  ],
  "videoFormat": [
    { "value": "1", "label": "H.264" },
    { "value": "2", "label": "H.265" }
  ],
  "videoControl": [
    { "value": "0", "label": "固定码流" },
    { "value": "1", "label": "可变码流" }
  ],
  "videoResolution": [
    { "value": "2560x1440", "label": "2560*1440" },
    { "value": "1920x1080", "label": "1920*1080" },
    { "value": "1280x720", "label": "1280*720" },
    { "value": "720x576", "label": "720*576" }
  ],
  "audioFormat": [
    { "value": "1", "label": "G.711" },
    { "value": "2", "label": "AAC" },
    { "value": "3", "label": "G.723.1" },
    { "value": "4", "label": "G.729" },
    { "value": "5", "label": "G.722.1" }
  ],
  "audioSamplingRat": [
    { "value": "1", "label": "8kHz" },
    { "value": "2", "label": "14kHz" },
    { "value": "3", "label": "16kHz" },
    { "value": "4", "label": "32kHz" }
  ],
  "videoAngle": [
    { "value": "0", "label": "关闭" },
    { "value": "1", "label": "开启" }
  ],
  "videoBitRate": { "min": 0, "max": 8192, "defaultValue": "2048" },
  "videoFPS":     { "min": 1, "max": 25,   "defaultValue": "25" },
  "videoIFG":     { "min": 1, "max": 500,  "defaultValue": "50" }
}
```

**字段说明**：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| darkMode / lightMode / videoFormat / videoControl / videoResolution / audioFormat / audioSamplingRat / videoAngle | `Option[]` | 下拉选项；`value` 为提交值，`label` 为显示名 |
| videoBitRate / videoFPS / videoIFG | `NumberRange` | 数值输入边界与默认值；`min`/`max` 为含端点边界 |

> 注意：分辨率下拉的 **提交值用 `x` 分隔**（如 `2560x1440`），**显示名用 `*`**（如 `2560*1440`），请勿自行转换。
> `videoAngle`（图像上下翻转）与 `/video/flip` 共用同一字段：既可在本表单中按绝对值配置（0关闭/1开启），也可继续用 `/video/flip` 做翻转切换，两者互不影响。

---

### 3.2 GET /video/avConfig —— 配置回显

**用途**：打开配置弹窗时回显当前值。

**请求参数**（Query String，定位参数三选一）：

```text
GET /video/avConfig?id=100
GET /video/avConfig?deviceId=xxx&channelId=xxx
GET /video/avConfig?macAddress=xx:xx:xx:xx:xx:xx
```

**响应 data 结构**：

```json
{
  "videoFormat": "1",
  "darkMode": "2",
  "lightMode": "2",
  "videoControl": "0",
  "videoBitRateOpt": "2048",
  "videoResolution": "2560x1440",
  "videoFPS": "25",
  "videoIFG": "50",
  "audioFormat": "1",
  "audioSamplingRat": "1",
  "videoAngle": "0"
}
```

**字段说明**（全部为字符串）：

| 字段 | 取值 | 表单控件建议 | 可编辑 |
| --- | --- | --- | --- |
| videoFormat | 1:H.264 / 2:H.265 | 下拉 | 是 |
| darkMode | 0:自动转换 / 1:彩色模式 / 2:黑白模式 / 3:定时转换 | 下拉 | 是 |
| lightMode | 0:关闭 / 1:开启 / 2:自动 | 下拉 | 是 |
| videoControl | 0:固定码流 / 1:可变码流 | 下拉 | 是 |
| videoBitRateOpt | 0-8192（Kbps） | 数字输入（min=0, max=8192） | 是 |
| videoResolution | 2560x1440 / 1920x1080 / 1280x720 / 720x576 | 下拉（显示 label） | 是 |
| videoFPS | 1-25 | 数字输入（min=1, max=25） | 是 |
| videoIFG | 1-500 | 数字输入（min=1, max=500） | 是 |
| audioFormat | 1:G.711 / 2:AAC / 3:G.723.1 / 4:G.729 / 5:G.722.1 | 下拉 | 是 |
| audioSamplingRat | 1:8kHz / 2:14kHz / 3:16kHz / 4:32kHz | 下拉 | 是 |
| videoAngle | 0:关闭 / 1:开启 | 下拉（或开关） | 是 |

> 摄像头无配置记录时，后端已按默认值兜底返回，前端无需处理 null。
> `videoAngle` 与 `/video/flip` 共用 `equipment_camera.video_angle` 字段，此处按绝对值提交（0/1）；已用翻转按钮操作过的设备，回显值即为翻转后的当前状态。

---

### 3.3 POST /video/saveAvConfig —— 保存配置

**用途**：全量提交配置表单，保存成功后触发设备重启使配置生效。

**请求头**：`Content-Type: application/json`

**请求体**：

```json
{
  "id": 100,
  "darkMode": "1",
  "lightMode": "2",
  "videoFormat": "2",
  "videoControl": "1",
  "videoBitRateOpt": "4096",
  "videoResolution": "1920x1080",
  "videoFPS": "25",
  "videoIFG": "50",
  "audioFormat": "2",
  "audioSamplingRat": "3",
  "videoAngle": "1"
}
```

**请求体字段说明**：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| id / deviceId / channelId / macAddress | — | 三选一 | 定位参数，同 3.2 |
| darkMode | String | 否 | 留空 = 保持原值；合法值见 3.1 字典 |
| lightMode | String | 否 | 留空 = 保持原值 |
| videoFormat | String | 否 | 留空 = 保持原值 |
| videoControl | String | 否 | 留空 = 保持原值 |
| videoBitRateOpt | String | 否 | 整数字符串，0-8192；留空 = 保持原值 |
| videoResolution | String | 否 | 必须用 `x` 分隔（如 2560x1440），传 `2560*1440` 会报错 |
| videoFPS | String | 否 | 整数字符串，1-25 |
| videoIFG | String | 否 | 整数字符串，1-500 |
| audioFormat | String | 否 | 留空 = 保持原值 |
| audioSamplingRat | String | 否 | 1:8kHz / 2:14kHz / 3:16kHz / 4:32kHz；留空 = 保持原值 |
| videoAngle | String | 否 | 0:关闭 / 1:开启（绝对值，非翻转）；留空 = 保持原值 |

> **重要语义**：任何配置字段传 `null`、`""` 均表示"保持原值"，不会清空后端数据。若表单全量提交，请直接回传回显值+修改值。

**响应示例**：

```json
// 有变化（已保存并触发设备重启）
{ "code": 200, "message": "操作成功，设备正在重启", "data": null, "timestamp": 1726041600000 }

// 无变化（未保存、未重启）
{ "code": 200, "message": "配置未变化，无需重启", "data": null, "timestamp": 1726041600000 }

// 参数校验失败
{ "code": 500, "message": "视频码率取值范围：0-8192", "data": null, "timestamp": 1726041600000 }

// 参数缺失（静默）
{ "code": 505, "message": "参数错误：请传入id或deviceId+channelId或MAC地址", "data": null, "timestamp": 1726041600000 }
```

**错误信息一览**（code=500，message 直接展示给用户）：

| message | 触发场景 |
| --- | --- |
| 设备不存在 | 定位参数均未匹配到设备 |
| {字段名}取值非法 | 字典字段传了非法值（夜间模式/补光灯模式/视频编码格式/码流控制/视频分辨率/音频编码格式/音频采样率/图像上下翻转） |
| {字段名}必须为整数 | 数值字段传了非整数（视频码率/视频帧率/I帧间隔） |
| {字段名}取值范围：min-max | 数值字段越界 |
| 视频码率取值范围：0-8192 / 视频帧率取值范围：1-25 / I帧间隔取值范围：1-500 | 对应越界提示 |

---

## 4. 前端处理建议

1. **保存按钮防抖**：保存触发设备重启，建议点击后 loading 置灰，收到响应再恢复。
2. **"配置未变化，无需重启"**：code=200，直接轻提示后关闭弹窗，不展示"设备正在重启"。
3. **数值输入**：videoBitRateOpt / videoFPS / videoIFG 前端可用 min/max 限制，但**后端校验为准**（code=500 会返回明确错误）。
4. **分辨率显示转换**：回显与提交均用 `x` 分隔值，仅在下拉展示时映射为字典 `label`（`*` 分隔），不要把 `*` 格式提交给保存接口。
5. **设备重启生效**：保存成功后设备经 teleboot 重启，新配置由设备端通过 OpenAPI 拉取，通常数秒至一分钟内生效，无需前端轮询。
6. **旧值语义提示**：若后端存在按旧语义（darkMode 0:关闭/1:开启/2:自动；lightMode 0:关闭/1:开启）保存的存量数据，回显值与新语义的展示名可能不一致（如旧 darkMode="1" 回显按新语义显示"彩色模式"）。属既定映射策略（"默认值不变，映射按新的"），前端按新语义字典渲染即可，无需特殊兼容。
7. **图像上下翻转与翻转按钮的关系**：`videoAngle` 与 `/video/flip` 共用同一字段。本表单为**绝对值**提交（0 关闭 / 1 开启），翻转按钮为**取反**操作。若页面同时保留翻转按钮，建议操作成功后重新拉取 `/video/avConfig` 刷新表单，避免表单值滞后于实际值。

---

## 5. 联调用例参考

完整自测用例见 [api-test-case_v2.1.md](./api-test-case_v2.1.md)，前端联调可重点执行：

- 字典渲染：D-01 ~ D-05
- 回显兜底：Q-12（无配置记录默认值）
- 留空语义：S-31 / S-32 / S-33
- 校验错误：S-16（分辨率传 `*` 分隔）、S-19 ~ S-22（越界）
- 无变化不重启：S-33（提示"配置未变化，无需重启"）

---

## 6. 附：资源包分页查询接口新增 `orderSource` 参数

> 涉及接口：`GET /admin/pageAlgorithm`（资源包分页查询），本次新增下单来源筛选与列表展示。

### 6.1 请求参数

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| pageNum | Integer | 是 | 页数（原有） |
| pageSize | Integer | 是 | 尺寸（原有） |
| resourceName / orderStart / orderEnd / username / serialNumber / resourceId / resourceType | — | 否 | 原有筛选参数，用法不变 |
| **orderSource** | String | 否 | **新增**：下单来源筛选。`1` = 普通 CBSS，`2` = 云网小微 |

**请求示例**：

```text
GET /admin/pageAlgorithm?pageNum=1&pageSize=10&orderSource=2
GET /admin/pageAlgorithm?pageNum=1&pageSize=10
```

### 6.2 筛选逻辑

| 场景 | 行为 |
| --- | --- |
| `orderSource=1` | 仅返回下单来源为「普通 CBSS」的记录 |
| `orderSource=2` | 仅返回下单来源为「云网小微」的记录 |
| 不传 / 空串 | **不过滤**，返回全部来源记录（向后兼容，老页面无需改动） |

- 过滤为**精确匹配**（后端 `coi.order_source = ?`），传其他值（如 `3`）会查不到数据。
- 该参数与原有筛选条件（时间范围、账号、资源包类型等）可叠加使用。

### 6.3 列表回显字段

分页记录 `PageResourceVO` 中**新增返回字段**：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| orderSource | String | 下单来源：`1` 普通 CBSS，`2` 云网小微 |

**响应示例（节选）**：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "...": "...",
        "orderSource": "1"
      }
    ],
    "total": 100,
    "current": 1,
    "size": 10
  },
  "timestamp": 1726041600000
}
```

### 6.4 前端处理建议

1. **筛选下拉**：新增「下单来源」筛选项，选项固定为 `全部（不传）` / `普通CBSS（1）` / `云网小微（2）`；选"全部"时不携带该参数。
2. **列表列展示**：如需展示下单来源，用 `orderSource` 值映射显示名（1→普通CBSS，2→云网小微）；其他值建议显示原始值或 `-`。
3. **兼容性**：后端不传该参数时行为与旧版完全一致，历史页面无需强制改造。

---

## 7. 管理员账号分页接口新增 `userType`

> 涉及接口：`GET /admin/account/page`（管理员账号分页列表），本次新增**用户身份**筛选与列表展示。每个用户只返回**一条记录**。

### 7.1 请求参数

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| pageNum / pageSize / regionId / username / realName | — | 否 | 原有参数，用法不变 |
| **userType** | String | 否 | **新增**：用户类型筛选。`admin` / `normal` / `yunwangxiaowei` / `both`；不传返回全部 |

### 7.2 userType 取值说明

| 值 | 含义 | 判定规则 |
| --- | --- | --- |
| `admin` | 管理员 | `is_city_account = 1`（地市/区县管理员，不区分），或 `is_admin = 1` |
| `normal` | 普通用户 | 名下存在有效资源包 `distribute_type IS NULL`（普通渠道/管理员下发），**或名下无任何资源包** |
| `yunwangxiaowei` | 云网小微用户 | 名下存在有效资源包 `distribute_type = 'yunwangxiaowei'` |
| `both` | 双身份用户 | 名下**同时**存在上述两种有效资源包 |
| 不传 | 全部 | 管理员 + 所有用户 |

> - 有效资源包 = `resource_package.delete_status = 0`
> - 传非法值报错：`无效的用户类型`
> - 管理员账号记录的 `userType` 为 `admin`，与地市/区县管理员**不做区分**
> - **双身份用户只返回一条记录**（`userType = "both"`），不会拆成两条

### 7.3 列表回显字段（新增）

分页记录 `AdminUserVO` 中新增返回字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| userType | String | `admin` / `normal` / `yunwangxiaowei` / `both`，**每条记录都有值** |

**响应示例（节选）**：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": "1234567890",
        "username": "138****5678",
        "realName": "张三",
        "regionId": "100100",
        "regionName": "北京-北京市-朝阳区",
        "createTime": "2026-09-01 10:30:00",
        "userType": "yunwangxiaowei"
      },
      {
        "id": "1234567892",
        "username": "137****9876",
        "realName": "管理员",
        "regionId": "100100",
        "regionName": "北京-北京市",
        "createTime": "2026-08-15 09:00:00",
        "userType": "admin"
      }
    ],
    "total": 706,
    "size": 10,
    "current": 1,
    "pages": 71
  },
  "timestamp": 1789368000000
}
```

### 7.4 前端处理建议

1. **筛选下拉建议**：管理员（admin）/ 普通用户（normal）/ 云网小微用户（yunwangxiaowei）/ 双身份（both），默认不传查全部。
2. **管理员记录**：`userType` 为 `admin`，地市管理员与区县管理员均返回该值，前端如需区分需另行判断。
3. **无资源包用户**：按普通用户（`normal`）返回。
4. **兼容性**：不传 `userType` 时仅在原有字段上多出 `userType`，老页面无需改动；管理员记录的 `userType` 由 `null` 变为 `admin`，前端如有 `null` 判断需同步调整。

---

## 8. 修改手机号功能（新增）

> 挂载在 `/login` 前缀下，与修改密码接口同风格。
> **前置条件**：仅名下资源包**全部**为云网小微类型（`distribute_type = 'yunwangxiaowei'`）的用户可修改；名下存在任何其他类型资源包、或名下无任何资源包的用户，提交时会被拒绝。

### 8.1 交互流程

```text
GET /login/getUpdatePhoneMessageCode   （验证码发送至【新手机号】）
        ↓ 用户查收短信并输入
POST /login/updatePhone                （提交新手机号 + 验证码）
```

### 8.2 GET /login/getUpdatePhoneMessageCode —— 获取验证码

**请求参数**：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| phoneNumber | String | 是 | 新手机号，**RSA 加密**后传输（加密方式与登录一致） |

```text
GET /login/getUpdatePhoneMessageCode?phoneNumber={RSA加密后的新手机号}
```

**响应示例**：

```json
// 成功
{ "code": 200, "message": "success", "data": "发送成功", "timestamp": 1789368000000 }

// 失败（code=500，message 直接展示）
{ "code": 500, "message": "手机号格式不正确", "data": null, "timestamp": 1789368000000 }
```

**错误信息一览**（code=500）：

| message | 触发场景 |
| --- | --- |
| 手机号格式不正确 | 解密后不是合法手机号 |
| 短信发送频率太快 | 60 秒内重复获取 |
| 短信发送失败 | 短信通道发送失败 |

> 验证码为 **6 位数字**，有效期 **3 分钟**；**60 秒内不能重复获取**（前端建议做 60 秒倒计时）。

### 8.3 POST /login/updatePhone —— 提交修改

**请求头**：`Content-Type: application/json`

**请求体**：

```json
{
  "newPhone": "{RSA加密后的新手机号}",
  "code": "123456"
}
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| newPhone | String | 是 | 新手机号，RSA 加密 |
| code | String | 是 | 6 位短信验证码 |

**响应示例**：

```json
{ "code": 200, "message": "success", "data": "修改成功", "timestamp": 1789368000000 }
```

**错误信息一览**（code=500，message 直接展示）：

| message | 触发场景 |
| --- | --- |
| 必填参数为空 | newPhone 或 code 缺失 |
| 手机号格式不正确 | 解密后不是合法手机号 |
| 验证码错误 | 验证码不存在、过期或不匹配 |
| 仅云网小微用户支持修改手机号 | 名下存在非云网小微类型资源包，或名下无任何资源包 |
| 新手机号不能与当前手机号相同 | 新旧手机号一致 |
| 该手机号已被注册 | 新手机号已被其他账号使用 |

> 验证码校验通过后即失效；若后续业务校验失败，需重新获取验证码再提交。

### 8.4 前端处理建议

1. 验证码发送至**新手机号**（非当前登录手机号），界面文案需明确区分。
2. RSA 加密方式与登录接口保持一致。
3. "仅云网小微用户支持修改手机号"由后端校验，建议直接 toast 展示 message。

---

## 9. 设备列表/导出新增通道编号、MAC 地址

> 涉及接口：`POST /admin/pageDevice`（设备分页查询）、`POST /admin/exportDevice`（设备导出），请求体均为 `PageDeviceDTO`（JSON），两接口筛选条件完全一致。

### 9.1 请求参数（新增）

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| **channelId** | String | 否 | **新增**：通道编号，模糊匹配 |
| **macAddress** | String | 否 | **新增**：MAC 地址，模糊匹配 |

其余原有参数（deviceId、serialNumber、username、online、resource 等）用法不变；不传新参数时行为与旧版完全一致。

**请求示例**：

```json
{
  "pageNum": 1,
  "pageSize": 10,
  "channelId": "4301",
  "macAddress": "08:03"
}
```

### 9.2 列表返回

列表记录 `PageDeviceVO` 中的两字段为**原有字段**（本次无需改造）：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| channelId | String | 通道编号 |
| macAddress | String | MAC 地址 |

### 9.3 导出变更

`POST /admin/exportDevice` 导出的 Excel **新增两列**：「通道编号」「MAC 地址」（此前列头存在但数据恒为空，本次修复为真实数据）。

### 9.4 前端处理建议

1. 设备列表查询表单新增「通道编号」「MAC 地址」输入框，与导出共用同一筛选条件。
2. 两个参数均为模糊匹配，支持部分输入。
3. 导出文件自动包含新列，无需前端改导出模板。

---

## 10. 当前用户是否云网小微用户（新增）

> 涉及接口：`GET /login/isYunwangxiaowei`，挂载在 `/login` 前缀下，与 `/login/getInfo` 同风格（登录态）。

### 10.1 接口说明

| 项 | 说明 |
| --- | --- |
| 方法/路径 | `GET /login/isYunwangxiaowei` |
| 请求参数 | 无 |
| 鉴权 | 需登录态，与 `/login/getInfo` 一致；未登录/会话失效按全局登录态处理 |
| 返回 | `data` 为布尔值：`true` = 云网小微用户，`false` = 非云网小微用户 |

**判定口径**：当前登录用户名下**有效资源包全部为**云网小微类型（`resource_package.distribute_type = 'yunwangxiaowei'`，`delete_status = 0`）时返回 `true`；名下存在任何其他类型资源包、或名下无任何资源包时返回 `false`。与「修改手机号」（第 8 节）的准入口径**完全一致**，双身份用户（同时持有普通与云网小微资源包）返回 `false`。

**响应示例**：

```json
// 是云网小微用户
{ "code": 200, "message": "success", "data": true, "timestamp": 1789368000000 }

// 非云网小微用户
{ "code": 200, "message": "success", "data": false, "timestamp": 1789368000000 }
```

### 10.2 前端处理建议

1. 登录后调用一次即可，用于控制「修改手机号」等**仅云网小微用户可用**的入口显隐。
2. 该接口返回的是**展示用标识**，后端在提交时仍会校验，前端不应仅依赖此值做安全判断。
3. 未登录（会话失效）时按全局登录态处理，会返回鉴权失败。

### 10.3 可直接发给前端的说明文案

```text
【新增接口】判断当前登录用户是否为云网小微用户

接口地址：GET /login/isYunwangxiaowei
请求方式：GET
请求参数：无
鉴权：需登录态（与 /login/getInfo 一致），未登录/会话失效按全局登录态处理

返回结构（统一响应体）：
{ "code": 200, "message": "success", "data": true, "timestamp": 1789368000000 }

data 为布尔值：
- true：当前用户是云网小微用户
- false：当前用户不是云网小微用户

判定口径：当前用户名下有效资源包全部为云网小微类型（distribute_type = 'yunwangxiaowei'）才返回 true；
名下存在任何其他类型资源包、或名下无任何资源包，均返回 false。
该口径与「修改手机号」接口（POST /login/updatePhone）的准入条件完全一致——即返回 true 就一定可以修改手机号；
同时持有普通资源包与云网小微资源包的双身份用户，这里返回 false。

使用建议：
1. 登录成功后调用一次即可，用于控制「修改手机号」等仅云网小微用户可用的入口显隐。
2. 该值仅作为展示用标识，后端在真正提交时仍会二次校验，请不要仅依赖此接口做安全判断。
3. 无请求参数、无分页，直接 GET 调用即可。
```
