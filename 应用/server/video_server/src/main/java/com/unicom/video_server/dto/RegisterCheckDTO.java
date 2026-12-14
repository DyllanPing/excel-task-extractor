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
public class RegisterCheckDTO {

    @Schema(description = "头部信息")
    private CbssHeader header;

    @Schema(description = "公客系统回单请求参数中的body")
    private RegisterCheckBodyDTO body;
}
