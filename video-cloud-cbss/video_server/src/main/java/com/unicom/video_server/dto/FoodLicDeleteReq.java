package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("食品生产经营许可或预包装备案主体信息接口 删除 请求")
public class FoodLicDeleteReq {
	/**
	 * 许可证编号
	 */
	@ApiModelProperty("许可证编号")
	String licNo;

	/**
	 * 社会信用代码（个体生产者为身份证号码）
	 */
	@ApiModelProperty("社会信用代码（个体生产者为身份证号码）")
	String unisCID;
}
