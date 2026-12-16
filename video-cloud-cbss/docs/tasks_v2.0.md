# AI商企视界 2.0 - 巡店模块开发任务清单

> **生成日期**：2026-07-13
> **执行顺序**：严格按编号顺序执行，不可跳级
> **当前状态**：待确认

---

## 总览

| 阶段 | 任务数 | 说明 |
|------|:------:|------|
| 阶段0：企业表 | 1 | 企业表 + 撤回日志表 |
| 阶段1：数据库变更 | 2 | 角色关系表 + 巡店模块表 |
| 阶段2：后端基础接口 | 6 | Entity/Mapper/基础CRUD + 身份切换 |
| 阶段3：后端业务接口 | 10 | 核心业务逻辑 |
| 阶段4：前端页面 | 待后续迭代 | 前端独立迭代，本次聚焦后端 |

---

## 阶段0：企业表（v2.0 新增）

### T1.0 新建企业表及撤回日志表

**目标**：引入企业概念作为数据隔离维度，支持 CBSS 换绑手机号撤回。

**新建表**：`enterprise`、`enterprise_phone_log`

```sql
-- 企业表
CREATE TABLE enterprise (
    id BIGINT PRIMARY KEY COMMENT '企业ID',
    name VARCHAR(100) NOT NULL COMMENT '企业名称',
    admin_user_id BIGINT NOT NULL COMMENT '关联用户ID(sys_user.id)',
    status TINYINT(1) DEFAULT 1 COMMENT '1=正常 0=停用',
    delete_status TINYINT(1) DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_admin_user(admin_user_id)
) COMMENT='企业';

-- 手机号变更日志（CBSS撤回用）
CREATE TABLE enterprise_phone_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enterprise_id BIGINT NOT NULL,
    order_id VARCHAR(64) NOT NULL COMMENT 'CBSS订单号',
    old_admin_user BIGINT COMMENT '变更前admin_user_id',
    new_admin_user BIGINT COMMENT '变更后admin_user_id',
    is_revoked TINYINT(1) DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_id(order_id),
    INDEX idx_enterprise_id(enterprise_id)
) COMMENT='企业手机号变更日志';
```

**初始化规则**：
- 为现有普通用户每人创建一个企业，`admin_user_id` = 用户ID
- 企业名称默认使用 `用户名 + '的企业'`

**CBSS 换绑场景**：
- 换绑时：通过 `admin_user_id` 找到企业 → 更新为新的 userId → 记日志
- 撤回时：通过 `order_id` 查日志 → `admin_user_id` 回退 → 标记 `is_revoked=1`

---

## 阶段1：数据库变更

### T1.1 新建用户巡店角色关系表（替代原 sys_user 加字段方案）

**目标**：支持一个用户在多个企业下持不同角色（多组织多角色模型）。不修改 `sys_user` 表。

**设计理由**：原方案在 `sys_user` 加 `inspection_role`、`owner_admin_id`、`store_id` 三个字段，仅支持单角色单归属。用户反馈存在"用户X 既是E1企业管理員、又是E2企业巡检员、又是E3企业门店员工"的场景，必须支持多角色。

**新建表**：`user_inspection_role`

```sql
CREATE TABLE user_inspection_role (
    id BIGINT PRIMARY KEY COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID(sys_user.id)',
    enterprise_id BIGINT NOT NULL COMMENT '所属企业ID',
    inspection_role VARCHAR(32) NOT NULL COMMENT '角色: admin/inspector/store_manager',
    store_id BIGINT COMMENT '仅store_manager绑定门店ID',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_enterprise(enterprise_id),
    INDEX idx_user_id(user_id),
    INDEX idx_store_id(store_id)
) COMMENT='用户巡店角色关系';
```

**数据示例**：

| user_id | enterprise_id | inspection_role | store_id | 含义 |
|:---:|:---:|:---:|:---:|------|
| 100 | E1 | admin | NULL | 自己是E1企业管理员 |
| 100 | E2 | inspector | NULL | 被E2企业添加为巡检员 |
| 100 | E3 | store_manager | S1 | 被E3企业添加为门店S1员工 |

**初始化规则**：
- 创建 sys_user 普通用户时，同步创建 enterprise 并插入 `(user_id=X, enterprise_id=X, role='admin')`
- 现有用户升级时，批量为每个普通用户创建企业并补充 admin 角色记录

