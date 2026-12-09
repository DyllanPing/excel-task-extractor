# AI 预警市监局推送 —— API 自测用例

> **生成日期**：2026-07-01
> **基于**：`docs/requirements-ai-warning.md` + `docs/tasks-ai-warning.md`（A-17 / A-18）
> **用途**：按角色顺序调用接口，验证 AI 预警推送市监局的完整业务流程

---

## 前置条件

- 服务地址：`http://localhost:9900`
- 认证方式：Header 携带 `token`（登录后获取，即 `/login/loginCaptcha` 返回值）
- 雪花ID 以 `{xxxId}` 占位，需从上一步响应中获取真实值填入
- **重要**：登录接口走 `/login/loginCaptcha`（账号密码用 RSA 加密），非 `/login/login`
- **数据库前提**：已执行 `docs/sql/v1.8.1/` 下 3 个 SQL 脚本
- **设备前提**：至少存在 1 台已推送市监局的设备（`mclz_device_push_mapping.push_status=1`）且配置了算法（`ai_device_config.delete_status=0`）

---

## 一、管理员登录与基础准备

### 步骤1：管理员登录
| 项目 | 内容 |
|------|------|
| 操作 | 管理员登录（先调 `/login/captcha` 获取验证码） |
| 方法 | POST |
| 路径 | `/login/loginCaptcha` |
| 请求 | `{"username": "RSA加密的admin", "password": "RSA加密的123456", "key": "验证码key", "captcha": "验证码"}` |
| 预期 | 返回加密 token，后续请求 Header 携带 `token` |

### 步骤2：获取地区树
| 项目 | 内容 |
|------|------|
| 操作 | 获取地市树用于区域筛选 |
| 方法 | GET |
| 路径 | `/region/regionTree` |
| 请求 | — |
| 预期 | 返回地区树，记录 `{regionId_430100}`（长沙市）用于后续筛选 |

---

## 二、推送方式配置（/admin/push-config）

