package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 监控设备基本信息<b>省市场监管局</b>删除 请求DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "DeviceRequestDTO", description = "监控设备删除请求参数")
public class DeviceDeleteDTO {
	/**
	 * id: 监控设备信息主键 (必传)
	 */
	@ApiModelProperty(value = "监控设备信息主键", required = true)
	private String id;

	/**
	 * devId: 监控平台设备编码（根据设备编码规范进行编码）。
	 * 用于数据关联和后期数据更新 (必传)
	 */
	@ApiModelProperty(value = "监控平台设备编码（根据设备编码规范进行编码）", required = true)
	private String devID;

	/**
	 * channelID: 通道编码（根据设备编码规范进行编码）。
	 * 每一台设备都有一个唯一码 (必传)
	 */
	@ApiModelProperty(value = "通道编码（根据设备编码规范进行编码）", required = true)
	private String channelID;
}
