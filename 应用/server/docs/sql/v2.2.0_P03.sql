-- 保留历史 NULL 来源，不推测回填摄像头。
ALTER TABLE inspection_record
    ADD COLUMN equipment_id BIGINT NULL COMMENT '巡店摄像头ID快照',
    ADD COLUMN equipment_name VARCHAR(50) NULL COMMENT '巡店摄像头名称快照',
    ADD INDEX idx_store_camera_time (store_id, equipment_id, create_time);
ALTER TABLE inspection_photo
    ADD COLUMN equipment_id BIGINT NULL COMMENT '关联记录摄像头ID快照',
    ADD COLUMN equipment_name VARCHAR(50) NULL COMMENT '关联记录摄像头名称快照';
-- 基线DDL未包含已有实体中的 deducted_count，实施前检查真实库：
-- 若已有该列则跳过以下语句。
ALTER TABLE inspection_record ADD COLUMN deducted_count INT NOT NULL DEFAULT 0;