### 步骤3：查看推送方式配置列表
| 项目 | 内容 |
|------|------|
| 操作 | 分页查询已推送市监局设备的推送方式配置 |
| 方法 | GET |
| 路径 | `/admin/push-config/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 返回列表，每条记录含 `equipmentId`、`algorithmId`、`pushMethod`、`pushMethodDesc`、`regionName`；记录 `{equipmentId_501}` + `{algorithmId_5}` |
| 依赖 | 步骤1 |

### 步骤4：按区域筛选配置列表
| 项目 | 内容 |
|------|------|
| 操作 | 按地市树节点筛选 |
| 方法 | GET |
| 路径 | `/admin/push-config/page?pageNum=1&pageSize=10&regionId={regionId_430100}` |
| 请求 | — |
| 预期 | 仅返回该区域下设备的配置记录 |
| 依赖 | 步骤2、步骤3 |

### 步骤5：按设备名称模糊搜索
| 项目 | 内容 |
|------|------|
| 操作 | 设备名称模糊搜索 |
| 方法 | GET |
| 路径 | `/admin/push-config/page?pageNum=1&pageSize=10&equipmentName=门口` |
| 请求 | — |
| 预期 | 返回设备名称含"门口"的配置记录 |

### 步骤6：按推送方式筛选
| 项目 | 内容 |
|------|------|
| 操作 | 筛选"立刻推送"配置 |
| 方法 | GET |
| 路径 | `/admin/push-config/page?pageNum=1&pageSize=10&pushMethod=1` |
| 请求 | — |
| 预期 | 仅返回 `pushMethod=1` 的记录 |

### 步骤7：单条变更推送方式为"立刻推送"
| 项目 | 内容 |
|------|------|
| 操作 | 将某设备+算法组合配置为立刻推送 |
| 方法 | POST |
| 路径 | `/admin/push-config/updatePushMethod` |
| 请求 | `{"equipmentId": "{equipmentId_501}", "algorithmId": 5, "pushMethod": 1}` |
| 预期 | 返回"变更成功" |
| 依赖 | 步骤3 |

### 步骤8：单条变更推送方式为"人工多选"
| 项目 | 内容 |
|------|------|
| 操作 | 修改为人工多选模式 |
| 方法 | POST |
| 路径 | `/admin/push-config/updatePushMethod` |
| 请求 | `{"equipmentId": "{equipmentId_501}", "algorithmId": 5, "pushMethod": 2}` |
| 预期 | 返回"变更成功"；该设备+算法下未推送预警 `pushMethod` 同步更新为 2 |
| 依赖 | 步骤7 |

### 步骤9：批量变更推送方式
| 项目 | 内容 |
|------|------|
| 操作 | 批量变更多个设备+算法组合 |
| 方法 | POST |
| 路径 | `/admin/push-config/updatePushMethod` |
| 请求 | `{"configs": [{"equipmentId": "{equipmentId_501}", "algorithmId": 5, "pushMethod": 1}, {"equipmentId": "{equipmentId_502}", "algorithmId": 6, "pushMethod": 2}]}` |
| 预期 | 返回"变更成功" |
| 依赖 | 步骤3 |

### 步骤10：校验配置前提（未推送市监局设备应失败）
| 项目 | 内容 |
|------|------|
| 操作 | 对未推送市监局的设备配置推送方式 |
| 方法 | POST |
| 路径 | `/admin/push-config/updatePushMethod` |
| 请求 | `{"equipmentId": "{未推送设备ID}", "algorithmId": 5, "pushMethod": 1}` |
| 预期 | 返回 500，message 含"设备未推送市监局" |

### 步骤11：校验配置前提（未配置算法应失败）
| 项目 | 内容 |
|------|------|
| 操作 | 对未配置算法的设备+算法组合配置推送方式 |
| 方法 | POST |
| 路径 | `/admin/push-config/updatePushMethod` |
| 请求 | `{"equipmentId": "{equipmentId_501}", "algorithmId": 999, "pushMethod": 1}` |
| 预期 | 返回 500，message 含"设备未配置该算法" |

---

## 三、AI 预警列表查询（/supervisor/warning）

### 步骤12：查询预警分页列表
| 项目 | 内容 |
|------|------|
| 操作 | 查询所有预警 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 返回列表含 `pushStatus`、`syncStatus`、`pushMethod`、`deleteSyncStatus` 及对应 `Desc` 字段；记录 `{alarmId_1001}` |
| 依赖 | 步骤1 |

### 步骤13：按推送状态筛选
| 项目 | 内容 |
|------|------|
| 操作 | 筛选推送失败的预警 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10&pushStatus=3` |
| 请求 | — |
| 预期 | 仅返回 `pushStatus=3` 的预警 |

### 步骤14：按设备名称模糊搜索
| 项目 | 内容 |
|------|------|
| 操作 | 设备名称模糊搜索 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10&equipmentName=门口` |
| 请求 | — |
| 预期 | 返回设备名称含"门口"的预警 |

### 步骤15：按告警类型筛选
| 项目 | 内容 |
|------|------|
| 操作 | 按算法ID筛选 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10&algorithmId=5` |
| 请求 | — |
| 预期 | 仅返回 `algorithmId=5` 的预警 |

### 步骤16：按时间区间筛选
| 项目 | 内容 |
|------|------|
| 操作 | 按时间区间筛选 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10&startTime=2026-07-01 00:00:00&endTime=2026-07-01 23:59:59` |
| 请求 | — |
| 预期 | 仅返回 `alarmTime` 在区间内的预警 |

### 步骤17：按区域筛选
| 项目 | 内容 |
|------|------|
| 操作 | 按地市树节点筛选 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10&regionId={regionId_430100}` |
| 请求 | — |
| 预期 | 仅返回该区域下设备的预警（走 `equipment_camera.area_code` 筛选） |
| 依赖 | 步骤2 |

---

## 四、自动推送触发验证（F-05）

### 步骤18：触发有效告警产生
| 项目 | 内容 |
|------|------|
| 操作 | 通过设备产生有效告警（mock Kafka 消息或等待真实告警） |
| 方法 | — |
| 路径 | — |
| 请求 | 触发 `KafkaClient.createAlarm()` 落库一条有效告警（`deleteStatus=false`） |
| 预期 | 告警落库后，根据设备+算法推送方式配置决定 `pushStatus`：
- `pushMethod=1`：`pushStatus=1`（推送中），异步推送任务触发
- `pushMethod=2`：`pushStatus=0`（待推送），不自动推送
- `pushMethod=0`：`pushStatus=0`（待推送），不自动推送 |
| 依赖 | 步骤7（已配置 `pushMethod=1`） |

