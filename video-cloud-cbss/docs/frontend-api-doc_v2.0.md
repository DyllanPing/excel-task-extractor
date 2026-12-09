# AI商企视界 2.0 - 巡店模块前端对接接口文档

> **生成日期**：2026-07-20
> **服务地址**：`http://localhost:9900`
> **通用说明**：所有接口需携带 `token` Header（登录后获取，即 `/login/loginCaptcha` 返回值）；统一响应格式见下方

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

### Long 类型 ID 说明

所有 Long 类型 ID（雪花算法）在前端作为 **字符串** 处理，JSON 响应中已通过 `@JsonFormat(shape = STRING)` 转字符串，无需前端额外处理。

### 枚举值速查

| 枚举 | 可选值 |
|------|------|
| inspection_role | `admin`(巡店管理员) / `inspector`(巡检员) / `store_manager`(门店员工) |
| 巡店类型 type | `remote`(远程) / `onsite`(现场) |
| 点检状态 status | `qualified`(合格) / `unqualified`(不合格) / `deducted`(减分) / `not_applicable`(不适用) |
| 工单状态 status | `assigned`(待处理) → `processing`(处理中) → `audit`(待验收) → `closed`(已关闭) |
| 工单分类 category | `环境卫生` / `陈列规范` / `安全隐患` / `设备维护` / `服务质量` / `其他` |
| 严重程度 severity | `serious`(严重) / `general`(一般) / `minor`(轻微) |
| 照片类型 photoType | `sign_in`(签到) / `sign_out`(签退) / `problem`(问题) / `rectification`(整改) / `snapshot`(截图) |

---

## 1. 身份管理 `/identity`

### 1.1 获取身份列表

| 项目 | 内容 |
|------|------|
| 说明 | 登录后获取当前用户的所有巡店身份 |
| 方法 | **GET** |
| 路径 | `/identity/list` |
| 请求头 | `token: xxx` |
| 请求参数 | 无 |

**响应示例**：
```json
{
  "code": 200,
  "data": [
    {
      "id": "10001",
      "userId": "100",
      "ownerAdminId": "100",
      "ownerAdminName": "张三",
      "inspectionRole": "admin",
      "roleName": "巡店管理员",
      "storeId": null,
      "storeName": null
    }
  ]
}
```

**说明**：用户首次登录至少返回一条 `admin` 角色记录。若用户被多个组织添加，可能返回多条记录。前端根据此接口渲染身份选择器。

### 1.2 切换当前身份

| 项目 | 内容 |
|------|------|
| 说明 | 用户选定一个身份后，后端记录当前上下文 |
| 方法 | **PUT** |
| 路径 | `/identity/switch` |
| Content-Type | `application/json` |

**请求体**：
```json
{
  "roleRecordId": "10001"
}
```

**响应**：同 1.1 的单条记录格式。

### 1.3 校验门店切换（是否有未处理工单）

| 项目 | 内容 |
|------|------|
| 说明 | 门店员工切换绑定门店前，检查是否存在未处理工单 |
| 方法 | **GET** |
| 路径 | `/identity/checkStoreSwitch` |

**请求参数**：
| 参数 | 必填 | 说明 |
|------|:---:|------|
| storeId | 是 | 目标切换到的门店ID |
| userId | 是 | 员工用户ID |

**响应**：
```json
{ "code": 200, "data": true }
```
- `true`：可以切换，无未处理工单
- `false`：不可切换，前端提示"该员工在门店下还有未处理工单"

---

## 2. 门店管理 `/store`

### 2.1 门店列表

| 项目 | 内容 |
|------|------|
| 说明 | 当前巡店管理员的所有门店 |
| 方法 | **GET** |
| 路径 | `/store/list` |

**请求参数**（均为可选）：
| 参数 | 说明 |
|------|------|
| keyword | 门店名称模糊搜索 |
| city | 城市筛选 |
| region | 区域筛选 |

