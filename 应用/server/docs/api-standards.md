# API 与异常、校验与分页规范

> 本文件承载 V1.1 第 4 章「API 与异常处理约定」与第 5 章「校验与分页约定」的规范内容。
> 二者因领域相近而合并，不因此修改原规则。

---

## API 与异常处理约定

### 统一响应格式

**内部接口**统一使用 `ResponseResult<T>`：

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1234567890,
  "data": {}
}
```

| code | 含义 | 前端行为 | 常量 |
|---|---|---|---|
| `200` | 成功 | 正常处理 | `IConstants.RESULT_INT_SUCCESS` |
| `401` | 未认证/登录失效 | 跳转登录页 | - |
| `500` | 失败 | 弹窗提示 message | `IConstants.RESULT_INT_ERROR` |
| `505` | 失败（不弹窗） | 静默处理 | `IConstants.RESULT_INT_NO_ALERT` |

**外部API接口**（互联网+AI监管平台）使用 `ApiResult<T>`：

```json
{
  "code": "0000",
  "message": "成功",
  "dataEncrypt": "false",
  "data": {}
}
```

响应码枚举：`ApiResponseEnum`（`0000` 成功 / `0001` 业务异常 / `0002`~`0006` 认证解密错误 / `9999` 系统内部错误）

### Controller 返回值约定

```java
// 成功
return ResponseResult.success(data);

// 失败（弹窗）
return ResponseResult.error("错误信息");

// 失败（不弹窗）
return ResponseResult.errorNoAlert("错误信息");
```

- Controller 方法返回类型统一为 `ResponseResult<T>`
- 禁止在 Controller 中手动 `new ResponseResult()`，使用静态工厂方法

### 全局异常处理器

项目使用 `@ControllerAdvice` 实现两层异常处理：

| 处理器 | 模块 | 位置 | 职责 |
|---|---|---|---|
| `BaseExceptionHandler` | unicom_common | `com.unicom.handler` | 基础异常：`ServiceException`、`SQLIntegrityConstraintViolationException`、通用 `Exception` |
| `RoleRightExceptionHandler` | role_right_shiro | `com.unicom.role_right_shiro.handler` | 继承 BaseExceptionHandler，扩展：Shiro 认证/授权异常、`MethodArgumentNotValidException`、`LoginServiceException` |

**异常处理优先级**（RoleRightExceptionHandler 中）：

```
1. UnauthorizedException         → "权限不足，不能访问!" (code=500)
2. UnauthenticatedException      → code=401 "登录已失效，请重新登录!"
3. MethodArgumentNotValidException → 提取字段错误信息 (code=500)
4. LoginServiceException         → 返回异常消息 (code=500)
5. IncorrectCredentialsException → "手机号或密码错误" (code=500)
6. ServiceException              → 返回异常消息 (code=500)
7. SQLIntegrityConstraintViolationException → 数据库约束错误 (code=500)
8. 其他 Exception                → "服务器繁忙，请稍后重试" (code=500)
```

### 业务异常类

| 异常类 | 位置 | 继承 | 用途 |
|---|---|---|---|
| `ServiceException` | `com.unicom.handler` | `RuntimeException` | 通用业务异常 |
| `LoginServiceException` | `com.unicom.handler` | `AuthenticationException` | 登录相关异常（30天未登录等） |

**使用方式**：

```java
// Service 层抛出业务异常
throw new ServiceException("资源包额度不足");

// 登录相关异常
throw new LoginServiceException("您的账号已超过30天未登录，请使用手机验证码登录");
```

- 禁止在业务代码中直接 `throw new RuntimeException()`，统一使用 `ServiceException`
- 异常消息面向用户，需简洁明确

### 错误处理约定

**暂不引入业务错误码体系**，继续使用现有方式：

- 内部接口：`ResponseResult.error("错误消息")`，code 固定为 500
- 外部API：使用 `ApiResponseEnum` 枚举定义的响应码

错误消息直接面向用户，需简洁明确，便于前端弹窗展示。

---

## 校验与分页约定

### 参数校验

- Controller 入参使用 `@Valid` 注解触发校验
- DTO 字段使用 JSR-303 校验注解

```java
// Controller
@PostMapping("/resource/bindDevices")
public ResponseResult<String> bindDevices(@Valid @RequestBody BindDeviceDTO dto) { ... }