### 步骤19：验证自动推送结果（立刻推送模式）
| 项目 | 内容 |
|------|------|
| 操作 | 等待异步推送任务完成（约 5-30s），查询预警状态 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | `pushMethod=1` 的预警最终 `pushStatus=2`（推送成功）且 `syncStatus=1`（已同步） |
| 依赖 | 步骤18 |

### 步骤20：验证被过滤告警不触发推送
| 项目 | 内容 |
|------|------|
| 操作 | 触发被频率间隔过滤的告警（`deleteStatus=true`） |
| 方法 | — |
| 路径 | — |
| 请求 | — |
| 预期 | 该告警 `deleteStatus=true`，不触发推送任务，`pushStatus=0` |

---

## 五、手动推送（F-06 人工多选模式）

### 步骤21：切换为人工多选模式
| 项目 | 内容 |
|------|------|
| 操作 | 重复步骤8，将 `{equipmentId_501}` + `algorithmId=5` 配置为 `pushMethod=2` |
| 预期 | 配置成功 |
| 依赖 | 步骤8 |

### 步骤22：触发人工多选模式告警
| 项目 | 内容 |
|------|------|
| 操作 | 重复步骤18，产生新告警 |
| 预期 | 告警 `pushStatus=0`（待推送），`pushMethod=2`，不自动推送 |
| 依赖 | 步骤21 |

### 步骤23：手动单条推送
| 项目 | 内容 |
|------|------|
| 操作 | 手动推送单条预警 |
| 方法 | POST |
| 路径 | `/supervisor/warning/push` |
| 请求 | `{"alarmIds": ["{alarmId_1001}"]}` |
| 预期 | 返回"推送任务已提交"；异步推送成功后 `pushStatus=2`、`syncStatus=1` |
| 依赖 | 步骤22 |

### 步骤24：批量推送
| 项目 | 内容 |
|------|------|
| 操作 | 批量推送多条预警 |
| 方法 | POST |
| 路径 | `/supervisor/warning/push` |
| 请求 | `{"alarmIds": ["{alarmId_1001}", "{alarmId_1002}"]}` |
| 预期 | 返回"推送任务已提交"；所有预警最终 `pushStatus=2` |
| 依赖 | 步骤22 |

### 步骤25：空列表校验
| 项目 | 内容 |
|------|------|
| 操作 | 传空 alarmIds 列表 |
| 方法 | POST |
| 路径 | `/supervisor/warning/push` |
| 请求 | `{"alarmIds": []}` |
| 预期 | 返回 500，message 含"alarmIds 不能为空"（`@NotEmpty` 校验） |

---

## 六、重新推送失败预警（F-06）

### 步骤26：模拟推送失败
| 项目 | 内容 |
|------|------|
| 操作 | 暂停市监局服务或断网，触发告警产生（重复步骤18） |
| 预期 | 重试3次后 `pushStatus=3`（推送失败），`alarm_push_log` 记录 `push_status=3` + `error_message` |

### 步骤27：重新推送单条失败预警
| 项目 | 内容 |
|------|------|
| 操作 | 手动重新推送失败的预警 |
| 方法 | POST |
| 路径 | `/supervisor/warning/retryPush` |
| 请求 | `{"alarmId": "{alarmId_1001}"}` |
| 预期 | 返回"重新推送任务已提交"；恢复市监局服务后 `pushStatus=2` |
| 依赖 | 步骤26 |

### 步骤28：重复推送非失败状态预警（应失败）
| 项目 | 内容 |
|------|------|
| 操作 | 对 `pushStatus=2` 的预警重新推送 |
| 方法 | POST |
| 路径 | `/supervisor/warning/retryPush` |
| 请求 | `{"alarmId": "{已成功推送的alarmId}"}` |
| 预期 | 返回 500，message 含"仅推送失败的预警可重新推送" |

### 步骤29：alarmId 为空校验
| 项目 | 内容 |
|------|------|
| 操作 | 不传 alarmId |
| 方法 | POST |
| 路径 | `/supervisor/warning/retryPush` |
| 请求 | `{}` |
| 预期 | 返回 500，message 含"alarmId 不能为空"（`@NotNull` 校验） |

