package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 主体许可信息验证 返回结果 DTO
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("主体许可信息验证 返回结果 DTO")
public class LicenseValidateResponseDTO {

	/**
	 * 校验成功的许可证相关信息
	 */
	@ApiModelProperty("校验成功的许可证相关信息")
	private List<LicenseItem> succNo;

    /**
     * 校验未通过的许可证编号
     */
	@ApiModelProperty("校验未通过的许可证编号")
    private List<String> errorNo;
}
