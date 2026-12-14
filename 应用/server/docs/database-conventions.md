# 数据库约定（主键策略与逻辑删除）

> 本文件承载 V1.1 附录 A「主键策略速查」与附录 B「逻辑删除策略速查」的规范内容。
> 数据库约定与 SQL 编写规范是两回事，SQL 编写规范见 `docs/sql-guidelines.md`。

---

## 主键策略速查

| 策略 | 适用实体 | 序列化要求 |
|---|---|---|
| `ASSIGN_ID`（雪花算法） | `equipment_camera`, `resource_package`, `sys_user` | **必须** `@JsonFormat(shape = STRING)` |
| `AUTO`（数据库自增） | `device_resource`, `ai_device_config`, `ai_alarm_info`, `mclz_device_push_mapping`, `mclz_device_push_task_trace`, `group_info`, `group_camera_relation`, `user_group_relation` | **必须** `@JsonFormat(shape = STRING)` |

```java
// 雪花算法主键
@TableId(type = IdType.ASSIGN_ID)
@JsonFormat(shape = JsonFormat.Shape.STRING)
private Long id;

// 自增主键（同样需要序列化）
@TableId(type = IdType.AUTO)
@JsonFormat(shape = JsonFormat.Shape.STRING)
private Long id;
```

## 逻辑删除策略速查

| 实体 | 字段名 | 类型 | 注解方式 |
|---|---|---|---|
| `ai_device_config` | `deleteStatus` | Integer | `@TableLogic` |
| `group_info` | `deleteStatus` | Integer | `@TableLogic` |
| `group_camera_relation` | `deleteStatus` | Integer | `@TableLogic` |
| `user_group_relation` | `deleteStatus` | Integer | `@TableLogic` |
| `mclz_device_push_mapping` | `isDeleted` | Integer | `@TableLogic`（继承 BaseEntity） |
| `equipment_camera` | `deleteStatus` | Boolean | 手动逻辑删除（非 `@TableLogic`） |
| `resource_package` | `deleteStatus` | Integer | 手动逻辑删除（非 `@TableLogic`） |

> **注意**：`equipment_camera` 和 `resource_package` 未使用 `@TableLogic`，
> 查询时需手动添加 `deleteStatus = false / 0` 条件。
