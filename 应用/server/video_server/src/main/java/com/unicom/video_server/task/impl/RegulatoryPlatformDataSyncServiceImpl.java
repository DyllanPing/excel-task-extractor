package com.unicom.video_server.task.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSON;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.converter.DeviceRequestConverter;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.enums.PushStatusEnum;
import com.unicom.video_server.mapper.DevicePushMappingMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.service.IDevicePushMappingService;
import com.unicom.video_server.service.impl.ApiAuthServiceImpl;
import com.unicom.video_server.service.impl.RegulatoryPlatformDataServiceImpl;
import com.unicom.video_server.task.RegulatoryPlatformDataSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RegulatoryPlatformDataSyncServiceImpl implements RegulatoryPlatformDataSyncService {

	@Resource
	private RegulatoryPlatformDataServiceImpl regulatoryPlatformDataService;

	@Resource
	private DevicePushMappingMapper devicePushMappingMapper;

	@Resource
	private IDevicePushMappingService devicePushMappingService;

	@Resource
	private EquipmentCameraMapper equipmentCameraMapper;

	@Resource
	private DeviceRequestConverter deviceRequestConverter;

	@Resource
	private ApiAuthServiceImpl apiAuthServiceImpl;

	@Value("${gbCascade.mclz.catalogId}")
	private String mclzCatalogId;
	@Value("${gbCascade.mclz.platformId}")
	private String mclzPlatformId;
	@Value("${gbCascade.api.catalogId}")
	private String apiCatalogId;
	@Value("${gbCascade.api.platformId}")
	private String apiPlatformId;

	@Override
	public boolean validateByPlatform(DevicePushReq pushReq) {
		return regulatoryPlatformDataService.validateByPlatform(pushReq);
	}

	@Override
	public List<DevicePushMapping> handleSuccessPushed(List<DevicePushMapping> successPushed, DevicePushReq pushReq) {
		return regulatoryPlatformDataService.handleSuccessPushed(successPushed, pushReq);
	}

	@Override
	public ResponseResult<String> handleFailed(List<DevicePushMapping> failedPushed, DevicePushReq pushReq) {
		return regulatoryPlatformDataService.handleFailed(failedPushed, pushReq);
	}

	@Override
	public ResponseResult<String> handleReadyToPush(List<DevicePushMapping> readyToPush) {
		return regulatoryPlatformDataService.handleReadyToPush(readyToPush);
	}

	@Override
	public List<DeviceRequestDTO> handleAllMappings(DevicePushReq pushReq, List<DevicePushMapping> allMappings) {
		return regulatoryPlatformDataService.handleAllMappings(pushReq, allMappings);
	}

	@Override
	public ResponseResult<String> addGbCascade(List<DevicePushMapping> allMappings, DevicePushReq pushReq, String catalogId, String platformId, String pushType) {
		if (CollectionUtil.isEmpty(allMappings)) {
			return ResponseResult.error("设备数据不允许为空");
		}

		if ("mclz".equals(pushType)) {
			catalogId = mclzCatalogId;
			platformId = mclzPlatformId;
		} else if ("api".equals(pushType)) {
			catalogId = apiCatalogId;
			platformId = apiPlatformId;
		}

		return regulatoryPlatformDataService.addGbCascade(allMappings, pushReq, catalogId, platformId, pushType);
	}

	@Override
	public ResponseResult<String> addOrUpdateMonitorDeviceInfo(List<DeviceRequestDTO> requestDTOList) {
		ResponseResult<String> result = new ResponseResult<>();
		result.setCode(200);
		return result;
	}
}
