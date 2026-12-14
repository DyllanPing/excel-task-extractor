-- 仅由用户执行；本次只增加巡店分组字段，不创建会话表。
ALTER TABLE inspection_record
    ADD COLUMN session_id BIGINT NULL COMMENT '一次巡店分组ID，同次远程多摄像头共用' AFTER id,
    ADD INDEX idx_inspection_record_session (enterprise_id, session_id, equipment_id);
-- 现场新记录 equipment_id/equipment_name 为 NULL，无需改动原有可空字段。
