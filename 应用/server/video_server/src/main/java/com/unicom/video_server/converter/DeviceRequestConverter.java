package com.unicom.video_server.converter;


import com.unicom.video_server.config.MclzApiProperties;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.enums.CBSSPlatformEnum;
import com.unicom.video_server.enums.DeviceStatusEnum;
import com.unicom.video_server.enums.PlatformType;
import com.unicom.video_server.enums.PushStatusEnum;
import com.unicom.video_server.utils.StringUtils;
import org.apache.commons.collections4.CollectionUtils;
import org.mapstruct.*;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 设备相关类之间的转换器
 * 使用MapStruct自动生成转换代码
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, imports = {
	PushStatusEnum.class,
	CBSSPlatformEnum.class,
})
public interface DeviceRequestConverter {

	MclzApiProperties mclzApiProperties = new MclzApiProperties();

	@Named("getCurrentDate")
	default Date getCurrentDate() {
		return new Date();
	}

	@Named("getPushStatus")
	default Integer getPushStatus() {
		return PushStatusEnum.PUSHED.getCode();
	}

	@Named("getDefaultDeviceId")
	default String getDefaultDeviceId() {
		return "43012105941187000002";
	}

	@Named("getDefaultPlatFormId")
	default String getDefaultPlatFormId() {
		return "43020000002000000002";
	}

	@Named("convertAiSign")
	default String convertAiSign(String deviceAiSerial) {
		return "1";
	}

	/**
	 * 默认为 0-启用
	 * @param status 设备状态
	 * @return
	 */
	@Named("convertDevStatus")
	default String convertDevStatus(String status) {
		return "0";
	}

	@Named("getCurrentTimestamp")
	default String getCurrentTimestamp() {
		return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
	}

	/**
	 * 转换为省市场监管局规范的通道编码
	 * <p>设备id创建时第14位网络标识符固定为7,故这里不对标识符进行替换处理</p>
	 * @param internalChannelId
	 * @return
	 */
	@Named("convertLegalChannelId")
	default String convertLegalChannelId(String internalChannelId) {
		if (StringUtils.isBlank(internalChannelId)) {
			return internalChannelId;
		}
		if (internalChannelId.length() < 10) {
			return internalChannelId;
		}
		String subStr = internalChannelId.substring(6, 10);
		if (!"0315".equals(subStr)) {
			return internalChannelId.substring(0, 6) + "0315" + internalChannelId.substring(10);
		}
		return internalChannelId;
	}

	@Named("parseUpdateTime")
	default Date parseUpdateTime(String updateTimeStr) {
		if (updateTimeStr == null || updateTimeStr.trim().isEmpty()) {
			return null;
		}
		try {
			return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(updateTimeStr);
		} catch (ParseException e) {
			throw new RuntimeException("Failed to parse updateTime: " + updateTimeStr, e);
		}
	}

	@Named("convertStatusToOnline")
	default Integer convertStatusToOnline(String status) {
		return DeviceStatusEnum.ONLINE.getCode().equals(status) ? 1 : 0;
	}

	/**
	 * 原有编号生成请求DTO 转换为 新规则编号请求DTO
	 *
	 * @param generateCodeDTO 原有规则编号生成请求DTO
	 * @return 新规则编号请求DTO
	 */
	@Mappings({
		@Mapping(source = "areaCode", target = "areaCode"),
		@Mapping(source = "typeCode", target = "deviceTypeCode")
	})
	DeviceCodeRequestDTO convert(GenerateCodeDTO generateCodeDTO);

	/**
	 * 设备实体类转换为设备推送映射实体类
	 * <p>推送数据时的设备id固定为{@link MclzApiProperties#getDeviceId()}</p>
	 *
	 * @param entity 设备实体类
	 * @return 设备推送映射实体类
	 */
	@Mappings({
		@Mapping(target = "id", ignore = true),
		@Mapping(target = "internalDeviceId", source = "id"),
		@Mapping(target = "platformDeviceId", expression = "java(getDefaultDeviceId())"),
		@Mapping(target = "platformChannelId", source = "channelId", qualifiedByName = "convertLegalChannelId"),
		@Mapping(target = "pushStatus", expression = "java(getPushStatus())"),
		@Mapping(target = "pushTime", expression = "java(getCurrentDate())"),
		@Mapping(target = "updateTime", expression = "java(getCurrentDate())"),
		@Mapping(target = "createTime", expression = "java(getCurrentDate())"),
		@Mapping(target = "platformType", constant = "00"),
		@Mapping(target = "remark", ignore = true)
	})
	DevicePushMapping convert(EquipmentCameraEntity entity);

