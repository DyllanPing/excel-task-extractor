-- 优化 /openApi/getGB28181 高频设备查询
-- equipment_camera.mac_address 缺少索引时，WHERE mac_address = ? AND delete_status = 0 会全表扫描。
--
-- 执行前请先确认索引是否已存在：
--   SHOW INDEX FROM equipment_camera;
-- 若已存在以 mac_address 开头的索引，则无需重复执行本脚本。

ALTER TABLE equipment_camera
    ADD INDEX idx_mac_address_delete_status (mac_address, delete_status);
