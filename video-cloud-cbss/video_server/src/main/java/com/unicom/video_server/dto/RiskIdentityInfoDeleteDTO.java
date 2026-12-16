package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 删除违法违规行为识别信息DTO
 */
@Data
@ApiModel(value = "RiskIdentityInfoDeleteDTO", description = "删除违法违规行为识别信息DTO")
public class RiskIdentityInfoDeleteDTO {

    @ApiModelProperty(value = "上报原来保存数据库主键", required = true)
    @NotBlank(message = "riskID不能为空")
    private String riskID;

    @ApiModelProperty(value = "监控平台设备编码", required = true)
    @NotBlank(message = "devID不能为空")
    private String devID;

    @ApiModelProperty(value = "通道编码", required = true)
    @NotBlank(message = "channelID不能为空")
    private String channelID;
}
