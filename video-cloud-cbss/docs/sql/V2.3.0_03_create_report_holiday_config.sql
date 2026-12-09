-- V2.3.0 P3：年度节假日配置表（经营报表节假日口径）
-- 仅提交评审，不自动执行；执行前请用 SHOW TABLES / SHOW INDEX 核查是否已存在。
-- 幂等：CREATE TABLE IF NOT EXISTS + INSERT IGNORE（依赖唯一键 uk_year_name_start）。
-- 数据来源：产品/2.3.0/prototype/js/report-data.js 的 FESTIVALS（2024–2026 法定节假日区间）。
-- 调休：is_adjust_workday=1 表示调休补班日；本期原型未提供调休数据，默认全部为 0，运营可后续维护。
CREATE TABLE IF NOT EXISTS report_holiday_config (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    holiday_year      INT         NOT NULL COMMENT '节假日所属年份',
    name              VARCHAR(32) NOT NULL COMMENT '节假日名称',
    start_date        DATE        NOT NULL COMMENT '开始日期（含）',
    end_date          DATE        NOT NULL COMMENT '结束日期（含）',
    is_adjust_workday TINYINT     NOT NULL DEFAULT 0 COMMENT '是否调休补班日：1 是，0 否',
    create_time       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_year_name_start (holiday_year, name, start_date),
    KEY idx_holiday_year (holiday_year)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='年度节假日配置表';

INSERT IGNORE INTO report_holiday_config
    (holiday_year, name, start_date, end_date, is_adjust_workday)
VALUES
    (2024, '元旦', '2024-01-01', '2024-01-01', 0),
    (2024, '春节', '2024-02-10', '2024-02-17', 0),
    (2024, '清明', '2024-04-04', '2024-04-06', 0),
    (2024, '五一', '2024-05-01', '2024-05-05', 0),
    (2024, '端午', '2024-06-08', '2024-06-10', 0),
    (2024, '中秋', '2024-09-15', '2024-09-17', 0),
    (2024, '国庆', '2024-10-01', '2024-10-07', 0),
    (2025, '元旦', '2025-01-01', '2025-01-01', 0),
    (2025, '春节', '2025-01-28', '2025-02-04', 0),
    (2025, '清明', '2025-04-04', '2025-04-06', 0),
    (2025, '五一', '2025-05-01', '2025-05-05', 0),
    (2025, '端午', '2025-05-31', '2025-06-02', 0),
    (2025, '国庆中秋', '2025-10-01', '2025-10-08', 0),
    (2026, '元旦', '2026-01-01', '2026-01-03', 0),
    (2026, '春节', '2026-02-17', '2026-02-23', 0),
    (2026, '清明', '2026-04-04', '2026-04-06', 0),
    (2026, '五一', '2026-05-01', '2026-05-05', 0),
    (2026, '端午', '2026-06-19', '2026-06-21', 0),
    (2026, '中秋', '2026-09-25', '2026-09-27', 0),
    (2026, '国庆', '2026-10-01', '2026-10-08', 0);
