package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AiDeviceConfigDTO {

    @Schema(description = "设备id，主键ID")
    private Long equipmentId;

    @Schema(description = "算法id")
    private Integer algorithmId;

    @Schema(description = "区域点位")
    private String points;

    @Schema(description = "间隔时间")
    private Integer frequency;

    @Schema(description = "是否开启")
    private Integer isStarted;
}