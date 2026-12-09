-- =============================================
-- AI商企视界 2.0 - 巡店模块数据库变更脚本
-- 执行顺序：T1.0 → T1.1 → T1.2
-- =============================================

-- T1.0: 企业表（v2.0 新增，数据隔离的单位）
CREATE TABLE IF NOT EXISTS `enterprise` (
    `id` BIGINT PRIMARY KEY COMMENT '企业ID',
    `name` VARCHAR(100) COMMENT '企业名称',
    `admin_user_id` BIGINT NOT NULL COMMENT '关联用户ID(sys_user.id)，当前企业管理员',
    `status` TINYINT(1) DEFAULT 1 COMMENT '1=正常 0=停用',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企业';

-- T1.0.1: 企业手机号变更日志（CBSS换绑撤回用）
CREATE TABLE IF NOT EXISTS `enterprise_phone_log` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    `enterprise_id` BIGINT NOT NULL COMMENT '企业ID',
    `order_id` VARCHAR(64) NOT NULL COMMENT 'CBSS订单号',
    `old_admin_user` BIGINT COMMENT '变更前admin_user_id',
    `new_admin_user` BIGINT COMMENT '变更后admin_user_id',
    `is_revoked` TINYINT(1) DEFAULT 0 COMMENT '是否已撤回',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企业手机号变更日志';

-- 初始化：为现有普通用户创建企业并插入 admin 角色，挂载到 user_inspection_role
SET SESSION block_encryption_mode = 'aes-256-ecb';
INSERT IGNORE INTO `enterprise` (`id`, `name`, `admin_user_id`, `status`, `create_time`)
SELECT id, CONCAT(CAST(AES_DECRYPT(FROM_BASE64(username), '191d4744c55dc749e3e22ad61c9c8c6b') AS CHAR), '的企业'), id, 1, NOW()
FROM sys_user WHERE is_city_account = 0 AND is_admin = 0
AND EXISTS (
    SELECT 1 FROM resource_package
    WHERE user_id = sys_user.id AND delete_status = 0
);

-- =============================================

-- T1.1: 用户巡店角色关系表（多组织多角色模型）
CREATE TABLE IF NOT EXISTS `user_inspection_role` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    `user_id` BIGINT NOT NULL COMMENT '用户ID(sys_user.id)',
    `enterprise_id` BIGINT NOT NULL COMMENT '所属企业ID',
    `inspection_role` VARCHAR(32) NOT NULL COMMENT '角色: admin/inspector/store_manager',
    `store_id` BIGINT COMMENT '仅store_manager绑定门店ID',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户巡店角色关系';

-- T1.2: 新建巡店模块数据库表

-- 1. inspection_template 点检模板
CREATE TABLE IF NOT EXISTS `inspection_template` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `name` VARCHAR(50) NOT NULL COMMENT '模板名称',
    `industry` VARCHAR(32) COMMENT '适用行业',
    `is_current` TINYINT(1) DEFAULT 0 COMMENT '是否当前使用',
    `enterprise_id` BIGINT NOT NULL COMMENT '归属企业ID',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点检模板';

-- 2. inspection_category 点检分类
CREATE TABLE IF NOT EXISTS `inspection_category` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `template_id` BIGINT NOT NULL COMMENT '模板ID',
    `name` VARCHAR(30) NOT NULL COMMENT '分类名称',
    `icon` VARCHAR(10) DEFAULT '📋' COMMENT '分类图标',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点检分类';

-- 3. inspection_item 点检项
CREATE TABLE IF NOT EXISTS `inspection_item` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `name` VARCHAR(50) NOT NULL COMMENT '点检项名称',
    `standard` VARCHAR(200) COMMENT '检查标准',
    `score` INT DEFAULT 4 COMMENT '分值(1-100)',
    `fine_amount` DECIMAL(10,2) DEFAULT 0 COMMENT '罚款金额',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点检项';

-- 4. store 门店
CREATE TABLE IF NOT EXISTS `store` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `name` VARCHAR(50) NOT NULL COMMENT '门店名称',
    `province` VARCHAR(32) COMMENT '省份',
    `city` VARCHAR(32) COMMENT '城市',
    `district` VARCHAR(32) COMMENT '区县',
    `address` VARCHAR(100) COMMENT '详细地址',
    `full_address` VARCHAR(200) COMMENT '完整地址(省+市+区+详细)',
    `region` VARCHAR(32) COMMENT '所属区域(华东/华南等)',
    `region_id` BIGINT COMMENT '区域ID',
    `latitude` DOUBLE COMMENT '纬度(WGS84)',
    `longitude` DOUBLE COMMENT '经度(WGS84)',
    `enterprise_id` BIGINT NOT NULL COMMENT '归属企业ID',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店';

-- 5. store_device_relation 门店摄像头关联
CREATE TABLE IF NOT EXISTS `store_device_relation` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    `store_id` BIGINT NOT NULL COMMENT '门店ID',
    `equipment_id` BIGINT NOT NULL COMMENT '设备ID(equipment_camera.id)',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店摄像头关联';

-- 6. inspection_record 巡店记录
CREATE TABLE IF NOT EXISTS `inspection_record` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `store_id` BIGINT NOT NULL COMMENT '门店ID',
    `inspector_id` BIGINT NOT NULL COMMENT '巡检员用户ID',
    `enterprise_id` BIGINT NOT NULL COMMENT '冗余：企业ID（来自store.enterprise_id），加速数据隔离查询',
    `type` VARCHAR(16) NOT NULL COMMENT '巡店类型: remote/onsite',
    `score` INT DEFAULT 0 COMMENT '得分',
    `total_score` INT DEFAULT 0 COMMENT '总分',
    `qualified_count` INT DEFAULT 0 COMMENT '合格数',
    `unqualified_count` INT DEFAULT 0 COMMENT '不合格数',
    `not_applicable_count` INT DEFAULT 0 COMMENT '不适用数',
    `checked_count` INT DEFAULT 0 COMMENT '已检查数',
    `total_count` INT DEFAULT 0 COMMENT '总点检项数',
    `duration` INT DEFAULT 0 COMMENT '巡店时长(秒)',
    `summary` VARCHAR(500) COMMENT '巡店总结',
    `sign_in_photo_url` VARCHAR(512) COMMENT '签到照片URL',
    `sign_out_photo_url` VARCHAR(512) COMMENT '签退照片URL',
    `store_manager_sign_url` VARCHAR(512) COMMENT '店长签名URL',
    `inspector_sign_url` VARCHAR(512) COMMENT '巡店人签名URL',
    `status` VARCHAR(16) DEFAULT 'completed' COMMENT '状态',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='巡店记录';

-- 7. inspection_record_item 巡店点检项结果
CREATE TABLE IF NOT EXISTS `inspection_record_item` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `record_id` BIGINT NOT NULL COMMENT '巡店记录ID',
    `item_id` BIGINT NOT NULL COMMENT '点检项ID',
    `item_name` VARCHAR(50) COMMENT '点检项名称(快照)',
    `item_standard` VARCHAR(200) COMMENT '检查标准(快照)',
    `item_score` INT DEFAULT 4 COMMENT '点检项分值(快照)',
    `status` VARCHAR(16) NOT NULL COMMENT '状态: qualified/unqualified/deducted/not_applicable',
    `actual_score` INT DEFAULT 0 COMMENT '实际得分',
    `photo_urls` TEXT COMMENT '照片URL列表(JSON数组)',
    `remark` VARCHAR(200) COMMENT '问题描述',
    `work_order_id` BIGINT COMMENT '关联工单ID',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='巡店点检项结果';

-- 8. work_order 工单
CREATE TABLE IF NOT EXISTS `work_order` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `order_no` VARCHAR(32) NOT NULL COMMENT '工单编号',
    `store_id` BIGINT NOT NULL COMMENT '门店ID',
    `enterprise_id` BIGINT NOT NULL COMMENT '冗余：企业ID（来自store.enterprise_id），加速数据隔离查询',
    `category` VARCHAR(32) COMMENT '问题分类',
    `severity` VARCHAR(16) COMMENT '严重程度: serious/general/minor',
    `description` VARCHAR(200) COMMENT '问题描述',
    `requirement` VARCHAR(500) COMMENT '整改要求',
    `deadline` DATETIME COMMENT '整改时限',
    `assignee_id` BIGINT COMMENT '责任人ID(现场员工)',
    `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
    `status` VARCHAR(16) DEFAULT 'assigned' COMMENT '状态',
    `inspection_record_id` BIGINT COMMENT '关联巡店记录ID',
    `inspection_record_item_id` BIGINT COMMENT '关联点检项结果ID',
    `photo_urls` TEXT COMMENT '照片URL列表(JSON数组)',
    `rectification_photo_urls` TEXT COMMENT '整改照片URL列表(JSON数组)',
    `rectification_remark` VARCHAR(500) COMMENT '整改说明',
    `reject_reason` VARCHAR(200) COMMENT '退回原因',
    `is_overtime` TINYINT(1) DEFAULT 0 COMMENT '是否超时',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单';

-- 9. work_order_operation_log 工单操作日志
CREATE TABLE IF NOT EXISTS `work_order_operation_log` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    `work_order_id` BIGINT NOT NULL COMMENT '工单ID',
    `action` VARCHAR(32) NOT NULL COMMENT '操作: create/start/submit/approve/reject',
    `operator_id` BIGINT NOT NULL COMMENT '操作人ID',
    `remark` VARCHAR(500) COMMENT '操作备注',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单操作日志';

-- 10. inspection_photo 巡店照片
CREATE TABLE IF NOT EXISTS `inspection_photo` (
    `id` BIGINT PRIMARY KEY COMMENT '主键',
    `record_id` BIGINT COMMENT '巡店记录ID',
    `record_item_id` BIGINT COMMENT '巡店点检项结果ID',
    `work_order_id` BIGINT COMMENT '工单ID',
    `photo_url` VARCHAR(512) NOT NULL COMMENT '照片URL',
    `photo_type` VARCHAR(32) COMMENT '照片类型: sign_in/sign_out/problem/rectification/snapshot',
    `delete_status` TINYINT(1) DEFAULT 0 COMMENT '逻辑删除',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='巡店照片';

-- 初始化：为现有普通用户批量插入 admin 角色记录（关联已创建的企业）
INSERT IGNORE INTO `user_inspection_role` (`user_id`, `enterprise_id`, `inspection_role`, `store_id`, `create_time`)
SELECT id, id, 'admin', NULL, NOW() FROM sys_user WHERE is_city_account = 0 AND is_admin = 0
AND EXISTS (
    SELECT 1 FROM resource_package
    WHERE user_id = sys_user.id AND delete_status = 0
);

-- T1.3: 巡店角色字典（写入 sys_dict，复用现有字典表）
INSERT IGNORE INTO `sys_dict` (`type_code`, `dict_code`, `dict_value`) VALUES
('inspectionRole', 'admin', '巡店管理员'),
('inspectionRole', 'inspector', '巡检员'),
('inspectionRole', 'store_manager', '门店员工');

-- T1.4: store 表增量变更（已有表补充字段）
ALTER TABLE `store` ADD COLUMN IF NOT EXISTS `latitude` DOUBLE COMMENT '纬度';
ALTER TABLE `store` ADD COLUMN IF NOT EXISTS `longitude` DOUBLE COMMENT '经度';
ALTER TABLE `store` ADD COLUMN IF NOT EXISTS `region_id` BIGINT COMMENT '区域ID';
