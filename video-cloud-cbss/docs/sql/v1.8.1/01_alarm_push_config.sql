-- 新增 AI 预警推送方式配置表（设备 × 算法维度）
CREATE TABLE `alarm_push_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `equipment_id` bigint NOT NULL COMMENT '设备ID（关联equipment_camera.id）',
  `algorithm_id` int NOT NULL COMMENT '算法ID（关联ai_algorithm.id）',
  `push_method` tinyint NOT NULL DEFAULT 1 COMMENT '推送方式: 1-立刻推送, 2-人工多选',
  `create_user` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_user` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除, 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_equipment_id` (`equipment_id`),
  KEY `idx_algorithm_id` (`algorithm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI预警推送方式配置表（设备×算法维度）';
