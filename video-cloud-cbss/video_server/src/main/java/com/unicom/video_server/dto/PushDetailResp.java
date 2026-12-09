package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "PushDetailResp", description = "推送详情响应DTO")
public class PushDetailResp {

	@ApiModelProperty("设备ID")
	private Long id;

	@ApiModelProperty("设备名称")
	private String name;

	@ApiModelProperty("资源包ID")
	private String resourceId;

	@ApiModelProperty("推送资源包ID")
	private String pushResourceId;

	@ApiModelProperty("许可证号")
	private String licNo;

	@ApiModelProperty("社会信用代码")
	private String unisCid;

	@ApiModelProperty("企业联系人")
	private String enterprisePerson;

	@ApiModelProperty("企业名称")
	private String enterpriseName;

	@ApiModelProperty("监控点名")
	private String monitorName;

	@ApiModelProperty("监控点ID")
	private String monitorId;
}
