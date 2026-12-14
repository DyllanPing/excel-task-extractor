package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;


@Data
public class AiPlanDTO {

    @Schema(description = "设备id")
    private Long deviceId;

    @Schema(description = "算法id")
    private Integer algorithmId;

    @Schema(description = "定时任务表达式")
    private String cron;

    @Schema(description = "星期几")
    private Integer weekDay;


}