### T1.2 新建巡店模块数据库表

**目标**：创建巡店模块所需的全部新表。

**新建表清单**：

| 序号 | 表名 | 说明 | 主键策略 |
|:----:|------|------|:------:|
| 1 | `inspection_template` | 点检模板 | ASSIGN_ID（雪花） |
| 2 | `inspection_category` | 点检分类 | ASSIGN_ID（雪花） |
| 3 | `inspection_item` | 点检项 | ASSIGN_ID（雪花） |
| 4 | `store` | 门店 | ASSIGN_ID（雪花） |
| 5 | `store_device_relation` | 门店-摄像头关联 | AUTO（自增） |
| 6 | `inspection_record` | 巡店记录 | ASSIGN_ID（雪花） |
| 7 | `inspection_record_item` | 巡店记录-点检项结果 | ASSIGN_ID（雪花） |
| 8 | `work_order` | 工单 | ASSIGN_ID（雪花） |
| 9 | `work_order_operation_log` | 工单操作日志 | AUTO（自增） |
| 10 | `inspection_photo` | 巡店照片 | ASSIGN_ID（雪花） |

**各表字段设计**：

```sql
-- 1. inspection_template 点检模板
CREATE TABLE inspection_template (
    id BIGINT PRIMARY KEY COMMENT '主键',
    name VARCHAR(50) NOT NULL COMMENT '模板名称',
    industry VARCHAR(32) COMMENT '适用行业',
    is_current TINYINT(1) DEFAULT 0 COMMENT '是否当前使用',
    enterprise_id BIGINT NOT NULL COMMENT '归属企业ID',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_enterprise(enterprise_id),
    INDEX idx_is_current(is_current, enterprise_id)
) COMMENT='点检模板';

-- 2. inspection_category 点检分类
CREATE TABLE inspection_category (
    id BIGINT PRIMARY KEY COMMENT '主键',
    template_id BIGINT NOT NULL COMMENT '模板ID',
    name VARCHAR(30) NOT NULL COMMENT '分类名称',
    icon VARCHAR(10) DEFAULT '📋' COMMENT '分类图标',
    sort_order INT DEFAULT 0 COMMENT '排序',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_template_id(template_id)
) COMMENT='点检分类';

-- 3. inspection_item 点检项
CREATE TABLE inspection_item (
    id BIGINT PRIMARY KEY COMMENT '主键',
    category_id BIGINT NOT NULL COMMENT '分类ID',
    name VARCHAR(50) NOT NULL COMMENT '点检项名称',
    standard VARCHAR(200) COMMENT '检查标准',
    score INT DEFAULT 4 COMMENT '分值(1-100)',
    fine_amount DECIMAL(10,2) DEFAULT 0 COMMENT '罚款金额',
    sort_order INT DEFAULT 0 COMMENT '排序',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category_id(category_id)
) COMMENT='点检项';

-- 4. store 门店
CREATE TABLE store (
    id BIGINT PRIMARY KEY COMMENT '主键',
    name VARCHAR(50) NOT NULL COMMENT '门店名称',
    province VARCHAR(32) COMMENT '省份',
    city VARCHAR(32) COMMENT '城市',
    district VARCHAR(32) COMMENT '区县',
    address VARCHAR(100) COMMENT '详细地址',
    full_address VARCHAR(200) COMMENT '完整地址(省+市+区+详细)',
    region VARCHAR(32) COMMENT '所属区域(华东/华南等)',
    enterprise_id BIGINT NOT NULL COMMENT '归属企业ID',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_enterprise(enterprise_id),
    INDEX idx_city(city)
) COMMENT='门店';

-- 5. store_device_relation 门店摄像头关联
CREATE TABLE store_device_relation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    store_id BIGINT NOT NULL COMMENT '门店ID',
    equipment_id BIGINT NOT NULL COMMENT '设备ID(equipment_camera.id)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_equipment_id(equipment_id),
    INDEX idx_store_id(store_id)
) COMMENT='门店摄像头关联';

-- 6. inspection_record 巡店记录
CREATE TABLE inspection_record (
    id BIGINT PRIMARY KEY COMMENT '主键',
    store_id BIGINT NOT NULL COMMENT '门店ID',
    inspector_id BIGINT NOT NULL COMMENT '巡检员用户ID',
    enterprise_id BIGINT NOT NULL COMMENT '冗余：企业ID（来自store.enterprise_id），加速数据隔离查询',
    type VARCHAR(16) NOT NULL COMMENT '巡店类型: remote/onsite',
    score INT DEFAULT 0 COMMENT '得分',
    total_score INT DEFAULT 0 COMMENT '总分',
    qualified_count INT DEFAULT 0 COMMENT '合格数',
    unqualified_count INT DEFAULT 0 COMMENT '不合格数',
    not_applicable_count INT DEFAULT 0 COMMENT '不适用数',
    checked_count INT DEFAULT 0 COMMENT '已检查数',
    total_count INT DEFAULT 0 COMMENT '总点检项数',
    duration INT DEFAULT 0 COMMENT '巡店时长(秒)',
    summary VARCHAR(500) COMMENT '巡店总结',
    sign_in_photo_url VARCHAR(512) COMMENT '签到照片URL',
    sign_out_photo_url VARCHAR(512) COMMENT '签退照片URL',
    store_manager_sign_url VARCHAR(512) COMMENT '店长签名URL',
    inspector_sign_url VARCHAR(512) COMMENT '巡店人签名URL',
    status VARCHAR(16) DEFAULT 'completed' COMMENT '状态',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_store_id(store_id),
    INDEX idx_inspector_id(inspector_id),
    INDEX idx_enterprise(enterprise_id),
    INDEX idx_type(type),
    INDEX idx_create_time(create_time)
) COMMENT='巡店记录';

-- 7. inspection_record_item 巡店点检项结果
CREATE TABLE inspection_record_item (
    id BIGINT PRIMARY KEY COMMENT '主键',
    record_id BIGINT NOT NULL COMMENT '巡店记录ID',
    item_id BIGINT NOT NULL COMMENT '点检项ID',
    item_name VARCHAR(50) COMMENT '点检项名称(快照)',
    item_standard VARCHAR(200) COMMENT '检查标准(快照)',
    item_score INT DEFAULT 4 COMMENT '点检项分值(快照)',
    status VARCHAR(16) NOT NULL COMMENT '状态: qualified/unqualified/deducted/not_applicable',
    actual_score INT DEFAULT 0 COMMENT '实际得分',
    photo_urls TEXT COMMENT '照片URL列表(JSON数组)',
    remark VARCHAR(200) COMMENT '问题描述',
    work_order_id BIGINT COMMENT '关联工单ID',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_record_id(record_id),
    INDEX idx_work_order_id(work_order_id)
) COMMENT='巡店点检项结果';

-- 8. work_order 工单
CREATE TABLE work_order (
    id BIGINT PRIMARY KEY COMMENT '主键',
    order_no VARCHAR(32) NOT NULL COMMENT '工单编号',
    store_id BIGINT NOT NULL COMMENT '门店ID',
    enterprise_id BIGINT NOT NULL COMMENT '冗余：企业ID（来自store.enterprise_id），加速数据隔离查询',
    category VARCHAR(32) COMMENT '问题分类',
    severity VARCHAR(16) COMMENT '严重程度: serious/general/minor',
    description VARCHAR(200) COMMENT '问题描述',
    requirement VARCHAR(500) COMMENT '整改要求',
    deadline DATETIME COMMENT '整改时限',
    assignee_id BIGINT COMMENT '责任人ID(现场员工)',
    creator_id BIGINT NOT NULL COMMENT '创建人ID',
    status VARCHAR(16) DEFAULT 'pending_assign' COMMENT '状态: pending_assign/assigned/processing/audit/rejected/closed',
    inspection_record_id BIGINT COMMENT '关联巡店记录ID',
    inspection_record_item_id BIGINT COMMENT '关联点检项结果ID',
    photo_urls TEXT COMMENT '照片URL列表(JSON数组)',
    rectification_photo_urls TEXT COMMENT '整改照片URL列表(JSON数组)',
    rectification_remark VARCHAR(500) COMMENT '整改说明',
    reject_reason VARCHAR(200) COMMENT '退回原因',
    is_overtime TINYINT(1) DEFAULT 0 COMMENT '是否超时',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_store_id(store_id),
    INDEX idx_enterprise(enterprise_id),
    INDEX idx_assignee_id(assignee_id),
    INDEX idx_creator_id(creator_id),
    INDEX idx_status(status),
    INDEX idx_inspection_record_id(inspection_record_id)
) COMMENT='工单';

-- 9. work_order_operation_log 工单操作日志
CREATE TABLE work_order_operation_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    work_order_id BIGINT NOT NULL COMMENT '工单ID',
    action VARCHAR(32) NOT NULL COMMENT '操作: create/start/submit/approve/reject',
    operator_id BIGINT NOT NULL COMMENT '操作人ID',
    remark VARCHAR(500) COMMENT '操作备注',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_work_order_id(work_order_id)
) COMMENT='工单操作日志';

-- 10. inspection_photo 巡店照片
CREATE TABLE inspection_photo (
    id BIGINT PRIMARY KEY COMMENT '主键',
    record_id BIGINT COMMENT '巡店记录ID',
    record_item_id BIGINT COMMENT '巡店点检项结果ID',
    work_order_id BIGINT COMMENT '工单ID',
    photo_url VARCHAR(512) NOT NULL COMMENT '照片URL',
    photo_type VARCHAR(32) COMMENT '照片类型: sign_in/sign_out/problem/rectification/snapshot',
    delete_status TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_record_id(record_id),
    INDEX idx_work_order_id(work_order_id)
) COMMENT='巡店照片';
```

