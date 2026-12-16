# 日志与序列化约定

> 本文件承载 V1.1 第 6 章「日志与序列化约定」的规范内容。

---

## 日志规范

- 日志门面：**SLF4J**（通过 Lombok `@Slf4j` 注解）
- 禁止直接使用 `Log4j` / `Log4j2` / `java.util.logging`

```java
@Service
@Slf4j
public class EquipmentCameraServiceImpl extends ServiceImpl<EquipmentCameraMapper, EquipmentCameraEntity>
        implements EquipmentCameraService {

    public void someMethod() {
        log.debug("查询设备详情, id={}", id);
        log.info("设备绑定成功, equipmentId={}, resourceId={}", equipmentId, resourceId);
        log.warn("云存操作失败, 不影响其他服务, equipmentId={}", equipmentId);
        log.error("推送异常, equipmentId={}", equipmentId, e);
    }
}
```

**日志级别使用**：

| 级别 | 场景 | 示例 |
|---|---|---|
| `DEBUG` | 调试信息，开发环境 | 方法入参出参、SQL参数 |
| `INFO` | 关键业务流程 | 设备注册成功、资源包绑定、CBSS订单处理 |
| `WARN` | 可恢复的异常 | 外部调用失败但不影响主流程、额度不足 |
| `ERROR` | 需要关注的异常 | 未预期的异常、数据库约束违反 |

**日志格式要求**：

- 使用 `{}` 占位符，禁止字符串拼接
- 关键业务操作须记录操作人和操作对象ID
- 异常日志须包含异常对象：`log.error("描述", exceptionObject)`
- 禁止在日志中输出敏感信息（密码、token、完整手机号）

## Long 类型 ID 序列化

前端 JavaScript 的 `Number` 类型最大安全整数为 `2^53 - 1`，Java 的 Long 类型可达 `2^63 - 1`，
雪花算法生成的 ID 超出安全范围，**必须序列化为字符串**。

**双重保障机制**：

1. **全局 Jackson 配置**：统一将 Long 序列化为 String
2. **逐字段注解**：保留现有 `@JsonFormat(shape = JsonFormat.Shape.STRING)` 作为补充

**全局配置实现**：

```java
// 位置：unicom_common/src/main/java/com/unicom/config/JacksonConfig.java
@Configuration
public class JacksonConfig {
    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        mapper.registerModule(module);
        return mapper;
    }
}
```

**字段注解（补充）**：

```java
@TableId(type = IdType.ASSIGN_ID)
@JsonFormat(shape = JsonFormat.Shape.STRING)
private Long id;

@JsonFormat(shape = JsonFormat.Shape.STRING)
private Long resourceId;
```

**规则**：

- **所有 Long 类型 ID 字段（包括雪花算法主键和自增主键）必须序列化为字符串**
- 全局配置已覆盖所有 Long 类型，字段注解作为显式标记和补充
- 新增 Long ID 字段建议加 `@JsonFormat(shape = JsonFormat.Shape.STRING)` 作为显式标记，但不强制
- 外键关联字段（如 `equipmentId`, `resourceId`, `userId`）也建议加序列化注解

## 日期序列化

日期字段统一格式：

```java
@JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
private Date createTime;
```

- `@JsonFormat`：JSON 序列化/反序列化时区与格式
- `@DateTimeFormat`：表单参数绑定时格式
- 两个注解**必须同时使用**，时区统一 `GMT+8`
- 仅日期字段使用 `pattern = "yyyy-MM-dd"`
