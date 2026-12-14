package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * @author yangmao
 * @date 2025-01-10 04:37
 * @description CBSS服务属性
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CbssHeader {

    @Schema(description = "appKey")
    @NotNull(message = "appKey参数为空")
    private String appKey;

    @Schema(description = "时间戳")
    @NotNull(message = "timestamp参数为空")
    private String timestamp;

    @Schema(description = "签名信息")
    @NotNull(message = "signature参数为空")
    private String signature;

}
