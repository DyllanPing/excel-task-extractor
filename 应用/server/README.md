# 视频云标准版（CBSS）

视频云标准版后端服务，提供设备管理、AI 预警、视频播放、资源包管理、多平台推送等核心能力。

## 技术栈

| 层级 | 技术 |
|------|------|
| 框架 | Spring Boot 2.3 |
| 安全 | Apache Shiro + 自定义 Token 过滤器 |
| ORM | MyBatis-Plus 3.x |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis |
| 消息队列 | Kafka |
| 对象存储 | OSS（阿里云/MinIO） |
| 文档 | Swagger 3 / Knife4j |

## 模块结构

```
ai_video (父POM)
├── unicom_common        # 公共工具模块（无内部依赖）
├── role_right_shiro     # 认证授权模块
└── video_server         # 核心业务模块
```

依赖方向：`video_server → role_right_shiro → unicom_common`

## 快速开始

### 环境要求

- JDK 1.8+
- Maven 3.6+
- MySQL 8.0
- Redis 5.0+

### 编译

```bash
# 设置 JDK 路径
set JAVA_HOME=C:\Program Files\Java\jdk1.8.0_281

# 编译全部模块
mvn clean compile install -pl role_right_shiro -am -DskipTests
mvn compile -pl video_server

# 运行
cd video_server
mvn spring-boot:run
```

### 项目文档

| 文档 | 路径 |
|------|------|
| 业务全貌 | `docs/ai-knowledge-base.md` |
| 架构决策 | `docs/context.md` |
| 代码规范 | `.trae/rules.md` |
| 需求文档 | `docs/requirements.md` |
| 任务拆分 | `docs/tasks.md` |

---

## V1.8.1 发版说明

> 更新日期：2026-06-29

### 新增功能

| 功能 | 接口 | 说明 |
|------|------|------|
| 管理员账号管理 | `/admin/account/**` | 分页查询/新增/编辑/删除/重置密码，支持区域权限筛选 |
| 设备分享组成员放开 | `/groupInfo/maxMemberConfig` `/updateMaxMember` | 成员上限由硬编码 6 改为按账号单独配置（`sys_user.max_group_member`） |
| 屏幕布局缓存 | `/video/screenConfig` `/saveScreenConfig` | 保存用户屏幕布局，存入 `user_screen_config` 表 |
| 镜头翻转 | `/video/flip` | 通过云台控制 `flip` 命令 |
| 告警时间轴 | `/video/alarmTimeline` | 播放器回看轴告警标记 |
| 设备二维码 | `/video/deviceQRCode` | 生成设备专属二维码 |

#### AI 算法报表（⚠️ 6.29 需求变更改造）

| 接口 | 模块 | 说明 |
|------|------|------|
| `GET /aiReport/statistics` | ① 统计卡片 | 今/周/月/年报警数 + 同比 |
| `GET /aiReport/trend` | ② 趋势折线图 | 多系列算法线，Tab 切换日/周/月/年 |
| `GET /aiReport/algorithmDistribution` | ③ 算法分布 | 环形饼图，各算法报警占比 |
| `GET /aiReport/equipmentRanking` | ④ 设备排行 | 横向柱状 TOP10 |
| `GET /aiReport/dailyStatPage` | ⑤ 每日统计列表 | 日期/预警总量/设备数/各算法数/误报率/环比 |
| `GET /aiReport/exportDailyStat` | ⑥ 导出 | Excel 按日统计报表 |

> ②③④⑤ 的 `dimension` 参数联动，① 不受影响。

### 数据库变更

| 变更 | 表 | 说明 |
|------|-----|------|
| 新增字段 | `sys_user` | `real_name` varchar(50), `max_group_member` int DEFAULT 6 |
| 新建表 | `user_screen_config` | 用户屏幕布局缓存 |
| 🆕 新建表 | `ai_alarm_daily_stat` | AI 报警日统计预聚合表（定时任务凌晨 1:00 写入） |

### SQL 脚本

```bash
sql/v1.8.1/01_sys_user_add_fields.sql
sql/v1.8.1/02_user_screen_config.sql
sql/v1.8.1/03_ai_alarm_daily_stat.sql
```

### 延后功能

- 市监局推送相关（后续版本实现）
- 明厨同步删除（后续版本实现）
- 公开视频流免登录访问（后续版本实现）

### 代码审查

详见 `docs/review-report.md`，所有违规项已修复，编译通过。

---

## 接口概览

### 核心控制器

| Controller | 路径 | 说明 |
|------|------|------|
| `EquipmentCameraController` | `/video` | 设备管理、视频播放、云台控制、二维码生成 |
| `AdminPageController` | `/admin` | 管理后台首页、数据统计 |
| `AdminAccountController` | `/admin/account` | V1.8.1 新增 — 管理员账号管理 |
| `AiAlarmReportController` | `/aiReport` | V1.8.1 新增 — AI 算法报表 |
| `GroupInfoController` | `/groupInfo` | 设备分享组管理 |
| `ResourceController` | `/resource` | 资源包管理 |
| `RegulatoryPlatformController` | `/regulatoryPlatform` | 市监局数据推送 |
| `OpenApiController` | `/openApi` | CBSS 开放 API |

### 安全认证

- 内部接口：`token` 过滤器（需登录）
- 公开接口：`/login/**` `/video/api/play` `/misreport/**` `/openApi/**` `/region/regionTree` → `anon`

---

## Git 提交规范

```bash
tasktype#task taskid#-- consumed#-- work#type: description

# type 类别
feat     - 新功能
fix      - 修复
refactor - 重构
docs     - 文档
chore    - 构建/依赖
```
