package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * @auth yangmao
 * @date 2024/8/27 10:04
 * @description
 */

@Getter
@Setter
public class CbssUserDTO {
    @Schema(description = "省份")
    private String provinceCode;

    @Schema(description = "地市")
    private String eparchyCode;

    @Schema(description = "手机号码")
    private String serialNumber;

    @Schema(description = "状态变化")
    private int modifyTag;

    @Schema(description = "下单时间")
    private String orderTime;
}