**响应**：
```json
{
  "code": 200,
  "data": [
    {
      "id": "101",
      "name": "朝阳旗舰店",
      "province": "北京",
      "city": "北京",
      "district": "朝阳区",
      "address": "建国路88号",
      "fullAddress": "北京北京朝阳区建国路88号",
      "region": "华北",
      "regionId": "110105",
      "latitude": 39.92,
      "longitude": 116.46,
      "ownerAdminId": "100",
      "createTime": "2026-07-20 10:00:00"
    }
  ]
}
```

### 2.2 搜索门店

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/store/search?keyword=朝阳` |

### 2.3 门店详情（含关联摄像头）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/store/detail?id=101` |

**响应**：同 2.1，额外含 `devices` 字段：
```json
{
  "devices": [
    {
      "equipmentId": "501",
      "equipmentName": "门口摄像头",
      "online": 1,
      "deviceId": "34020000001110000001",
      "occupied": false,
      "occupiedStoreName": null
    }
  ]
}
```

### 2.4 新建门店

| 项目 | 内容 |
|------|------|
| 方法 | **POST** |
| 路径 | `/store/save` |

**请求体**：
```json
{
  "name": "朝阳旗舰店",
  "province": "北京",
  "city": "北京",
  "district": "朝阳区",
  "address": "建国路88号",
  "region": "华北",
  "deviceIds": [501, 502]
}
```

### 2.5 编辑门店

| 项目 | 内容 |
|------|------|
| 方法 | **PUT** |
| 路径 | `/store/update?id=101` |
| 请求体 | 同 2.4 |

### 2.6 删除门店

| 项目 | 内容 |
|------|------|
| 方法 | **DELETE** |
| 路径 | `/store/delete?id=101` |

### 2.7 可选摄像头列表

| 项目 | 内容 |
|------|------|
| 说明 | 获取当前用户下未占用的摄像头（用于门店关联选择） |
| 方法 | **GET** |
| 路径 | `/store/availableDevices?storeId=101` |

### 2.8 按城市查门店（APP GPS 匹配）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/store/listByCity?city=北京` |

---

## 3. 点检模板 `/inspectionTemplate`

### 3.1 模板列表

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionTemplate/list` |

### 3.2 模板详情（含分类和点检项）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionTemplate/detail?id=301` |

**响应**：
```json
{
  "code": 200,
  "data": {
    "id": "301",
    "name": "餐饮标准模板",
    "industry": "餐饮",
    "isCurrent": 1,
    "categories": [
      {
        "id": "401",
        "name": "环境卫生",
        "icon": "🧹",
        "sortOrder": 1,
        "itemCount": 3,
        "items": [
          { "id": "501", "name": "地面清洁", "standard": "无污渍无杂物", "score": 5 }
        ]
      }
    ]
  }
}
```

### 3.3 新建 / 编辑 / 删除模板

| 操作 | 方法 | 路径 | 请求体 |
|------|:---:|------|------|
| 新建 | POST | `/inspectionTemplate/save` | `{"name": "模板名", "industry": "餐饮"}` |
| 编辑 | PUT | `/inspectionTemplate/update?id=301` | 同上 |
| 删除 | DELETE | `/inspectionTemplate/delete?id=301` | — |

### 3.4 设为当前模板

| 项目 | 内容 |
|------|------|
| 说明 | 单选切换，该管理员下其他模板自动取消 |
| 方法 | **PUT** |
| 路径 | `/inspectionTemplate/setCurrent?id=301` |

### 3.5 当前模板分类列表（工单分类选择）

| 项目 | 内容 |
|------|------|
| 说明 | 获取当前企业巡店模板的问题分类，供工单创建时选择分类用 |
| 方法 | **GET** |
| 路径 | `/inspectionTemplate/currentCategories` |

**响应**：
```json
{
  "code": 200,
  "data": [
    { "id": "401", "name": "环境卫生", "icon": "🧹", "sortOrder": 1, "itemCount": 3 },
    { "id": "402", "name": "安全隐患", "icon": "⚠️", "sortOrder": 2, "itemCount": 5 }
  ]
}
```

