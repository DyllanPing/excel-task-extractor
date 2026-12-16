package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 监控管理页 推送数据 请求类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "DevicePushReq", description = "监控管理页 推送数据 请求类")
public class DevicePushReq {
	@ApiModelProperty("社会信用代码")
	@NotNull
	@NotEmpty
	private String unisCID;

	@NotNull
	@NotEmpty
	@ApiModelProperty("许可证编号")
	private String licNo;

	@ApiModelProperty("设备信息列表")
	private List<DevicePushItem> data;

	@ApiModelProperty("企业联系人")
	private String etpsPerson;

	@ApiModelProperty("企业名称")
	private String etpsName;

	@ApiModelProperty("平台推送资源包ID（字符串形式Long，可选）")
	private String resourceId;


}
