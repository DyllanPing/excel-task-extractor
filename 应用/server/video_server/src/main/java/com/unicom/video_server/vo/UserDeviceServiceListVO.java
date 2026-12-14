package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserDeviceServiceListVO {
    @Schema(description = "设备id")
    private String equipmentId;

    @Schema(description = "设备名称")
    private String equipmentName;

    @Schema(description = "资源包id")
    private String resourceId;

    @JsonFormat(timezone = "GMT+8",pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "资源包开始日期")
    private LocalDateTime startDate;

    @JsonFormat(timezone = "GMT+8",pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "资源包结束日期")
    private LocalDateTime endDate;

    @Schema(description = "云存天数")
    private Integer cloudRecordDays;

    @Schema(description = "算法场景名称")
    private String algorithmSceneName;

    @Schema(description = "资源包状态")
    private String usingStatus;

    @Schema(description = "资源包类型：1-云存储，2-AI算法，3-平台推送")
    private Integer resourceType;
}
