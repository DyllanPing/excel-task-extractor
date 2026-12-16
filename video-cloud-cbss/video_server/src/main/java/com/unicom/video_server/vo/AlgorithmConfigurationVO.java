package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;


@Data
public class AlgorithmConfigurationVO {
    @Schema(description = "是否配置")
    private Boolean configured;

    @Schema(description = "算法id")
    private String algorithmId;

    /**
     * 算法名称
     */
    @Schema(description = "算法名称")
    private String algorithmName;

    /**
     * 算法编码
     */
    @Schema(description = "算法编码")
    private String algorithmCode;

    @Schema(description = "设备id")
    private String equipmentId;

    @Schema(description = "设备名称")
    private String equipmentName;
}
