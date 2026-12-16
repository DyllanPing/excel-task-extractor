package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * 监控管理页 推送数据 请求类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "DevicePushItem", description = "监控管理页 推送数据 请求类")
public class DevicePushItem {
	/**
	 * id: 监控设备信息主键
	 */
	@ApiModelProperty(value = "监控设备信息id主键", example = "1", required = true)
	@NotNull
	private Long id;

	@ApiModelProperty(value = "设备名称")
	private String deviceName;

//	/**
//	 * monitorName: 关键监控环节
//	 * {@link DictController#monitoringTree(String, String)}
//	 */
	@ApiModelProperty(value = "关键监控环节名称", example = "01", required = true)
	@NotNull
	@NotEmpty(message = "关键监控环节不允许为空")
	private String monitorId;

	@ApiModelProperty(value = "关键监控环节id", example = "厨房", required = true)
	@NotNull
	@NotEmpty(message = "关键监控环节不允许为空")
	private String monitorName;
}
