package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 视频中台-视频管理-国标级联-选择通道 分页查询结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "VideoPlatformChannelInfoDTO", description = "视频中台-视频管理-国标级联-选择通道 分页查询结果")
public class VideoPlatformChannelInfoDTO {
	Long endRow;
	Boolean hasNextPage;
	Boolean hasPreviousPage;
	Boolean isFirstPage;
	Boolean isLastPage;
	List<DeviceInfoDTO> list;
	Integer navigateFirstPage;
	Integer navigateLastPage;
	Integer navigatePages;
	List<Long> navigatepageNums;
	Integer nextPage;
	Integer pageNum;
	Integer pageSize;
	Integer pages;
	Integer prePage;
	Integer size;
	Integer startRow;
	Integer total;
}
