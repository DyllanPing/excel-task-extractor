-- V2.3.0 P4：门店评分日快照（T+1 计算，来源 report_store_traffic_daily + report_store_alarm_daily）
-- 仅提交评审，不自动执行；执行前请用 SHOW TABLES / SHOW INDEX 核查是否已存在。
-- 幂等：CREATE TABLE IF NOT EXISTS；数据写入使用 INSERT ... ON DUPLICATE KEY UPDATE。
-- 口径：参考值与评分规则统一由 ReportScoreCalculator 计算；无数据为 NULL，不写 0；
--       不做历史回补，仅从 report.data.start-date（上线日）开始生成。
CREATE TABLE IF NOT EXISTS report_store_score_daily (
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    store_id           BIGINT        NOT NULL COMMENT '门店ID（计算时快照）',
    stat_date          DATE          NOT NULL COMMENT '统计日期',
    ref30              INT           NULL COMMENT '近30天日均进入，窗口[stat_date-30, stat_date-1]',
    sample_days30      INT           NOT NULL DEFAULT 0 COMMENT 'ref30 实际样本天数',
    hist_peak          INT           NULL COMMENT '近90天单小时进入最大值，窗口[stat_date-90, stat_date-1]',
    sample_days90      INT           NOT NULL DEFAULT 0 COMMENT 'histPeak 实际样本天数',
    flow_score         INT           NULL COMMENT '客流规模分 50-100，ref30 为空时为 NULL',
    alarm_health_score INT           NULL COMMENT '告警健康分 40-100，告警为空时为 NULL',
    total_score        INT           NULL COMMENT '综合评分=flow_score*60%+alarm_health_score*40%，任一为空时为 NULL',
    score_grade        VARCHAR(16)   NULL COMMENT '评分等级编码 good/ok/warn/bad',
    score_grade_name   VARCHAR(16)   NULL COMMENT '评分等级文案：良好/达标/偏低/偏弱',
    alarm_grade        VARCHAR(16)   NULL COMMENT '告警等级编码 good/ok/warn/bad',
    alarm_grade_name   VARCHAR(16)   NULL COMMENT '告警等级文案：良好/达标/偏多/偏多需关注',
    month_target       INT           NULL COMMENT '月度目标=当月1日ref30*当月天数，ref30为空时为 NULL',
    month_achieve_rate DECIMAL(10,1) NULL COMMENT '月度达成率(%)，保留1位小数；目标为空时为 NULL',
    formula_version    VARCHAR(16)   NOT NULL DEFAULT 'V1' COMMENT '公式版本',
    has_data           TINYINT       NOT NULL DEFAULT 0 COMMENT '是否有数据：1 有，0 无',
    create_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_stat_date (store_id, stat_date),
    KEY idx_stat_date (stat_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='门店评分日快照';
