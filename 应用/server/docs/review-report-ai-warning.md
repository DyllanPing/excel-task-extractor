# AI预警市监局推送——代码审查报告

> 审查日期：2026-07-01
>
> 审查范围：`docs/tasks-ai-warning.md` 中 A-01 ~ A-19 所有任务产出

## 审查结果摘要

| 类别 | 数量 | 状态 |
|------|------|------|
| 严重问题 | 0 | - |
| 中等问题 | 2 | 已修复 |
| 轻微问题 | 1 | 已修复 |
| 建议项 | 3 | 已记录 |

---

## 1. 中等问题（已修复）

### 1.1 `AlarmPushAsyncTask.deleteSyncToSupervisor()` 日志不完整

**问题**：当 `camera == null` 或 `mapping == null` 时，该方法提前 return，但之前已创建的 `AlarmPushLogEntity` 未更新失败状态。

**修复**：在两处提前 return 前，设置 `pushLog.pushStatus=3`、`errorMessage` 和 `pushTime`，并调用 `alarmPushLogService.updateById()`。

### 1.2 `KafkaClient.triggerAlarmPush()` 重复更新

**问题**：`pushMethod == 1` 分支内先 `updateById(alarm)`，然后分支外又无条件 `updateById(alarm)`，导致同一次调用中更新两次。

**修复**：将 `updateById` 分别放入 if/else 两个分支内，避免冗余 DB 写操作。

---

## 2. 轻微问题（已修复）

### 2.1 `SupervisorAlarmServiceImpl` Room 权限逻辑

**问题**：原设计中区县管理员 `resolveRegionIdsForQuery()` 返回 `null`（即全量），与产品文档"区县仅自身区县"不一致。

**修复**：在 `resolveRegionIdsForQuery()` 最后增加区县管理员分支：`if (currentUser.getRegionId() != null) return resolveChildRegionIds(currentUser.getRegionId())`。

---

## 3. 建议项（本次不阻塞、后续需关注）

### 3.1 推送日志 setRequestBody 未写入

`AlarmPushAsyncTask.pushToSupervisor()` 创建日志时未记录 `requestBody`。重试过程中知道请求体内容，建议成功/失败后将 JSON 写入 `pushLog.requestBody` 便于问题排查。

### 3.2 `picFilePath` 签名链接有效期仅3分钟

`OssUtil.getObjectUrl()` 生成的预签名 URL 有效期3分钟。异步推送存在网络波动时，市监局可能在3分钟后才处理 `addOrUpdateRiskFilePic` 调用，需确认市监局处理时效性。

### 3.3 `ESIG` 图片哈希值为空

当前 `pushRiskFilePic()` 中 `picDTO.setESIG("")` 传空字符串。市监局接口 `RiskFilePicDTO` 中 `ESIG` 字段标注"图片哈希值，用于完整性校验"且 `@NotBlank`。建议通过 OSS 下载文件后计算 MD5/SHA256 填充此字段。

---

## 4. 规范合规检查

| 检查项 | 结果 | 备注 |
|--------|------|------|
| 类命名 `XxxEntity/XxxService/XxxMapper/...` | 通过 | 全部遵循 |
| Service 接口命名 `XxxService`（无 I 前缀） | 通过 | |
| Controller 返回 `ResponseResult<T>` | 通过 | |
| 事务注解 `@Transactional` 在 Service 实现 | 通过 | |
| 日志使用 `@Slf4j` + `{}` 占位符 | 通过 | |
| 参数校验 `@Valid` 在 Controller | 通过 | |
| 分页使用 MyBatis-Plus `IPage`/`Page` | 通过 | |
| 禁止 Controller 直接调用 Mapper | 通过 | |
| 异常使用 `ServiceException` | 通过 | |
| Entity 仅做表映射（无业务逻辑） | 通过 | |

---

## 5. 编译状态

因沙箱环境未安装 JDK，无法执行 `mvn compile`。所有引用关系（import、Mapper XML namespace、Service DI）已通过 grep 手动验证。
