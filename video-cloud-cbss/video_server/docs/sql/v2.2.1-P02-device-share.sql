-- P02；2026-11-16 只读核验的配置库：equipment_camera 无分享字段，enterprise_device_shares 不存在。
-- 仅适用于上述起始结构。执行前备份并重新核验，DDL 自动提交，不在应用启动时自动执行。
-- 如目标库已有分享表或同义字段，停止本脚本，先核对列、唯一索引和累计次数；不得 DROP/清零存量数据。
ALTER TABLE equipment_camera
    ADD COLUMN share_status TINYINT NOT NULL DEFAULT 0 COMMENT '设备分享状态：0关闭1开启',
    ADD COLUMN share_token VARCHAR(43) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '设备分享随机凭证';

CREATE TABLE enterprise_device_shares (
    id BIGINT NOT NULL AUTO_INCREMENT,
    equipment_id BIGINT NOT NULL COMMENT '设备主键',
    creator BIGINT NOT NULL COMMENT '本次开启分享的操作人',
    view_number BIGINT NOT NULL DEFAULT 0 COMMENT '累计成功预览请求次数，撤销重开保留',
    delete_status TINYINT NOT NULL DEFAULT 0 COMMENT '0有效1已撤销',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_share_equipment (equipment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备分享记录，不保存企业ID';
