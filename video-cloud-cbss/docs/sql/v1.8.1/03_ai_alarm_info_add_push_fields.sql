-- ai_alarm_info 表新增推送相关字段
ALTER TABLE `ai_alarm_info`
  ADD COLUMN `push_status` tinyint NOT NULL DEFAULT 0 COMMENT '推送状态: 0-待推送, 1-推送中, 2-推送成功, 3-推送失败' AFTER `bucket_name`,
  ADD COLUMN `sync_status` tinyint NOT NULL DEFAULT 0 COMMENT '市监局同步状态: 0-未同步, 1-已同步' AFTER `push_status`,
  ADD COLUMN `push_method` tinyint NOT NULL DEFAULT 0 COMMENT '推送方式: 0-未配置, 1-立刻推送, 2-人工多选' AFTER `sync_status`,
  ADD COLUMN `delete_sync_status` tinyint NOT NULL DEFAULT 0 COMMENT '删除同步状态: 0-待同步, 1-同步中, 2-同步成功, 3-同步失败' AFTER `push_method`,
  ADD COLUMN `alarm_content` varchar(500) DEFAULT NULL COMMENT '告警内容描述' AFTER `delete_sync_status`;

CREATE INDEX `idx_push_status` ON `ai_alarm_info` (`push_status`);
CREATE INDEX `idx_area_code` ON `equipment_camera` (`area_code`);
