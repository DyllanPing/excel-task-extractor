# 架构与目录分层约定

> 本文件承载 V1.1 第 1 章「目录结构约定」与第 3 章「代码分层约定」的规范内容。
> 仅做迁移，未重新设计项目架构。

---

## 目录结构约定

### Maven 模块关系

```
ai_video (父POM)
├── unicom_common        # 公共工具模块（无内部依赖）
├── role_right_shiro     # 认证授权模块（依赖 unicom_common）
└── video_server         # 核心业务模块（依赖 role_right_shiro + unicom_common）
```

依赖方向：`video_server → role_right_shiro → unicom_common`，严禁反向依赖。

### 各模块标准包路径

#### unicom_common（基础包：`com.unicom`）

```
com.unicom
├── common/          # 常量接口（IConstants）、缓存名（CacheNames）
├── config/          # 全局配置（MyBatisConfig, CorsConfig, OssConfig, SwaggerConfig, RSAConfig 等）
├── enums/           # 公共枚举（TypeCode, OnlineStatusEnums, CbssUserStatus, CbssModifyTag 等）
├── handler/         # 全局异常处理器 + 业务异常类（BaseExceptionHandler, ServiceException, LoginServiceException）
└── utils/           # 工具类（ResponseResult, AesEncryptUtil, RedisComponent, OssUtil, DateUtil 等）
```

#### role_right_shiro（基础包：`com.unicom.role_right_shiro`）

```
com.unicom.role_right_shiro
├── annotation/      # 自定义注解（OperationLog）
├── aspect/          # AOP切面（OperationLogAspect）
├── common/          # 模块内部公共类（CustomerSessionUUID, RequestWrapper）
├── controller/      # 控制器（LoginController, RegionController, UserController）
├── dto/             # 请求入参（LoginCaptchaDTO, LoginPhoneDTO, UserUpdateDTO 等）
├── entity/          # 数据库实体（UserEntity, RegionEntity, OperationEntity 等）
├── handler/         # 模块异常处理器（RoleRightExceptionHandler，继承 BaseExceptionHandler）
├── mapper/          # Mapper接口（UserMapper, RegionMapper 等）
├── service/         # Service接口
│   └── impl/        # Service实现类
├── shiro/           # Shiro安全配置（ShiroConfig, CustomerTokenFilter, RedisSessionDao, realm/, token/）
├── utils/           # 模块工具类（SessionUserUtils, UuidSessionIdGenerator）
└── vo/              # 响应出参（CaptchaVO, LogVO, UserInfo, RegionVO 等）
```

#### video_server（基础包：`com.unicom.video_server`）

```
com.unicom.video_server
├── aspect/          # AOP切面（SignalAspect）
├── component/       # 外部集成组件（CanalClient, ElemeComponent, KafkaClient, MeiTuanComponent,
│                   #   PlatformServer, VideoPlatformComponent）
├── config/          # 模块配置（ElemeConfig, JasyptConfig, KafkaConfig, MclzApiProperties）
├── constant/        # 常量类（ApiUrlConstants, ElemeApiConstants）
├── controller/      # 控制器（14个Controller）
├── converter/       # 对象转换器（MapStruct）
├── dto/             # 请求入参（80+ DTO）
├── entity/          # 数据库实体（18+ Entity，含 BaseEntity 基类）
├── enums/           # 业务枚举（PlatformEnum, PushTypeEnum, PushStatusEnum, ApiResponseEnum 等）
├── mapper/          # Mapper接口（25+ Mapper）
├── po/              # 持久化对象（CbssOrderInfoPO 等，用于CBSS域复杂结构）
├── service/         # Service接口
│   └── impl/        # Service实现类
├── task/            # 定时任务（VideoPlatformAsyncTask, AlarmInfoRemoveTask 等）
├── utils/           # 工具类（含 meituan 子包）
└── vo/              # 响应出参（30+ VO）
```

### 新增模块/包的规则

- 新增业务功能一律在 `video_server` 模块下开发
- 公共能力（工具类、枚举、异常）放入 `unicom_common`
- 新增包路径须遵循上述目录结构，不得随意创建新包
- **converter 包统一使用 MapStruct**：Entity ↔ DTO/VO 的复杂转换使用 MapStruct 定义，Service 层负责调用转换器

---

## 代码分层约定

### 分层职责

```
┌─────────────────────────────────────────────────────────┐
│  Controller 层                                          │
│  · 接收请求、参数校验（@Valid）                           │
│  · 调用 Service 层                                      │
│  · 返回 ResponseResult<T>                               │
│  · 禁止：编写业务逻辑、直接操作 Mapper                    │
├─────────────────────────────────────────────────────────┤
│  Service 层                                             │
│  · 处理核心业务逻辑                                      │
│  · 事务管理（@Transactional）                            │
│  · 权限校验、业务规则校验                                 │
│  · Entity ↔ DTO/VO 转换（调用 MapStruct 转换器）         │
│  · 调用 Mapper 或 Component                             │
│  · 禁止：直接操作 HttpServletRequest/Response             │
├─────────────────────────────────────────────────────────┤
│  Mapper 层                                              │
│  · 纯数据访问（继承 BaseMapper，或自定义 XML SQL）        │
│  · 禁止：编写业务逻辑                                    │
├─────────────────────────────────────────────────────────┤
│  Component 层                                           │
│  · 外部系统集成（视频中台、美团、饿了么、市监局等）         │
│  · 封装 HTTP 调用、签名、响应解析                         │
│  · 禁止：包含业务逻辑                                    │
└─────────────────────────────────────────────────────────┘
```

### 严禁跨层调用

| 规则 | 说明 |
|---|---|
| Controller → Mapper | **禁止**。必须通过 Service 层 |
| Controller → Component | **禁止**。必须通过 Service 层 |
| Service → HttpServletRequest | **禁止**。从 Controller 传入所需参数 |
| Mapper 中写业务逻辑 | **禁止**。Mapper 只做 SQL 映射 |

### 数据对象职责与转换

| 类型 | 职责 | 流向 | 示例 |
|---|---|---|---|
| `Entity` | 数据库表映射，1:1对应表结构 | Mapper ↔ Service | `EquipmentCameraEntity` |
| `DTO` | 请求入参，接收前端/外部数据 | Controller → Service | `EquipmentChannelManualDTO` |
| `VO` | 响应出参，返回给前端的数据 | Service → Controller → 前端 | `EquipmentCameraVO` |
| `PO` | 复杂持久化对象 | Service 内部 | `CbssOrderInfoPO` |

**转换规则**：

- **Entity ↔ DTO/VO 的转换责任在 Service 层**
- 简单转换：手动 `set` / `BeanUtils.copyProperties`
- **复杂转换：使用 converter 包下的 MapStruct 转换器，Service 层负责调用**
- Controller 只负责接收 DTO 和返回 VO，**不做对象转换**
- 禁止将 Entity 直接暴露给前端（返回给前端必须用 VO）

### 事务边界

- 事务注解 `@Transactional` 加在 **Service 实现类的方法**上
- 涉及多表操作的方法必须加事务
- 只读查询方法可不加事务，或加 `@Transactional(readOnly = true)`
- 本地事务与外部调用（如视频中台）的补偿机制参考知识库 `rule:ai_config_compensation`
