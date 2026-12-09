-- P6 双端展示联调测试数据（测试库 ai_video）
-- 时间窗口：2026-01-01 ~ 2026-12-01（基准日 2026-12-01）
-- 范围：企业 2114629873771958274 的门店01/02/03 + 跨企业越权门店 爱好水果多多
-- 说明：仅构造报表日汇总表，P3 实时计算；不构造 P4 评分快照。
-- 可重复执行：先按门店+区间清理，再插入。

-- ===== 0. 清理 =====
DELETE FROM report_store_traffic_daily
WHERE store_id IN (2114637567346036737, 2114637623386132481, 2114637678008553474, 2084897730093604866)
  AND stat_date BETWEEN '2026-01-01' AND '2026-12-01';
DELETE FROM report_store_alarm_daily
WHERE store_id IN (2114637567346036737, 2114637623386132481, 2114637678008553474, 2084897730093604866)
  AND stat_date BETWEEN '2026-01-01' AND '2026-12-01';

-- ===== 1. 生成 2026-01-01 ~ 2026-12-01 日期序列 =====
DROP TEMPORARY TABLE IF EXISTS tmp_dates_2026;
CREATE TEMPORARY TABLE tmp_dates_2026 (d DATE NOT NULL PRIMARY KEY);
INSERT INTO tmp_dates_2026 (d)
SELECT DATE_ADD('2026-01-01', INTERVAL n DAY)
FROM (
    SELECT a.i + b.i * 10 + c.i * 100 AS n
    FROM (SELECT 0 i UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) a
    CROSS JOIN (SELECT 0 i UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) b
    CROSS JOIN (SELECT 0 i UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) c
) nums
WHERE n <= 334;

-- ===== 2. 门店01：全年完整数据（工作日 100/90，周末 140/130，净客流 +10）=====
INSERT INTO report_store_traffic_daily
    (store_id, stat_date, inflow_total, outflow_total, net_flow, peak_val, peak_hour,
     hourly_inflow, hourly_outflow, has_data)
SELECT 2114637567346036737, d,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 140 ELSE 100 END,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 130 ELSE 90 END,
       10,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 24 ELSE 17 END,
       '11:00',
       CASE WHEN DAYOFWEEK(d) IN (1, 7)
            THEN '[0,0,0,0,0,0,0,7,11,14,17,24,17,14,11,8,7,5,3,1,1,0,0,0]'
            ELSE '[0,0,0,0,0,0,0,5,8,10,12,17,12,10,8,6,5,4,2,1,0,0,0,0]' END,
       CASE WHEN DAYOFWEEK(d) IN (1, 7)
            THEN '[0,0,0,0,0,0,0,6,10,13,16,23,16,13,10,8,6,4,3,1,1,0,0,0]'
            ELSE '[0,0,0,0,0,0,0,4,7,9,11,18,11,9,7,5,4,3,1,1,0,0,0,0]' END,
       1
FROM tmp_dates_2026;

INSERT INTO report_store_alarm_daily
    (store_id, stat_date, queue_alarm_count, area_alarm_count, alarm_total, misreport_count, has_data)
SELECT 2114637567346036737, d, 1, 1, 2, 0, 1
FROM tmp_dates_2026;

-- ===== 3. 门店02：部分日期缺失 + 负净客流 + 告警偏多 =====
-- 可用区间：2026-01-01 ~ 2026-11-10、2026-11-26 ~ 2026-12-01；11-11 ~ 11-25 缺口用于空值
-- 2026-11-30 单独造：进入 98 / 离开 100 => 净客流 -2，告警 12
INSERT INTO report_store_traffic_daily
    (store_id, stat_date, inflow_total, outflow_total, net_flow, peak_val, peak_hour,
     hourly_inflow, hourly_outflow, has_data)