	/**
	 * 未推送过的设备数据转换为待推送的映射数据 {@code mclz_device_push_mapping}
	 * @param cameraList 未推送过的设备数据
	 * @param devicePushReq 设备推送请求
	 * @return 待推送的映射数据
	 */
	default List<DevicePushMapping> convertPushList2(List<EquipmentCameraEntity> cameraList,
													 DevicePushReq devicePushReq) {
		List<DevicePushMapping> devicePushMappingList = new ArrayList<>();
		if (CollectionUtils.isEmpty(cameraList)) {
			return devicePushMappingList;
		}
		for (EquipmentCameraEntity videoEquipment: cameraList) {
			DevicePushMapping pushMapping = convertMappingList(videoEquipment, devicePushReq,
				PlatformType.PROVINCIAL_MARKET_SUPERVISION_BUREAU.getCode());
			devicePushMappingList.add(pushMapping);
		}
		return devicePushMappingList;
	}

	@Mappings({
		@Mapping(target = "id", ignore = true),
		@Mapping(target = "internalDeviceId", source = "videoEquipment.id"),
		@Mapping(target = "platformType", source = "code"),
		@Mapping(target = "platformDeviceId", expression = "java(getDefaultDeviceId())"),
		// 先替换掉中间固定的几位
		@Mapping(target = "platformChannelId", source = "videoEquipment.channelId", qualifiedByName = "convertLegalChannelId"),
		// 推送状态默认为未推送
		@Mapping(target = "pushStatus", constant = "0"),
		@Mapping(target = "pushTime", expression = "java(getCurrentDate())"),
		@Mapping(target = "createTime", expression = "java(getCurrentDate())"),
		@Mapping(target = "updateTime", expression = "java(getCurrentDate())"),
		@Mapping(target = "remark", ignore = true),
		@Mapping(target = "licNo", source = "pushReq.licNo"),
	})
	DevicePushMapping convertMappingList(EquipmentCameraEntity videoEquipment, DevicePushReq pushReq, String code);

	/**
	 * 推送映射表的实体转换为删除数据请求类
	 * <p>platformChannelId创建时唯一,故使用该属性作为接口请求时的id属性</p>
	 * @param devicePushMapping 推送映射表实体
	 * @return 设备删除请求DTO
	 */
	@Mappings({
		@Mapping(source = "platformChannelId", target = "id"),
		@Mapping(source = "platformDeviceId", target = "devID"),
		@Mapping(source = "platformChannelId", target = "channelID")
	})
	DeviceDeleteDTO convertToDeviceDeleteDTO(DevicePushMapping devicePushMapping);

	/**
	 * 推送映射表的实体转换为删除数据请求类
	 * <p>platformChannelId创建时唯一,故使用该属性作为接口请求时的id属性</p>
	 * @param devicePushMappingList 推送映射表实体数组
	 * @return 设备删除请求DTO
	 */
	List<DeviceDeleteDTO> convertDeleteDTOs(List<DevicePushMapping> devicePushMappingList);

//	@Named("getUnisCID")
//	default String getUnisCID(Enterprise enterprise, DevicePushReq devicePushReq) {
//		if (enterprise != null && enterprise.getSocialCode() != null && !enterprise.getSocialCode().trim().isEmpty()) {
//			return enterprise.getSocialCode();
//		}
//		return devicePushReq != null ? devicePushReq.getUnisCID() : null;
//	}

//	@Named("getLicNo")
//	default String getLicNo(Enterprise enterprise, DevicePushReq devicePushReq) {
//		if (enterprise != null && enterprise.getLicNo() != null && !enterprise.getLicNo().trim().isEmpty()) {
//			return enterprise.getLicNo();
//		}
//		return devicePushReq != null ? devicePushReq.getLicNo() : null;
//	}

