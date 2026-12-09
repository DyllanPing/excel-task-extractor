package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 设备国标GB28181音视频配置
 *
 * @author yangmao
 * @date 2024/8/28
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "equipment_camera_av_config")
public class EquipmentCameraAvConfigEntity {

    @TableId(type = IdType.INPUT)
    @Schema(description = "设备主键ID，关联equipment_camera.id")
    private Long equipmentId;

    @Schema(description = "夜间模式(0:自动转换,1:彩色模式,2:黑白模式,3:定时转换)")
    private String darkMode;

    @Schema(description = "补光灯模式(0:关闭,1:开启,2:自动)")
    private String lightMode;

    @Schema(description = "码流控制(0:固定码流,1:可变码流)")
    private String videoControl;

    @Schema(description = "视频码率(Kbps)")
    private String videoBitRateOpt;

    @Schema(description = "视频分辨率(WxH)")
    private String videoResolution;

    @TableField("video_fps")
    @Schema(description = "视频帧率")
    private String videoFPS;

    @TableField("video_ifg")
    @Schema(description = "I帧间隔")
    private String videoIFG;

    @Schema(description = "音频编码格式(1:G.711,2:AAC,3:G.723.1,4:G.729,5:G.722.1)")
    private String audioFormat;

    @Schema(description = "音频采样率(1:8kHz,2:14kHz,3:16kHz,4:32kHz)")
    private String audioSamplingRat;
}