package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 监控管理页 删除设备推送数据 请求类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "DevicePushReq", description = "监控管理页 推送数据 请求类")
public class DeviceDeleteReq {
	/**
	 * id: 监控设备信息主键
	 */
	@ApiModelProperty(value = "监控设备信息id主键", example = "1", required = true)
	@NotNull
	private List<Long> ids;

	/**
	 * 是否逻辑删除设备表数据
	 */
	@ApiModelProperty(value = "是否逻辑删除设备表数据", hidden = true)
	private Boolean delLogic;
}
