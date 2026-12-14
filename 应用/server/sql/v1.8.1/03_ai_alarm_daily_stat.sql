-- AI报警日统计表
-- 按 stat_date + region_id + equipment_id + algorithm_id 四维度聚合
-- 仅存储有告警的记录，无告警设备不写入，避免表膨胀
-- 查询时统计表无数据默认返回 0

CREATE TABLE `ai_alarm_daily_stat` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `region_id` varchar(20) NOT NULL COMMENT '区域ID（用户所属区域）',
  `equipment_id` bigint NOT NULL COMMENT '设备ID',
  `equipment_name` varchar(100) DEFAULT NULL COMMENT '设备名称（冗余，避免设备排行JOIN）',
  `algorithm_id` int NOT NULL COMMENT '算法ID',
  `algorithm_name` varchar(100) DEFAULT NULL COMMENT '算法名称（冗余）',
  `alarm_count` int NOT NULL DEFAULT 0 COMMENT '报警数量',
  `misreport_count` int NOT NULL DEFAULT 0 COMMENT '误报数量',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_date_region_equip_algo` (`stat_date`, `region_id`, `equipment_id`, `algorithm_id`),
  KEY `idx_stat_date` (`stat_date`),
  KEY `idx_region_id` (`region_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI报警日统计表';

-- 回滚
-- DROP TABLE IF EXISTS `ai_alarm_daily_stat`;