---

## 阶段2：后端基础接口（Entity + Mapper + 基础CRUD）

### T2.1 创建巡店模块 Entity 类

**文件位置**：`video_server/src/main/java/com/unicom/video_server/entity/`

**新建文件**：
1. `InspectionTemplateEntity.java` → 映射 `inspection_template`
2. `InspectionCategoryEntity.java` → 映射 `inspection_category`
3. `InspectionItemEntity.java` → 映射 `inspection_item`
4. `StoreEntity.java` → 映射 `store`
5. `StoreDeviceRelationEntity.java` → 映射 `store_device_relation`
6. `InspectionRecordEntity.java` → 映射 `inspection_record`
7. `InspectionRecordItemEntity.java` → 映射 `inspection_record_item`
8. `WorkOrderEntity.java` → 映射 `work_order`
9. `WorkOrderOperationLogEntity.java` → 映射 `work_order_operation_log`
10. `InspectionPhotoEntity.java` → 映射 `inspection_photo`
11. `UserInspectionRoleEntity.java` → 映射 `user_inspection_role`（多角色关系表）

**规范要求**：
- 使用 `@TableName` 映射表名
- 使用 `@TableId(type = IdType.ASSIGN_ID)` 雪花算法（关联表除外）
- `@TableLogic` 标注逻辑删除字段
- 使用 Lombok `@Data` + `@EqualsAndHashCode`
- Long 类型 ID 加 `@JsonFormat(shape = JsonFormat.Shape.STRING)`

