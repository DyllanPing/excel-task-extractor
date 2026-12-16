-- P05 正式增量；仅交付，不自动执行。MySQL；先核对 SHOW CREATE TABLE device_resource。
-- 执行前确认同名字段不存在，备份并经正常迁移审批；不要直接重跑本 ALTER。
-- NULL 保留历史已删除关系的原行为，避免把它们全量当作新外部补偿任务。
ALTER TABLE device_resource
    ADD COLUMN expire_sync_status TINYINT NULL COMMENT 'NULL未回收,0待处理,1完成,2失败',
    ADD COLUMN expire_retry_count INT NOT NULL DEFAULT 0 COMMENT '到期外部同步失败次数',
    ADD COLUMN expire_next_retry_time DATETIME NULL COMMENT '上海时区，下次重试时间',
    ADD COLUMN expire_last_error VARCHAR(255) NULL COMMENT '到期同步脱敏错误摘要';

-- 候选索引（先检查同前缀索引和EXPLAIN，再决定是否执行，不默认重复建索引）：
-- CREATE INDEX idx_rp_expiry ON resource_package(resource_type, delete_status, end_date, id);
-- CREATE INDEX idx_dr_expiry_retry ON device_resource(delete_method, expire_sync_status, expire_next_retry_time, id);
-- GET_LOCK / RELEASE_LOCK 必须连接同一 MySQL 主实例；用专用测试连接核验行为和连接池容量。
-- 部署顺序：审查并执行DDL → 部署本包；只回退代码时保留新增列，补偿未清空前不得删列。
