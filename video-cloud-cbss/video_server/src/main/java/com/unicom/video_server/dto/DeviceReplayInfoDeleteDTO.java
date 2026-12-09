package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 删除视频回放信息DTO
 */
@Data
@ApiModel(value = "DeviceReplayInfoDeleteDTO", description = "删除视频回放信息DTO")
public class DeviceReplayInfoDeleteDTO {

    @ApiModelProperty(value = "监控设备信息主键", required = true)
    @NotBlank(message = "id不能为空")
    private String id;

    @ApiModelProperty(value = "监控平台设备编码", required = true)
    @NotBlank(message = "devID不能为空")
    private String devID;

    @ApiModelProperty(value = "通道编码", required = true)
    @NotBlank(message = "channelID不能为空")
    private String channelID;
}