### 3.6 分类 CRUD

| 操作 | 方法 | 路径 | 请求体 |
|------|:---:|------|------|
| 新建 | POST | `/inspectionTemplate/category/save` | `{"templateId": "301", "name": "分类名", "icon": "🧹", "sortOrder": 1}` |
| 编辑 | PUT | `/inspectionTemplate/category/update?id=401` | 同上 |
| 删除 | DELETE | `/inspectionTemplate/category/delete?id=401` | — |

### 3.7 点检项 CRUD

| 操作 | 方法 | 路径 | 请求体 |
|------|:---:|------|------|
| 新建 | POST | `/inspectionTemplate/item/save` | `{"categoryId": "401", "name": "点检项名", "standard": "检查标准", "score": 5, "fineAmount": 0, "sortOrder": 1}` |
| 编辑 | PUT | `/inspectionTemplate/item/update?id=501` | 同上 |
| 删除 | DELETE | `/inspectionTemplate/item/delete?id=501` | — |

---

## 4. 子账号管理 `/inspectionUser`

### 4.1 子账号列表（分页）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionUser/page?pageNum=1&pageSize=10&inspectionRole=inspector` |

**参数**：
| 参数 | 必填 | 说明 |
|------|:---:|------|
| pageNum | 否 | 默认 1 |
| pageSize | 否 | 默认 10 |
| inspectionRole | 否 | 筛选角色：`inspector` / `store_manager`，不传则全部 |

**响应**：
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "2001",
        "userId": "201",
        "ownerAdminId": "100",
        "inspectionRole": "inspector",
        "roleName": "巡检员",
        "storeId": null,
        "storeName": null
      }
    ],
    "total": 5,
    "size": 10,
    "current": 1
  }
}
```

### 4.2 某门店员工列表

| 项目 | 内容 |
|------|------|
| 说明 | 工单指派时选择责任人用 |
| 方法 | **GET** |
| 路径 | `/inspectionUser/listByStore?storeId=101` |

### 4.3 编辑前校验

| 项目 | 内容 |
|------|------|
| 说明 | 编辑子账号前检查该用户是否为管理员，管理员不可编辑 |
| 方法 | **GET** |
| 路径 | `/inspectionUser/checkEditable?userId=201` |

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| userId | Long | 是 | 子账号的 userId |

**响应**：
```json
{
  "code": 200,
  "data": {
    "editable": false,
    "reason": "该用户存在管理员身份，不可编辑"
  }
}
```

**前端处理**：
- `editable = true` → 允许打开编辑弹窗
- `editable = false` → 弹窗提示 `reason` 内容，不允许编辑

---

### 4.4 编辑子账号

| 项目 | 内容 |
|------|------|
| 说明 | 编辑手机号、姓名、角色、门店。支持角色切换（inspector ↔ store_manager），切换角色时旧角色记录会删除 |
| 方法 | **POST** |
| 路径 | `/inspectionUser/update` |
| Content-Type | `application/json` |

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| userId | Long | 是 | 子账号的 userId |
| phone | String | 否 | 新手机号，不传或空则不修改 |
| realName | String | 是 | 真实姓名 |
| inspectionRole | String | 是 | `inspector` / `store_manager` |
| storeIds | List\<Long\> | 否 | 门店ID列表，`store_manager` 时全量覆盖 |

**请求体示例（巡检员）**：
```json
{
  "userId": 201,
  "realName": "张三",
  "inspectionRole": "inspector"
}
```

**请求体示例（门店员工，修改门店）**：
```json
{
  "userId": 202,
  "phone": "13800001111",
  "realName": "李四",
  "inspectionRole": "store_manager",
  "storeIds": [101, 103]
}
```

**校验规则**：
- 手机号不能属于任何管理员
- 门店员工至少选择一个门店
- 可切换角色：inspector → store_manager 时旧记录删除，需传 storeIds；store_manager → inspector 时所有门店记录删除

**响应**：
```json
{ "code": 200, "message": "success", "data": "编辑成功" }
```

---

### 4.5 重置密码

| 项目 | 内容 |
|------|------|
| 说明 | 重置子账号密码为 `123456` |
| 方法 | **POST** |
| 路径 | `/inspectionUser/resetPassword` |
| Content-Type | `application/json` |

**请求体**：
```json
{ "userId": "2081663884188917762" }
```

**响应**：
```json
{ "code": 200, "message": "success", "data": "密码重置成功" }
```

---

### 4.6 删除子账号

| 项目 | 内容 |
|------|------|
| 说明 | 软删除该条角色记录，不可删除管理员 |
| 方法 | **DELETE** |
| 路径 | `/inspectionUser/delete?id=2001` |

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| id | Long | 是 | roleRecordId（来自列表的 `id` 字段） |

**响应**：
```json
{ "code": 200, "message": "success", "data": "删除成功" }
```

---

## 5. 远程巡店 `/inspection/remote`

### 5.1 可巡店门店列表

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspection/remote/stores` |

