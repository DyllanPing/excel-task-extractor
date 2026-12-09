-- ================================================
-- 迭代版本：v1.8.1
-- 关联任务：T-03, T-25
-- 说明：sys_user 表新增 real_name 和 max_group_member 字段
-- ================================================

-- F-04: 新增 real_name 字段（真实姓名）
ALTER TABLE `sys_user`
  ADD COLUMN `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名' AFTER `username`;

-- F-05: 新增 max_group_member 字段（设备分享组成员数量上限）
ALTER TABLE `sys_user`
  ADD COLUMN `max_group_member` int NOT NULL DEFAULT 6 COMMENT '设备分享组成员数量上限' AFTER `polling_time`;

-- 回滚脚本：
-- ALTER TABLE `sys_user` DROP COLUMN `real_name`;
-- ALTER TABLE `sys_user` DROP COLUMN `max_group_member`;