---

## 七、删除同步（F-09）

### 步骤30：单条删除并同步
| 项目 | 内容 |
|------|------|
| 操作 | 删除单条预警并同步市监局 |
| 方法 | DELETE |
| 路径 | `/supervisor/warning/delete` |
| 请求 | `{"alarmIds": ["{alarmId_1001}"]}` |
| 预期 | 返回"删除任务已提交"；本地立即逻辑删除（`delete_status=1`），`deleteSyncStatus=1`（同步中），异步同步成功后 `deleteSyncStatus=2` |
| 依赖 | 步骤12 |

### 步骤31：批量删除并同步
| 项目 | 内容 |
|------|------|
| 操作 | 批量删除预警（前端需二次确认） |
| 方法 | DELETE |
| 路径 | `/supervisor/warning/delete` |
| 请求 | `{"alarmIds": ["{alarmId_1002}", "{alarmId_1003}"]}` |
| 预期 | 返回"删除任务已提交"；所有预警逻辑删除并异步同步 |
| 依赖 | 步骤12 |

### 步骤32：删除已同步预警不影响本地
| 项目 | 内容 |
|------|------|
| 操作 | 删除已删除的预警（应失败或幂等） |
| 方法 | DELETE |
| 路径 | `/supervisor/warning/delete` |
| 请求 | `{"alarmIds": ["{alarmId_1001}"]}` |
| 预期 | 返回 500 或幂等成功（视实现，记录行为） |
| 依赖 | 步骤30 |

### 步骤33：空列表校验
| 项目 | 内容 |
|------|------|
| 操作 | 传空 alarmIds 列表 |
| 方法 | DELETE |
| 路径 | `/supervisor/warning/delete` |
| 请求 | `{"alarmIds": []}` |
| 预期 | 返回 500，message 含"alarmIds 不能为空" |

---

## 八、重新同步删除失败预警（F-10）

### 步骤34：模拟删除同步失败
| 项目 | 内容 |
|------|------|
| 操作 | 暂停市监局服务，重复步骤30删除预警 |
| 预期 | 重试3次后 `deleteSyncStatus=3`（同步失败），`alarm_push_log`（`log_type=2`）记录失败原因 |

### 步骤35：重新同步单条失败预警
| 项目 | 内容 |
|------|------|
| 操作 | 手动重新同步删除失败的预警 |
| 方法 | POST |
| 路径 | `/supervisor/warning/retryDeleteSync` |
| 请求 | `{"alarmId": "{alarmId_1001}"}` |
| 预期 | 返回"重新同步任务已提交"；恢复市监局服务后 `deleteSyncStatus=2` |
| 依赖 | 步骤34 |

### 步骤36：重新同步非失败状态预警（应失败）
| 项目 | 内容 |
|------|------|
| 操作 | 对 `deleteSyncStatus=2` 的预警重新同步 |
| 方法 | POST |
| 路径 | `/supervisor/warning/retryDeleteSync` |
| 请求 | `{"alarmId": "{已同步成功的alarmId}"}` |
| 预期 | 返回 500，message 含"仅删除同步失败的预警可重新同步" |

### 步骤37：alarmId 为空校验
| 项目 | 内容 |
|------|------|
| 操作 | 不传 alarmId |
| 方法 | POST |
| 路径 | `/supervisor/warning/retryDeleteSync` |
| 请求 | `{}` |
| 预期 | 返回 500，message 含"alarmId 不能为空" |

---

## 九、导出 Excel（F-08）

