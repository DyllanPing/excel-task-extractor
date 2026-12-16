package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频中台-视频管理-国标级联-选择通道 分页查询结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "VideoPlatformChannelInfoDTO", description = "视频中台-视频管理-国标级联-选择通道 分页查询结果")
public class VideoPlatformRespDTO {
	String code;
	VideoPlatformChannelInfoDTO data;
	String msg;
}
