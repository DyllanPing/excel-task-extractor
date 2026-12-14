-- 国标GB28181 AV配置表
CREATE TABLE IF NOT EXISTS ai_video.equipment_camera_av_config (
    equipment_id bigint NOT NULL COMMENT '设备主键ID，关联equipment_camera.id',
    dark_mode varchar(10) DEFAULT '2' NOT NULL COMMENT '夜间模式(0:关闭,1:开启,2:自动)',
    light_mode varchar(10) DEFAULT '2' NOT NULL COMMENT '补光灯模式(0:红外模式,1:白光模式,2:智能补光)',
    video_control varchar(10) DEFAULT '0' NOT NULL COMMENT '码流控制(0:固定码流,1:可变码流)',
    video_bit_rate_opt varchar(10) DEFAULT '2048' NOT NULL COMMENT '视频码率(Kbps)',
    video_resolution varchar(20) DEFAULT '2560x1440' NOT NULL COMMENT '视频分辨率(WxH)',
    video_fps varchar(10) DEFAULT '25' NOT NULL COMMENT '视频帧率',
    video_ifg varchar(10) DEFAULT '50' NOT NULL COMMENT 'I帧间隔',
    audio_format varchar(10) DEFAULT '1' NOT NULL COMMENT '音频编码格式(1:G.711,2:AAC,3:G.723.1,4:G.729,5:G.722.1)',
    audio_sampling_rat varchar(10) DEFAULT '1' NOT NULL COMMENT '音频采样率(1:8kHz,2:14kHz,3:16kHz,4:32kHz)',
    PRIMARY KEY (equipment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备国标GB28181音视频配置';
-- 存量设备预插入默认配置
INSERT INTO ai_video.equipment_camera_av_config (equipment_id)
SELECT id FROM ai_video.equipment_camera
WHERE delete_status = 0
ON DUPLICATE KEY UPDATE equipment_id = equipment_id;