SELECT 2114637623386132481, d,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 140 ELSE 100 END,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 130 ELSE 90 END,
       10,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 24 ELSE 17 END,
       '11:00',
       CASE WHEN DAYOFWEEK(d) IN (1, 7)
            THEN '[0,0,0,0,0,0,0,7,11,14,17,24,17,14,11,8,7,5,3,1,1,0,0,0]'
            ELSE '[0,0,0,0,0,0,0,5,8,10,12,17,12,10,8,6,5,4,2,1,0,0,0,0]' END,
       CASE WHEN DAYOFWEEK(d) IN (1, 7)
            THEN '[0,0,0,0,0,0,0,6,10,13,16,23,16,13,10,8,6,4,3,1,1,0,0,0]'
            ELSE '[0,0,0,0,0,0,0,4,7,9,11,18,11,9,7,5,4,3,1,1,0,0,0,0]' END,
       1
FROM tmp_dates_2026
WHERE (d <= '2026-11-10' OR d >= '2026-11-26')
  AND d <> '2026-11-30';

INSERT INTO report_store_traffic_daily
    (store_id, stat_date, inflow_total, outflow_total, net_flow, peak_val, peak_hour,
     hourly_inflow, hourly_outflow, has_data)
VALUES (2114637623386132481, '2026-11-30', 98, 100, -2, 17, '11:00', NULL, NULL, 1);

INSERT INTO report_store_alarm_daily
    (store_id, stat_date, queue_alarm_count, area_alarm_count, alarm_total, misreport_count, has_data)
SELECT 2114637623386132481, d, 4, 4, 8, 0, 1
FROM tmp_dates_2026
WHERE (d <= '2026-11-10' OR d >= '2026-11-26') AND d <> '2026-11-30';

INSERT INTO report_store_alarm_daily
    (store_id, stat_date, queue_alarm_count, area_alarm_count, alarm_total, misreport_count, has_data)
VALUES (2114637623386132481, '2026-11-30', 6, 6, 12, 0, 1);

-- ===== 4. 门店03：无数据（空态），不插入任何行 =====

-- ===== 5. 越权门店（企业 2052956366737174529）：2026-11-20 ~ 2026-12-01 =====
INSERT INTO report_store_traffic_daily
    (store_id, stat_date, inflow_total, outflow_total, net_flow, peak_val, peak_hour,
     hourly_inflow, hourly_outflow, has_data)
SELECT 2084897730093604866, d,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 140 ELSE 100 END,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 130 ELSE 90 END,
       10,
       CASE WHEN DAYOFWEEK(d) IN (1, 7) THEN 24 ELSE 17 END,
       '11:00',
       CASE WHEN DAYOFWEEK(d) IN (1, 7)
            THEN '[0,0,0,0,0,0,0,7,11,14,17,24,17,14,11,8,7,5,3,1,1,0,0,0]'
            ELSE '[0,0,0,0,0,0,0,5,8,10,12,17,12,10,8,6,5,4,2,1,0,0,0,0]' END,
       CASE WHEN DAYOFWEEK(d) IN (1, 7)
            THEN '[0,0,0,0,0,0,0,6,10,13,16,23,16,13,10,8,6,4,3,1,1,0,0,0]'
            ELSE '[0,0,0,0,0,0,0,4,7,9,11,18,11,9,7,5,4,3,1,1,0,0,0,0]' END,
       1
FROM tmp_dates_2026
WHERE d BETWEEN '2026-11-20' AND '2026-12-01';

INSERT INTO report_store_alarm_daily
    (store_id, stat_date, queue_alarm_count, area_alarm_count, alarm_total, misreport_count, has_data)
SELECT 2084897730093604866, d, 2, 1, 3, 0, 1
FROM tmp_dates_2026
WHERE d BETWEEN '2026-11-20' AND '2026-12-01';

-- ===== 6. 校验 =====
SELECT store_id, COUNT(*) rows_cnt, MIN(stat_date), MAX(stat_date)
FROM report_store_traffic_daily
WHERE store_id IN (2114637567346036737, 2114637623386132481, 2114637678008553474, 2084897730093604866)
GROUP BY store_id;
SELECT store_id, COUNT(*) rows_cnt, SUM(alarm_total) alarm_sum
FROM report_store_alarm_daily
WHERE store_id IN (2114637567346036737, 2114637623386132481, 2114637678008553474, 2084897730093604866)
GROUP BY store_id;
SELECT store_id, stat_date, inflow_total, outflow_total, net_flow
FROM report_store_traffic_daily
WHERE store_id = 2114637623386132481 AND stat_date = '2026-11-30';
