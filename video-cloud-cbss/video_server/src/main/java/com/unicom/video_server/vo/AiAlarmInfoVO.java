package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiAlarmInfoVO {
    /**
     * 主键，自增
     */
    @Schema(description = "ai告警信息主键")
    private Long id;

    /**
     * 设备名称
     */
    @Schema(description = "设备名称")
    private String equipmentName;

    /**
     * 算法名称
     */
    @Schema(description = "算法名称")
    private String algorithmName;

    /**
     * 资源包名称
     */
    @Schema(description = "资源包名称")
    private String resourcesName;

    /**
     * 图片链接
     */
    @Schema(description = "图片链接")
    private String imageUrl;

    /**
     * 告警时间
     */
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "告警时间")
    private LocalDateTime alarmTime;

    @Schema(description = "桶名")
    private String bucketName;

    @Schema(description = "设备ID")
    private String deviceId;

    @Schema(description = "通道ID")
    private String channelId;
}
