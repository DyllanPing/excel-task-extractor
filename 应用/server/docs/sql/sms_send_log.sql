-- 上线代码前执行。只记录真实网关调用，不记录限流拦截或告警模拟。
-- 不存验证码、完整手机号、请求报文或网关原始响应；本表不承担自动补发职责。
CREATE TABLE IF NOT EXISTS `sms_send_log` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
    `receiver` varchar(16) NOT NULL COMMENT '脱敏接收号码，如138****0001',
    `template_id` varchar(128) NOT NULL COMMENT '短信模板ID',
    `send_time` datetime NOT NULL COMMENT '调用网关时间',
    `send_status` varchar(16) NOT NULL COMMENT 'ACCEPTED网关受理/FAILED网关拒绝/UNKNOWN结果未知，均非送达回执',
    `result_code` varchar(32) NOT NULL COMMENT 'GATEWAY_ACCEPTED/GATEWAY_REJECTED/EMPTY_RESPONSE/SEND_EXCEPTION',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (`id`),
    KEY `idx_sms_send_time` (`send_time`),
    KEY `idx_sms_template_time` (`template_id`, `send_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短信发送记录';
