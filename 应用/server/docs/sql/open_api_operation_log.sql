-- 开放API操作日志表（国标、激活密码等高频接口独立存储）
CREATE TABLE IF NOT EXISTS `open_api_operation_log` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放API操作日志表';