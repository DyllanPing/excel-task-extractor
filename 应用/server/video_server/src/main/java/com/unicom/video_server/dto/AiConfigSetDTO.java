package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @auth yangmao
 * @date 2024/9/2 10:19
 * @description
 */
@Getter
@Setter
public class AiConfigSetDTO {

    @Schema(description = "设备id", required = true)
    private Long equipmentId;

    @Schema(description = "AI资源包ID", required = true)
    private Long resourceId;

    @Schema(description = "算法id", required = true)
    private Integer algorithmId;

    @Schema(description = "cron表达式", required = true)
    private String cron;

    @Schema(description = "区域点位", required = true)
    private String points;

    @Schema(description = "间隔时间")
    private Integer frequency;

    @Schema(description = "生效周期")
    List<AiPlanDTO> aiPlanList;

    @Schema(description = "是否开启算法包，true-开启，false-关闭")
    private Boolean isStarted;
}
