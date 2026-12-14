# AI商企视界 2.0 - API 自测用例

> **更新日期**：2026-07-21
> **基于**：第2步角色流程走查报告 + tasks_v2.0.md
> **用途**：按角色顺序调用接口，验证完整业务流程

---

## 前置条件

- 服务地址：`http://localhost:9900`
- 认证方式：Header 携带 `authToken`（登录后获取，即 `/login/loginCaptcha` 返回值；注意 Header 名为 `authToken`，非 `token`）
- 雪花ID 以 `{xxxId}` 占位，需从上一步响应中获取真实值填入
- **重要**：登录接口走 `/login/loginCaptcha`（账号密码用 RSA 加密），非 `/login/login`

---

## 一、巡店管理员（A组织，user_id=100）

### 步骤1：登录
| 项目 | 内容 |
|------|------|
| 操作 | 巡店管理员登录（先调 `/login/captcha` 获取验证码） |
| 方法 | POST |
| 路径 | `/login/loginCaptcha` |
| 请求 | `{"username": "RSA加密的手机号", "password": "RSA加密的123456", "key": "验证码key", "captcha": "验证码"}` |
| 预期 | 返回加密 token，后续请求 Header 携带 `authToken` |

### 步骤2：获取身份列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看当前用户所有身份 |
| 方法 | GET |
| 路径 | `/identity/list` |
| 请求 | — |
| 预期 | 返回 `[{id: xxx, inspectionRole: "admin", ownerAdminId: 100, roleName: "巡店管理员"}]` |

### 步骤3：切换到管理员身份
| 项目 | 内容 |
|------|------|
| 操作 | 选定 admin 身份 |
| 方法 | POST |
| 路径 | `/identity/switch` |
| 请求 | `{"roleRecordId": "{步骤2返回的id}"}` |
| 预期 | 返回身份信息，role=admin, ownerAdminId=100 |

### 步骤4：创建门店
| 项目 | 内容 |
|------|------|
| 操作 | 创建朝阳旗舰店 |
| 方法 | POST |
| 路径 | `/store/save` |
| 请求 | `{"name": "朝阳旗舰店", "province": "北京", "city": "北京", "district": "朝阳区", "address": "建国路88号", "region": "华北", "deviceIds": []}` |
| 预期 | 返回门店对象，id={storeId_101} |
| 依赖 | 步骤3 |

### 步骤5：查看门店列表
| 项目 | 内容 |
|------|------|
| 操作 | 验证门店创建成功 |
| 方法 | GET |
| 路径 | `/store/list` |
| 请求 | — |
| 预期 | 返回列表含"朝阳旗舰店" |

### 步骤6：搜索门店
| 项目 | 内容 |
|------|------|
| 操作 | 按名称搜索 |
| 方法 | GET |
| 路径 | `/store/search?keyword=朝阳` |
| 请求 | — |
| 预期 | 返回匹配的门店 |

### 步骤7：查看可选摄像头
| 项目 | 内容 |
|------|------|
| 操作 | 查看未占用的摄像头 |
| 方法 | GET |
| 路径 | `/store/availableDevices` |
| 请求 | — |
| 预期 | 返回摄像头列表 |

### 步骤8：创建巡检员
| 项目 | 内容 |
|------|------|
| 操作 | 添加张三为巡检员 |
| 方法 | POST |
| 路径 | `/inspectionUser/saveInspector` |
| 请求 | `{"phone": "13800138001", "realName": "张三", "password": "123456"}` |
| 预期 | 返回巡检员信息 |
| 依赖 | 步骤3 |

### 步骤9：创建门店员工
| 项目 | 内容 |
|------|------|
| 操作 | 添加李四为门店员工 |
| 方法 | POST |
| 路径 | `/inspectionUser/saveStoreManager` |
| 请求 | `{"phone": "13800138002", "realName": "李四", "password": "123456", "storeIds": ["{storeId_101}"]}` |
| 预期 | 返回门店员工信息 |
| 依赖 | 步骤4 |