**响应**：返回门店列表（id, name, fullAddress, city）

### 5.2 获取当前模板

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspection/remote/template?storeId=101` |

**响应**：返回 `InspectionTemplateVO`（含 categories + items）

### 5.3 提交巡店记录（核心接口）

| 项目 | 内容 |
|------|------|
| 方法 | **POST** |
| 路径 | `/inspection/remote/submit` |

**请求体**：
```json
{
  "storeId": "101",
  "type": "remote",
  "score": 20,
  "totalScore": 25,
  "qualifiedCount": 4,
  "unqualifiedCount": 1,
  "notApplicableCount": 0,
  "checkedCount": 5,
  "totalCount": 5,
  "duration": 1800,
  "summary": "地面有油渍需整改",
  "signInPhotoUrl": null,
  "signOutPhotoUrl": null,
  "storeManagerSignUrl": null,
  "inspectorSignUrl": null,
  "items": [
    {
      "itemId": "501",
      "itemName": "地面清洁",
      "itemStandard": "无污渍无杂物",
      "itemScore": 5,
      "status": "unqualified",
      "actualScore": 0,
      "photoUrls": [],
      "remark": "地面有明显油渍"
    }
  ]
}
```

**响应**：返回 `InspectionRecordVO`（含 id, storeId, storeName, score, totalScore 等）

---

## 6. 现场巡店 `/inspection/onsite`

### 6.1 按 GPS 匹配门店

| 项目 | 内容 |
|------|------|
| 说明 | 使用 Haversine 公式计算门店与当前位置的球面距离，按距离升序返回。无经纬度的门店会被过滤。**坐标体系统一为 WGS84**，前端需确保传入的 lat/lng 为 WGS84 坐标（iOS 原生 GPS 即为 WGS84，Android 需注意部分国产机型默认返回 GCJ-02）。 |
| 方法 | **GET** |
| 路径 | `/inspection/onsite/nearbyStores?lat=39.9&lng=116.4` |

| 参数 | 类型 | 必填 | 说明 |
|------|------|:--:|------|
| lat | Double | 是 | 用户当前纬度 |
| lng | Double | 是 | 用户当前经度 |

**响应**：
```json
{
  "code": 200,
  "data": [
    {
      "id": "101",
      "name": "朝阳旗舰店",
      "fullAddress": "北京北京朝阳区建国路88号",
      "city": "北京",
      "latitude": 39.92,
      "longitude": 116.46,
      "distance": 5.23
    },
    {
      "id": "102",
      "name": "海淀门店",
      "fullAddress": "北京北京海淀区中关村大街1号",
      "city": "北京",
      "latitude": 39.96,
      "longitude": 116.31,
      "distance": 10.78
    }
  ]
}
```

| 响应字段 | 说明 |
|------|------|
| distance | 门店与用户当前位置的直线距离，单位 km，保留两位小数 |

### 6.2 获取当前模板

同 5.2，路径 `/inspection/onsite/template?storeId=101`

### 6.3 提交巡店记录

同 5.3，路径 `/inspection/onsite/submit`（请求体中 `type` 为 `"onsite"`，额外支持 `signInPhotoUrl`、`signOutPhotoUrl`、`storeManagerSignUrl`、`inspectorSignUrl`）

---

## 7. 巡店记录 `/inspectionRecord`

### 7.1 记录列表（分页）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionRecord/page?pageNum=1&pageSize=10&type=remote&storeId=101` |

