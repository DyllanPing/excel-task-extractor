package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 删除服务方设备巡检记录信息DTO
 */
@Data
@ApiModel(value = "DevIpqcFwfDeleteDTO", description = "删除服务方设备巡检记录信息DTO")
public class DevIpqcFwfDeleteDTO {

    @ApiModelProperty(value = "原服务方设备巡检信息主键", required = true)
    @NotBlank(message = "IPQCID不能为空")
    private String IPQCID;

    @ApiModelProperty(value = "监控平台设备编码", required = true)
    @NotBlank(message = "devID不能为空")
    private String devID;

    @ApiModelProperty(value = "通道编码", required = true)
    @NotBlank(message = "channelID不能为空")
    private String channelID;
}
