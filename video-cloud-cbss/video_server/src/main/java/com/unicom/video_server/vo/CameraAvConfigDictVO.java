package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 摄像头音视频配置字典 VO
 * <p>
 * 供前端渲染配置表单：下拉选项（value 为落库值，label 为展示名）与数值字段范围。
 * 取值来源见 {@code CameraAvConfigDictEnum}。
 * </p>
 */
@Getter
@Setter
public class CameraAvConfigDictVO {

    @Schema(description = "夜间模式选项")
    private List<Option> darkMode;

    @Schema(description = "补光灯模式选项")
    private List<Option> lightMode;

    @Schema(description = "视频编码格式选项")
    private List<Option> videoFormat;

    @Schema(description = "码流控制选项")
    private List<Option> videoControl;

    @Schema(description = "视频分辨率选项（value 为落库值，label 为显示名）")
    private List<Option> videoResolution;

    @Schema(description = "音频编码格式选项")
    private List<Option> audioFormat;

    @Schema(description = "音频采样率选项")
    private List<Option> audioSamplingRat;

    @Schema(description = "图像上下翻转选项")
    private List<Option> videoAngle;

    @Schema(description = "视频码率(Kbps)范围")
    private NumberRange videoBitRate;

    @Schema(description = "视频帧率范围")
    private NumberRange videoFPS;

    @Schema(description = "I帧间隔范围")
    private NumberRange videoIFG;

    /**
     * 字典选项：value 为落库/下发值，label 为展示名
     */
    @Getter
    @Setter
    @AllArgsConstructor
    public static class Option {

        @Schema(description = "取值")
        private String value;

        @Schema(description = "展示名")
        private String label;
    }

    /**
     * 数值字段范围：min/max 为校验边界（含），default 为无配置记录时的建议值
     */
    @Getter
    @Setter
    @AllArgsConstructor
    public static class NumberRange {

        @Schema(description = "最小值")
        private Integer min;

        @Schema(description = "最大值")
        private Integer max;

        @Schema(description = "默认值")
        private String defaultValue;
    }
}