	@Mappings({
		@Mapping(target = "id", source = "videoEquipment.channelId"),
		@Mapping(target = "devID", expression = "java(getDefaultDeviceId())"),
		@Mapping(target = "channelID", ignore = true),		// 需要根据映射表生成唯一的通道ID
		@Mapping(target = "unisCID", source = "devicePushReq.unisCID"),
		@Mapping(target = "licNo", source = "devicePushReq.licNo"),
		@Mapping(target = "aiSign", source = "videoEquipment.online", qualifiedByName = "convertAiSign"),
		@Mapping(target = "monitorName", ignore = true),
		@Mapping(target = "devStatus", source = "videoEquipment.online", qualifiedByName = "convertDevStatus"),
		@Mapping(target = "timestamp", expression = "java(getCurrentTimestamp())")
	})
	DeviceRequestDTO convertRequestDTO(EquipmentCameraEntity videoEquipment, DevicePushReq devicePushReq);

	default List<DeviceRequestDTO> convertRequestDTOs(List<EquipmentCameraEntity> cameraList,
													  DevicePushReq devicePushReq,
													  Map<Long, String> monitorMap) {
		List<DeviceRequestDTO> deviceRequestDTOs = new ArrayList<>();
		for (EquipmentCameraEntity videoEquipment: cameraList) {
			DeviceRequestDTO deviceRequestDTO = convertRequestDTO(videoEquipment, devicePushReq);
			// 关键监控环节
			deviceRequestDTO.setMonitorName(monitorMap.get(videoEquipment.getId()));
			deviceRequestDTOs.add(deviceRequestDTO);
		}
		return deviceRequestDTOs;
	}

	/**
	 * 内部设备信息转换为视频中台-级联操作的请求实体信息
	 * @param videoEquipment 设备基本信息
	 * @return
	 */
	@Mappings({
		@Mapping(target = "id", ignore = true),
		@Mapping(target = "deviceId", source = "deviceId"),
		@Mapping(target = "channelId", source = "channelId"),
		@Mapping(target = "deviceName", ignore = true),
		@Mapping(target = "catalogCustomizeChannelId", ignore = true),
		@Mapping(target = "catalogCustomizeName", source = "name"),
	})
	ChannelReduceInfo convertReduceInfoInternal(EquipmentCameraEntity videoEquipment);

	/**
	 * 视频中台-国标级联-新增/取消 请求转换
	 * <p>级联操作时的设备id和通道id均使用映射前的原始设备信息</p>
	 *
	 * @param videoEquipmentList    设备基本信息
	 * @param channelIdMap          通道编码-视频中台id Map
	 * @param devicePushMappingList 已推送成的数据 <p>自定义通道id</p>
	 * @return
	 */
	default List<ChannelReduceInfo> convertReduceInfos(List<EquipmentCameraEntity> videoEquipmentList,
													   Map<String, Integer> channelIdMap,
													   List<DevicePushMapping> devicePushMappingList,String pushType) {
		List<ChannelReduceInfo> channelReduceInfos = new ArrayList<>();
		if (CollectionUtils.isEmpty(videoEquipmentList)) {
			return channelReduceInfos;
		}
		Map<Long, String> internalChannelMap = new HashMap<>();
		if (CollectionUtils.isNotEmpty(devicePushMappingList)) {
			for (DevicePushMapping devicePushMapping : devicePushMappingList) {
				if (devicePushMapping.getInternalDeviceId() != null) {
					internalChannelMap.put(devicePushMapping.getInternalDeviceId(), devicePushMapping.getPlatformChannelId());
				}
			}
		}
		for (EquipmentCameraEntity videoEquipment: videoEquipmentList) {
			ChannelReduceInfo channelReduceInfo = convertReduceInfoInternal(videoEquipment);
			channelReduceInfo.setDeviceName(videoEquipment.getName());
			channelReduceInfo.setName(videoEquipment.getName());
			// 生产厂商
			channelReduceInfo.setManufacture("明厨亮灶-生产厂商");
			// 视频中台id设置 - 映射前的通道id
			if("api".equals(pushType)){
				channelReduceInfo.setId(channelIdMap.get(devicePushMappingList.get(0).getPlatformChannelId()));
			}else {
				channelReduceInfo.setId(channelIdMap.get(videoEquipment.getChannelId()));
			}
			// 视频中台-自定义通道名称
			channelReduceInfo.setCatalogCustomizeName(videoEquipment.getName());
			// 自定义通道id-已推送的映射后的设备id
			if (!internalChannelMap.isEmpty()) {
				channelReduceInfo.setCatalogCustomizeChannelId(internalChannelMap.get(videoEquipment.getId()));
			}
			channelReduceInfos.add(channelReduceInfo);
		}
		return channelReduceInfos;
	}

