package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * @auth yangmao
 * @date 2024/8/28 14:39
 * @description
 */

@Getter
@Setter
public class GB28181VO {
    private GBConfig gbConfig;

    private AVConfig avConfig;


    @Getter
    @Setter
    public static class GBConfig {
        private String sipId;

        private String sipIp;

        private String sipPort;

        private String sipDomain;

        private String deviceId;

        private String channelId;

        private String accountPwd;

        private String localPort;

        private String registerTime;

        private String keepAliveTime;

        private String keepAliveReply;
    }

    @Getter
    @Setter
    public static class AVConfig {
        @Schema(description = "视频编码格式（十进制字符串标识）", example = "1", defaultValue = "1",
                allowableValues = {"1———H.264", "2———H.265", "3———MPEG-4", "4———SVAC"})
        private String videoFormat;

        @Schema(description = "码流控制", example = "0", defaultValue = "0",
                allowableValues = {"0:固定码流", "1:可变码流"})
        private String videoControl;

        @Schema(description = "视频码率", defaultValue = "1024")
        private String videoBitRateOpt;

        @Schema(description = "分辨率", defaultValue = "1920*1080")
        private String videoResolution;

        @Schema(description = "视频帧率", defaultValue = "25")
        private String videoFPS;

        @Schema(description = "帧间隔", defaultValue = "50")
        private String videoIFG;

        @Schema(description = "音频编码格式", example = "1", defaultValue = "1",
                allowableValues = {"1-G.711", "2-AAC", "3-G.723.1", "4-G.729", "5-G.722.1"})
        private String audioFormat;

        @Schema(description = "音频采样率", example = "1", defaultValue = "1",
                allowableValues = {"1:8kHz", "2:14kHz", "3:16kHz", "4:32kHz"})
        private String audioSamplingRat;

        @Schema(description = "夜间模式", defaultValue = "2",
                allowableValues = {"0:自动转换", "1:彩色模式", "2:黑白模式", "3:定时转换"})
        private String darkMode;

        @Schema(description = "补光灯模式", defaultValue = "2",
                allowableValues = {"0:关闭", "1:开启", "2:自动"})
        private String lightMode;

        @Schema(description = "图像上下翻转", defaultValue = "0",
                allowableValues = {"0:关闭", "1:开启"})
        private String videoAngle;

    }

}
