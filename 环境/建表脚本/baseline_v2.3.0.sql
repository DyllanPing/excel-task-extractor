-- ============================================================
-- AI商企视界 · 数据库完整建表脚本（baseline）
-- 版本: v2.3.0
-- 生成时间: 2026-12-16
-- 来源: 测试库 ai_video（SHOW CREATE TABLE 导出，仅结构不含数据）
-- 库字符集: utf8mb4 / utf8mb4_0900_ai_ci
-- 表数量: 73
-- 说明:
--   1. 本文件为全量 baseline，空库执行后可得到与导出时测试库一致的表结构
--   2. 不含数据，初始化数据见 环境/初始数据/
--   3. 后续版本增量脚本见 环境/迁移脚本/上线顺序.md，不改本 baseline
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `ai_alarm_daily_stat`;
CREATE TABLE `ai_alarm_daily_stat` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `region_id` varchar(20) NOT NULL COMMENT '区域ID（用户所属区域）',
  `equipment_id` bigint NOT NULL COMMENT '设备ID',
  `equipment_name` varchar(100) DEFAULT NULL COMMENT '设备名称（冗余，避免设备排行JOIN）',
  `algorithm_id` int NOT NULL COMMENT '算法ID',
  `algorithm_name` varchar(100) DEFAULT NULL COMMENT '算法名称（冗余）',
  `alarm_count` int NOT NULL DEFAULT '0' COMMENT '报警数量',
  `misreport_count` int NOT NULL DEFAULT '0' COMMENT '误报数量',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_date_region_equip_algo` (`stat_date`,`region_id`,`equipment_id`,`algorithm_id`),
  KEY `idx_stat_date` (`stat_date`),
  KEY `idx_region_id` (`region_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI报警日统计表';

DROP TABLE IF EXISTS `ai_alarm_info`;
CREATE TABLE `ai_alarm_info` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `equipment_id` bigint DEFAULT NULL COMMENT '设备id',
  `algorithm_id` int DEFAULT NULL COMMENT '算法id',
  `image_name` varchar(255) DEFAULT NULL COMMENT '图片名称',
  `alarm_time` datetime DEFAULT NULL COMMENT '告警时间',
  `user_id` bigint DEFAULT NULL COMMENT '用户id',
  `bucket_name` varchar(64) DEFAULT NULL COMMENT 'oss桶名',
  `is_misreport` tinyint DEFAULT '0' COMMENT '是否误报 1是  0否',
  `is_confirm_misreport` tinyint DEFAULT NULL COMMENT '二次确认是否误报',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否删除标志，0未删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='智能预警信息表';

DROP TABLE IF EXISTS `ai_algorithm`;
CREATE TABLE `ai_algorithm` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `algorithm_name` varchar(128) DEFAULT NULL COMMENT '算法名称',
  `algorithm_code` varchar(64) DEFAULT NULL COMMENT '算法编码',
  `intelligence_type` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '智能类型：0未分类，1客流智能',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否删除',
  `is_need_interval_time` tinyint DEFAULT '0' COMMENT '是否需要间隔时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `ai_cbss_history`;