### T2.2 创建巡店模块 Enum 枚举

**文件位置**：`video_server/src/main/java/com/unicom/video_server/enums/`

**新建文件**：
1. `InspectionRoleEnum.java` — 角色枚举（ADMIN/INSPECTOR/STORE_MANAGER），ADMIN 用于巡店管理员身份
2. `InspectionTypeEnum.java` — 巡店类型（REMOTE/ONSITE）
3. `ItemStatusEnum.java` — 点检项结果状态（QUALIFIED/UNQUALIFIED/DEDUCTED/NOT_APPLICABLE）
4. `WorkOrderStatusEnum.java` — 工单状态（PENDING_ASSIGN/ASSIGNED/PROCESSING/AUDIT/REJECTED/CLOSED）
5. `WorkOrderCategoryEnum.java` — 问题分类（环境卫生/陈列规范/安全隐患/设备维护/服务质量/其他）
6. `WorkOrderSeverityEnum.java` — 严重程度（SERIOUS/GENERAL/MINOR）
7. `WorkOrderActionEnum.java` — 工单操作（CREATE/ASSIGN/START/SUBMIT/APPROVE/REJECT）

### T2.3 创建 Mapper 接口

**文件位置**：`video_server/src/main/java/com/unicom/video_server/mapper/`

**新建文件**（11个 Mapper，继承 `BaseMapper<XxxEntity>`，加 `@Mapper` 注解）：
1. `InspectionTemplateMapper.java`
2. `InspectionCategoryMapper.java`
3. `InspectionItemMapper.java`
4. `StoreMapper.java`
5. `StoreDeviceRelationMapper.java`
6. `InspectionRecordMapper.java`
7. `InspectionRecordItemMapper.java`
8. `WorkOrderMapper.java`
9. `WorkOrderOperationLogMapper.java`
10. `InspectionPhotoMapper.java`
11. `UserInspectionRoleMapper.java`

