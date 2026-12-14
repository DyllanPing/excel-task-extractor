package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Deprecated
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AlarmDetailVO {

    @Schema(description = "告警ID")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @Schema(description = "设备名称")
    private String deviceName;

    @Schema(description = "设备编号（channelId）")
    private String deviceId;

    @Schema(description = "算法名称")
    private String algorithmName;

    @Schema(description = "告警时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime alarmTime;

    @Schema(description = "告警图片URL")
    private String imageUrl;

    @Schema(description = "处理状态: 0-未处理, 1-已处理, 2-误报")
    private Integer status;
}
