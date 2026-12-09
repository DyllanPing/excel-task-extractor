-- 设备音频开关状态
ALTER TABLE ai_video.equipment_camera
    ADD COLUMN audio_enabled TINYINT(1) NOT NULL DEFAULT 0
        COMMENT '音频是否开启（0关闭，1开启）';