### T2.4 创建 DTO/VO 类

**文件位置**：
- DTO: `video_server/src/main/java/com/unicom/video_server/dto/`
- VO: `video_server/src/main/java/com/unicom/video_server/vo/`

**新建 DTO**（按业务分组）：
- 点检模板：`InspectionTemplateSaveDTO`, `InspectionCategorySaveDTO`, `InspectionItemSaveDTO`
- 门店：`StoreSaveDTO`, `StorePageDTO`
- 巡店记录：`InspectionRecordSubmitDTO`, `InspectionRecordItemDTO`, `InspectionRecordPageDTO`
- 工单：`WorkOrderSaveDTO`, `WorkOrderPageDTO`, `WorkOrderAssignDTO`, `WorkOrderSubmitDTO`, `WorkOrderAuditDTO`
- 身份切换：`IdentitySwitchDTO`（接收角色记录ID）, `CheckStoreSwitchDTO`（接收 storeId, userId）

**新建 VO**：
- 点检模板：`InspectionTemplateVO`, `InspectionCategoryVO`, `InspectionItemVO`
- 门店：`StoreVO`, `StoreDeviceVO`
- 巡店记录：`InspectionRecordVO`, `InspectionRecordDetailVO`, `InspectionRecordItemVO`, `InspectionHomeStatsVO`
- 工单：`WorkOrderVO`, `WorkOrderDetailVO`, `WorkOrderOperationLogVO`
- 图片：`InspectionPhotoVO`
- 身份：`UserInspectionRoleVO`（id, userId, enterpriseId, enterpriseName, inspectionRole, roleName, storeId, storeName）

**规范要求**：
- 分页 DTO 继承 `BasePageDTO`
- 使用 `@Valid` 校验注解
- 使用 `@Schema(description = "...")` Swagger 注解

### T2.5 省市区数据（复用现有接口）

**目标**：PC 端门店管理的省市区选择复用现有湖南地区树接口 `/region/regionTree`，无需新建。

**说明**：
- 直接使用 `role_right_shiro` 模块已有的 `GET /region/regionTree` 接口
- 该接口返回湖南地区树结构，门店管理前端基于此实现省市区三级联动
- 不再新建独立的省市区 Controller

### T2.6 身份切换与用户角色关系 API

**目标**：支持多组织多角色场景下的身份切换，以及门店员工切换门店时的工单校验。

**T2.6.1 Entity + Mapper**

新建：
- `EnterpriseEntity.java` → 映射 `enterprise`
- `EnterpriseMapper.java` → 继承 `BaseMapper<EnterpriseEntity>`
- `EnterprisePhoneLogEntity.java` → 映射 `enterprise_phone_log`
- `EnterprisePhoneLogMapper.java` → 继承 `BaseMapper<EnterprisePhoneLogEntity>`
- `UserInspectionRoleEntity.java` → 映射 `user_inspection_role`
- `UserInspectionRoleMapper.java` → 继承 `BaseMapper<UserInspectionRoleEntity>`

