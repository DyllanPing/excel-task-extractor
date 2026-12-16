-- 2026-10-12: missing DDL verified against the configured MySQL 8.4.8 test schema.
-- Execute once in ai_video. Do not rerun after success or a partial execution.
-- inspection_record.deducted_count already exists and is intentionally omitted.
-- No historical template conversion or record/photo backfill is performed.
USE ai_video;

-- P01
ALTER TABLE inspection_template
    ADD COLUMN is_default TINYINT NOT NULL DEFAULT 0 COMMENT '独立默认标识',
    ADD COLUMN score_version TINYINT NOT NULL DEFAULT 0 COMMENT '0旧规则，1自动分值';
ALTER TABLE inspection_category
    ADD COLUMN total_score INT NULL COMMENT '自动分配的分类总分';
ALTER TABLE user_inspection_role
    ADD INDEX idx_user_enterprise_role (user_id, enterprise_id, inspection_role);

-- P02
CREATE TABLE inspection_camera_item_relation (
    id BIGINT NOT NULL PRIMARY KEY,
    enterprise_id BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    creator_id BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_camera_item (enterprise_id, equipment_id, item_id),
    KEY idx_equipment (equipment_id),
    KEY idx_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='摄像头共享点检项关联';
ALTER TABLE store_device_relation
    ADD INDEX idx_store_equipment (store_id, equipment_id),
    ADD INDEX idx_equipment_store (equipment_id, store_id);
ALTER TABLE inspection_template
    ADD INDEX idx_enterprise_current (enterprise_id, is_current);
ALTER TABLE inspection_category
    ADD INDEX idx_template_sort (template_id, sort_order, id);
ALTER TABLE inspection_item
    ADD INDEX idx_category_sort (category_id, sort_order, id);

-- P03
ALTER TABLE inspection_record
    ADD COLUMN equipment_id BIGINT NULL COMMENT '巡店摄像头ID快照',
    ADD COLUMN equipment_name VARCHAR(50) NULL COMMENT '巡店摄像头名称快照',
    ADD INDEX idx_store_camera_time (store_id, equipment_id, create_time);
ALTER TABLE inspection_photo
    ADD COLUMN equipment_id BIGINT NULL COMMENT '关联记录摄像头ID快照',
    ADD COLUMN equipment_name VARCHAR(50) NULL COMMENT '关联记录摄像头名称快照';
