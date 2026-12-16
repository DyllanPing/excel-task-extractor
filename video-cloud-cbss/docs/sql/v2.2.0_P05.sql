-- 先于 P05 应用部署执行；需由用户审查并安排迁移，禁止重复执行。
ALTER TABLE work_order_operation_log
    ADD COLUMN old_assignee_id BIGINT NULL COMMENT '改派前责任人ID' AFTER operator_id,
    ADD COLUMN new_assignee_id BIGINT NULL COMMENT '改派后责任人ID' AFTER old_assignee_id;
