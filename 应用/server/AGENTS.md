# AGENTS.md

## Project

本项目「视频云标准版（CBSS）」的 AI 开发入口。

本文档不复制具体规则、技术规范或业务知识，仅负责告诉 Coding Agent：

- 项目规则在哪里
- 项目事实在哪里
- 业务知识在哪里
- 不同任务应该读取哪些上下文
- 复杂开发任务应该使用什么 Skill

---

## Rule Hierarchy

项目上下文按以下层级组织：

```text
Global Constitution（跨项目 AI 行为底线，始终生效）
        ↓
Project Constitution（当前项目最高级强制规则，始终生效）
        ↓
Project Rules（具体技术规范，按需读取）
```

### 参考来源（并列，按需读取）

```text
Project Snapshot     Project Knowledge     Context
（项目地图）          （业务知识）           （架构决策与非功能约束）
        └──────────────────┼──────────────────┘
                           ↓
                         Skill
                     （开发流程，按需触发）
```

### Global Constitution

负责跨项目通用的 AI 行为底线。

位置：

`.trae/user_rules/global-constitution.md`

包括但不限于：

* Truthfulness
* Minimal Change
* Existing Capability First
* Compatibility
* Uncertainty Handling
* Verification
* Safety Boundaries
* Scope Discipline

Global Constitution 不包含当前项目的业务、技术栈或项目结构。

---

### Project Constitution

负责当前项目特有的最高级强制规则。

位置：

`.trae/rules/constitution.md`

Project Constitution 可以在 Global Constitution 基础上增加更严格或更具体的项目规则，但不得降低或违反 Global Constitution 的底线。

---

## Mandatory Rules

任何代码修改都必须遵守：

1. `.trae/user_rules/global-constitution.md`
2. `.trae/rules/constitution.md`

同时必须根据当前任务读取对应的 Project Rules。

---

## Project Rules

以下文档负责当前项目的具体技术规范：

* `docs/architecture.md`
  —— 目录结构与代码分层

* `docs/coding-standards.md`
  —— 命名与注释规范

* `docs/api-standards.md`
  —— API、异常、校验与分页

* `docs/sql-guidelines.md`
  —— SQL 编写规范

* `docs/serialization-logging.md`
  —— 日志与序列化

* `docs/database-conventions.md`
  —— 主键策略与逻辑删除

* `docs/tech-stack.md`
  —— 技术栈与版本

* `docs/implementation-notes.md`
  —— 基础类与实现说明

不要无条件读取全部 Project Rules，应根据当前任务按需读取。

---

## Project Snapshot

位置：

`docs/project-snapshot.md`

用途：

> 快速建立当前项目的整体认知。

包含项目当前的：

* 技术栈
* 模块结构
* 依赖关系
* 数据库概况
* 核心组件
* 外部系统
* 项目结构

首次进入项目、对项目整体结构不了解或任务涉及多个模块时，应优先读取 Snapshot。

注意：

> Snapshot 是项目地图，不是最终事实来源。

实际代码、配置和数据库结构优先于 Snapshot。

---

## Project Knowledge

位置：

`docs/ai-knowledge-base.md`

用途：

> 查询项目业务知识和系统事实。

主要包括：

* 业务术语
* 数据模型
* 实体关系
* 业务规则
* 业务流程
* API 索引
* 外部系统
* 安全机制
* 定时任务
* 配置与部署
* FAQ

涉及业务规则、数据模型、业务流程或复杂业务逻辑时，按需查询 Knowledge Base。

注意：

> Knowledge Base 是知识辅助，不替代实际代码作为最终事实来源。

---

## Context Loading

不要无条件加载所有项目文档。

根据当前任务选择最小必要上下文。

### 第一次进入项目 / 快速了解项目

```text
Global Constitution
        ↓
Project Constitution
        ↓
project-snapshot.md
```

如果需要理解具体业务，再查询：

```text
ai-knowledge-base.md
```

---

### 新增 Entity / 数据库表

读取：

```text
Global Constitution
+ Project Constitution
+ architecture.md
+ database-conventions.md
+ sql-guidelines.md
+ coding-standards.md
```

涉及具体业务模型时：

```text
+ ai-knowledge-base.md
```

---

### 新增 / 修改 API

