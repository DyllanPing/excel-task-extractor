package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 违法违规行为识别信息DTO
 */
@Data
@ApiModel(value = "RiskIdentityInfoDTO", description = "违法违规行为识别信息DTO")
public class RiskIdentityInfoDTO {

    @ApiModelProperty(value = "上报原来保存数据库主键", required = true)
    @NotBlank(message = "riskID不能为空")
    private String riskID;

    @ApiModelProperty(value = "监控平台设备编码", required = true)
    @NotBlank(message = "devID不能为空")
    private String devID;

    @ApiModelProperty(value = "通道编码", required = true)
    @NotBlank(message = "channelID不能为空")
    private String channelID;

    @ApiModelProperty(value = "统一社会信用代码", required = true)
    @NotBlank(message = "unisCID不能为空")
    private String unisCID;

    @ApiModelProperty(value = "许可证编号", required = true)
    @NotBlank(message = "licNo不能为空")
    private String licNo;

    @ApiModelProperty(value = "违法违规类型代码", required = true)
    @NotBlank(message = "riskTypeCode不能为空")
    private String riskTypeCode;

    @ApiModelProperty(value = "违法违规问题详情描述", required = true)
    @NotBlank(message = "riskTypeMemo不能为空")
    private String riskTypeMemo;

    @ApiModelProperty(value = "识别时间", required = true)
    @NotBlank(message = "identifyTime不能为空")
    private String identifyTime; // 格式"YYYY-MM-DD HH:mm:ss"

    @ApiModelProperty(value = "数据新增或更新时间戳", required = true)
    @NotBlank(message = "timestamp不能为空")
    private String timestamp; // 格式"yyyy-MM-dd HH:mm:ss"
}