**T2.6.2 Controller**：`IdentityController.java` — `@RequestMapping("/identity")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 获取所有身份 | GET | `/identity/list` | 返回当前用户的企业管理员身份 + user_inspection_role 被邀请身份 |
| 切换当前身份 | PUT | `/identity/switch` | 前端选定身份后调用，后端记录当前上下文 session |
| 校验门店切换 | GET | `/identity/checkStoreSwitch?storeId=xxx&userId=xxx` | 检查该员工在门店下是否有未处理工单 |

**T2.6.3 身份切换逻辑**

- `GET /identity/list`：
  1. 企业管理身份：查 `enterprise` WHERE `admin_user_id = 当前用户ID`，返回企业列表
  2. 被邀请身份：查 `user_inspection_role` WHERE `user_id = 当前用户ID`，返回被邀请的角色记录
  3. 合并返回（含 enterprise_id、enterprise_name、inspection_role、store_id、store_name 等）
- `PUT /identity/switch`：接收选定的 `(enterprise_id, inspection_role, store_id)` 写入当前 session，后续所有业务接口从 session 读取当前身份上下文做数据隔离
- 首次登录默认选择 admin 角色（自己的企业）

**T2.6.4 门店员工切换门店校验逻辑**

- `GET /identity/checkStoreSwitch`：校验该员工在指定门店下是否存在未处理工单
- 查询 `work_order` WHERE `assignee_id = userId AND store_id = storeId AND status IN ('assigned', 'processing', 'audit')`
- 若 count > 0，返回 `{"canSwitch": false, "pendingCount": N, "storeName": "xxx"}`
- 前端根据返回值决定是否允许切换，并给出提示文案

---

## 阶段3：后端业务接口

### T3.1 点检模板管理 API

**Controller**：`InspectionTemplateController.java` — `@RequestMapping("/inspectionTemplate")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 模板列表 | GET | `/inspectionTemplate/list` | 当前用户可见的模板列表 |
| 模板详情 | GET | `/inspectionTemplate/detail?id=xxx` | 含分类和点检项 |
| 新建模板 | POST | `/inspectionTemplate/save` | - |
| 编辑模板 | PUT | `/inspectionTemplate/update` | - |
| 删除模板 | DELETE | `/inspectionTemplate/delete?id=xxx` | 级联删除，当前使用禁止 |
| 设为当前 | PUT | `/inspectionTemplate/setCurrent?id=xxx` | 单选切换 |
| 新建分类 | POST | `/inspectionTemplate/category/save` | - |
| 编辑分类 | PUT | `/inspectionTemplate/category/update` | - |
| 删除分类 | DELETE | `/inspectionTemplate/category/delete?id=xxx` | 级联删除点检项 |
| 新建点检项 | POST | `/inspectionTemplate/item/save` | - |
| 编辑点检项 | PUT | `/inspectionTemplate/item/update` | - |
| 删除点检项 | DELETE | `/inspectionTemplate/item/delete?id=xxx` | - |

**Service**：`InspectionTemplateService.java` + `InspectionTemplateServiceImpl.java`

**权限**：巡店管理员（admin 超管可管理全部）

### T3.2 子账号管理 API

**Controller**：`InspectionUserController.java` — `@RequestMapping("/inspectionUser")`

**说明**：巡店管理员通过此接口管理自己下属的巡检员和门店员工。底层操作 `user_inspection_role` 关系表，不再修改 `sys_user` 字段。

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 子账号列表 | GET | `/inspectionUser/page` | 分页+搜索+角色筛选（通过 user_inspection_role 关联查询） |
| 新建巡检员 | POST | `/inspectionUser/saveInspector` | 创建 sys_user + 插入 user_inspection_role(role=inspector, owner_admin_id=当前) |
| 新建门店员工 | POST | `/inspectionUser/saveStoreManager` | 创建 sys_user + 插入 user_inspection_role(role=store_manager, store_id) |
| 编辑子账号 | PUT | `/inspectionUser/update` | 修改姓名/手机号，如改 store_id 需走门店切换校验 |
| 重置密码 | PUT | `/inspectionUser/resetPassword?id=xxx` | 重置为123456 |
| 删除子账号 | DELETE | `/inspectionUser/delete?id=xxx` | 删除 user_inspection_role 记录，不可删除自己的 admin 记录 |
| 某门店员工列表 | GET | `/inspectionUser/listByStore?storeId=xxx` | 通过 user_inspection_role 查该门店下所有 store_manager |

**Service**：`InspectionUserService.java` + `InspectionUserServiceImpl.java`