CREATE TABLE `ai_cbss_history` (
  `id` int DEFAULT NULL,
  `trade_id` text,
  `user_id` text,
  `serial_number` text,
  `service_id` text,
  `CRM_ATTR_CODE` text,
  `ATTR_VALUE` text,
  `START_DATE` text,
  `END_DATE` text,
  `UPDATE_TIME` text,
  `EPARCHY_CODE` text,
  `PROVINCE_CODE` text,
  `created_at` text,
  `updated_at` text,
  `group_count` bigint NOT NULL,
  `row_num` bigint unsigned NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `ai_device_config`;
CREATE TABLE `ai_device_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `equipment_id` bigint DEFAULT NULL COMMENT '设备id',
  `algorithm_id` int DEFAULT NULL COMMENT '算法id',
  `points` varchar(128) DEFAULT NULL COMMENT '算法区域点坐标',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '逻辑删除',
  `is_started` tinyint DEFAULT '1' COMMENT '算法是否开启',
  `frequency` int DEFAULT NULL COMMENT '离岗识别间隔时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `ai_device_config_pk` (`equipment_id`,`algorithm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `ai_mclz_order`;
CREATE TABLE `ai_mclz_order` (
  `id` int DEFAULT NULL,
  `trade_id` text,
  `user_id` text,
  `serial_number` text,
  `service_id` text,
  `CRM_ATTR_CODE` text,
  `ATTR_VALUE` text,
  `START_DATE` text,
  `END_DATE` text,
  `UPDATE_TIME` text,
  `EPARCHY_CODE` text,
  `PROVINCE_CODE` text,
  `created_at` text,
  `updated_at` text
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `ai_plan`;
CREATE TABLE `ai_plan` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `equipment_id` bigint DEFAULT NULL COMMENT '设备id',
  `algorithm_id` bigint DEFAULT NULL COMMENT '算法id',
  `cron` varchar(100) DEFAULT NULL COMMENT '定时任务表达式',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `week_day` int DEFAULT NULL COMMENT '星期',
  `delete_status` tinyint DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `announcement`;
CREATE TABLE `announcement` (
  `id` bigint NOT NULL,
  `version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `release_date` date NOT NULL,
  `summary` varchar(500) NOT NULL,
  `content` mediumtext NOT NULL,
  `publish_status` varchar(20) NOT NULL DEFAULT 'draft',
  `public_preview_enabled` tinyint NOT NULL DEFAULT '0',
  `preview_start_time` datetime NOT NULL,
  `create_user` bigint NOT NULL,
  `create_time` datetime NOT NULL,
  `update_user` bigint NOT NULL,
  `update_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_announcement_version` (`version`),
  KEY `idx_published_date` (`publish_status`,`release_date`,`id`),
  KEY `idx_preview_time` (`publish_status`,`public_preview_enabled`,`preview_start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='版本公告';

DROP TABLE IF EXISTS `announcement_carousel_setting`;
CREATE TABLE `announcement_carousel_setting` (
  `id` tinyint NOT NULL,
  `enabled` tinyint NOT NULL DEFAULT '0',
  `update_user` bigint DEFAULT NULL,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公告全局轮播开关';

DROP TABLE IF EXISTS `announcement_confirmation`;
CREATE TABLE `announcement_confirmation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `confirm_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_version` (`user_id`,`version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户版本公告确认记录';

DROP TABLE IF EXISTS `biz_holiday_calendar`;
CREATE TABLE `biz_holiday_calendar` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cal_date` date NOT NULL COMMENT '日期',
  `day_type` tinyint NOT NULL COMMENT '1工作日2周末休息3法定节假日4调休补班，4按工作日计',
  `holiday_code` varchar(64) DEFAULT NULL COMMENT '假期编码，合并节使用独立编码，非假期NULL',
  `holiday_name` varchar(64) DEFAULT NULL COMMENT '假期名称，非假期NULL',
  `holiday_year` smallint NOT NULL COMMENT '日期所属年份，须与cal_date年份一致',
  `source` varchar(512) NOT NULL COMMENT '官方年度放假/补班公告来源',
  `calendar_version` varchar(32) NOT NULL COMMENT '官方年度日历资料版本',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cal_date` (`cal_date`),
  KEY `idx_type_date` (`day_type`,`cal_date`),
  KEY `idx_holiday` (`holiday_code`,`holiday_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='经营报表-官方年度日历';

DROP TABLE IF EXISTS `biz_report_algorithm_map`;
CREATE TABLE `biz_report_algorithm_map` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `algorithm_id` int NOT NULL COMMENT '算法ID(ai_algorithm.id)',
  `algorithm_code` varchar(64) DEFAULT NULL COMMENT '算法编码，仅供核对，须与algorithm_id一致',
  `biz_type` varchar(16) NOT NULL COMMENT 'TRAFFIC客流/QUEUE排队预警/KEY_AREA重点区域防护',
  `enabled` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否参与报表：1是0否',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_algorithm` (`algorithm_id`),
  KEY `idx_biz_type` (`biz_type`,`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='经营报表-算法业务类型映射';

DROP TABLE IF EXISTS `biz_store_report_daily`;
CREATE TABLE `biz_store_report_daily` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID，历史归属不随设备换店变化',
  `enterprise_id` bigint NOT NULL COMMENT '该业务日归属企业ID',
  `stat_date` date NOT NULL COMMENT '统计业务日期，北京时间',
  `device_snapshot` text COMMENT '当日设备及入口资格JSON快照，未知NULL，无设备[]',
  `scope_frozen_at` datetime DEFAULT NULL COMMENT '当日统计范围冻结时间，未知NULL',
  `expected_device_count` int unsigned NOT NULL DEFAULT '0' COMMENT '预期入口设备数，须结合范围冻结状态解释',
  `expected_bucket_count` int unsigned NOT NULL DEFAULT '0' COMMENT '预期设备小时桶数=预期入口设备数乘12',
  `completed_bucket_count` int unsigned NOT NULL DEFAULT '0' COMMENT '双向成功且区间对齐的设备小时桶数',
  `flow_status` varchar(16) NOT NULL DEFAULT 'NOT_READY' COMMENT 'NOT_READY/NOT_ENABLED/INCOMPLETE/READY/FAILED',
  `alarm_status` varchar(16) NOT NULL DEFAULT 'NOT_READY' COMMENT '告警独立完整性状态，取值同flow_status',
  `score_status` varchar(16) NOT NULL DEFAULT 'NOT_READY' COMMENT '综合评分可用状态，缺客流/告警/正参考不出分',
  `reason_json` text COMMENT '各维度缺失或失败原因JSON，不含凭证和个人信息',
  `enter_count` int DEFAULT NULL COMMENT '09:00至21:00完整进入人次，缺数NULL，真实零为0',
  `leave_count` int DEFAULT NULL COMMENT '09:00至21:00完整离开人次，缺数NULL',
  `net_count` int DEFAULT NULL COMMENT '净客流=进入减离开，可为负，缺数NULL',
  `peak_hour` tinyint unsigned DEFAULT NULL COMMENT '高峰小时起点09至20，并列取较早，全零或缺数NULL',
  `peak_enter_count` int DEFAULT NULL COMMENT '门店同小时多入口合计的最大进入人次',
  `hourly_traffic_json` text COMMENT '12营业小时分布JSON，缺失桶计数为NULL，不补0',
  `queue_alarm_count` int DEFAULT NULL COMMENT '自然日排队非误报原始触发数，覆盖未知NULL',
  `key_area_alarm_count` int DEFAULT NULL COMMENT '自然日重点区域非误报原始触发数，覆盖未知NULL',
  `alarm_total` int DEFAULT NULL COMMENT '两类告警合计，包含频次过滤前非误报记录',
  `ref30` int DEFAULT NULL COMMENT '原日前30自然日完整日进入均值四舍五入，不含本日',
  `ref30_sample_days` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '原ref30有效样本天数0至30',
  `hist_peak` int DEFAULT NULL COMMENT '原日前90自然日完整日门店小时客流最大值',
  `hist_peak_sample_days` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '原hist_peak有效样本天数0至90',
  `traffic_score` tinyint unsigned DEFAULT NULL COMMENT '客流分50至99，客流不完整或ref30为NULL/0则NULL',
  `alarm_health_score` tinyint unsigned DEFAULT NULL COMMENT '健康分40至99，告警覆盖未知则NULL',
  `total_score` tinyint unsigned DEFAULT NULL COMMENT '客流分60%加健康分40%四舍五入，任一分缺失则NULL',
  `rule_version` varchar(32) NOT NULL DEFAULT 'v2.3.0-r1' COMMENT '原日适用规则版本，规则变更不自动重算历史',
  `data_version` bigint unsigned NOT NULL DEFAULT '1' COMMENT '本行实质数据版本，误报纠错等实际变化时递增',
  `generated_at` datetime DEFAULT NULL COMMENT '首次完成日生成的时间，未生成NULL；不完整结果也可已生成',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_date` (`store_id`,`stat_date`),
  KEY `idx_ent_date` (`enterprise_id`,`stat_date`,`store_id`),
  KEY `idx_stat_date_id` (`stat_date`,`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='经营报表-门店统一日报快照';

DROP TABLE IF EXISTS `cbss_attr_info`;
CREATE TABLE `cbss_attr_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `service_id` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '服务id(资源包类型)',
  `attr_code` varchar(20) DEFAULT NULL COMMENT '属性名称',
  `attr_value` varchar(20) DEFAULT NULL COMMENT '属性值',
  `start_date` date DEFAULT NULL COMMENT '属性生效时间',
  `end_date` datetime DEFAULT NULL COMMENT '属性失效时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `valid` int DEFAULT '1' COMMENT '有效（1：是；0：否）',
  `user_id_cbss` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT 'CBSS用户编号',
  `order_id` varchar(32) DEFAULT NULL COMMENT '订单id',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='CBSS服务属性';

DROP TABLE IF EXISTS `cbss_order_info`;
CREATE TABLE `cbss_order_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id_cbss` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT 'cbss用户id',
  `serial_number` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT 'cbss用户宽带号码',
  `order_id` varchar(32) DEFAULT NULL COMMENT '订单id',
  `province_code` varchar(10) DEFAULT NULL COMMENT '用户省份',
  `eparchy_code` varchar(10) DEFAULT NULL COMMENT '用户地市',
  `county_code` varchar(32) DEFAULT NULL COMMENT '用户区县',
  `user_status` varchar(2) DEFAULT NULL COMMENT '用户状态变更',
  `order_time` datetime DEFAULT NULL COMMENT '下单时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_revoke` varchar(2) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT '0' COMMENT '是否撤单',
  `order_source` varchar(10) DEFAULT '1' COMMENT '订单来源：1普通CBSS，2云网小微',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='CBSS下单资源包';

DROP TABLE IF EXISTS `cbss_region`;
CREATE TABLE `cbss_region` (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'id,主键',
  `pid` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '父节点',
  `deep` int DEFAULT NULL COMMENT '层级',
  `name` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '名称',
  `ext_id` int DEFAULT NULL COMMENT '扩展id，sys_region.id',
  `sort` bigint DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='CBSS区域及与系统区域的映射关系';

DROP TABLE IF EXISTS `cbss_service_info`;
CREATE TABLE `cbss_service_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id_cbss` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT 'CBSS用户编号',
  `service_id` varchar(16) DEFAULT NULL COMMENT '服务id(资源包类型)',
  `modify_tag` varchar(2) DEFAULT NULL COMMENT '0 订购 1取消 2 变更',
  `start_date` datetime DEFAULT NULL COMMENT '服务生效时间',
  `end_date` datetime DEFAULT NULL COMMENT '服务失效时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `mobile_number` varchar(20) DEFAULT NULL COMMENT '手机号',
  `order_id` varchar(32) DEFAULT NULL COMMENT '订单id',
  `type` varchar(20) DEFAULT 'bundle' COMMENT '服务类型：cloud-云存包，algorithm-算法包，cascade-推送包，bundle-套包',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='CBSS服务信息';

DROP TABLE IF EXISTS `cbss_service_resource_mapping`;
CREATE TABLE `cbss_service_resource_mapping` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `service_id` varchar(50) DEFAULT NULL COMMENT '服务ID',
  `resource_type` varchar(20) DEFAULT NULL COMMENT '资源包类型：cloud-云存包，algorithm-算法包，cascade-推送包',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_service_id` (`service_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='CBSS服务资源包映射关系表';

DROP TABLE IF EXISTS `cbss_user_info`;
CREATE TABLE `cbss_user_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `user_id_cbss` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '用户编码',
  `serial_number` varchar(100) DEFAULT NULL COMMENT '宽带号码',
  `province_code` varchar(100) DEFAULT NULL COMMENT '用户省份',
  `eparchy_code` varchar(100) DEFAULT NULL COMMENT '用户地市',
  `user_status` varchar(100) DEFAULT NULL COMMENT '用户状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='CBSS用户信息';

DROP TABLE IF EXISTS `cloud_network_ai_orders`;
CREATE TABLE `cloud_network_ai_orders` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` varchar(64) NOT NULL COMMENT '上游订单号',
  `ai_order_no` varchar(64) DEFAULT NULL COMMENT '云网小微受理单号',
  `merger_order_id` varchar(150) DEFAULT NULL COMMENT '合并订单号，资源关联键',
  `status` varchar(32) DEFAULT NULL COMMENT '受理状态',
  `customer_name` varchar(255) DEFAULT NULL COMMENT '客户名称',
  `contact_person` varchar(100) DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(64) DEFAULT NULL COMMENT '联系人手机号',
  `contact_phone_encrypt` varchar(255) DEFAULT NULL COMMENT '联系人手机号（本期不写入）',
  `city` varchar(100) DEFAULT NULL COMMENT '地市',
  `district` varchar(100) DEFAULT NULL COMMENT '区县',
  `order_time` datetime DEFAULT NULL COMMENT '下单时间',
  `package_name` varchar(255) DEFAULT NULL COMMENT '套餐名称',
  `quantity` int DEFAULT NULL COMMENT '数量',
  `access_number` varchar(100) DEFAULT NULL COMMENT '接入号码',
  `unit_price` decimal(12,2) DEFAULT NULL COMMENT '单价',
  `total_amount` decimal(14,2) DEFAULT NULL COMMENT '总金额',
  `developer_code` varchar(100) DEFAULT NULL COMMENT '发展人编码',
  `developer_name` varchar(255) DEFAULT NULL COMMENT '发展人姓名',
  `channel_code` varchar(100) DEFAULT NULL COMMENT '发展人渠道编码',
  `channel_name` varchar(255) DEFAULT NULL COMMENT '发展人渠道名称',
  `contract_no` varchar(100) DEFAULT NULL COMMENT '合同编号',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_merger_order` (`merger_order_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_contact_phone` (`contact_phone`),
  KEY `idx_contact_phone_encrypt` (`contact_phone_encrypt`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='云网小微订单受理表';

DROP TABLE IF EXISTS `device_resource`;
CREATE TABLE `device_resource` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `equipment_id` bigint NOT NULL COMMENT '设备ID，关联 equipment_camera.id',
  `resource_id` bigint NOT NULL COMMENT '资源包ID，关联 resource_package.id',
  `resource_type_id` int DEFAULT NULL COMMENT '资源类型ID：NULL-平台推送；有值-AI算法（可关联 resource_package_type.id）',
  `delete_status` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除，1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `delete_method` tinyint NOT NULL DEFAULT '0' COMMENT '删除方式：0为正常删除，1为过期删除',
  `push_type` int DEFAULT '0' COMMENT '推送类型：0为非推送包，1为市监局，2为美团，3为淘宝闪购，4为京东',
  `expire_sync_status` tinyint DEFAULT NULL COMMENT 'NULL未回收,0待处理,1完成,2失败',
  `expire_retry_count` int NOT NULL DEFAULT '0' COMMENT '到期外部同步失败次数',
  `expire_next_retry_time` datetime DEFAULT NULL COMMENT '上海时区，下次重试时间',
  `expire_last_error` varchar(255) DEFAULT NULL COMMENT '到期同步脱敏错误摘要',
  PRIMARY KEY (`id`),
  KEY `idx_equipment_id` (`equipment_id`),
  KEY `idx_resource_id` (`resource_id`),
  KEY `idx_resource_type_id` (`resource_type_id`),
  KEY `idx_delete_status` (`delete_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备与资源包绑定表（AI算法/平台推送），云存包绑定使用 equipment_camera.resource_id';

DROP TABLE IF EXISTS `devices`;
CREATE TABLE `devices` (
  `id` int NOT NULL AUTO_INCREMENT,
  `device_name` varchar(255) DEFAULT NULL,
  `manufacturer` varchar(255) DEFAULT NULL,
  `device_type` varchar(255) DEFAULT NULL,
  `serial_number` varchar(255) DEFAULT NULL,
  `software` varchar(255) DEFAULT NULL,
  `uboot` varchar(255) DEFAULT NULL,
  `kernel` varchar(255) DEFAULT NULL,
  `hardware` varchar(255) DEFAULT NULL,
  `ip_addr` varchar(255) DEFAULT NULL,
  `channel_id` int DEFAULT NULL,
  `uuid` varchar(36) DEFAULT NULL,
  `device_id` varchar(255) DEFAULT NULL,
  `user_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='华为设备主动注册信息表';

DROP TABLE IF EXISTS `enterprise`;
CREATE TABLE `enterprise` (
  `id` bigint NOT NULL COMMENT '企业ID',
  `name` varchar(100) DEFAULT NULL COMMENT '企业名称',
  `admin_user_id` bigint NOT NULL COMMENT '关联用户ID(sys_user.id)，当前企业管理员',
  `status` tinyint(1) DEFAULT '1' COMMENT '1=正常 0=停用',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='企业';

DROP TABLE IF EXISTS `enterprise_device_detail`;
CREATE TABLE `enterprise_device_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `lic_no` varchar(100) DEFAULT NULL COMMENT '许可证号',
  `enterprise_name` varchar(255) DEFAULT NULL COMMENT '企业名称',
  `external_id` varchar(100) DEFAULT NULL COMMENT '外部系统ID',
  `device_no` varchar(100) DEFAULT NULL COMMENT '设备编号',
  `channel_no` varchar(100) DEFAULT NULL COMMENT '通道编号',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_lic_no` (`lic_no`),
  KEY `idx_device_no` (`device_no`),
  KEY `idx_channel_no` (`channel_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='企业设备明细信息表';

DROP TABLE IF EXISTS `enterprise_device_detail_20260908`;
CREATE TABLE `enterprise_device_detail_20260908` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `lic_no` varchar(100) DEFAULT NULL COMMENT '许可证号',
  `enterprise_name` varchar(255) DEFAULT NULL COMMENT '企业名称',
  `external_id` varchar(100) DEFAULT NULL COMMENT '外部系统ID',
  `device_no` varchar(100) DEFAULT NULL COMMENT '设备编号',
  `channel_no` varchar(100) DEFAULT NULL COMMENT '通道编号',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_lic_no` (`lic_no`),
  KEY `idx_device_no` (`device_no`),
  KEY `idx_channel_no` (`channel_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='企业设备明细信息表';

DROP TABLE IF EXISTS `enterprise_device_shares`;
CREATE TABLE `enterprise_device_shares` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `equipment_id` bigint NOT NULL COMMENT '设备主键',
  `creator` bigint NOT NULL COMMENT '本次开启分享的操作人',
  `view_number` bigint NOT NULL DEFAULT '0' COMMENT '累计成功预览请求次数，撤销重开保留',
  `delete_status` tinyint NOT NULL DEFAULT '0' COMMENT '0有效1已撤销',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_share_equipment` (`equipment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备分享记录，不保存企业ID';

DROP TABLE IF EXISTS `enterprise_phone_log`;
CREATE TABLE `enterprise_phone_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `enterprise_id` bigint NOT NULL COMMENT '企业ID',
  `order_id` varchar(64) NOT NULL COMMENT 'CBSS订单号',
  `old_admin_user` bigint DEFAULT NULL COMMENT '变更前admin_user_id',
  `new_admin_user` bigint DEFAULT NULL COMMENT '变更后admin_user_id',
  `is_revoked` tinyint(1) DEFAULT '0' COMMENT '是否已撤回',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='企业手机号变更日志';

DROP TABLE IF EXISTS `equipment_camera`;
CREATE TABLE `equipment_camera` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) DEFAULT NULL COMMENT '监控设备名称',
  `resource_id` bigint DEFAULT NULL COMMENT '资源包id',
  `user_id` bigint DEFAULT NULL COMMENT '所属用户id',
  `device_id` varchar(100) DEFAULT NULL COMMENT '设备ID',
  `channel_id` varchar(100) DEFAULT NULL COMMENT '通道ID',
  `mac_address` varchar(64) DEFAULT NULL COMMENT '设备MAC地址',
  `online` tinyint DEFAULT NULL COMMENT '在线状态（0离线,1在线）',
  `keepalive_time` datetime DEFAULT (now()) COMMENT '保活时间（若状态为离线，则为最后离线时间）',
  `platform_id` int NOT NULL DEFAULT '1' COMMENT '平台id（1、ai视界，2视频云）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `delete_status` tinyint DEFAULT '0' COMMENT '删除状态 0：未删除 1：已删除',
  `type` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '设备类型',
  `industry_code` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '行业编码',
  `access_method` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '接入方式',
  `area_code` varchar(100) DEFAULT NULL COMMENT '区域编码',
  `area_name` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '区域名称',
  `is_sync_cloud` tinyint NOT NULL DEFAULT '1' COMMENT '是否同步云存，默认1 已同步',
  `channel_sort` int DEFAULT '1',
  `local_port` varchar(10) DEFAULT '5080' COMMENT '摄像头本地sip端口',
  `reg_status` tinyint DEFAULT '0' COMMENT '注册状态（0未注册,1获取到配置）',
  `snapshot` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
  `snapshot_time` datetime DEFAULT NULL,
  `is_meituan` tinyint NOT NULL DEFAULT '0' COMMENT '是否同步美团，默认0 未同步',
  `credit_code` varchar(100) DEFAULT NULL COMMENT '统一社会信用代码(美团)',
  `device_desc` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '美团的设备描述',
  `bind_time` datetime DEFAULT NULL COMMENT '绑定时间',
  `ssid` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'wifi账号(SSID)，支持emoji表情，长度1-32字节',
  `psword` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT 'wifi密码',
  `activation_pssword` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL COMMENT '激活密码',
  `is_activation` tinyint NOT NULL DEFAULT '0' COMMENT '是否获取过激活密码，默认0 未获取',
  `video_format` varchar(10) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT '1' COMMENT '视频编码格式（十进制字符串标识）',
  `network_type` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT 'wired' COMMENT '网络方式',
  `push_status` tinyint NOT NULL DEFAULT '0' COMMENT '设备推送状态, 0:未推送,1:已推送',
  `push_time` datetime DEFAULT NULL COMMENT '设备推送时间',
  `history_resource_id` bigint DEFAULT NULL COMMENT '历史资源包id',
  `reminder` tinyint NOT NULL DEFAULT '1' COMMENT '是否不再提醒, 0:不提醒,1:提醒',
  `video_angle` tinyint DEFAULT '0' COMMENT '0关闭画面翻转，1开启画面翻转',
  `is_taobao` tinyint NOT NULL DEFAULT '0' COMMENT '是否同步淘宝，默认0 未同步',
  `taobao_credit_code` varchar(100) DEFAULT NULL COMMENT '淘宝信用代码',
  `audio_enabled` tinyint(1) NOT NULL DEFAULT '0' COMMENT '音频是否开启（0关闭，1开启）',
  `share_status` tinyint NOT NULL DEFAULT '0' COMMENT '设备分享状态：0关闭1开启',
  `share_token` varchar(43) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '设备分享随机凭证',
  PRIMARY KEY (`id`),
  KEY `idx_area_code` (`area_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;

DROP TABLE IF EXISTS `equipment_camera_av_config`;
CREATE TABLE `equipment_camera_av_config` (
  `equipment_id` bigint NOT NULL COMMENT '设备主键ID，关联equipment_camera.id',
  `dark_mode` varchar(10) NOT NULL DEFAULT '2' COMMENT '夜间模式(0:关闭,1:开启,2:自动)',
  `light_mode` varchar(10) NOT NULL DEFAULT '2' COMMENT '补光灯模式(0:红外模式,1:白光模式,2:智能补光)',
  `video_control` varchar(10) NOT NULL DEFAULT '0' COMMENT '码流控制(0:固定码流,1:可变码流)',
  `video_bit_rate_opt` varchar(10) NOT NULL DEFAULT '2048' COMMENT '视频码率(Kbps)',
  `video_resolution` varchar(20) NOT NULL DEFAULT '2560x1440' COMMENT '视频分辨率(WxH)',
  `video_fps` varchar(10) NOT NULL DEFAULT '25' COMMENT '视频帧率',
  `video_ifg` varchar(10) NOT NULL DEFAULT '50' COMMENT 'I帧间隔',
  `audio_format` varchar(10) NOT NULL DEFAULT '1' COMMENT '音频编码格式(1:G.711,2:AAC,3:G.723.1,4:G.729,5:G.722.1)',
  `audio_sampling_rat` varchar(10) NOT NULL DEFAULT '1' COMMENT '音频采样率(1:8kHz,2:14kHz,3:16kHz,4:32kHz)',
  PRIMARY KEY (`equipment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备国标GB28181音视频配置';

DROP TABLE IF EXISTS `group_camera_relation`;
CREATE TABLE `group_camera_relation` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '绑定ID',
  `group_id` int NOT NULL COMMENT '分组ID',
  `camera_id` varchar(20) NOT NULL COMMENT '设备ID',
  `bind_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否有效  0有效  1无效',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='分组设备关联表';

DROP TABLE IF EXISTS `group_info`;
CREATE TABLE `group_info` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '分组ID',
  `group_name` varchar(20) NOT NULL COMMENT '分组名称',
  `creator` bigint NOT NULL COMMENT '创建用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否有效  0有效  1无效',
  `is_default` tinyint DEFAULT '0' COMMENT '是否为默认分组  0非  1是',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='分组信息表';

DROP TABLE IF EXISTS `inspection_camera_item_relation`;
CREATE TABLE `inspection_camera_item_relation` (
  `id` bigint NOT NULL,
  `enterprise_id` bigint NOT NULL,
  `equipment_id` bigint NOT NULL,
  `item_id` bigint NOT NULL,
  `creator_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_camera_item` (`enterprise_id`,`equipment_id`,`item_id`),
  KEY `idx_equipment` (`equipment_id`),
  KEY `idx_item` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='摄像头共享点检项关联';

DROP TABLE IF EXISTS `inspection_category`;
CREATE TABLE `inspection_category` (
  `id` bigint NOT NULL COMMENT '主键',
  `template_id` bigint NOT NULL COMMENT '模板ID',
  `name` varchar(30) NOT NULL COMMENT '分类名称',
  `icon` varchar(10) DEFAULT 0xF09F938B COMMENT '分类图标',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `total_score` int DEFAULT NULL COMMENT '自动分配的分类总分',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='点检分类';

DROP TABLE IF EXISTS `inspection_item`;
CREATE TABLE `inspection_item` (
  `id` bigint NOT NULL COMMENT '主键',
  `category_id` bigint NOT NULL COMMENT '分类ID',
  `name` varchar(50) NOT NULL COMMENT '点检项名称',
  `standard` varchar(200) DEFAULT NULL COMMENT '检查标准',
  `score` int DEFAULT '4' COMMENT '分值(1-100)',
  `fine_amount` decimal(10,2) DEFAULT '0.00' COMMENT '罚款金额',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='点检项';

DROP TABLE IF EXISTS `inspection_photo`;
CREATE TABLE `inspection_photo` (
  `id` bigint NOT NULL COMMENT '主键',
  `record_id` bigint DEFAULT NULL COMMENT '巡店记录ID',
  `record_item_id` bigint DEFAULT NULL COMMENT '巡店点检项结果ID',
  `work_order_id` bigint DEFAULT NULL COMMENT '工单ID',
  `photo_url` varchar(512) NOT NULL COMMENT '照片URL',
  `photo_type` varchar(32) DEFAULT NULL COMMENT '照片类型: sign_in/sign_out/problem/rectification/snapshot',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `equipment_id` bigint DEFAULT NULL COMMENT '关联记录摄像头ID快照',
  `equipment_name` varchar(50) DEFAULT NULL COMMENT '关联记录摄像头名称快照',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='巡店照片';

DROP TABLE IF EXISTS `inspection_record`;
CREATE TABLE `inspection_record` (
  `id` bigint NOT NULL COMMENT '主键',
  `session_id` bigint DEFAULT NULL COMMENT '一次巡店分组ID，同次远程多摄像头共用',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `inspector_id` bigint NOT NULL COMMENT '巡检员用户ID',
  `enterprise_id` bigint NOT NULL COMMENT '冗余：企业ID（来自store.enterprise_id），加速数据隔离查询',
  `type` varchar(16) NOT NULL COMMENT '巡店类型: remote/onsite',
  `score` int DEFAULT '0' COMMENT '得分',
  `total_score` int DEFAULT '0' COMMENT '总分',
  `qualified_count` int DEFAULT '0' COMMENT '合格数',
  `unqualified_count` int DEFAULT '0' COMMENT '不合格数',
  `deducted_count` int DEFAULT '0' COMMENT '减分项数',
  `not_applicable_count` int DEFAULT '0' COMMENT '不适用数',
  `checked_count` int DEFAULT '0' COMMENT '已检查数',
  `total_count` int DEFAULT '0' COMMENT '总点检项数',
  `duration` int DEFAULT '0' COMMENT '巡店时长(秒)',
  `summary` varchar(500) DEFAULT NULL COMMENT '巡店总结',
  `sign_in_photo_url` varchar(512) DEFAULT NULL COMMENT '签到照片URL',
  `sign_out_photo_url` varchar(512) DEFAULT NULL COMMENT '签退照片URL',
  `store_manager_sign_url` varchar(512) DEFAULT NULL COMMENT '店长签名URL',
  `inspector_sign_url` varchar(512) DEFAULT NULL COMMENT '巡店人签名URL',
  `status` varchar(16) DEFAULT 'completed' COMMENT '状态',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `equipment_id` bigint DEFAULT NULL COMMENT '巡店摄像头ID快照',
  `equipment_name` varchar(50) DEFAULT NULL COMMENT '巡店摄像头名称快照',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='巡店记录';

DROP TABLE IF EXISTS `inspection_record_item`;
CREATE TABLE `inspection_record_item` (
  `id` bigint NOT NULL COMMENT '主键',
  `record_id` bigint NOT NULL COMMENT '巡店记录ID',
  `item_id` bigint NOT NULL COMMENT '点检项ID',
  `item_name` varchar(50) DEFAULT NULL COMMENT '点检项名称(快照)',
  `item_standard` varchar(200) DEFAULT NULL COMMENT '检查标准(快照)',
  `item_score` int DEFAULT '4' COMMENT '点检项分值(快照)',
  `status` varchar(16) NOT NULL COMMENT '状态: qualified/unqualified/deducted/not_applicable',
  `actual_score` int DEFAULT '0' COMMENT '实际得分',
  `photo_urls` text COMMENT '照片URL列表(JSON数组)',
  `remark` varchar(200) DEFAULT NULL COMMENT '问题描述',
  `work_order_id` bigint DEFAULT NULL COMMENT '关联工单ID',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='巡店点检项结果';

DROP TABLE IF EXISTS `inspection_template`;
CREATE TABLE `inspection_template` (
  `id` bigint NOT NULL COMMENT '主键',
  `name` varchar(50) NOT NULL COMMENT '模板名称',
  `industry` varchar(32) DEFAULT NULL COMMENT '适用行业',
  `is_current` tinyint(1) DEFAULT '0' COMMENT '是否当前使用',
  `enterprise_id` bigint NOT NULL COMMENT '归属企业ID',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_default` tinyint NOT NULL DEFAULT '0' COMMENT '独立默认标识',
  `score_version` tinyint NOT NULL DEFAULT '0' COMMENT '0旧规则，1自动分值',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='点检模板';

DROP TABLE IF EXISTS `login_audit_log`;
CREATE TABLE `login_audit_log` (
  `id` bigint NOT NULL COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '已认证用户ID',
  `event_type` varchar(16) NOT NULL COMMENT 'login/logout',
  `client_type` varchar(32) NOT NULL DEFAULT 'unknown' COMMENT '客户端标签',
  `ip` varchar(64) NOT NULL DEFAULT 'unknown' COMMENT '连接地址',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '事件时间',
  PRIMARY KEY (`id`),
  KEY `idx_login_audit_user_time` (`user_id`,`create_time`),
  KEY `idx_login_audit_event_time` (`event_type`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='成功登录主动登出审计';

DROP TABLE IF EXISTS `mclz_device_push_mapping`;
CREATE TABLE `mclz_device_push_mapping` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `internal_device_id` bigint NOT NULL COMMENT '内部设备ID，关联equipment_camera表的id字段',
  `platform_type` char(2) NOT NULL COMMENT '平台类型, 00:省市场监督管理局',
  `platform_device_id` varchar(100) NOT NULL COMMENT '外部平台的设备标识符',
  `platform_channel_id` varchar(100) NOT NULL COMMENT '外部平台的通道标识符（解决与内部channelId不一致的问题）',
  `push_status` tinyint DEFAULT '0' COMMENT '推送状态：0-未推送，1-推送成功，2-推送失败，3-删除失败',
  `push_time` datetime DEFAULT NULL COMMENT '推送时间',
  `create_user` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_user` bigint DEFAULT NULL COMMENT '修改人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '修改人',
  `status` int DEFAULT '0' COMMENT '业务状态:    企业表：0新建， 1通过；    审核表：0待审核， 1通过 ，2不通过；   评价表：1待回复 ， 2已回复',
  `is_deleted` int DEFAULT '0' COMMENT '外部平台数据删除状态：0-未删除，1-已删除',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `lic_no` varchar(255) DEFAULT NULL COMMENT '许可证号，用于推送时关联的许可信息',
  `customize` tinyint DEFAULT '0' COMMENT '是否获取过明厨映射编号（0未获取过，1获取过）',
  PRIMARY KEY (`id`),
  KEY `idx_internal_device_id` (`internal_device_id`),
  KEY `idx_platform_type` (`platform_type`),
  KEY `idx_push_status` (`push_status`),
  KEY `idx_lic_no` (`lic_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备推送映射表，用于内部设备与外部平台设备标识符的映射';

DROP TABLE IF EXISTS `mclz_device_push_mapping_all`;
CREATE TABLE `mclz_device_push_mapping_all` (
  `id` bigint NOT NULL,
  `platformDeviceId` varchar(100) DEFAULT NULL,
  `platformChannelId` varchar(100) DEFAULT NULL,
  `pushTime` datetime DEFAULT NULL,
  `licNo` varchar(255) DEFAULT NULL,
  `internalDeviceId` bigint NOT NULL,
  `pushStatus` tinyint DEFAULT NULL,
  `resourceId` bigint DEFAULT NULL,
  `enterpriseName` varchar(50) DEFAULT NULL,
  `enterprisePhone` varbinary(573) DEFAULT NULL,
  `municipalName` varchar(255) DEFAULT NULL,
  `countyName` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `mclz_device_push_task_trace`;
CREATE TABLE `mclz_device_push_task_trace` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `task_trace_id` varchar(100) NOT NULL COMMENT '任务唯一标识',
  `lic_no` varchar(50) DEFAULT NULL COMMENT '许可证号',
  `unis_cid` varchar(50) DEFAULT NULL COMMENT '社会信用代码',
  `equipment_camera_id` bigint DEFAULT NULL COMMENT '设备id',
  `task_status` tinyint NOT NULL DEFAULT '0' COMMENT '任务状态: 0-待处理, 1-处理中, 2-成功, 3-失败',
  `current_step` varchar(50) DEFAULT NULL COMMENT '当前执行步骤',
  `step_detail` varchar(500) DEFAULT NULL COMMENT '步骤详情',
  `error_message` varchar(1000) DEFAULT NULL COMMENT '错误信息',
  `start_time` datetime DEFAULT NULL COMMENT '任务开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '任务结束时间',
  `update_time` datetime DEFAULT NULL COMMENT '任务更新时间',
  `duration` bigint DEFAULT NULL COMMENT '执行时长(毫秒)',
  `enterprise_person` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '企业名称',
  `enterprise_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '企业负责人',
  `monitor_id` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '关键监控环节id',
  `monitor_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '关键监控环节名称',
  PRIMARY KEY (`id`),
  KEY `idx_task_trace_id` (`task_trace_id`),
  KEY `idx_lic_no` (`lic_no`),
  KEY `idx_task_status` (`task_status`),
  KEY `idx_start_time` (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备推送任务追踪表';

DROP TABLE IF EXISTS `mclz_eleme_push_record`;
CREATE TABLE `mclz_eleme_push_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `equipment_id` bigint DEFAULT NULL COMMENT '内部设备ID，关联equipment_camera.id',
  `resource_id` bigint DEFAULT NULL COMMENT '资源包ID，关联resource_package.id',
  `license_no` varchar(64) DEFAULT NULL COMMENT '许可证号',
  `shop_id` varchar(64) DEFAULT NULL COMMENT '门店ID',
  `supply_id` varchar(64) DEFAULT NULL COMMENT '供应商ID',
  `device_sn` varchar(128) DEFAULT NULL COMMENT '设备SN',
  `device_name` varchar(128) DEFAULT NULL COMMENT '设备名称',
  `sub_type` int DEFAULT NULL COMMENT '设备子类型',
  `operate_type` varchar(4) DEFAULT NULL COMMENT '操作类型: 1-新增, 2-修改, 3-删除',
  `push_status` int DEFAULT '0' COMMENT '推送状态: 0-未推送, 1-已推送, 2-推送失败',
  `push_time` datetime DEFAULT NULL COMMENT '推送时间',
  `response_result` text COMMENT '淘宝响应结果',
  `delete_status` int DEFAULT '0' COMMENT '逻辑删除: 0-未删除, 1-已删除',
  `delete_method` int DEFAULT '0' COMMENT '删除方式: 0-正常删除, 1-过期删除',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(256) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_equipment_id` (`equipment_id`),
  KEY `idx_license_no` (`license_no`),
  KEY `idx_delete_status` (`delete_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='淘宝(饿了么)推送记录表';

DROP TABLE IF EXISTS `open_api_operation_log`;
CREATE TABLE `open_api_operation_log` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint DEFAULT NULL COMMENT '用户ID',
  `ip` varchar(64) DEFAULT NULL COMMENT 'IP地址',
  `request_uri` varchar(255) DEFAULT NULL COMMENT '请求路径',
  `method_type` varchar(10) DEFAULT NULL COMMENT '请求方式 GET/POST',
  `request_function` varchar(255) DEFAULT NULL COMMENT '请求方法全限定名',
  `param` text COMMENT '请求参数',
  `description` varchar(255) DEFAULT NULL COMMENT '操作描述',
  `timing` bigint DEFAULT NULL COMMENT '耗时(ms)',
  `status` tinyint(1) DEFAULT '0' COMMENT '状态 0-失败 1-成功',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_request_uri` (`request_uri`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='开放API操作日志表';

DROP TABLE IF EXISTS `oss_servers`;
CREATE TABLE `oss_servers` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(30) DEFAULT NULL COMMENT '云存区域名称',
  `region_id` varchar(20) DEFAULT NULL COMMENT '云存区域编码',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='对应中台oss_servers表数据(主要是同步id)';

DROP TABLE IF EXISTS `report_holiday_config`;
CREATE TABLE `report_holiday_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `holiday_year` int NOT NULL COMMENT '节假日所属年份',
  `name` varchar(32) NOT NULL COMMENT '节假日名称',
  `start_date` date NOT NULL COMMENT '开始日期（含）',
  `end_date` date NOT NULL COMMENT '结束日期（含）',
  `is_adjust_workday` tinyint NOT NULL DEFAULT '0' COMMENT '是否调休补班日：1 是，0 否',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_year_name_start` (`holiday_year`,`name`,`start_date`),
  KEY `idx_holiday_year` (`holiday_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='年度节假日配置表';

DROP TABLE IF EXISTS `report_store_alarm_daily`;
CREATE TABLE `report_store_alarm_daily` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID（汇总时快照）',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `queue_alarm_count` int DEFAULT NULL COMMENT '排队预警可见告警数',
  `area_alarm_count` int DEFAULT NULL COMMENT '重点区域防护可见告警数',
  `alarm_total` int DEFAULT NULL COMMENT '可见告警总数=两类合计',
  `misreport_count` int DEFAULT NULL COMMENT '误报标记数（审计用，不计入可见告警）',
  `has_data` tinyint NOT NULL DEFAULT '0' COMMENT '是否有数据：1 有，0 无',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_stat_date` (`store_id`,`stat_date`),
  KEY `idx_stat_date` (`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店告警日汇总表';

DROP TABLE IF EXISTS `report_store_score_daily`;
CREATE TABLE `report_store_score_daily` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID（计算时快照）',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `ref30` int DEFAULT NULL COMMENT '近30天日均进入，窗口[stat_date-30, stat_date-1]',
  `sample_days30` int NOT NULL DEFAULT '0' COMMENT 'ref30 实际样本天数',
  `hist_peak` int DEFAULT NULL COMMENT '近90天单小时进入最大值，窗口[stat_date-90, stat_date-1]',
  `sample_days90` int NOT NULL DEFAULT '0' COMMENT 'histPeak 实际样本天数',
  `flow_score` int DEFAULT NULL COMMENT '客流规模分 50-99，ref30 为空时为 NULL',
  `alarm_health_score` int DEFAULT NULL COMMENT '告警健康分 40-99，告警为空时为 NULL',
  `total_score` int DEFAULT NULL COMMENT '综合评分=flow_score*60%+alarm_health_score*40%，任一为空时为 NULL',
  `score_grade` varchar(16) DEFAULT NULL COMMENT '评分等级编码 good/ok/warn/bad',
  `score_grade_name` varchar(16) DEFAULT NULL COMMENT '评分等级文案：良好/达标/偏低/偏弱',
  `alarm_grade` varchar(16) DEFAULT NULL COMMENT '告警等级编码 good/ok/warn/bad',
  `alarm_grade_name` varchar(16) DEFAULT NULL COMMENT '告警等级文案：良好/达标/偏多/偏多需关注',
  `month_target` int DEFAULT NULL COMMENT '月度目标=当月1日ref30*当月天数，ref30为空时为 NULL',
  `month_achieve_rate` decimal(10,1) DEFAULT NULL COMMENT '月度达成率(%)，保留1位小数；目标为空时为 NULL',
  `formula_version` varchar(16) NOT NULL DEFAULT 'V1' COMMENT '公式版本',
  `has_data` tinyint NOT NULL DEFAULT '0' COMMENT '是否有数据：1 有，0 无',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_stat_date` (`store_id`,`stat_date`),
  KEY `idx_stat_date` (`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店评分日快照';

DROP TABLE IF EXISTS `report_store_traffic_daily`;
CREATE TABLE `report_store_traffic_daily` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID（汇总时快照）',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `inflow_total` int DEFAULT NULL COMMENT '当日进入人次合计',
  `outflow_total` int DEFAULT NULL COMMENT '当日离开人次合计',
  `net_flow` int DEFAULT NULL COMMENT '净客流=进入-离开，可为负',
  `peak_val` int DEFAULT NULL COMMENT '单小时进入最大值',
  `peak_hour` varchar(5) DEFAULT NULL COMMENT '峰值小时起点，格式 HH:00',
  `hourly_inflow` varchar(512) DEFAULT NULL COMMENT '逐小时进入分布 JSON 数组，无数据位为 null',
  `hourly_outflow` varchar(512) DEFAULT NULL COMMENT '逐小时离开分布 JSON 数组，无数据位为 null',
  `has_data` tinyint NOT NULL DEFAULT '0' COMMENT '是否有数据：1 有，0 无',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_stat_date` (`store_id`,`stat_date`),
  KEY `idx_stat_date` (`stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店客流日汇总表';

DROP TABLE IF EXISTS `resource_package`;
CREATE TABLE `resource_package` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` varchar(64) DEFAULT NULL COMMENT '订单id',
  `user_id` bigint DEFAULT NULL COMMENT '用户id',
  `resource_type_id` int DEFAULT NULL COMMENT '资源包类型id',
  `resource_type` int DEFAULT '1' COMMENT '资源包类型：1-云存储，2-AI算法，3-平台推送',
  `start_date` date DEFAULT NULL COMMENT '开始时间',
  `end_date` date DEFAULT NULL COMMENT '结束时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '逻辑删除',
  `service_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '服务标识',
  `user_id_cbss` varchar(100) DEFAULT NULL COMMENT 'cbss的user_id',
  `total_count` int DEFAULT '1' COMMENT '资源包总数',
  `used_count` int DEFAULT '0' COMMENT '已使用的数量',
  `mei_tuan` tinyint NOT NULL DEFAULT '0' COMMENT '是否为美团资源包，默认0 非',
  `distribute_type` varchar(128) DEFAULT NULL COMMENT '资源分配类型',
  `yun_wang_order_id` varchar(150) DEFAULT NULL COMMENT '云网小微合并订单号',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资源包';

DROP TABLE IF EXISTS `resource_package_type`;
CREATE TABLE `resource_package_type` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cloud_record_days` int DEFAULT NULL COMMENT '云存天数',
  `scene_id` int DEFAULT NULL COMMENT '场景id',
  `create_time` datetime DEFAULT (now()) COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '删除状态0 正常 1删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资源包';

DROP TABLE IF EXISTS `resource_scene`;
CREATE TABLE `resource_scene` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(64) DEFAULT NULL COMMENT '场景名称',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `resource_scene_algorithm`;
CREATE TABLE `resource_scene_algorithm` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `scene_id` int DEFAULT NULL COMMENT '算法场景资源包id',
  `algorithm_id` int DEFAULT NULL COMMENT '算法id',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资源包算法场景跟算法的映射表，一个资源包内可有多个算法';

DROP TABLE IF EXISTS `sms_send_log`;
CREATE TABLE `sms_send_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receiver` varchar(16) NOT NULL COMMENT '脱敏接收号码，如138****0001',
  `template_id` varchar(128) NOT NULL COMMENT '短信模板ID',
  `send_time` datetime NOT NULL COMMENT '调用网关时间',
  `send_status` varchar(16) NOT NULL COMMENT 'ACCEPTED网关受理/FAILED网关拒绝/UNKNOWN结果未知，均非送达回执',
  `result_code` varchar(32) NOT NULL COMMENT 'GATEWAY_ACCEPTED/GATEWAY_REJECTED/EMPTY_RESPONSE/SEND_EXCEPTION',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  PRIMARY KEY (`id`),
  KEY `idx_sms_send_time` (`send_time`),
  KEY `idx_sms_template_time` (`template_id`,`send_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='短信发送记录';

DROP TABLE IF EXISTS `store`;
CREATE TABLE `store` (
  `id` bigint NOT NULL COMMENT '主键',
  `name` varchar(50) NOT NULL COMMENT '门店名称',
  `province` varchar(32) DEFAULT NULL COMMENT '省份',
  `city` varchar(32) DEFAULT NULL COMMENT '城市',
  `district` varchar(32) DEFAULT NULL COMMENT '区县',
  `address` varchar(100) DEFAULT NULL COMMENT '详细地址',
  `full_address` varchar(200) DEFAULT NULL COMMENT '完整地址(省+市+区+详细)',
  `region` varchar(32) DEFAULT NULL COMMENT '所属区域(华东/华南等)',
  `enterprise_id` bigint NOT NULL COMMENT '归属企业ID',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `latitude` double DEFAULT NULL COMMENT '纬度',
  `longitude` double DEFAULT NULL COMMENT '经度',
  `region_id` bigint DEFAULT NULL COMMENT '区域ID',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店';

DROP TABLE IF EXISTS `store_device_relation`;
CREATE TABLE `store_device_relation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `equipment_id` bigint NOT NULL COMMENT '设备ID(equipment_camera.id)',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店摄像头关联';

DROP TABLE IF EXISTS `sys_dict`;
CREATE TABLE `sys_dict` (
  `id` int NOT NULL AUTO_INCREMENT,
  `type_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '字典类型',
  `dict_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '字典代码',
  `dict_value` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '字典信息',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL COMMENT '描述',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` timestamp NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

DROP TABLE IF EXISTS `sys_operation`;
CREATE TABLE `sys_operation` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` varchar(100) DEFAULT NULL COMMENT '用户名',
  `ip` varchar(255) DEFAULT NULL,
  `method_type` varchar(16) DEFAULT NULL COMMENT '请求类型',
  `request_uri` varchar(255) DEFAULT NULL COMMENT '请求uri',
  `request_function` varchar(128) DEFAULT NULL COMMENT '请求方法',
  `param` text COMMENT '方法参数',
  `description` varchar(128) DEFAULT NULL COMMENT '操作方法描述',
  `timing` int DEFAULT NULL COMMENT '响应时间',
  `status` tinyint DEFAULT NULL COMMENT '状态',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `sys_region`;
CREATE TABLE `sys_region` (
  `id` varchar(32) NOT NULL,
  `pid` varchar(32) DEFAULT NULL,
  `deep` int DEFAULT NULL,
  `name` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `pinyin_prefix` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `pinyin` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `ext_id` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `ext_name` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sort` bigint DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `delete_status` tinyint DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='区域';

DROP TABLE IF EXISTS `sys_region_cbss`;
CREATE TABLE `sys_region_cbss` (
  `id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `pid` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
  `deep` int DEFAULT NULL,
  `name` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `pinyin_prefix` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `pinyin` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `ext_id` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `ext_name` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_general_ci DEFAULT NULL,
  `sort` bigint DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `delete_status` tinyint DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='区域';

DROP TABLE IF EXISTS `sys_region_mapping`;
CREATE TABLE `sys_region_mapping` (
  `region_cbss` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'cbss区县编码',
  `region_sys` int DEFAULT NULL COMMENT '系统区域编码',
  PRIMARY KEY (`region_cbss`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统区域编码和cbss区县编码对应关系';

DROP TABLE IF EXISTS `sys_secret`;
CREATE TABLE `sys_secret` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `app_id` varchar(32) DEFAULT NULL,
  `app_key` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
  `app_secret` varchar(32) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `desc` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '描述',
  `version` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '版本',
  `url` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '请求地址',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(255) NOT NULL COMMENT '用户名即手机号码，admin除外',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `password` varchar(255) DEFAULT NULL COMMENT '密码',
  `salt` varchar(255) DEFAULT NULL,
  `region_id` varchar(32) DEFAULT NULL COMMENT '区域id',
  `profile_pic` varchar(255) DEFAULT NULL COMMENT '头像',
  `create_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否有效  0有效  1无效',
  `is_admin` tinyint NOT NULL DEFAULT '0' COMMENT '是否是管理员：0否 1是',
  `login_time` timestamp NULL DEFAULT NULL COMMENT '登录时间',
  `last_time` timestamp NULL DEFAULT NULL COMMENT '最后一次非验证码登录时间',
  `creator` bigint DEFAULT NULL COMMENT '创建用户ID',
  `polling_time` int DEFAULT NULL COMMENT '轮询时间',
  `max_group_member` int NOT NULL DEFAULT '6' COMMENT '设备分享组成员数量上限',
  `is_city_account` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否地市账号：0-否，1-是',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COMMENT='用户表';

DROP TABLE IF EXISTS `sys_user_ex`;
CREATE TABLE `sys_user_ex` (
  `id` bigint NOT NULL,
  `手机号` blob,
  `是否有资源包` varchar(1) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `sys_version`;
CREATE TABLE `sys_version` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键自增',
  `version` varchar(16) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL COMMENT '版本说明',
  `app_url` varchar(500) DEFAULT NULL COMMENT 'app链接',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DROP TABLE IF EXISTS `sys_week_count`;
CREATE TABLE `sys_week_count` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `statistical_date` datetime DEFAULT NULL COMMENT '统计时间',
  `user_count` int DEFAULT NULL COMMENT '用户量',
  `resource_count` int DEFAULT NULL COMMENT '资源量',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `sys_week_count_start_date_IDX` (`statistical_date`,`user_count`,`resource_count`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COMMENT='每周用户资源量统计';

DROP TABLE IF EXISTS `traffic_device_hourly`;
CREATE TABLE `traffic_device_hourly` (
  `device_id` varchar(32) NOT NULL COMMENT '设备ID',
  `start_time` datetime NOT NULL COMMENT '开始时间（小时）',
  `end_time` datetime NOT NULL COMMENT '结束时间（小时）',
  `inflow` int NOT NULL DEFAULT '0' COMMENT '流入人数',
  `outflow` int NOT NULL DEFAULT '0' COMMENT '流出人数',
  `store_id` bigint DEFAULT NULL COMMENT '该业务日所属门店，按冻结归属写入，未知历史NULL',
  PRIMARY KEY (`device_id`,`start_time`),
  KEY `idx_start_time` (`start_time`),
  KEY `idx_device_time` (`device_id`,`start_time`),
  KEY `idx_store_start_time` (`store_id`,`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='设备每小时人流量记录表';

DROP TABLE IF EXISTS `user_camera_polling`;
CREATE TABLE `user_camera_polling` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '绑定ID',
  `user_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户ID',
  `camera_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '设备ID',
  `bind_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否有效  0有效  1无效',
  `polling` tinyint DEFAULT '1' COMMENT '是否有效  0有效  1无效 是否轮询',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户轮询设备关联表';

DROP TABLE IF EXISTS `user_group_relation`;
CREATE TABLE `user_group_relation` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `group_id` int NOT NULL COMMENT '分组ID',
  `permission_level` int NOT NULL COMMENT '权限级别',
  `join_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `delete_status` tinyint DEFAULT '0' COMMENT '是否有效  0有效  1无效',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户分组关联表';

DROP TABLE IF EXISTS `user_inspection_role`;
CREATE TABLE `user_inspection_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID(sys_user.id)',
  `enterprise_id` bigint NOT NULL COMMENT '所属企业ID',
  `inspection_role` varchar(32) NOT NULL COMMENT '角色: admin/inspector/store_manager',
  `store_id` bigint DEFAULT NULL COMMENT '仅store_manager绑定门店ID',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户巡店角色关系';

DROP TABLE IF EXISTS `user_screen_config`;
CREATE TABLE `user_screen_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `video_grid_count` int NOT NULL DEFAULT '4' COMMENT '视频个数: 1/4/9/16',
  `polling_enabled` tinyint NOT NULL DEFAULT '0' COMMENT '是否轮询: 0-否, 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户屏幕布局缓存配置表';

DROP TABLE IF EXISTS `work_order`;
CREATE TABLE `work_order` (
  `id` bigint NOT NULL COMMENT '主键',
  `order_no` varchar(32) NOT NULL COMMENT '工单编号',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `enterprise_id` bigint NOT NULL COMMENT '冗余：企业ID（来自store.enterprise_id），加速数据隔离查询',
  `category` varchar(32) DEFAULT NULL COMMENT '问题分类',
  `severity` varchar(16) DEFAULT NULL COMMENT '严重程度: serious/general/minor',
  `description` varchar(200) DEFAULT NULL COMMENT '问题描述',
  `requirement` varchar(500) DEFAULT NULL COMMENT '整改要求',
  `deadline` datetime DEFAULT NULL COMMENT '整改时限',
  `assignee_id` bigint DEFAULT NULL COMMENT '责任人ID(现场员工)',
  `creator_id` bigint NOT NULL COMMENT '创建人ID',
  `status` varchar(16) DEFAULT 'assigned' COMMENT '状态',
  `inspection_record_id` bigint DEFAULT NULL COMMENT '关联巡店记录ID',
  `inspection_record_item_id` bigint DEFAULT NULL COMMENT '关联点检项结果ID',
  `photo_urls` text COMMENT '照片URL列表(JSON数组)',
  `rectification_photo_urls` text COMMENT '整改照片URL列表(JSON数组)',
  `rectification_remark` varchar(500) DEFAULT NULL COMMENT '整改说明',
  `reject_reason` varchar(200) DEFAULT NULL COMMENT '退回原因',
  `is_overtime` tinyint(1) DEFAULT '0' COMMENT '是否超时',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工单';

DROP TABLE IF EXISTS `work_order_operation_log`;
CREATE TABLE `work_order_operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `work_order_id` bigint NOT NULL COMMENT '工单ID',
  `action` varchar(32) NOT NULL COMMENT '操作: create/start/submit/approve/reject',
  `operator_id` bigint NOT NULL COMMENT '操作人ID',
  `old_assignee_id` bigint DEFAULT NULL COMMENT '改派前责任人ID',
  `new_assignee_id` bigint DEFAULT NULL COMMENT '改派后责任人ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '操作备注',
  `delete_status` tinyint(1) DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工单操作日志';

SET FOREIGN_KEY_CHECKS = 1;
