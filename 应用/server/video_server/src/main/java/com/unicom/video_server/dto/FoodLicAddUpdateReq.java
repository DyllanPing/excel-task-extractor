package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("食品生产经营许可或预包装备案主体信息接口 新增/更新 请求")
public class FoodLicAddUpdateReq {
	/**
	 * 许可证编号
	 */
	String licNo;

	/**
	 * 社会信用代码（个体生产者为身份证号码）
	 */
	String unisCID;

	/**
	 * 生产经营者名称
	 */
	String operName;

	/**
	 * 企业联系人
	 */
	String etpsPerson;

	/**
	 * 企业联系电话
	 */
	String etpsTel;

	/**
	 * 时间戳
	 */
	String timestamp;

}