**注意事项**：
- 用现有 `SessionUserUtils.getUser()` 获取当前用户
- 新建子账号时：先创建 `sys_user` 记录，再插入 `user_inspection_role` 记录（owner_admin_id = 当前用户ID）
- 允许一个用户被多个巡店管理员添加为子账号（user_inspection_role 用户多条记录）
- 用户名使用现有 AES 加密机制（ADR-002）
- 密码加密复用现有 SHA-1 + salt 500次迭代
- 查询列表时通过 `user_inspection_role` 联表过滤 `owner_admin_id = 当前用户ID`
- admin 超管可查看/管理所有子账号
- **编辑子账号 store_id 时**：先调用 `/identity/checkStoreSwitch` 校验是否存在未处理工单，存在则拦截

### T3.3 门店管理 API

**Controller**：`StoreController.java` — `@RequestMapping("/store")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 门店列表 | GET | `/store/list` | 当前管理员可见的门店 |
| 搜索门店 | GET | `/store/search?keyword=xxx` | 按名称模糊搜索 |
| 门店详情 | GET | `/store/detail?id=xxx` | 含关联摄像头 |
| 新建门店 | POST | `/store/save` | 含摄像头关联 |
| 编辑门店 | PUT | `/store/update` | - |
| 删除门店 | DELETE | `/store/delete?id=xxx` | 解除摄像头关联 |
| 可选摄像头 | GET | `/store/availableDevices?storeId=xxx` | 未占用摄像头列表 |
| 按城市查门店 | GET | `/store/listByCity?city=xxx` | APP端GPS匹配用 |

**Service**：`StoreService.java` + `StoreServiceImpl.java`

**权限**：巡店管理员仅操作自己的门店，admin 可管理全部

### T3.4 远程巡店 API

**Controller**：`RemoteInspectionController.java` — `@RequestMapping("/inspection/remote")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 可巡店门店 | GET | `/inspection/remote/stores` | 当前用户的巡店管理员门店 |
| 获取模板 | GET | `/inspection/remote/template?storeId=xxx` | 当前巡店管理员的当前模板 |
| 提交巡店 | POST | `/inspection/remote/submit` | 提交巡店记录 |

**Service**：`RemoteInspectionService.java` + `RemoteInspectionServiceImpl.java`

**权限**：巡检员 + 巡店管理员 + admin

### T3.5 现场巡店 API

**Controller**：`OnsiteInspectionController.java` — `@RequestMapping("/inspection/onsite")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 按GPS匹配门店 | GET | `/inspection/onsite/nearbyStores?lat=xxx&lng=xxx` | 逆地理解析匹配 |
| 获取模板 | GET | `/inspection/onsite/template?storeId=xxx` | - |
| 提交巡店 | POST | `/inspection/onsite/submit` | 含签名+签退+总结 |
| 上传签到照片 | POST | `/inspection/onsite/uploadSignPhoto` | OSS上传 |
| 上传签退照片 | POST | `/inspection/onsite/uploadSignOutPhoto` | OSS上传 |
| 上传签名 | POST | `/inspection/onsite/uploadSignature` | OSS上传 |

**Service**：`OnsiteInspectionService.java` + `OnsiteInspectionServiceImpl.java`

[AI推断] GPS逆地理解析需对接第三方地图API（如高德/百度），或暂用城市名模糊匹配。

### T3.6 巡店记录 API

**Controller**：`InspectionRecordController.java` — `@RequestMapping("/inspectionRecord")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 记录列表 | GET | `/inspectionRecord/page` | 分页+筛选+时间排序 |
| 记录详情 | GET | `/inspectionRecord/detail?id=xxx` | 含点检项结果 |
| 分类得分 | GET | `/inspectionRecord/categoryScores?id=xxx` | - |
| 巡店首页统计 | GET | `/inspectionRecord/homeStats` | 今日统计+最近5条 |
| 上传点检照片 | POST | `/inspectionRecord/uploadPhoto` | OSS上传 |

**Service**：`InspectionRecordService.java` + `InspectionRecordServiceImpl.java`

**数据隔离**（通过 enterprise_id 冗余字段简化）：
- 巡检员 + 巡店管理员：`WHERE enterprise_id = 当前上下文.enterprise_id`
- 门店员工：不可查看巡店记录
- admin：无过滤

### T3.7 工单 API

**Controller**：`WorkOrderController.java` — `@RequestMapping("/workOrder")`

