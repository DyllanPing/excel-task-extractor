-- CBSS服务信息表添加type字段
ALTER TABLE cbss_service_info 
ADD COLUMN type VARCHAR(20) DEFAULT 'bundle' COMMENT '服务类型：cloud-云存包，algorithm-算法包，cascade-推送包，bundle-套包';

-- 创建CBSS服务资源包映射关系表
CREATE TABLE cbss_service_resource_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增',
    user_id_cbss VARCHAR(50) COMMENT 'CBSS用户ID',
    service_id VARCHAR(50) COMMENT '服务ID',
    resource_id BIGINT COMMENT '资源包ID',
    resource_type VARCHAR(20) COMMENT '资源包类型：cloud-云存包，algorithm-算法包，cascade-推送包',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id_cbss (user_id_cbss),
    INDEX idx_service_id (service_id),
    INDEX idx_resource_id (resource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CBSS服务资源包映射关系表';