	default List<DevicePushMapping> convertMappingList(List<EquipmentCameraEntity> cameraList) {
		List<DevicePushMapping> devicePushMappingList = new ArrayList<>();
		if (CollectionUtils.isEmpty(cameraList)) {
			return devicePushMappingList;
		}
		for (EquipmentCameraEntity videoEquipment: cameraList) {
			DevicePushMapping devicePushMapping = convert(videoEquipment);
			// 未推送状态
			devicePushMapping.setPushStatus(PushStatusEnum.NOT_PUSHED.getCode());
			devicePushMappingList.add(devicePushMapping);
		}
		return devicePushMappingList;
	}

	@Mappings({
		@Mapping(target = "id", source = "pushMapping.platformChannelId"),
		@Mapping(target = "devID", expression = "java(getDefaultDeviceId())"),
		// 直接采用映射表记录的通道编码
		@Mapping(target = "channelID", source = "pushMapping.platformChannelId"),
		@Mapping(target = "unisCID", source = "devicePushReq.unisCID"),
		@Mapping(target = "licNo", source = "devicePushReq.licNo"),
		@Mapping(target = "aiSign", source = "videoEquipment.online", qualifiedByName = "convertAiSign"),
		@Mapping(target = "monitorName", ignore = true),
		@Mapping(target = "devStatus", source = "videoEquipment.online", qualifiedByName = "convertDevStatus"),
		@Mapping(target = "timestamp", expression = "java(getCurrentTimestamp())")
	})
	DeviceRequestDTO convertRequestDTOMapping(DevicePushMapping pushMapping, EquipmentCameraEntity videoEquipment, DevicePushReq devicePushReq);

	default List<DeviceRequestDTO> convertRequestDTOsByMapping(List<DevicePushMapping> failedOrNotPushed,
															   DevicePushReq pushReq,
															   Map<Long, String> monitorMap,
															   Map<Long, EquipmentCameraEntity> videoEquipmentMap) {
		// 检查输入参数是否为空，防止空指针异常
		if (failedOrNotPushed == null) {
			return new ArrayList<>();
		}

		List<DeviceRequestDTO> deviceRequestDTOs = new ArrayList<>();

		for (DevicePushMapping pushMapping : failedOrNotPushed) {
			if (pushMapping == null) {
				continue; // 跳过空的映射对象
			}

			// 获取对应的视频设备信息
			EquipmentCameraEntity videoEquipment = videoEquipmentMap.get(pushMapping.getInternalDeviceId());
			if (videoEquipment == null) {
				// 如果找不到对应的视频设备，则跳过
				continue;
			}

			// 使用映射方法将数据转换为DTO
			DeviceRequestDTO deviceRequestDTO = convertRequestDTOMapping(pushMapping, videoEquipment, pushReq);

			// 设置监控环节名称（如果存在）
			if (monitorMap != null) {
				deviceRequestDTO.setMonitorName(monitorMap.get(pushMapping.getInternalDeviceId()));
			}

			deviceRequestDTOs.add(deviceRequestDTO);
		}
		return deviceRequestDTOs;
	}

//	/**
//	 * 平台ID 默认为 {@link CBSSPlatformEnum#MCLZ}
//	 * @param entity
//	 * @return
//	 */
//	@Mappings({
//		@Mapping(target = "deviceId", source = "deviceId"),
//		@Mapping(target = "channelId", source = "channelId"),
//		@Mapping(target = "macAddress", source = "macAddress"),
//		@Mapping(target = "platformId", expression = "java(CBSSPlatformEnum.MCLZ.getCode())"),
//		@Mapping(target = "online", source = "status", qualifiedByName = "convertStatusToOnline")
//	})
//	CBSSAddDeviceDTO convertCBSSAddDTO(VideoEquipment entity);
//
//	List<CBSSAddDeviceDTO> convertCBSSAddDTOList(List<VideoEquipment> videoEquipmentList);

	ChannelReduceInfo convertReduceInfoByResp(DeviceInfoDTO data);

	List<ChannelReduceInfo> convertReduceInfosByResp(List<DeviceInfoDTO> data);
}
