# Project Snapshot —— 视频云标准版（CBSS）

> 本文件是「项目地图」，用于让首次进入项目的 AI 快速建立全局认知。
> 它不是知识库，也不是规范；详细内容请按「文档与规则导航」前往对应文档。
>
> 生成依据优先级（从高到低）：实际代码 > 配置文件 > 数据库/DDL > `docs/ai-knowledge-base.md` > Project Rules > 其他文档 > 推断。

---

## 1. 项目是什么

- **项目名**：`ai_video`（groupId=`com.unicom`，version=`0.1-SNAPSHOT`，packaging=`pom`）
- **定位**：视频云标准版（CBSS）后端服务，提供设备管理、AI 预警、视频播放、资源包管理、多平台推送等能力。
- **形态**：Maven 多模块后端工程，运行时 Java 1.8。

## 2. 技术栈（以实际 pom.xml 为准）

| 类别 | 技术 | 版本 | 来源 |
|---|---|---|---|
| 运行时 | Java | 1.8 | 根 pom |
| 应用框架 | Spring Boot | 2.2.0.RELEASE（父 pom） | 根 pom（见 CONFLICT） |
| ORM | MyBatis-Plus / MyBatis | 3.3.1 / 3.5.5 | unicom_common / 根 pom |
| 安全 | Apache Shiro | 1.5.3 | pom |
| 数据库 | MySQL + Druid 连接池 | connector 8.0.30 / druid 1.1.21 | 根 pom |
| 缓存 / Session | Redis | spring-boot-starter-data-redis | 根 pom |
| 消息队列 | Kafka（clients） | 2.8.0 | 根 pom |
| Binlog 监听 | Canal | 1.1.4 | video_server pom |
| 对象存储 | OBS 兼容（S3 协议，AWS SDK 访问） | aws-java-sdk-s3 1.11.24 | 根 pom + application.yml |
| API 文档 | Springfox + Knife4j | 3.0.0 / 3.0.3 | 根 pom |
| 对象映射 | MapStruct / Lombok | 1.5.2.Final / 1.18.20 | 根 pom + video_server pom |
| JSON | Fastjson2 / Gson | 2.0.9 / 2.9.0 | unicom_common / 根 pom |
| 其他 | Guava 23.0、Hutool 5.8.x、Forest 1.5.31、EasyExcel 2.1.7、PageHelper 5.3.1、Jasypt 3.0.5、BouncyCastle 1.57 | | pom |

## 3. 模块结构与依赖

```
ai_video (父 POM)
├── unicom_common        公共工具/配置/枚举/异常（无内部依赖）
├── role_right_shiro     认证授权（依赖 unicom_common）
└── video_server         核心业务（依赖 role_right_shiro + unicom_common）
```

依赖方向：`video_server → role_right_shiro → unicom_common`（严禁反向依赖）。

**启动入口**：`com.unicom.Application`（video_server，pom 中 mainClass）；`role_right_shiro` 另有 `RoleRightShrioApplication`（非启动主类）。

## 4. 代码组织（video_server 包结构）

```
aspect / component / config / constant / controller / converter(MapStruct)
/ dto / entity / enums / mapper / po / service(+impl) / task / utils / vo
```

分层职责、跨层限制、数据对象（Entity/DTO/VO/PO）转换规则见 [docs/architecture.md](docs/architecture.md)。

## 5. 数据与存储

- **MySQL**：库 `ai_video`（Druid 连接池，库地址见 application.yml）；知识库元信息标注约 35 张表，未逐一核对 DDL。
- **Redis**：Session / 缓存（地址与端口见 application.yml）。
- **对象存储**：OBS 兼容（S3 协议），endpoint `obs-hncs2.cucloud.cn`，bucket `ai-video`。
- **Canal / Kafka**：配置 `enabled=false`（当前默认关闭）。

## 6. 外部系统集成（video_server）

| 组件 | 对接方 |
|---|---|
| VideoPlatformComponent | 视频中台（点播/回放/云台/云存/AI） |
| ElemeComponent | 饿了么 |
| MeiTuanComponent | 美团 |
| PlatformServer | 华为摄像头（TCP） |
| CanalClient / KafkaClient | Canal / Kafka |
| RegulatoryPlatformDataService | 市监局监管平台 |

详见 [docs/ai-knowledge-base.md](docs/ai-knowledge-base.md) §6.2。

## 7. 关键配置（application.yml）

- `server.port` = 9900
- 数据源：Druid + MySQL（连接串见 application.yml）
- Session：`cacheType=redis`、`timeOut=900s`、`replayTimeOut=120s`、`validate=false`
- 视频中台 `videoPlatform.url`：3 个实例逗号分隔（index 0/1/2）
- 多环境：Maven profiles `dev`(default) / `release`
- 配置加密：Jasypt（`ENC(...)` 占位）

## 8. 构建与运行

- 环境：JDK 1.8、Maven 3.6+
- 构建：`mvn clean package -P release`（生产）/ `-P dev`（开发）
- 产物：jar 瘦身（`video_server.jar` + `lib/`），mainClass=`com.unicom.Application`

## 9. 文档与规则导航（按任务读取）

| 目的 | 位置 |
|---|---|
| 规则入口 | `AGENTS.md`（根目录） |
| 核心规则（始终生效） | `.trae/rules/constitution.md` |
| 具体规范 | `docs/architecture.md`、`coding-standards.md`、`api-standards.md`、`sql-guidelines.md`、`serialization-logging.md`、`database-conventions.md`、`tech-stack.md`、`implementation-notes.md` |
| 业务知识库 | `docs/ai-knowledge-base.md` |
| 架构决策 | `docs/context.md` |
| 需求 / 任务 | `docs/requirements*.md`、`docs/tasks*.md`、`docs/V2.0.0后端开发设计文档.md` |
| 全局 AI 行为规则 | `global/global-constitution.md` |

## 10. 事实来源优先级

实际代码/配置 > 项目 Rules > `docs/context.md` > `docs/ai-knowledge-base.md` > `docs/project-analysis.md`

## 11. CONFLICT / 未核实标记

- **CONFLICT（Spring Boot 版本）**：README 写「2.3」，实际父 pom 为 `2.2.0.RELEASE`（`spring-boot-maven-plugin` 为 2.3.0.RELEASE）→ 以 pom 为准。
- **CONFLICT（对象存储）**：README 写「OSS（阿里云/MinIO）」，实际配置为 OBS 兼容 endpoint（`obs-hncs2.cucloud.cn`）→ 以配置为准。
- **文档路径**：README 指向 `.trae/rules.md`，实际为 `.trae/rules/rules.md`（且已拆分出 `.trae/rules/constitution.md`）。
- **未核实**：表数量（约 35）、Controller/Mapper/Entity/DTO/VO 数量为知识库/规则中的近似值，未逐一与代码核对。
