-- 新增 AI 预警推送日志表
CREATE TABLE `alarm_push_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `alarm_id` bigint NOT NULL COMMENT '告警ID',
  `log_type` tinyint NOT NULL DEFAULT 1 COMMENT '日志类型: 1-推送, 2-删除同步',
  `push_status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-待处理, 1-处理中, 2-成功, 3-失败',
  `push_time` datetime DEFAULT NULL COMMENT '处理时间',
  `retry_count` int NOT NULL DEFAULT 0 COMMENT '重试次数',
  `error_message` varchar(500) DEFAULT NULL COMMENT '错误信息',
  `request_body` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '请求体',
  `response_body` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci COMMENT '响应体',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_alarm_id` (`alarm_id`),
  KEY `idx_push_status` (`push_status`),
  KEY `idx_log_type` (`log_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI预警推送日志表';
