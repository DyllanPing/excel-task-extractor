package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 摄像头音视频配置回显 VO
 * <p>
 * 字段与下发报文 {@code GB28181VO.AVConfig} 对齐，另含设备表维护的
 * {@code videoFormat}（视频编码格式）与 {@code videoAngle}（图像上下翻转）。
 * 全部为字符串类型，与落库/下发值一致。
 * </p>
 */
@Getter
@Setter
public class CameraAvConfigVO {

    @Schema(description = "视频编码格式", allowableValues = {"1:H.264", "2:H.265"})
    private String videoFormat;

    @Schema(description = "夜间模式", allowableValues = {"0:自动转换", "1:彩色模式", "2:黑白模式", "3:定时转换"})
    private String darkMode;

    @Schema(description = "补光灯模式", allowableValues = {"0:关闭", "1:开启", "2:自动"})
    private String lightMode;

    @Schema(description = "码流控制", allowableValues = {"0:固定码流", "1:可变码流"})
    private String videoControl;

    @Schema(description = "视频码率(Kbps)，范围0-8192")
    private String videoBitRateOpt;

    @Schema(description = "视频分辨率（落库为 x 分隔，如 2560x1440）")
    private String videoResolution;

    @Schema(description = "视频帧率，范围1-25")
    private String videoFPS;

    @Schema(description = "I帧间隔，范围1-500")
    private String videoIFG;

    @Schema(description = "音频编码格式", allowableValues = {"1:G.711", "2:AAC", "3:G.723.1", "4:G.729", "5:G.722.1"})
    private String audioFormat;

    @Schema(description = "音频采样率", allowableValues = {"1:8kHz", "2:14kHz", "3:16kHz", "4:32kHz"})
    private String audioSamplingRat;

    @Schema(description = "图像上下翻转", allowableValues = {"0:关闭", "1:开启"})
    private String videoAngle;
}
