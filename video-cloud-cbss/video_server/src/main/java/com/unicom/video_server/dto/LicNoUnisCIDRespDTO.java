package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel("许可证查询信用代码 返回 DTO")
public class LicNoUnisCIDRespDTO {
	@ApiModelProperty("许可证编号")
	String licNo;

	@ApiModelProperty("社会信用代码")
	String unisCID;

	@ApiModelProperty("企业名称")
	String operName;

	/**
	 * 主体业态明细
	 * {@link}
	 * {@link LicenseItem#entCategoryAlllevel}
	 */
	@ApiModelProperty("主体业态明细")
	String entCategoryAllLevel;

	/**
	 * 主体业态
	 * {@link LicenseItem#entClassify}
	 */
	@ApiModelProperty("主体业态")
	String entClassify;
}
