package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 许可证号与企业信用代码校验结果DTO
 *
 * @author caiguangzhou
 * @since 2025-11-13
 */
@Data
@ApiModel(value = "LicNoCreditCodeCheckRespDTO", description = "许可证号与企业信用代码校验结果DTO")
public class LicNoCreditCodeCheckRespDTO {

    @ApiModelProperty(value = "校验项列表")
    private List<LicNoCreditCodeCheckItemResult> items;

    @ApiModelProperty(value = "是否有校验失败项")
    private Boolean hasFailedItems;
}