**响应**：
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "1001",
        "storeId": "101",
        "storeName": "朝阳旗舰店",
        "inspectorId": "201",
        "inspectorName": "张三",
        "type": "remote",
        "score": 20,
        "totalScore": 25,
        "qualifiedCount": 4,
        "unqualifiedCount": 1,
        "notApplicableCount": 0,
        "checkedCount": 5,
        "totalCount": 5,
        "duration": 1800,
        "summary": "地面有油渍需整改",
        "status": "completed",
        "createTime": "2026-07-20 14:30:00"
      }
    ],
    "total": 12,
    "size": 10,
    "current": 1
  }
}
```

### 7.2 记录详情（含点检项结果）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionRecord/detail?id=1001` |

**响应**：`InspectionRecordDetailVO`
```json
{
  "code": 200,
  "data": {
    "id": "1001",
    "storeId": "101",
    "storeName": "朝阳旗舰店",
    "storeFullAddress": "北京北京朝阳区建国路88号",
    "inspectorId": "201",
    "inspectorName": "张三",
    "type": "remote",
    "score": 20,
    "totalScore": 25,
    "qualifiedCount": 4,
    "unqualifiedCount": 1,
    "duration": 1800,
    "summary": "地面有油渍需整改",
    "status": "completed",
    "createTime": "2026-07-20 14:30:00",
    "items": [
      {
        "id": "5001",
        "recordId": "1001",
        "itemId": "501",
        "itemName": "地面清洁",
        "itemStandard": "无污渍无杂物",
        "itemScore": 5,
        "status": "unqualified",
        "actualScore": 0,
        "remark": "地面有明显油渍",
        "photoUrls": [],
        "workOrderId": "2001",
        "workOrderStatus": "assigned",
        "workOrderNo": "WO202607201430000001",
        "categoryName": "环境卫生"
      }
    ]
  }
}
```

**字段说明**：
- `workOrderId`：若已关联工单则返回工单ID，`null` 表示未创建工单
- `workOrderStatus` / `workOrderNo`：关联工单的状态和编号，前端据此显示"创建工单"按钮或工单链接

### 7.3 巡店首页统计

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionRecord/homeStats` |

**响应**：
```json
{
  "code": 200,
  "data": {
    "todayCount": 3,
    "todayAvgScore": 85,
    "todayProblemCount": 2,
    "recentRecords": [{ ... }]
  }
}
```

---

## 8. 工单 `/workOrder`

### 8.1 工单列表（分页）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/workOrder/page?pageNum=1&pageSize=10&status=assigned` |

**参数**：`status` 可选，筛选工单状态

**响应**：
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "2001",
        "orderNo": "WO202607201430000001",
        "storeId": "101",
        "storeName": "朝阳旗舰店",
        "category": "环境卫生",
        "severity": "general",
        "description": "地面有明显油渍",
        "requirement": "彻底清洁地面",
        "deadline": "2026-07-22 18:00:00",
        "assigneeId": "202",
        "assigneeName": "李四",
        "creatorId": "201",
        "creatorName": "张三",
        "status": "assigned",
        "isOvertime": 0,
        "createTime": "2026-07-20 14:35:00"
      }
    ],
    "total": 8,
    "size": 10,
    "current": 1
  }
}
```

### 8.2 工单详情（含操作日志）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/workOrder/detail?id=2001` |

