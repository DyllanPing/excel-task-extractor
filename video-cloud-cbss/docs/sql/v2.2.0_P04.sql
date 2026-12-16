-- 先在目标库核对同等索引是否已存在，已有则跳过；由用户安排执行。
-- 月份查询不对create_time使用函数；记录按企业/月范围聚合。
ALTER TABLE inspection_record
    ADD INDEX idx_enterprise_month (enterprise_id, delete_status, status, create_time, store_id);
ALTER TABLE work_order
    ADD INDEX idx_assignee_record (assignee_id, inspection_record_id, delete_status);