### 步骤38：按当前筛选条件导出
| 项目 | 内容 |
|------|------|
| 操作 | 导出预警 Excel |
| 方法 | GET |
| 路径 | `/supervisor/warning/export?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 返回二进制流，触发浏览器下载 `AI预警列表_yyyyMMddHHmmss.xlsx` |
| 依赖 | 步骤12 |

### 步骤39：按筛选条件导出
| 项目 | 内容 |
|------|------|
| 操作 | 按推送状态筛选后导出 |
| 方法 | GET |
| 路径 | `/supervisor/warning/export?pushStatus=3` |
| 请求 | — |
| 预期 | 导出的 Excel 仅含推送失败的预警 |

### 步骤40：验证导出字段
| 项目 | 内容 |
|------|------|
| 操作 | 打开 Excel 校验字段 |
| 方法 | — |
| 路径 | — |
| 请求 | — |
| 预期 | 表头含：设备名称、设备编号、告警类型、告警内容、发生时间、推送方式、市监局同步、推送状态；嵌套对象已扁平化为字符串列 |
| 依赖 | 步骤38 |

### 步骤41：导出上限校验
| 项目 | 内容 |
|------|------|
| 操作 | 构造超过 10000 条数据后导出 |
| 方法 | GET |
| 路径 | `/supervisor/warning/export` |
| 请求 | — |
| 预期 | 仅导出前 10000 条（视实现，可记录行为） |

---

## 十、推送日志查询（F-06）

### 步骤42：按告警ID查询日志
| 项目 | 内容 |
|------|------|
| 操作 | 查询某告警的推送/删除同步日志 |
| 方法 | GET |
| 路径 | `/supervisor/warning/pushLog?alarmId={alarmId_1001}` |
| 请求 | — |
| 预期 | 返回日志列表，含 `logType`、`pushStatus`、`pushTime`、`retryCount`、`errorMessage`、`requestBody`、`responseBody` |
| 依赖 | 步骤23 或 步骤30 |

### 步骤43：日志类型区分
| 项目 | 内容 |
|------|------|
| 操作 | 校验日志类型区分推送与删除同步 |
| 方法 | GET |
| 路径 | `/supervisor/warning/pushLog?alarmId={alarmId_1001}` |
| 请求 | — |
| 预期 | 推送日志 `logType=1`，删除同步日志 `logType=2` |
| 依赖 | 步骤42 |

---

## 十一、地市管理员权限验证（F-12）

### 步骤44：地市管理员登录
| 项目 | 内容 |
|------|------|
| 操作 | 地市管理员登录 |
| 方法 | POST |
| 路径 | `/login/loginCaptcha` |
| 请求 | `{"username": "RSA加密的city_admin", "password": "RSA加密的123456", "key": "验证码key", "captcha": "验证码"}` |
| 预期 | 返回 token |

### 步骤45：地市管理员查询预警（数据隔离）
| 项目 | 内容 |
|------|------|
| 操作 | 地市管理员查询预警列表 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 仅返回该地市下属区县设备的预警（通过 `equipment_camera.area_code` 筛选） |
| 依赖 | 步骤44 |

### 步骤46：地市管理员查询推送配置（数据隔离）
| 项目 | 内容 |
|------|------|
| 操作 | 地市管理员查询推送方式配置 |
| 方法 | GET |
| 路径 | `/admin/push-config/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 仅返回该地市下属区县设备的配置 |
| 依赖 | 步骤44 |

### 步骤47：地市管理员变更推送方式
| 项目 | 内容 |
|------|------|
| 操作 | 地市管理员变更下属区县设备推送方式 |
| 方法 | POST |
| 路径 | `/admin/push-config/updatePushMethod` |
| 请求 | `{"equipmentId": "{下属区县设备ID}", "algorithmId": 5, "pushMethod": 1}` |
| 预期 | 返回"变更成功" |
| 依赖 | 步骤46 |

### 步骤48：地市管理员越权操作（应失败）
| 项目 | 内容 |
|------|------|
| 操作 | 地市管理员尝试变更非下属区县设备的推送方式 |
| 方法 | POST |
| 路径 | `/admin/push-config/updatePushMethod` |
| 请求 | `{"equipmentId": "{非下属区县设备ID}", "algorithmId": 5, "pushMethod": 1}` |
| 预期 | 返回 500，message 含"无权限"或"超出管辖区域" |

### 步骤49：区县管理员登录验证
| 项目 | 内容 |
|------|------|
| 操作 | 区县管理员登录并查询 |
| 方法 | GET |
| 路径 | `/supervisor/warning/page?pageNum=1&pageSize=10` |
| 请求 | — |
| 预期 | 仅返回该区县设备的预警 |

---

## 十二、一键顺序调用清单

按编号顺序执行，`→` 表示需等上一步完成并取返回值：

```
1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11
  ↓
12 → 13 → 14 → 15 → 16 → 17
  ↓
18 → 19 → 20
  ↓
21 → 22 → 23 → 24 → 25
  ↓
26 → 27 → 28 → 29
  ↓
30 → 31 → 32 → 33
  ↓
34 → 35 → 36 → 37
  ↓
38 → 39 → 40 → 41
  ↓
42 → 43
  ↓
44 → 45 → 46 → 47 → 48 → 49
```

