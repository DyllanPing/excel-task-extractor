-- v2.1.0 云网小微订单增量结构
-- 执行前请由 DBA 确认目标库不存在同名字段、索引和表。

ALTER TABLE `cbss_order_info`
  ADD COLUMN `order_source` varchar(10) DEFAULT '1' COMMENT '订单来源：1普通CBSS，2云网小微';

CREATE INDEX `idx_order_source` ON `cbss_order_info` (`order_source`);

ALTER TABLE `resource_package`
  ADD COLUMN `distribute_type` varchar(128) DEFAULT NULL COMMENT '资源分配类型',
  ADD COLUMN `yun_wang_order_id` varchar(150) DEFAULT NULL COMMENT '云网小微合并订单号';

CREATE INDEX `idx_yun_wang_order_id`
  ON `resource_package` (`yun_wang_order_id`);

CREATE INDEX `idx_yunwang_expire`
  ON `resource_package` (`distribute_type`, `delete_status`, `end_date`);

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云网小微订单受理表';
