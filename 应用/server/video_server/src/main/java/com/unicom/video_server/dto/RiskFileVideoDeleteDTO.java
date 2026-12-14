package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 删除违法违规识别视频固证文件信息DTO
 */
@Data
@ApiModel(value = "RiskFileVideoDeleteDTO", description = "删除违法违规识别视频固证文件信息DTO")
public class RiskFileVideoDeleteDTO {

    @ApiModelProperty(value = "视频固证文件编码", required = true)
    @NotBlank(message = "gzID不能为空")
    private String gzID;

    @ApiModelProperty(value = "上报原来保存数据库主键", required = true)
    @NotBlank(message = "riskID不能为空")
    private String riskID;
}
