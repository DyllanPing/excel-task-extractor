package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/12
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class GenerateCodeDTO {
    @Schema(description = "区域代码")
    String areaCode;

    @Schema(description = "接入来源")
    String sourceCode;

    @Schema(description = "行业编码")
    String hyCode;

    @Schema(description = "设备类型")
    String typeCode;

    @Schema(description = "网络编码")
    String interCode;

    @Schema(description = "当前已存在用户数量 决定14-18位")
    String deviceIdStartCode;

    @Schema(description = "当前已存在用户数量 决定18-20位")
    String channelIdStartCode;
}
