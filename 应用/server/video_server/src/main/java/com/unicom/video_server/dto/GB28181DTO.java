package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * @auth yangmao
 * @date 2024/8/28 14:30
 * @description
 */
@Getter
@Setter
public class GB28181DTO {
    @Schema(description = "设备SN码")
    private String deviceSN;

    @Schema(description = "设备型号")
    private String model;

    @Schema(description = "mac地址")
    private String mac;

    @Schema(description = "固件版本")
    private String deviceVersion;
}