**关键数据依赖链**：

```
regionId_430100 ← 步骤2
equipmentId_501 + algorithmId_5 ← 步骤3
alarmId_1001 ← 步骤12 或 步骤18
alarmId_1002 ← 步骤12 或 步骤18
```

---

## 附录：状态校验清单

| 步骤 | 校验内容 | 预期状态 |
|:--:|------|------|
| 7 | 配置为立刻推送 | `alarm_push_config.push_method=1`，该设备+算法下未推送告警 `ai_alarm_info.push_method=1` |
| 8 | 配置为人工多选 | `alarm_push_config.push_method=2`，该设备+算法下未推送告警 `ai_alarm_info.push_method=2` |
| 10 | 未推送市监局设备配置应失败 | 返回 500，message 含"设备未推送市监局" |
| 11 | 未配置算法组合配置应失败 | 返回 500，message 含"设备未配置该算法" |
| 18 | 有效告警自动推送触发 | `push_method=1` → `push_status=1`（推送中）；`push_method=2/0` → `push_status=0`（待推送） |
| 19 | 立刻推送模式最终状态 | `push_status=2`（推送成功）、`sync_status=1`（已同步） |
| 20 | 被过滤告警不触发推送 | `delete_status=true`，`push_status=0` |
| 23 | 手动单条推送成功 | `push_status=2`、`sync_status=1` |
| 24 | 批量推送成功 | 所有预警 `push_status=2` |
| 26 | 推送失败重试3次 | `push_status=3`，`alarm_push_log.push_status=3` + `error_message` 非空 |
| 27 | 重新推送成功 | `push_status=2` |
| 30 | 单条删除同步成功 | `delete_status=1`、`delete_sync_status=2` |
| 31 | 批量删除同步成功 | 所有预警 `delete_status=1`、`delete_sync_status=2` |
| 34 | 删除同步失败重试3次 | `delete_sync_status=3`，`alarm_push_log`（`log_type=2`）`push_status=3` |
| 35 | 重新同步成功 | `delete_sync_status=2` |
| 42 | 推送日志记录完整 | 含请求体、响应体、重试次数、错误信息 |
| 45 | 地市管理员数据隔离 | 仅返回下属区县设备数据 |
| 48 | 越权操作拦截 | 返回 500，message 含"无权限" |

---

## 附录：市监局接口字段映射（验证推送请求体）

推送预警时调用市监局 `addOrUpdateRiskIdentityInfo` 接口，请求体字段映射如下（用于校验 `alarm_push_log.request_body`）：

| 市监局字段 | 来源 | 说明 |
|-----------|------|------|
| `riskID` | `ai_alarm_info.id`（转 String） | 告警ID |
| `devID` | `mclz_device_push_mapping.platform_device_id` | 市监局平台设备ID |
| `channelID` | `mclz_device_push_mapping.platform_channel_id` | 市监局平台通道ID |
| `unisCID` | `equipment_camera.credit_code` | 统一社会信用代码 |
| `licNo` | `mclz_device_push_mapping.lic_no` | 许可证号 |
| `riskTypeCode` | `ai_algorithm.algorithm_code` | 风险类型编码 |
| `riskTypeMemo` | `ai_alarm_info.alarm_content` | 风险类型描述 |
| `identifyTime` | `ai_alarm_info.alarm_time`（`yyyy-MM-dd HH:mm:ss`） | 识别时间 |
| `timestamp` | `LocalDateTime.now()`（`yyyy-MM-dd HH:mm:ss`） | 推送时间戳 |

图片固证调用 `addOrUpdateRiskFilePic`，关键字段：

| 市监局字段 | 来源 | 说明 |
|-----------|------|------|
| `picFilePath` | `OssUtil.getObjectUrl(imageName, bucketName)` | 即 `/alarm/page` 接口图片地址 |
| `ESIG` | [待确认] 图片哈希 | MD5/SHA256 待与市监局确认 |

删除同步调用 `deleteRiskIdentityInfo`，关键字段：`riskID` ← `ai_alarm_info.id`（转 String）。