### 步骤10：查看子账号列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看当前管理员下的子账号 |
| 方法 | GET |
| 路径 | `/inspectionUser/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 返回巡检员张三和门店员工李四 |

### 步骤11：查询某门店员工列表
| 项目 | 内容 |
|------|------|
| 操作 | 查询朝阳旗舰店下的员工 |
| 方法 | GET |
| 路径 | `/inspectionUser/listByStore?storeId={storeId_101}` |
| 请求 | — |
| 预期 | 返回李四 |

### 步骤11a：编辑前校验（管理员不可编辑）
| 项目 | 内容 |
|------|------|
| 操作 | 校验巡检员张三是否可编辑 |
| 方法 | GET |
| 路径 | `/inspectionUser/checkEditable?userId=201` |
| 请求 | — |
| 预期 | 返回 `{"editable": true}`（巡检员非管理员） |

### 步骤11b：编辑子账号
| 项目 | 内容 |
|------|------|
| 操作 | 修改张三的姓名 |
| 方法 | POST |
| 路径 | `/inspectionUser/update` |
| 请求 | `{"userId": 201, "realName": "张三(修改)", "inspectionRole": "inspector"}` |
| 预期 | 返回"编辑成功" |
| 依赖 | 步骤8 |

### 步骤11c：重置密码
| 项目 | 内容 |
|------|------|
| 操作 | 重置门店员工李四的密码 |
| 方法 | POST |
| 路径 | `/inspectionUser/resetPassword` |
| 请求 | `{"userId": 202}` |
| 预期 | 返回明文密码（结构：大写字母+小写字母+特殊符号+手机号） |
| 依赖 | 步骤9 |

### 步骤11d：删除子账号（不可删除管理员自身）
| 项目 | 内容 |
|------|------|
| 操作 | 尝试删除管理员自身的 admin 角色记录（应失败） |
| 方法 | DELETE |
| 路径 | `/inspectionUser/delete?id={步骤2返回的admin角色id}` |
| 请求 | — |
| 预期 | 返回 500，message 含"管理员"相关提示 |

### 步骤12：创建点检模板
| 项目 | 内容 |
|------|------|
| 操作 | 创建餐饮标准模板 |
| 方法 | POST |
| 路径 | `/inspectionTemplate/save` |
| 请求 | `{"name": "餐饮标准模板", "industry": "餐饮"}` |
| 预期 | 返回模板对象，id={templateId_301} |
| 依赖 | 步骤3 |

### 步骤13：设为当前模板
| 项目 | 内容 |
|------|------|
| 操作 | 将模板设为当前使用 |
| 方法 | POST |
| 路径 | `/inspectionTemplate/setCurrent?id={templateId_301}` |
| 请求 | — |
| 预期 | 返回"设置成功" |
| 依赖 | 步骤12 |

### 步骤14：新建分类
| 项目 | 内容 |
|------|------|
| 操作 | 创建"环境卫生"分类 |
| 方法 | POST |
| 路径 | `/inspectionTemplate/category/save` |
| 请求 | `{"templateId": {templateId_301}, "name": "环境卫生", "icon": "🧹", "sortOrder": 1}` |
| 预期 | 返回分类对象，id={categoryId_401} |
| 依赖 | 步骤12 |

### 步骤15：新建点检项
| 项目 | 内容 |
|------|------|
| 操作 | 创建"地面清洁"点检项 |
| 方法 | POST |
| 路径 | `/inspectionTemplate/item/save` |
| 请求 | `{"categoryId": {categoryId_401}, "name": "地面清洁", "standard": "无污渍无杂物", "score": 5, "fineAmount": 0, "sortOrder": 1}` |
| 预期 | 返回点检项对象，id={itemId_501} |
| 依赖 | 步骤14 |

### 步骤16：查看模板详情
| 项目 | 内容 |
|------|------|
| 操作 | 验证模板包含分类和点检项 |
| 方法 | GET |
| 路径 | `/inspectionTemplate/detail?id={templateId_301}` |
| 请求 | — |
| 预期 | 返回模板含 categories[{items[...]}] |
| 依赖 | 步骤12-15 |

---

## 二、巡检员（张三，user_id=201）

### 步骤17：登录
| 项目 | 内容 |
|------|------|
| 操作 | 巡检员登录 |
| 方法 | POST |
| 路径 | `/login/loginCaptcha` |
| 请求 | `{"username": "RSA加密的13800138001", "password": "RSA加密的123456", "key": "验证码key", "captcha": "验证码"}` |
| 预期 | 返回 token |

### 步骤18：获取身份列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看当前用户所有身份 |
| 方法 | GET |
| 路径 | `/identity/list` |
| 请求 | — |
| 预期 | 返回 `[{inspectionRole: "inspector", ownerAdminId: 100}]` |

### 步骤19：切换到巡检员身份
| 项目 | 内容 |
|------|------|
| 操作 | 选定 inspector 身份 |
| 方法 | POST |
| 路径 | `/identity/switch` |
| 请求 | `{"roleRecordId": "{步骤18返回的id}"}` |
| 预期 | 返回身份信息，role=inspector, ownerAdminId=100 |

### 步骤20：查看可巡店门店
| 项目 | 内容 |
|------|------|
| 操作 | 远程巡店 - 查看门店列表 |
| 方法 | GET |
| 路径 | `/inspection/remote/stores` |
| 请求 | — |
| 预期 | 返回朝阳旗舰店等门店 |
| 依赖 | 步骤19 |

### 步骤21：获取当前模板
| 项目 | 内容 |
|------|------|
| 操作 | 获取巡店管理员的当前模板 |
| 方法 | GET |
| 路径 | `/inspection/remote/template?storeId={storeId_101}` |
| 请求 | — |
| 预期 | 返回模板301 + 分类401 + 点检项501 |

### 步骤22：提交远程巡店
| 项目 | 内容 |
|------|------|
| 操作 | 完成巡店并提交 |
| 方法 | POST |
| 路径 | `/inspection/remote/submit` |
| 请求 | `{"storeId": {storeId_101}, "type": "remote", "score": 20, "totalScore": 25, "qualifiedCount": 4, "unqualifiedCount": 1, "notApplicableCount": 0, "checkedCount": 5, "totalCount": 5, "duration": 1800, "summary": "地面有油渍需整改", "items": [{"itemId": {itemId_501}, "itemName": "地面清洁", "itemStandard": "无污渍无杂物", "itemScore": 5, "status": "unqualified", "actualScore": 0, "photoUrls": [], "remark": "地面有明显油渍"}]}` |
| 预期 | 返回巡店记录，id={recordId_1001} |
| 说明 | `items` 中的 `itemName`/`itemStandard`/`itemScore` 后端不使用前端传值，从数据库按 `itemId` 重新取值；`qualifiedCount`/`unqualifiedCount`/`checkedCount` 等统计字段由后端根据 items 重新计算，前端传值被覆盖 |
| 依赖 | 步骤20, 21 |

### 步骤23：查看巡店记录列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看历史巡店记录 |
| 方法 | GET |
| 路径 | `/inspectionRecord/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 返回含记录1001 |
| 依赖 | 步骤22 |

