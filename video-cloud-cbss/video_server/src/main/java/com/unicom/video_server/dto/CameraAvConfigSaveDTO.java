package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 摄像头音视频配置保存 DTO
 * <p>
 * 设备定位参数三选一（优先级：id → deviceId+channelId → macAddress，与翻转接口一致）；
 * 可编辑字段采用全量保存，留空（null 或空串）表示保持原值。
 * 合法性校验由 Service 层完成，非法值抛出业务异常。
 * </p>
 */
@Getter
@Setter
public class CameraAvConfigSaveDTO {

    // ---------- 设备定位参数（三选一） ----------

    @Schema(description = "摄像头主键ID（优先使用，走权限校验）")
    private Long id;

    @Schema(description = "设备国标编号（与 channelId 配合定位）")
    private String deviceId;

    @Schema(description = "通道编号（与 deviceId 配合定位）")
    private String channelId;

    @Schema(description = "设备MAC地址（兜底定位）")
    private String macAddress;

    // ---------- 可编辑字段（留空=保持原值） ----------

    @Schema(description = "夜间模式", allowableValues = {"0:自动转换", "1:彩色模式", "2:黑白模式", "3:定时转换"})
    private String darkMode;

    @Schema(description = "补光灯模式", allowableValues = {"0:关闭", "1:开启", "2:自动"})
    private String lightMode;

    @Schema(description = "视频编码格式", allowableValues = {"1:H.264", "2:H.265"})
    private String videoFormat;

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

    @Schema(description = "图像上下翻转（保存在设备表，与翻转接口同一字段）", allowableValues = {"0:关闭", "1:开启"})
    private String videoAngle;
}
