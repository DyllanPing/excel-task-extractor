ALTER TABLE ai_video.equipment_camera ADD is_taobao tinyint DEFAULT 0 NOT NULL COMMENT '是否同步淘宝，默认0 未同步';
ALTER TABLE ai_video.mclz_device_push_task_trace ADD monitor_id varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '关键监控环节id';
ALTER TABLE ai_video.mclz_device_push_task_trace ADD monitor_name varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '关键监控环节名称';
ALTER TABLE ai_video.device_resource ADD push_type int DEFAULT 0 NULL COMMENT '推送类型：0为非推送包，1为市监局，2为美团，3为淘宝闪购，4为京东';