### 步骤24：查看巡店记录详情
| 项目 | 内容 |
|------|------|
| 操作 | 查看巡店详情含点检项结果 |
| 方法 | GET |
| 路径 | `/inspectionRecord/detail?id={recordId_1001}` |
| 请求 | — |
| 预期 | 返回详情含 items（点检项结果），score=20, unqualifiedCount=1 |
| 依赖 | 步骤22 |

### 步骤25：查看可选责任人
| 项目 | 内容 |
|------|------|
| 操作 | 获取朝阳旗舰店的可选门店员工 |
| 方法 | GET |
| 路径 | `/workOrder/assignableUsers?storeId={storeId_101}` |
| 请求 | — |
| 预期 | 返回李四`[{id: "202", username: "13800138002", realName: "李四"}]`（注意：id 为 String 类型，username 为解密后手机号） |

### 步骤26：为不合格项创建工单
| 项目 | 内容 |
|------|------|
| 操作 | 创建整改工单 |
| 方法 | POST |
| 路径 | `/workOrder/save` |
| 请求 | `{"storeId": {storeId_101}, "category": "环境卫生", "severity": "general", "description": "地面有明显油渍，存在安全隐患", "requirement": "彻底清洁地面", "deadline": "2026-07-22 18:00:00", "assigneeId": 202, "inspectionRecordId": {recordId_1001}, "inspectionRecordItemId": {步骤24返回的itemId}}`（注意：`inspectionRecordItemId` 为 Long 数字类型，非字符串） |
| 预期 | 返回工单，status="assigned", id={workOrderId_2001} |
| 依赖 | 步骤25, 步骤24 |

