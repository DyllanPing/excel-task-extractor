package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EquipmentPushPO {


	/**
	 * 要推送的目录id
	 */
	@ApiModelProperty("要推送的目录id")
    private String catalogId = "43012105941187000002";

	/**
	 * 平台id
	 */
	@ApiModelProperty("平台id")
    private String platformId = "43020000002000000002";

	/**
	 * 设备国标编号
	 */
    private String deviceGbId;



	/**
	 * 
	 */
    private List<ChannelReduceInfo> channelReduces;

}
