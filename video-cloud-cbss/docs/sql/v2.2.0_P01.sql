-- 应用发布前由运维执行；不批量转换旧模板，不修改历史巡店记录。
ALTER TABLE inspection_template
    ADD COLUMN is_default TINYINT NOT NULL DEFAULT 0 COMMENT '独立默认标识',
    ADD COLUMN score_version TINYINT NOT NULL DEFAULT 0 COMMENT '0旧规则，1自动分值';
ALTER TABLE inspection_category
    ADD COLUMN total_score INT NULL COMMENT '自动分配的分类总分';
-- 高频身份校验，执行前检查是否已有同等索引。
ALTER TABLE user_inspection_role ADD INDEX idx_user_enterprise_role (user_id, enterprise_id, inspection_role);