**响应**：`WorkOrderDetailVO`
```json
{
  "code": 200,
  "data": {
    "id": "2001",
    "orderNo": "WO202607201430000001",
    "storeId": "101",
    "storeName": "朝阳旗舰店",
    "category": "环境卫生",
    "severity": "general",
    "description": "地面有明显油渍",
    "requirement": "彻底清洁地面",
    "deadline": "2026-07-22 18:00:00",
    "assigneeId": "202",
    "assigneeName": "李四",
    "creatorId": "201",
    "creatorName": "张三",
    "status": "assigned",
    "inspectionRecordId": "1001",
    "photoUrls": [],
    "rectificationPhotoUrls": [],
    "rectificationRemark": null,
    "rejectReason": null,
    "isOvertime": 0,
    "createTime": "2026-07-20 14:35:00",
    "operationLogs": [
      {
        "action": "create",
        "operatorId": "201",
        "operatorName": "张三",
        "remark": "创建工单",
        "createTime": "2026-07-20 14:35:00"
      }
    ]
  }
}
```

### 8.3 新建工单

| 项目 | 内容 |
|------|------|
| 方法 | **POST** |
| 路径 | `/workOrder/save` |

**请求体**：
```json
{
  "storeId": "101",
  "category": "环境卫生",
  "severity": "general",
  "description": "地面有明显油渍，存在安全隐患",
  "requirement": "彻底清洁地面",
  "deadline": "2026-07-22 18:00:00",
  "assigneeId": "202",
  "inspectionRecordId": "1001",
  "inspectionRecordItemId": "5001",
  "photoUrls": []
}
```

**说明**：新建后状态为 `assigned`。`inspectionRecordId` 和 `inspectionRecordItemId` 为可选，关联巡店记录时填写。

### 8.4 开始处理

| 项目 | 内容 |
|------|------|
| 说明 | 状态 `assigned` → `processing` |
| 方法 | **PUT** |
| 路径 | `/workOrder/start?id=2001` |

### 8.5 提交整改

| 项目 | 内容 |
|------|------|
| 说明 | 状态 `processing` → `audit` |
| 方法 | **PUT** |
| 路径 | `/workOrder/submit` |

**请求体**：
```json
{
  "id": "2001",
  "rectificationPhotoUrls": "url1,url2",
  "rectificationRemark": "已使用清洁剂彻底清洗地面"
}
```

### 8.6 验收通过

| 项目 | 内容 |
|------|------|
| 说明 | 状态 `audit` → `closed` |
| 方法 | **PUT** |
| 路径 | `/workOrder/approve?id=2001` |

### 8.7 验收退回

| 项目 | 内容 |
|------|------|
| 说明 | 状态 `audit` → `assigned` |
| 方法 | **PUT** |
| 路径 | `/workOrder/reject` |

**请求体**：
```json
{
  "id": "2001",
  "rejectReason": "地面仍有顽固污渍，请重新处理"
}
```

### 8.8 某门店可选责任人

| 项目 | 内容 |
|------|------|
| 说明 | 创建工单时选择责任人（门店员工） |
| 方法 | **GET** |
| 路径 | `/workOrder/assignableUsers?storeId=101` |

**响应**：
```json
{
  "code": 200,
  "data": [
    { "id": "202", "username": "worker01", "realName": "李四" }
  ]
}
```

---

## 9. 图片中心 `/inspectionPhoto`

### 9.1 图片列表（分页）

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionPhoto/page?pageNum=1&pageSize=20&photoType=snapshot&recordId=1001` |

**参数**：`photoType` 和 `recordId` 均为可选筛选。

**响应**：
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "7001",
        "recordId": "1001",
        "photoUrl": "https://oss.example.com/photo.jpg",
        "photoType": "snapshot",
        "createTime": "2026-07-20 14:30:00"
      }
    ]
  }
}
```

