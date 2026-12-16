package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 许可证号与企业信用代码校验结果DTO
 *
 * @author caiguangzhou
 * @since 2025-11-13
 */

@Data
@ApiModel(value = "LicenseCreditCodeCheckItemResult", description = "单个校验项结果")
public class LicNoCreditCodeCheckItemResult {
	@ApiModelProperty(value = "许可证号")
	private String licenseNo;

	@ApiModelProperty(value = "企业信用代码")
	private String creditCode;

	@ApiModelProperty(value = "是否匹配")
	private Boolean matched;

	@ApiModelProperty(value = "错误信息")
	private String errorMsg;
}

