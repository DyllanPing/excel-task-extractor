package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * @author yangmao
 * @date 2025-01-10 04:39
 * @description CBSS资源包
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CbssUserVerifyDTO {

    @Schema(description = "头部信息")
    private CbssHeader header;

    @Schema(description = "cbss用户唯一校验请求参数中的body")
    private CbssUserVerifyBodyDTO body;
}
