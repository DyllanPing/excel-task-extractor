-- V2.3.0 P1：门店客流日汇总表（T+1 聚合，来源 traffic_device_hourly）
-- 仅提交评审，不自动执行；执行前请用 SHOW TABLES / SHOW INDEX 核查是否已存在。
-- 幂等：CREATE TABLE IF NOT EXISTS；数据写入使用 INSERT ... ON DUPLICATE KEY UPDATE。
CREATE TABLE IF NOT EXISTS report_store_traffic_daily (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_id       BIGINT       NOT NULL COMMENT '门店ID（汇总时快照）',
    stat_date      DATE         NOT NULL COMMENT '统计日期',
    inflow_total   INT          NULL COMMENT '当日进入人次合计',
    outflow_total  INT          NULL COMMENT '当日离开人次合计',
    net_flow       INT          NULL COMMENT '净客流=进入-离开，可为负',
    peak_val       INT          NULL COMMENT '单小时进入最大值',
    peak_hour      VARCHAR(5)   NULL COMMENT '峰值小时起点，格式 HH:00',
    hourly_inflow  VARCHAR(512) NULL COMMENT '逐小时进入分布 JSON 数组，无数据位为 null',
    hourly_outflow VARCHAR(512) NULL COMMENT '逐小时离开分布 JSON 数组，无数据位为 null',
    has_data       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否有数据：1 有，0 无',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_stat_date (store_id, stat_date),
    KEY idx_stat_date (stat_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='门店客流日汇总表';
