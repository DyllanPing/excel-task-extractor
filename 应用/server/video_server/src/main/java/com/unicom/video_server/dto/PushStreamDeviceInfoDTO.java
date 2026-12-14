package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 推流设备信息查询结果DTO
 * @author Zj
 */
@Data
public class PushStreamDeviceInfoDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	/**
	 * 设备推送映射ID
	 */
	@ApiModelProperty(value = "设备推送映射ID")
	private Long id;

	/**
	 * 平台设备ID
	 */
	@ApiModelProperty(value = "平台设备ID")
	private String platformDeviceId;

	/**
	 * 平台通道ID
	 */
	@ApiModelProperty(value = "平台通道ID")
	private String platformChannelId;

	/**
	 * 推送状态
	 */
	@ApiModelProperty(value = "推送状态")
	private Integer pushStatus;


	/**
	 * 推送时间
	 */
	@ApiModelProperty(value = "推送时间（接入日期）")
	private Date pushTime;

	/**
	 * 许可证号
	 */
	@ApiModelProperty(value = "许可证号")
	private String licNo;

	/**
	 * 内部设备ID
	 */
	@ApiModelProperty(value = "内部设备ID")
	private Long internalDeviceId;

	/**
	 * 资源包ID
	 */
	@ApiModelProperty(value = "资源包ID")
	private Long resourceId;

	/**
	 * 企业ID
	 */
	@ApiModelProperty(value = "企业ID")
	private Long enterpriseId;

	/**
	 * 企业名称
	 */
	@ApiModelProperty(value = "企业名称")
	private String enterpriseName;

	/**
	 * 市州名称
	 */
	@ApiModelProperty(value = "市州名称")
	private String municipalName;

	/**
	 * 区县名称
	 */
	@ApiModelProperty(value = "区县名称")
	private String countyName;

	/**
	 * 企业统一社会信用代码
	 */
	@ApiModelProperty(value = "企业统一社会信用代码")
	private String enterpriseCode;

//	/**
//	 * 数据来源平台编码
//	 */
//	@ApiModelProperty(value = "数据来源平台编码")
//	private Integer dataSource;

	/**
	 * 企业电话（登录手机号）
	 */
	@ApiModelProperty(value = "企业电话（登录手机号）")
	private String enterprisePhone;
}
