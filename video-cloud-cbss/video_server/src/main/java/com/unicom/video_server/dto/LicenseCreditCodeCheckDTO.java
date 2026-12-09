package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * 许可证号与企业信用代码校验请求DTO
 *
 * @author caiguangzhou
 * @since 2025-11-13
 */
@Data
@ApiModel(value = "LicenseCreditCodeCheckDTO", description = "许可证号与企业信用代码校验请求DTO")
public class LicenseCreditCodeCheckDTO {

    @ApiModelProperty(value = "许可证号", example = "LICENSE123456", required = true)
	@NotNull
	@NotEmpty
    private String licenseNo;

    @ApiModelProperty(value = "企业信用代码", example = "912345678901234567", required = true)
	@NotNull
	@NotEmpty
    private String creditCode;

    @NotNull
    @NotEmpty
    @ApiModelProperty("企业联系人")
    private String etpsPerson;




}