读取：

```text
Global Constitution
+ Project Constitution
+ architecture.md
+ coding-standards.md
+ api-standards.md
+ serialization-logging.md
```

涉及具体业务流程时：

```text
+ ai-knowledge-base.md
```

---

### 修改 SQL / Mapper

读取：

```text
Global Constitution
+ Project Constitution
+ sql-guidelines.md
+ database-conventions.md
```

如涉及具体表、字段或业务规则：

```text
+ ai-knowledge-base.md
```

---

### 普通 Java 开发

读取：

```text
Global Constitution
+ Project Constitution
+ coding-standards.md
+ architecture.md
```

---

### 新增外部系统 / Component

读取：

```text
Global Constitution
+ Project Constitution
+ architecture.md
+ ai-knowledge-base.md
```

重点确认已有外部集成是否可以复用。

---

### 新增 / 修改定时任务

读取：

```text
Global Constitution
+ Project Constitution
+ architecture.md
+ ai-knowledge-base.md
```

涉及架构决策或历史设计时，再读取：

```text
docs/context.md
```

---

### 复杂业务迭代

涉及：

* 多表
* 跨模块
* 多接口
* 复杂业务流程
* 数据库 + 后端联合修改
* 需要需求分析、任务拆分、编码、Review、测试

使用：

```text
Skill: back-iteration（版本规划 / 跨包验收）
Skill: back-task（单个任务包实施）
```

Skill 根据流程按需加载其他上下文。

---

### 查询业务规则 / 数据模型

读取：

```text
docs/ai-knowledge-base.md
```

---

### 查询项目结构

读取：

```text
docs/project-snapshot.md
```

---

### 查询架构决策 / 历史设计

读取：

```text
docs/context.md
```

仅在相关任务需要时读取。

---

## Source of Truth

事实来源优先级已在 `.trae/rules/constitution.md` 的「事实来源优先级」章节中统一定义，此处不重复。

核心原则：

- 实际代码与配置为最终事实来源
- 文档与代码冲突时，以实际代码为准
- 不得仅依据过期文档假设当前代码行为
- 如果无法确认事实，停止推断并请求确认

---

## Development Principles

* 不得为了"最佳实践"自行重构无关代码。
* 不得重复实现项目已有能力。
* 修改前优先搜索现有实现。
* 遵循最小修改原则。
* 遵循项目现有架构。
* 不得因为文档与代码冲突而擅自修改代码。
* 发现规则冲突、事实不明确或存在重大架构影响时，应先说明并请求确认。

具体规则以 Global Constitution、Project Constitution 和对应 Project Rules 为准。

---

## Skill

当前开发流程入口：

- `.trae/skills/back-iteration/SKILL.md`：`plan` 规划版本，`verify` 验收版本。
- `.trae/skills/back-task/SKILL.md`：实施指定版本的一个任务包，完成后停止。

复杂后端版本迭代按业务闭环拆包，每包独立开发、验证和审查。

使用规则：

- 只有用户主动调用对应 Skill，或明确要求按对应流程开发时，才执行。
- `back-iteration` 未指定模式时默认规划，不自动编码。
- `back-task` 每次只实施指定包，不自动进入下一包；编码授权按包给出。
- 用户已明确授权当前已确认任务包编码时，不重复要求确认。
- 基础规则、项目宪法和按任务读取的 Project Rules 始终有效。
- 简单任务、自测问题修复和局部修改直接遵循基础规则完成。

入口分工：

```text
back-iteration plan：需求与角色走查 → 共享契约 → 任务包规划 → 停止
back-task：指定包确认 → 编码 → Review → 验证 → 停止，供用户审查
back-iteration verify：跨包验证 → 发版说明 → 停止
```

版本计划与任务包位于 `docs/iterations/v{version}/`，具体产物和流程由对应 Skill 定义。

Skill 不替代 Global Constitution、Project Constitution 或 Project Rules。

---

## Important

AGENTS.md 只负责：

> **导航、上下文选择和职责说明。**

不要在此文件重复定义：

* 具体 SQL 规范
* API 规范
* Java 命名规范
* 数据库字段规则
* 业务规则
* 完整业务流程
* 技术栈细节

这些内容应维护在对应的权威文档中。
