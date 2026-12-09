CREATE TABLE IF NOT EXISTS `login_audit_log` (
    `id` bigint NOT NULL COMMENT '主键',
    `user_id` bigint NOT NULL COMMENT '已认证用户ID',
    `event_type` varchar(16) NOT NULL COMMENT 'login/logout',
    `client_type` varchar(32) NOT NULL DEFAULT 'unknown' COMMENT '客户端标签',
    `ip` varchar(64) NOT NULL DEFAULT 'unknown' COMMENT '连接地址',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '事件时间',
    PRIMARY KEY (`id`),
    KEY `idx_login_audit_user_time` (`user_id`, `create_time`),
    KEY `idx_login_audit_event_time` (`event_type`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成功登录主动登出审计';