### 步骤27：查看工单列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看工单（巡检员视角） |
| 方法 | GET |
| 路径 | `/workOrder/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 含工单2001 |
| 依赖 | 步骤26 |

### 步骤28：查看工单详情
| 项目 | 内容 |
|------|------|
| 操作 | 查看工单含操作日志 |
| 方法 | GET |
| 路径 | `/workOrder/detail?id={workOrderId_2001}` |
| 请求 | — |
| 预期 | 返回详情，含 operationLogs[{action: "create"}] |
| 依赖 | 步骤26 |

---

## 三、门店员工（李四，user_id=202）

### 步骤29：登录
| 项目 | 内容 |
|------|------|
| 操作 | 门店员工登录 |
| 方法 | POST |
| 路径 | `/login/loginCaptcha` |
| 请求 | `{"username": "RSA加密的13800138002", "password": "RSA加密的123456", "key": "验证码key", "captcha": "验证码"}` |
| 预期 | 返回 token |

### 步骤30：获取身份列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看当前用户所有身份 |
| 方法 | GET |
| 路径 | `/identity/list` |
| 请求 | — |
| 预期 | 返回 `[{inspectionRole: "store_manager", ownerAdminId: 100, storeId: {storeId_101}}]` |

### 步骤31：切换到门店员工身份
| 项目 | 内容 |
|------|------|
| 操作 | 选定 store_manager 身份 |
| 方法 | POST |
| 路径 | `/identity/switch` |
| 请求 | `{"roleRecordId": "{步骤30返回的id}"}` |
| 预期 | 返回身份信息，role=store_manager, storeId={storeId_101} |

### 步骤32：查看工单列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看指派给自己的工单 |
| 方法 | GET |
| 路径 | `/workOrder/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 含工单2001，status="assigned" |
| 依赖 | 步骤31 |

### 步骤33：开始处理工单
| 项目 | 内容 |
|------|------|
| 操作 | 开始处理 |
| 方法 | POST |
| 路径 | `/workOrder/start` |
| 请求 | `{"id": {workOrderId_2001}}` |
| 预期 | 返回"开始处理成功"，状态 assigned → processing |
| 依赖 | 步骤32 |

### 步骤34：提交整改
| 项目 | 内容 |
|------|------|
| 操作 | 整改完成提交 |
| 方法 | POST |
| 路径 | `/workOrder/submit` |
| 请求 | `{"id": {workOrderId_2001}, "rectificationPhotoUrls": "photo_url_1,photo_url_2", "rectificationRemark": "已使用清洁剂彻底清洗地面，现已无油渍"}` |
| 预期 | 返回"提交整改成功"，状态 processing → audit |
| 依赖 | 步骤33 |

---

## 四、巡检员验收

### 步骤35：巡检员重新登录并切换身份
| 项目 | 内容 |
|------|------|
| 操作 | 重复步骤17-19 |
| 说明 | 切换回巡检员身份进行验收 |

### 步骤36：验收通过
| 项目 | 内容 |
|------|------|
| 操作 | 验收工单 |
| 方法 | POST |
| 路径 | `/workOrder/approve` |
| 请求 | `{"id": {workOrderId_2001}}` |
| 预期 | 返回"验收通过"，状态 audit → closed |
| 依赖 | 步骤35 |