// DTO
public class BindDeviceDTO {
    @NotNull(message = "资源包ID不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long resourceId;

    @NotEmpty(message = "设备ID列表不能为空")
    private List<Long> equipmentIds;
}
```

**常用校验注解**：

| 注解 | 用途 | 示例 |
|---|---|---|
| `@NotNull` | 非空（对象） | `@NotNull(message = "设备ID不能为空")` |
| `@NotEmpty` | 非空（集合/字符串） | `@NotEmpty(message = "设备列表不能为空")` |
| `@NotBlank` | 非空白字符串 | `@NotBlank(message = "设备名称不能为空")` |
| `@Size` | 长度范围 | `@Size(max = 50, message = "名称不超过50字")` |
| `@Min` / `@Max` | 数值范围 | `@Min(value = 1, message = "数量至少为1")` |
| `@Valid` | 嵌套校验 | `@Valid private Body body;` |

**校验失败处理**：由 `RoleRightExceptionHandler` 统一捕获 `MethodArgumentNotValidException`，返回 `ResponseResult.error(字段错误信息列表)`。

### 分页约定

**请求参数**：

| 参数名 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `pageNum` | Integer | 1 | 当前页码（从1开始） |
| `pageSize` | Integer | 10 | 每页条数，上限 100 |

```java
@GetMapping("/page")
public ResponseResult<IPage<EquipmentCameraVO>> list(
        @RequestParam(defaultValue = "1", required = false) Integer pageNum,
        @RequestParam(defaultValue = "10", required = false) Integer pageSize,
        @RequestParam(required = false) String name) {
    // ...
}
```

**响应结构**：使用 MyBatis-Plus 的 `IPage<T>` 包装

```json
{
  "code": 200,
  "message": "success",
  "timestamp": 1234567890,
  "data": {
    "records": [],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  }
}
```

**分页实现方式**：

```java
// Service 层
IPage<XxxVO> page = xxxMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
// 或自定义 XML 分页
IPage<XxxVO> page = xxxMapper.pageDevice(new Page<>(pageNum, pageSize), queryParam);
```

- 分页对象统一使用 `com.baomidou.mybatisplus.core.metadata.IPage`
- 分页构造统一使用 `com.baomidou.mybatisplus.extension.plugins.pagination.Page`
- 分页配置已通过 `MyBatisConfig` 注册 `PaginationInterceptor`
- 禁止在代码中手动计算 offset/limit

### 分页 DTO 约定

**创建 `BasePageDTO` 基类**，所有分页请求 DTO 必须继承它：

```java
// 位置：unicom_common/src/main/java/com/unicom/dto/BasePageDTO.java
@Getter
@Setter
public class BasePageDTO {
    @Min(value = 1, message = "页码从1开始")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数至少为1")
    private Integer pageSize = 10;
}
```

**分页请求 DTO 示例**：

```java
@Getter
@Setter
public class PageDeviceDTO extends BasePageDTO {
    private String name;
    private Long resourceId;
    // 其他查询条件...
}
```

**pageSize 上限校验**：

- 上限默认 **100**
- **在 Service 层校验**：`if (pageSize > 100) pageSize = 100;` 或抛出 `ServiceException`

```java
// Service 层处理
public IPage<XxxVO> pageList(PageDeviceDTO dto) {
    if (dto.getPageSize() > 100) {
        dto.setPageSize(100);
    }
    return xxxMapper.pageDevice(new Page<>(dto.getPageNum(), dto.getPageSize()), dto);
}
```
