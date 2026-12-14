package com.unicom.video_server.task;

import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.DevicePushReq;
import com.unicom.video_server.dto.DeviceRequestDTO;
import com.unicom.video_server.entity.DevicePushMapping;

import java.util.List;

public interface RegulatoryPlatformDataSyncService {

	boolean validateByPlatform(DevicePushReq pushReq);

	List<DevicePushMapping> handleSuccessPushed(List<DevicePushMapping> successPushed, DevicePushReq pushReq);

	ResponseResult<String> handleFailed(List<DevicePushMapping> failedPushed, DevicePushReq pushReq);

	ResponseResult<String> handleReadyToPush(List<DevicePushMapping> readyToPush);

	List<DeviceRequestDTO> handleAllMappings(DevicePushReq pushReq, List<DevicePushMapping> allMappings);

	ResponseResult<String> addGbCascade(List<DevicePushMapping> allMappings, DevicePushReq pushReq, String catalogId, String platformId, String pushType);

	ResponseResult<String> addOrUpdateMonitorDeviceInfo(List<DeviceRequestDTO> requestDTOList);
}
