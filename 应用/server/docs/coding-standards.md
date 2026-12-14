# 编码规范（命名与注释）

> 本文件承载 V1.1 第 2 章「代码命名规范」与第 8 章「代码注释规范」的规范内容。

---

## 代码命名规范

### 类命名

| 层次 | 命名格式 | 示例 | 备注 |
|---|---|---|---|
| Controller | `XxxController` | `EquipmentCameraController` | `@RestController` + `@RequestMapping` |
| Service接口 | `XxxService` | `EquipmentCameraService` | 继承 `IService<XxxEntity>` |
| Service实现 | `XxxServiceImpl` | `EquipmentCameraServiceImpl` | 继承 `ServiceImpl<XxxMapper, XxxEntity>`，实现 `XxxService` |
| Mapper接口 | `XxxMapper` | `EquipmentCameraMapper` | 继承 `BaseMapper<XxxEntity>`，加 `@Mapper` |
| Entity | `XxxEntity` | `EquipmentCameraEntity` | `@TableName` 映射表名 |
| DTO | `XxxDTO` | `EquipmentChannelManualDTO` | 请求入参 |
| VO | `XxxVO` | `EquipmentCameraVO` | 响应出参 |
| PO | `XxxPO` | `CbssOrderInfoPO` | 复杂持久化对象（CBSS域专用） |
| Config | `XxxConfig` / `XxxConfiguration` | `MyBatisConfig` | `@Configuration` |
| Enum | `XxxEnum` / `XxxEnums` | `PlatformEnum`, `OnlineStatusEnums` | 项目中两种后缀均存在 |
| 异常类 | `XxxException` | `ServiceException`, `LoginServiceException` | 继承 `RuntimeException` 或 Shiro `AuthenticationException` |
| 组件 | `XxxComponent` | `VideoPlatformComponent` | 外部系统集成封装 |

> **注意**：项目中存在少量 Service 接口使用 `IXxxService` 前缀（如 `IDevicePushMappingService`），
> 这属于历史遗留。**新增代码统一使用 `XxxService`，不加 `I` 前缀**。

### 方法命名

| 操作 | 前缀 | 示例 |
|---|---|---|
| 查询单条 | `get` / `find` | `getById`, `findDeviceByMac` |
| 查询列表 | `list` | `listAlgorithmConfiguration` |
| 分页查询 | `page` / `videoPage` | `pageDevice`, `videoPage` |
| 新增 | `add` / `save` | `addDevice`, `saveAiConfig` |
| 修改 | `update` | `updateDevice` |
| 删除 | `delete` / `remove` | `deleteDevice`, `removeAiDeviceConfig` |
| 绑定/解绑 | `bind` / `unbind` | `bindDevicesToResource`, `unbindEquipment` |
| 同步 | `sync` | `syncStatus`, `syncMclz` |
| 校验 | `check` / `validate` | `checkCameraPermission`, `validatePlatform` |

方法名统一使用**小驼峰**命名法。

### 变量与字段命名

- 数据库字段：`snake_case`（如 `equipment_id`）
- Java字段：`camelCase`（如 `equipmentId`）
- 常量：`UPPER_SNAKE_CASE`（如 `RESULT_INT_SUCCESS`）
- 枚举值：`UPPER_SNAKE_CASE`（如 `PUSH_FAILED`）

### URL命名

- **新增接口 URL 沿用项目现有 camelCase 风格**（如 `/video/play/start`、`/resource/bindDevices`）
- 不引入 RESTful kebab-case 风格，保持与现有接口一致

---

## 代码注释规范

### 注释的必要性

- **必须添加注释的场景**：复杂业务逻辑、关键状态流转、非直观算法、特殊兼容处理、绕过常规约束的变通写法
- **不强制注释的场景**：简单且语义自明的代码（如简单的 getter/setter、明显的赋值语句、常规 CRUD 调用）
- 禁止为了避免"无注释"而添加没有实际信息量的重复性注释（如 `// 获取用户` 标注 `getUser()` 方法）

### 注释的内容要求

- 注释重点说明**业务原因、设计原因或特殊约束**，而不是简单重复代码行为
- 优先解释"为什么这样做"，而不是"做了什么"——"做了什么"应由代码本身表达
- 涉及外部系统、第三方接口、历史遗留兼容时，必须注明对接方、接口语义和兼容背景
- 涉及业务规则、权限约束、状态机流转时，必须注明规则依据和约束来源

### 注释的真实性与维护

- 注释必须与实际代码行为一致，**不得描述不存在或未实现的行为**
- 修改代码导致原有注释与实际实现不一致时，**必须同步更新注释**
- 删除或修改代码时，同步清理或更新对应注释，禁止遗留失效注释
- 禁止使用注释"屏蔽"已废弃但仍保留的代码（如无意义的注释掉的代码块），废弃代码应直接删除

### 注释格式建议

- 类级别复杂业务：使用 Javadoc 说明类的职责、依赖的关键约束、与外部系统的关系
- 方法级别复杂逻辑：在方法内部关键步骤前使用行注释说明业务意图
- TODO/FIXME：必须附带责任人或原因，禁止无信息的 `// TODO` 标记
