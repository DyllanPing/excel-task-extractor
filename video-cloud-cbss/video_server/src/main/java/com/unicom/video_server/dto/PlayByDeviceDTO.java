package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PlayByDeviceDTO {

    @Schema(description = "头部信息")
    @NotNull(message = "header不能为空")
    private CbssHeader header;

    @Schema(description = "设备ID")
    @NotNull(message = "deviceId不能为空")
    private String deviceId;

    @Schema(description = "通道ID")
    @NotNull(message = "channelId不能为空")
    private String channelId;
}