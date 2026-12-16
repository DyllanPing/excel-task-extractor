-- 替换集合采用物理删除；唯一约束不受逻辑删除占位影响。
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
-- 执行前检查已有索引，已有同等索引时省略相应 ADD INDEX。
ALTER TABLE store_device_relation ADD INDEX idx_store_equipment (store_id, equipment_id),
    ADD INDEX idx_equipment_store (equipment_id, store_id);
ALTER TABLE inspection_template ADD INDEX idx_enterprise_current (enterprise_id, is_current);
ALTER TABLE inspection_category ADD INDEX idx_template_sort (template_id, sort_order, id);
ALTER TABLE inspection_item ADD INDEX idx_category_sort (category_id, sort_order, id);
