package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 级联信息中的通道信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "ChannelReduceInfo", description = "级联信息中的通道信息")
public class ChannelReduceInfo {

	private Integer id;

	private String deviceId;

	private String channelId;

	private String deviceName;

	/**
	 * 厂家
	 */
	private String manufacture;

	/**
	 * 设备名称
	 */
	private String name;

	private String catalogId = "";

	private Integer isPushed;

	/**
	 * 原先已经推送的节点id
	 */
	private String oldCatalogId;

	/**
	 * 自定义通道编号
	 */
	private String catalogCustomizeChannelId;

	/**
	 * 自定义通道名称
	 */
	private String catalogCustomizeName;
}