### 步骤37：验证工单关闭
| 项目 | 内容 |
|------|------|
| 操作 | 查看工单详情确认状态 |
| 方法 | GET |
| 路径 | `/workOrder/detail?id={workOrderId_2001}` |
| 请求 | — |
| 预期 | status="closed"，含完整操作日志（create → start → submit → approve） |
| 依赖 | 步骤36 |

---

## 五、验收退回流程

### 步骤38：创建第二个不合格项工单
| 项目 | 内容 |
|------|------|
| 操作 | 重复步骤26，创建新工单 |
| 预期 | 返回新工单，status="assigned", id={workOrderId_2002} |

### 步骤39：门店员工处理并提交整改
| 项目 | 内容 |
|------|------|
| 操作 | 重复步骤33-34 |
| 预期 | 状态 processing → audit |

### 步骤40：验收退回
| 项目 | 内容 |
|------|------|
| 操作 | 巡检员验收退回 |
| 方法 | POST |
| 路径 | `/workOrder/reject` |
| 请求 | `{"id": {workOrderId_2002}, "rejectReason": "地面仍有顽固污渍，请使用强力清洁剂重新处理"}` |
| 预期 | 返回"已退回"，状态 audit → rejected |
| 依赖 | 步骤39 |

### 步骤41：门店员工重新处理
| 项目 | 内容 |
|------|------|
| 操作 | 门店员工重新开始处理 |
| 方法 | POST |
| 路径 | `/workOrder/start` |
| 请求 | `{"id": {workOrderId_2002}}` |
| 预期 | 状态 rejected → processing |

### 步骤42：门店员工重新提交
| 项目 | 内容 |
|------|------|
| 操作 | 重新提交整改 |
| 方法 | POST |
| 路径 | `/workOrder/submit` |
| 请求 | `{"id": {workOrderId_2002}, "rectificationRemark": "已使用强力清洁剂重新处理"}` |
| 预期 | 状态 processing → audit |

### 步骤43：验收通过
| 项目 | 内容 |
|------|------|
| 操作 | 巡检员再次验收通过 |
| 方法 | POST |
| 路径 | `/workOrder/approve` |
| 请求 | `{"id": {workOrderId_2002}}` |
| 预期 | 状态 audit → closed |

---

## 六、多角色场景（用户X）

### 步骤44：用户X登录
| 项目 | 内容 |
|------|------|
| 操作 | 用户X登录（拥有3个身份） |
| 方法 | POST |
| 路径 | `/login/loginCaptcha` |
| 请求 | `{"username": "RSA加密的user_x", "password": "RSA加密的123456", "key": "验证码key", "captcha": "验证码"}` |
| 预期 | 返回 token |

### 步骤45：获取身份列表（3条）
| 项目 | 内容 |
|------|------|
| 操作 | 查看所有身份 |
| 方法 | GET |
| 路径 | `/identity/list` |
| 请求 | — |
| 预期 | 返回3条记录：admin(ownerAdminId=999), inspector(ownerAdminId=200), store_manager(ownerAdminId=300, storeId=S5) |

### 步骤46：切换到B组织巡检员身份
| 项目 | 内容 |
|------|------|
| 操作 | 切换身份 |
| 方法 | PUT |
| 路径 | `/identity/switch` |
| 请求 | `{"roleRecordId": "{inspector记录的id}"}` |
| 预期 | ownerAdminId=200, role=inspector |

### 步骤47：验证数据隔离
| 项目 | 内容 |
|------|------|
| 操作 | 查看可巡店门店 |
| 方法 | GET |
| 路径 | `/inspection/remote/stores` |
| 请求 | — |
| 预期 | 仅返回ownerAdminId=200的门店，不包含ownerAdminId=100或999的门店 |

### 步骤48：门店切换校验（无未处理工单）
| 项目 | 内容 |
|------|------|
| 操作 | 管理员将门店员工从S5改绑到S6前校验 |
| 方法 | GET |
| 路径 | `/identity/checkStoreSwitch?storeId={S5}&userId={用户X的id}` |
| 请求 | — |
| 预期 | 返回 `true`（无可切换工单则通过） |

