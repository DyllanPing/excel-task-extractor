package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * NVR设备信息DTO
 * 用于返回NVR设备的编号、区域编码和行业编码
 *
 * @author Auto Generated
 * @date 2025/01/07
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class NvrDeviceInfoDTO {
    /**
     * 设备编号
     */
    @Schema(description = "设备编号")
    private String deviceId;

    /**
     * 区域编码
     */
    @Schema(description = "区域编码")
    private String areaCode;

    /**
     * 行业编码
     */
    @Schema(description = "行业编码")
    private String hyCode;
}