**说明**：巡检员创建工单时直接选择门店员工为责任人（`assignee_id`），工单初始状态为 `assigned`，无需单独指派步骤。责任人只能选此门店下的门店员工（`sys_user.store_id` = 工单的 `store_id`）。

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 工单列表 | GET | `/workOrder/page` | 分页+状态筛选+角色隔离 |
| 工单详情 | GET | `/workOrder/detail?id=xxx` | 含操作日志 |
| 新建工单 | POST | `/workOrder/save` | 指定门店+责任人(门店员工)，初始状态 assigned |
| 开始处理 | PUT | `/workOrder/start?id=xxx` | assigned → processing |
| 提交整改 | PUT | `/workOrder/submit` | processing → audit（上传整改照片+说明） |
| 验收通过 | PUT | `/workOrder/approve?id=xxx` | audit → closed |
| 验收退回 | PUT | `/workOrder/reject` | audit → assigned（需填写退回原因） |
| 某门店可选责任人 | GET | `/workOrder/assignableUsers?storeId=xxx` | 返回该门店下所有门店员工 |
| 上传工单照片 | POST | `/workOrder/uploadPhoto` | OSS上传 |

**Service**：`WorkOrderService.java` + `WorkOrderServiceImpl.java`

**状态流转**：
```
assigned ──开始处理──→ processing ──提交整改──→ audit ──验收通过──→ closed
    ↑                                                    │
    └─────────── 验收退回 ───────────────────────────────┘
```

**权限矩阵**：

| 操作 | 巡检员 | 门店员工 | 巡店管理员 | admin |
|------|:---:|:------:|:--------:|:---:|
| 新建 | 自己 | - | 是 | 是 |
| 开始处理 | - | 被指派给自己 | 被指派给自己 | 是 |
| 提交整改 | - | 被指派给自己 | - | 是 |
| 验收通过 | 是 | - | 是 | 是 |
| 验收退回 | 是 | - | 是 | 是 |

**数据隔离**（含 enterprise_id 冗余后简化）：
- 巡检员：`WHERE enterprise_id = 当前上下文.enterprise_id`（所属企业的所有工单）
- 门店员工：`WHERE assignee_id = 当前用户ID`（仅指派给自己的）
- 巡店管理员：`WHERE enterprise_id = 当前上下文.enterprise_id`（自己 + 下属的所有工单）
- admin：无过滤，可见全部

### T3.8 图片中心 API

**Controller**：`InspectionPhotoController.java` — `@RequestMapping("/inspectionPhoto")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 图片列表 | GET | `/inspectionPhoto/page` | 分页+多维筛选 |
| 图片详情 | GET | `/inspectionPhoto/detail?id=xxx` | 含关联巡店记录 |

**Service**：`InspectionPhotoService.java` + `InspectionPhotoServiceImpl.java`

### T3.9 通用文件上传 API

**Controller**：`InspectionFileController.java` — `@RequestMapping("/inspection/file")`

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 上传文件 | POST | `/inspection/file/upload` | MultipartFile → OSS |

**Service**：复用现有 OSS 上传能力（`OssUtil`）

### T3.10 巡店模块权限配置

**目标**：在 Shiro 配置中增加巡店模块接口的权限控制。

**变更文件**：
- `role_right_shiro/src/main/java/com/unicom/role_right_shiro/shiro/ShiroConfig.java` — 添加巡店接口路径到过滤链

**权限规则**：
- `/inspection/**` — token 认证
- `/region/**` — token 认证
- 巡店角色判断在 Service 层完成

---

## 阶段4：前端页面（后续迭代，本次暂不拆分）

前端页面路径按 PRD 要求：
- PC端：`/pc/inspection-config.html`、`/pc/roles.html`、`/pc/store-management.html`
- APP端：`/app/inspection-home.html`、`/app/remote-store-select.html`、`/app/remote-patrol.html` 等

**前端推迟开发，等待后端接口完成后统一迭代。**

---

## 附录：任务依赖关系

```
T1.1 → T1.2（无依赖，可并行）
    ↓
T2.1 → T2.2 → T2.3 → T2.4（需顺序执行）
    ↓
T2.5（省市区，可与T2.4并行）
    ↓
T3.1 → T3.2 → T3.3（业务接口，可并行）
    ↓
T3.4 → T3.5 → T3.6 → T3.7 → T3.8（可并行）
    ↓
T3.9 → T3.10（通用上传 + 权限配置）
```