### 步骤49：门店切换校验（有未处理工单）
| 项目 | 内容 |
|------|------|
| 操作 | 校验存在未处理工单的场景 |
| 方法 | GET |
| 路径 | `/identity/checkStoreSwitch?storeId={S5}&userId={用户X的id}` |
| 请求 | — |
| 预期 | 返回 `false`（前端提示"该员工在门店S5下还有N条未处理工单"） |

---

## 七、辅助接口

### 步骤50：巡店首页统计
| 项目 | 内容 |
|------|------|
| 操作 | 获取今日统计 |
| 方法 | GET |
| 路径 | `/inspectionRecord/homeStats` |
| 请求 | — |
| 预期 | todayCount, todayAvgScore, todayProblemCount, recentRecords(最近5条) |

### 步骤51：地区树
| 项目 | 内容 |
|------|------|
| 操作 | 获取湖南地区树（复用现有接口） |
| 方法 | GET |
| 路径 | `/region/regionTree` |
| 请求 | — |
| 预期 | 返回湖南地区树结构 |

### 步骤52-53：省市区选择（复用 `/region/regionTree`，无需单独接口）

### 步骤53：按城市查门店
|------|------|
| 操作 | GPS匹配 - 按城市搜索门店 |
| 方法 | GET |
| 路径 | `/store/listByCity?city=北京` |
| 请求 | — |
| 预期 | 返回朝阳旗舰店 |

### 步骤54：图片列表
| 项目 | 内容 |
|------|------|
| 操作 | 查看巡店照片 |
| 方法 | GET |
| 路径 | `/inspectionPhoto/page?pageNum=1&pageSize=20&photoType=snapshot` |
| 请求 | — |
| 预期 | 返回照片列表 |

### 步骤55：文件上传
| 项目 | 内容 |
|------|------|
| 操作 | 上传文件到OSS |
| 方法 | POST（multipart/form-data） |
| 路径 | `/inspection/file/upload` |
| 请求 | `file=@/path/to/photo.jpg` |
| 预期 | 返回文件URL占位 |

---

## 八、一键顺序调用清单

按编号顺序执行，`→` 表示需等上一步完成并取返回值：

```
1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11 → 11a → 11b → 11c → 11d → 12 → 13 → 14 → 15 → 16
  ↓
17 → 18 → 19 → 20 → 21 → 22 → 23 → 24 → 25 → 26 → 27 → 28
  ↓
29 → 30 → 31 → 32 → 33 → 34
  ↓
35(=17-19) → 36 → 37
  ↓
38(=26) → 39(=33-34) → 40 → 41 → 42 → 43
  ↓
44 → 45 → 46 → 47 → 48 → 49
  ↓
50 → 51 → 52 → 53 → 54 → 55
```

**关键数据依赖链**：

```
storeId_101 ← 步骤4
user_inspection_role.id ← 步骤2/18/30/45
recordId_1001 ← 步骤22
workOrderId_2001 ← 步骤26
workOrderId_2002 ← 步骤38
```

---

## 附录：状态校验清单

| 步骤 | 校验内容 | 预期状态 |
|:--:|------|------|
| 26 | 巡店提交工单(带责任人) | work_order.status = "assigned" |
| 26.1 | 独立新建工单(不带责任人) | work_order.status = "pending_assign" |
| 26.2 | 指派责任人后 | work_order.status = "assigned" |
| 33 | 开始处理后 | work_order.status = "processing" |
| 34 | 提交整改后 | work_order.status = "audit" |
| 36 | 验收通过后 | work_order.status = "closed" |
| 37 | 操作日志完整性(巡店) | create → assign → start → submit → approve |
| 37.1 | 操作日志完整性(独立) | create → assign → start → submit → approve |
| 40 | 验收退回后 | work_order.status = "rejected"，含 reject_reason |
| 41 | 退回后开始处理 | work_order.status = "processing" |
| 43 | 最终关闭 | work_order.status = "closed" |
| 47 | 数据隔离 | 不同 ownerAdminId 数据互不可见 |
