package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 查询省局设备巡检结果信息DTO
 */
@Data
@ApiModel(value = "DevIpqcQueryDTO", description = "查询省局设备巡检结果信息DTO")
public class DevIpqcQueryDTO {

    @ApiModelProperty(value = "许可证编号", required = true)
    @NotBlank(message = "licNo不能为空")
    private String licNo;

    @ApiModelProperty(value = "监控平台设备编码", required = true)
    @NotBlank(message = "devID不能为空")
    private String devID;

    @ApiModelProperty(value = "通道编码", required = true)
    @NotBlank(message = "channelID不能为空")
    private String channelID;
}
