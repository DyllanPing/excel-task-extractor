package com.unicom.video_server.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 摄像头音视频配置字典
 * <p>
 * 承载摄像头相关功能字段的取值映射与数值范围，供配置字典接口与保存校验复用。
 * 取值语义以本枚举为准（v2.1 起夜间模式/补光灯模式按新语义解析，存量默认值不变）。
 * </p>
 * <p>关联表：{@code equipment_camera_av_config}、{@code equipment_camera.video_format}</p>
 */
public final class CameraAvConfigDictEnum {

    private CameraAvConfigDictEnum() {
    }

    /**
     * 字典项通用契约：value 为落库/下发值，label 为展示名
     */
    public interface DictEnum {
        String getValue();

        String getLabel();
    }

    /**
     * 夜间模式：0:自动转换 / 1:彩色模式 / 2:黑白模式 / 3:定时转换
     */
    @Getter
    @AllArgsConstructor
    public enum DarkModeEnum implements DictEnum {
        AUTO("0", "彩色模式"),
        COLOR("1", "黑白模式"),
        BLACK_WHITE("2", "自动转换");

        private final String value;
        private final String label;
    }

    /**
     * 补光灯模式：0:关闭 / 1:开启 / 2:自动
     */
    @Getter
    @AllArgsConstructor
    public enum LightModeEnum implements DictEnum {
        OFF("0", "关闭"),
        ON("1", "开启"),
        AUTO("2", "自动");

        private final String value;
        private final String label;
    }

    /**
     * 视频编码格式：1:H.264 / 2:H.265
     */
    @Getter
    @AllArgsConstructor
    public enum VideoFormatEnum implements DictEnum {
        H264("1", "H.264"),
        H265("2", "H.265");

        private final String value;
        private final String label;
    }

    /**
     * 码流控制：0:固定码流 / 1:可变码流
     */
    @Getter
    @AllArgsConstructor
    public enum VideoControlEnum implements DictEnum {
        FIXED("0", "固定码流"),
        VARIABLE("1", "可变码流");

        private final String value;
        private final String label;
    }

    /**
     * 视频分辨率：落库/下发用 x 分隔，label 供页面展示
     */
    @Getter
    @AllArgsConstructor
    public enum VideoResolutionEnum implements DictEnum {
        P2560x1440("2560x1440", "2560*1440"),
        P1920x1080("1920x1080", "1920*1080"),
        P1280x720("1280x720", "1280*720"),
        P720x576("720x576", "720*576");

        private final String value;
        private final String label;
    }

    /**
     * 音频编码格式：1:G.711 / 2:AAC / 3:G.723.1 / 4:G.729 / 5:G.722.1
     */
    @Getter
    @AllArgsConstructor
    public enum AudioFormatEnum implements DictEnum {
        G711("1", "G.711"),
        AAC("2", "AAC"),
        G723_1("3", "G.723.1"),
        G729("4", "G.729"),
        G722_1("5", "G.722.1");

        private final String value;
        private final String label;
    }

    /**
     * 音频采样率：1:8kHz / 2:14kHz / 3:16kHz / 4:32kHz
     */
    @Getter
    @AllArgsConstructor
    public enum AudioSamplingRatEnum implements DictEnum {
        KHZ_8("1", "8kHz"),
        KHZ_14("2", "14kHz"),
        KHZ_16("3", "16kHz"),
        KHZ_32("4", "32kHz");

        private final String value;
        private final String label;
    }

    /**
     * 图像上下翻转：0:关闭 / 1:开启
     */
    @Getter
    @AllArgsConstructor
    public enum VideoAngleEnum implements DictEnum {
        OFF("0", "关闭"),
        ON("1", "开启");

        private final String value;
        private final String label;
    }

    // ---------- 辅助方法：合法性校验与 value→label ----------

    /**
     * 判断 value 是否为指定枚举字典的合法取值
     */
    public static boolean contains(DictEnum[] values, String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (DictEnum e : values) {
            if (e.getValue().equals(value)) {
                return true;
            }
        }
        return false;
    }

    /**
     * value → label，无匹配返回 null
     */
    public static String labelOf(DictEnum[] values, String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        for (DictEnum e : values) {
            if (e.getValue().equals(value)) {
                return e.getLabel();
            }
        }
        return null;
    }

    // ---------- 数值字段范围与默认值 ----------

    /** 视频码率(Kbps)范围 */
    public static final int BIT_RATE_MIN = 0;
    public static final int BIT_RATE_MAX = 8192;
    public static final String BIT_RATE_DEFAULT = "2048";

    /** 视频帧率范围 */
    public static final int FPS_MIN = 1;
    public static final int FPS_MAX = 25;
    public static final String FPS_DEFAULT = "25";

    /** I帧间隔范围 */
    public static final int IFG_MIN = 1;
    public static final int IFG_MAX = 500;
    public static final String IFG_DEFAULT = "50";

    // ---------- 无配置记录时的兜底默认值（与 DB 列默认值/下发链路现状保持一致，不做变更） ----------

    public static final String DARK_MODE_DEFAULT = "2";
    public static final String LIGHT_MODE_DEFAULT = "2";
    public static final String VIDEO_FORMAT_DEFAULT = "1";
    public static final String VIDEO_CONTROL_DEFAULT = "0";
    public static final String VIDEO_RESOLUTION_DEFAULT = "2560x1440";
    public static final String AUDIO_FORMAT_DEFAULT = "1";
    public static final String AUDIO_SAMPLING_DEFAULT = "1";
    public static final String VIDEO_ANGLE_DEFAULT = "0";
}
