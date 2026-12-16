-- V2.3.0 P2：门店告警日汇总表（T+1 聚合自 ai_alarm_info）
-- 仅提交评审，不自动执行；执行前请用 SHOW TABLES / SHOW INDEX 核查是否已存在。
-- 幂等：CREATE TABLE IF NOT EXISTS；数据写入使用 INSERT ... ON DUPLICATE KEY UPDATE。
-- 告警口径：仅统计排队预警(algorithm_id=3)与重点区域防护(algorithm_id=21)；
--           visible = delete_status=0 且 is_misreport=0；misreport_count 仅审计，不进入报表。
CREATE TABLE IF NOT EXISTS report_store_alarm_daily (
    id                BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_id          BIGINT   NOT NULL COMMENT '门店ID（汇总时快照）',
    stat_date         DATE     NOT NULL COMMENT '统计日期',
    queue_alarm_count INT      NULL COMMENT '排队预警可见告警数',
    area_alarm_count  INT      NULL COMMENT '重点区域防护可见告警数',
    alarm_total       INT      NULL COMMENT '可见告警总数=两类合计',
    misreport_count   INT      NULL COMMENT '误报标记数（审计用，不计入可见告警）',
    has_data          TINYINT  NOT NULL DEFAULT 0 COMMENT '是否有数据：1 有，0 无',
    create_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_stat_date (store_id, stat_date),
    KEY idx_stat_date (stat_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='门店告警日汇总表';
