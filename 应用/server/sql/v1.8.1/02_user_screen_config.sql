-- ================================================
-- 迭代版本：v1.8.1
-- 关联任务：T-26
-- 说明：新增 user_screen_config 表（用户屏幕布局缓存配置）
-- ================================================

CREATE TABLE IF NOT EXISTS `user_screen_config` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT   COMMENT '主键',
  `user_id`           BIGINT       NOT NULL                  COMMENT '用户ID',
  `video_grid_count`  INT          NOT NULL DEFAULT 4        COMMENT '视频个数: 1/4/9/16',
  `polling_enabled`   TINYINT      NOT NULL DEFAULT 0        COMMENT '是否轮询: 0-否, 1-是',
  `create_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户屏幕布局缓存配置表';

-- 回滚脚本：
-- DROP TABLE IF EXISTS `user_screen_config`;