### 9.2 图片详情

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/inspectionPhoto/detail?id=7001` |

---

## 10. 文件上传 `/inspection/file`

### 10.1 上传文件

| 项目 | 内容 |
|------|------|
| 说明 | 上传图片到 OSS |
| 方法 | **POST**（multipart/form-data） |
| 路径 | `/inspection/file/upload` |

**请求**：
```
Content-Type: multipart/form-data
file: (binary)
```

**响应**：
```json
{ "code": 200, "data": "https://oss.example.com/upload/xxx.jpg" }
```

---

## 11. 省市区 `/region`

### 11.1 省份列表

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/region/listProvinces` |

**响应**：
```json
{
  "code": 200,
  "data": [
    { "code": "110000", "name": "北京" },
    { "code": "440000", "name": "广东" }
  ]
}
```

### 11.2 城市列表

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/region/listCities?provinceCode=440000` |

**响应**：
```json
{
  "code": 200,
  "data": [
    { "code": "440100", "name": "广州市" },
    { "code": "440300", "name": "深圳市" }
  ]
}
```

### 11.3 区县列表

| 项目 | 内容 |
|------|------|
| 方法 | **GET** |
| 路径 | `/region/listDistricts?cityCode=440100` |
| 说明 | [AI推断] 当前版本返回空数组 |

---

## 12. 接口调用流程总结

### 12.1 巡店管理员首次配置

```
登录 → GET /identity/list → PUT /identity/switch(admin)
  → POST /store/save（创建门店）
  → POST /inspectionTemplate/save（创建模板）
  → PUT /inspectionTemplate/setCurrent
  → POST /inspectionTemplate/category/save
  → POST /inspectionTemplate/item/save
```

### 12.2 巡检员执行巡店→创建工单

```
登录 → 获取身份 → 切换为 inspector
  → GET /inspection/remote/stores
  → GET /inspection/remote/template
  → POST /inspection/remote/submit（提交巡店）
  → GET /inspectionRecord/detail（查看不合格项）
  → GET /workOrder/assignableUsers（选择责任人）
  → POST /workOrder/save（创建工单）
```

### 12.3 门店员工处理工单

```
登录 → 切换为 store_manager
  → GET /workOrder/page（查看待处理工单）
  → PUT /workOrder/start（开始处理）
  → POST /inspection/file/upload（上传整改照片）
  → PUT /workOrder/submit（提交整改）
```

### 12.4 巡检员验收工单

```
切换回 inspector 身份
  → GET /workOrder/detail（查看整改内容）
  → PUT /workOrder/approve（验收通过）
  或 PUT /workOrder/reject（验收退回 + 填写原因）
```

### 12.5 多角色身份切换

```
登录 → GET /identity/list（返回多条记录）
  → 前端渲染身份选择器
  → 用户选择 → PUT /identity/switch
  → 后续所有请求按当前身份上下文做数据隔离
```

---

## 13. 工单状态流转图

```
┌──────────┐    开始处理       ┌──────────┐    提交整改       ┌──────────┐    验收通过       ┌──────────┐
│ assigned │ ─────────────→ │processing│ ─────────────→ │  audit   │ ─────────────→ │  closed  │
│ (待处理)  │                 │ (处理中)  │                 │ (待验收)  │                 │ (已关闭)  │
└──────────┘                 └──────────┘                 └──────────┘                 └──────────┘
     ↑                                                        │
     └──────────────── 验收退回 ──────────────────────────────┘
```

| 操作 | 接口 | 角色 |
|------|------|------|
| 创建工单 | `POST /workOrder/save` | 巡检员 |
| 开始处理 | `PUT /workOrder/start` | 门店员工 |
| 提交整改 | `PUT /workOrder/submit` | 门店员工 |
| 验收通过 | `PUT /workOrder/approve` | 巡检员/管理员 |
| 验收退回 | `PUT /workOrder/reject` | 巡检员/管理员 |
