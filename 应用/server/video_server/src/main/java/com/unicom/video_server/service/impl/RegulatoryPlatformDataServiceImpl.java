package com.unicom.video_server.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.api.R;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.converter.DeviceRequestConverter;
import com.unicom.video_server.converter.LicNoConverter;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.entity.DevicePushTaskTrace;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.enums.PushStatusEnum;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.enums.TypeCodeEnum;
import com.unicom.video_server.mapper.DevicePushMappingMapper;
import com.unicom.video_server.mapper.DevicePushTaskTraceMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.IDevicePushMappingService;
import com.unicom.video_server.service.IRegulatoryPlatformDataService;
import com.unicom.video_server.utils.EscapeUtil;
import com.unicom.video_server.utils.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.unicom.video_server.constant.ApiUrlConstants;
import org.springframework.web.client.RestTemplate;

/**
 * 监管平台数据推送 服务实现类
 *
 * @author caiguangzhuo
 * @since 2025-11-13
 */
@Slf4j
@Service
public class RegulatoryPlatformDataServiceImpl implements IRegulatoryPlatformDataService {

	private static final Logger logger = LoggerFactory.getLogger(RegulatoryPlatformDataServiceImpl.class);
	private static final ObjectMapper objectMapper = new ObjectMapper();

	@Value("${gbCascade.mclz.catalogId}")
	public String mclzCatalogId;
	@Value("${gbCascade.mclz.platformId}")
	public String mclzPlatformId;
	@Value("${gbCascade.api.catalogId}")
	public String apiCatalogId;
	@Value("${gbCascade.api.platformId}")
	public String apiPlatformId;

	@Value("${mclz.api.generate-code-url}")
	private String generateCodeUrl;
	@Value("${mclz.api.delete-code-url}")
	private String deleteCodeUrl;
	@Resource
	private com.unicom.video_server.task.DevicePushAsyncTask devicePushAsyncTask;


	/**
	 * 每批次最多100条
	 */
	private static final Integer MAX_BATCH_SIZE = 100;

	@Resource
	private ApiAuthServiceImpl apiAuthServiceImpl;
	@Resource
	private LicNoConverter licNoConverter;
	@Resource
	private DeviceRequestConverter deviceRequestConverter;
	@Resource
	private DevicePushMappingMapper devicePushMappingMapper;
	@Resource
	private  IDevicePushMappingService devicePushMappingService;
	@Resource
	private VideoPlatformComponent videoPlatformComponent;
	@Resource
	private EquipmentCameraService equipmentCameraService;

	private static final ConcurrentHashMap<String, ReentrantLock> lockMap = new ConcurrentHashMap<>();

	/**
	 * 获取指定前缀的锁
	 */
	private ReentrantLock getLock(String prefix) {
		return lockMap.computeIfAbsent(prefix, k -> new ReentrantLock());
	}

	@Resource
	private EquipmentCameraMapper equipmentCameraMapper;
	@Resource
	private DevicePushTaskTraceMapper devicePushTaskTraceMapper;
	@Resource
	private UserMapper userMapper;

	/**
	 * 将列表按指定大小分批,每批次最多100条
	 *
	 * @param <T>  列表元素类型
	 * @param list 要分批的列表
	 * @return 分批后的列表
	 */
	private <T> List<List<T>> partitionList(List<T> list) {
		List<List<T>> batches = new ArrayList<>();
		if (list == null || list.isEmpty()) {
			return batches;
		}

		for (int i = 0; i < list.size(); i += RegulatoryPlatformDataServiceImpl.MAX_BATCH_SIZE) {
			int end = Math.min(i + RegulatoryPlatformDataServiceImpl.MAX_BATCH_SIZE, list.size());
			batches.add(new ArrayList<>(list.subList(i, end)));
		}

		return batches;
	}

	private final RestTemplate restTemplate;

	public RegulatoryPlatformDataServiceImpl() {
		this.restTemplate = new RestTemplate();
	}

	@Override
	public ResponseResult<LicenseValidateResponseDTO> validateLicenseNoBatch(List<String> licenseNos) {
		try {
			// 如果为空或不超过最大批次大小，直接处理
			if (licenseNos == null || licenseNos.isEmpty()) {
				LicenseValidateResponseDTO emptyResponse = new LicenseValidateResponseDTO();
				emptyResponse.setSuccNo(new ArrayList<>());
				return ResponseResult.success(emptyResponse);
			}

			if (licenseNos.size() <= MAX_BATCH_SIZE) {
				// 直接调用API
				LicNoValidationRequest request = new LicNoValidationRequest(licenseNos);
				log.info("请求URL: {}", ApiUrlConstants.VALIDATE_LICENSE_NO_BATCH);
				try {
					String jsonRequest = objectMapper.writeValueAsString(request);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", request);
				}
				TypeReference<LicenseValidateResponseDTO> typeReference = new TypeReference<LicenseValidateResponseDTO>() {};
				ResponseEntity<LicenseValidateResponseDTO> response = apiAuthServiceImpl.postApiWithRef(
					ApiUrlConstants.VALIDATE_LICENSE_NO_BATCH,
					request, typeReference
				);

				LicenseValidateResponseDTO responseDTO = response.getBody();
				if (responseDTO == null) {
					return ResponseResult.error("许可证验证失败");
				}
				return ResponseResult.success(responseDTO);
			} else {
				// 分批处理
				List<List<String>> batches = partitionList(licenseNos);
				LicenseValidateResponseDTO combinedResponse = new LicenseValidateResponseDTO();
				List<LicenseItem> allSuccNo = new ArrayList<>();

				for (List<String> batch : batches) {
					LicNoValidationRequest request = new LicNoValidationRequest(batch);
					log.info("请求URL: {}", ApiUrlConstants.VALIDATE_LICENSE_NO_BATCH);
					try {
						String jsonRequest = objectMapper.writeValueAsString(request);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", request);
					}
					ResponseEntity<LicenseValidateResponseDTO> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.VALIDATE_LICENSE_NO_BATCH,
						request,
						LicenseValidateResponseDTO.class
					);

					LicenseValidateResponseDTO responseDTO = response.getBody();
					if (responseDTO != null && responseDTO.getSuccNo() != null) {
						allSuccNo.addAll(responseDTO.getSuccNo());
					}
				}

				combinedResponse.setSuccNo(allSuccNo);
				return ResponseResult.success(combinedResponse);
			}
		} catch (Exception e) {
			logger.error("批量验证许可证号时出错", e);
			return ResponseResult.error("许可证验证过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateFoodLicense(List<FoodLicAddUpdateReq> addUpdateReqs) {
		try {
			// 如果为空，直接返回成功
			if (addUpdateReqs == null || addUpdateReqs.isEmpty()) {
				return ResponseResult.success("食品许可证信息添加/更新成功");
			}

			if (addUpdateReqs.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", addUpdateReqs);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_FOOD_LICENSE);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				TypeReference<ApiResult<String>> typeReference = new TypeReference<ApiResult<String>>() {};
				ResponseEntity<ApiResult<String>> response = apiAuthServiceImpl.postApiWithRef(
					ApiUrlConstants.ADD_UPDATE_FOOD_LICENSE,
					requestBody,
					typeReference
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("食品许可证信息添加/更新成功");
				} else {
					return ResponseResult.error("食品许可证信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<FoodLicAddUpdateReq>> batches = partitionList(addUpdateReqs);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<FoodLicAddUpdateReq> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_FOOD_LICENSE);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_FOOD_LICENSE,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("食品许可证信息添加/更新成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新食品许可证信息时出错", e);
			return ResponseResult.error("食品许可证信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteFoodLicense(List<FoodLicDeleteReq> deleteReqs) {
		try {
			// 如果为空，直接返回成功
			if (deleteReqs == null || deleteReqs.isEmpty()) {
				return ResponseResult.success("食品许可证信息删除成功");
			}

			if (deleteReqs.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", deleteReqs);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_FOOD_LICENSE);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_FOOD_LICENSE,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("食品许可证信息删除成功");
				} else {
					return ResponseResult.error("食品许可证信息删除失败");
				}
			} else {
				// 分批处理
				List<List<FoodLicDeleteReq>> batches = partitionList(deleteReqs);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<FoodLicDeleteReq> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.DELETE_FOOD_LICENSE);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_FOOD_LICENSE,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("食品许可证信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("删除食品许可证信息时出错", e);
			return ResponseResult.error("食品许可证信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteLicBatch(List<Long> enterpriseIds) {
//		List<Enterprise> enterpriseList = enterpriseMapper.selectBatchIds(enterpriseIds);
//		List<FoodLicDeleteReq> deleteReqs = licNoConverter.convertDeleteReqs(enterpriseList);
//		return deleteFoodLicense(deleteReqs);
		return null;
	}

	@Override
	public ResponseResult<String> addOrUpdateMonitorDeviceInfo(List<DeviceRequestDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("监控设备信息添加/更新成功");
			}

			Map<String, Object> requestBody = new HashMap<>();
			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 调用API
				requestBody.put("data", requestDTOS);
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEVICE_INFO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_DEVICE_INFO,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("监控设备信息添加/更新成功");
				} else {
					return ResponseResult.error("监控设备信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<DeviceRequestDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DeviceRequestDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEVICE_INFO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_DEVICE_INFO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("监控设备信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("监控设备信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新监控设备信息时出错", e);
			return ResponseResult.error("监控设备信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteMonitorDeviceInfo(List<DeviceDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("监控设备信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_DEVICE_INFO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_DEVICE_INFO,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("监控设备信息删除成功");
				} else {
					return ResponseResult.error("监控设备信息删除失败");
				}
			} else {
				// 分批处理
				List<List<DeviceDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DeviceDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_DEVICE_INFO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_DEVICE_INFO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("监控设备信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除监控设备信息时出错", e);
			return ResponseResult.error("监控设备信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> generateDeviceCode(DeviceCodeRequestDTO request) {
		try {
			// 验证请求对象不为空
			if (request == null) {
				return ResponseResult.error("设备编码请求参数不能为空");
			}
			if (!TypeCodeEnum.isValidCode(request.getDeviceTypeCode())) {
				return ResponseResult.error("设备类型编码不合法");
			}

			// 获取当前前缀下的设备数量以生成唯一编码
			StringBuilder prefixBuilder = new StringBuilder();
			prefixBuilder.append(request.getAreaCode())
				.append(request.getAccessSourceCode())
				.append(request.getIndustryCode)
				.append(request.getDeviceTypeCode())
				.append(request.getNetworkCode());

			// 获取当前前缀下的设备数量
			int count = equipmentCameraMapper.getDeviceCountByAreaCode(prefixBuilder.toString());

			// 生成唯一的设备编码，确保不重复
			String deviceCode = generateUniqueDeviceCodeWithCounter(prefixBuilder.toString(), count, request.getDeviceTypeCode());

			return ResponseResult.success(deviceCode);
		} catch (Exception e) {
			logger.error("生成设备编码时出错", e);
			return ResponseResult.error("设备编码生成过程中发生错误: " + e.getMessage());
		}
	}

	/**
	 * 使用计数器生成唯一的设备编码
	 *
	 * @param prefix    设备编码前缀
	 * @param baseCount 基础计数
	 * @param deviceTypeCode 设备类型编码{@link TypeCodeEnum}
	 * @return 唯一的20位设备编码
	 */
	private String generateUniqueDeviceCodeWithCounter(String prefix, int baseCount, String deviceTypeCode) {
		int repeatOffset = 1;
		String deviceCode;
		if (TypeCodeEnum.NETWORK_VIDEO_RECORDER.getCode().equals(deviceTypeCode)) {
			do {
				// 生成后六位序列号
				String suffix = EscapeUtil.padNumberWithZeros(baseCount + repeatOffset, 6);
				deviceCode = prefix + suffix;
				repeatOffset++;
			} while (equipmentCameraMapper.existDeviceId(deviceCode) != null && repeatOffset <= 1000000); // 防止无限循环
		}else {
			do {
				// 生成后六位序列号
				String suffix = EscapeUtil.padNumberWithZeros(baseCount + repeatOffset, 6);
				deviceCode = prefix + suffix;
				repeatOffset++;
			} while (equipmentCameraMapper.existDeviceId(deviceCode) != null
				&& equipmentCameraMapper.existChannelIdOnly(deviceCode) != null // 非NVR类的设备id和通道id一致, 防止重复
				&& repeatOffset <= 1000000); // 防止无限循环
		}

		if (repeatOffset > 1000000) {
			throw new RuntimeException("无法生成唯一的设备编码，序列号已达到最大值");
		}

		return deviceCode;
	}

	@Override
	public ResponseResult<Boolean> validateDeviceCode(String deviceCode) {
		try {
			// 验证编码不为空
			if (deviceCode == null || deviceCode.isEmpty()) {
				return ResponseResult.error("设备编码不能为空");
			}

			// 验证编码长度
			if (deviceCode.length() != 20) {
				return ResponseResult.success(false);
			}

			// 验证各部分编码格式
			String provinceCode = deviceCode.substring(0, 2);  // 1-2位：省级编码
			String cityCode = deviceCode.substring(2, 4);      // 3-4位：市级编码
			String districtCode = deviceCode.substring(4, 6);  // 5-6位：区级编码
			String accessSourceCode = deviceCode.substring(6, 8);  // 7-8位：接入来源编码
			String industryCode = deviceCode.substring(8, 10);     // 9-10位：行业编码
			String deviceTypeCode = deviceCode.substring(10, 13);  // 11-13位：设备类型编码
			String networkCode = deviceCode.substring(13, 14);     // 14位：网络标识编码
			String serialNumber = deviceCode.substring(14, 20);    // 15-20位：序号

			// 验证行业编码固定为15
			if (!"15".equals(industryCode)) {
				return ResponseResult.success(false);
			}

			// 验证各部分是否为数字
			if (!StringUtils.isNumeric(provinceCode) || !StringUtils.isNumeric(cityCode) || !StringUtils.isNumeric(districtCode) ||
				!StringUtils.isNumeric(accessSourceCode) || !StringUtils.isNumeric(deviceTypeCode) ||
				!StringUtils.isNumeric(networkCode) || !StringUtils.isNumeric(serialNumber)) {
				return ResponseResult.success(false);
			}

			// 验证接入来源编码是否在合法范围内
			if (!"01".equals(accessSourceCode) && !"02".equals(accessSourceCode) &&
				!"03".equals(accessSourceCode) && !"04".equals(accessSourceCode) &&
				!"05".equals(accessSourceCode) && !"06".equals(accessSourceCode)) {
				return ResponseResult.success(false);
			}

			// 验证网络标识编码是否为7（Internet网）
			if (!"7".equals(networkCode)) {
				return ResponseResult.success(false);
			}

			return ResponseResult.success(true);
		} catch (Exception e) {
			logger.error("校验设备编码时出错", e);
			return ResponseResult.error("设备编码校验过程中发生错误: " + e.getMessage());
		}
	}

	/**
	 * 批量生成唯一的设备编码
	 *
	 * @param deviceId 设备编码请求参数
	 * @param count    需要生成的设备编码数量
	 * @return 唯一的20位设备编码列表
	 */
	@Override
	public ResponseResult<List<String>> generateChannelCodeBatch(String deviceId, Integer count) {
		try {
			if (deviceId == null || deviceId.isEmpty()) {
				return ResponseResult.error("设备编码至少有14位");
			}

			if (deviceId.length() < 14) {
				return ResponseResult.error("设备编码至少有14位");
			}

			// 验证数量参数
			if (count == null || count <= 0) {
				return ResponseResult.error("生成数量必须大于0");
			}

			// 通道id前缀 - 直接使用设备编码的前14位
			String channelIdPrefix = deviceId.substring(0, 14);

			// 生成的通道id集合
			List<String> channelIds = new ArrayList<>();
			SecureRandom secureRandom = new SecureRandom();

			for (int i = 0; i < count; i++) {
				String channelCountCode;
				int attempts = 0;
				do {
					// 使用更安全的随机数生成器生成6位序列号
					channelCountCode = String.format("%06d", secureRandom.nextInt(1000000));
					attempts++;
				} while (devicePushMappingService.findByChannelId(channelIdPrefix + channelCountCode) != null && attempts < 10); // 防止无限循环

				channelIds.add(channelIdPrefix + channelCountCode);
			}

			return ResponseResult.success(channelIds);
		} catch (Exception e) {
			logger.error("批量生成设备编码时出错", e);
			return ResponseResult.error("设备编码批量生成过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<LicNoCreditCodeCheckRespDTO> checkLicenseCreditCodeBatch(List<LicenseCreditCodeCheckDTO> checkList, List<UserEntity> userList) {
		if (CollectionUtil.isEmpty(checkList)) {
			return ResponseResult.error("数据不允许为空");
		}

		// 提取所有许可证号
		List<String> licenseNos = checkList.stream()
			.map(LicenseCreditCodeCheckDTO::getLicenseNo)
			.filter(licenseNo -> licenseNo != null && !licenseNo.trim().isEmpty())
			.distinct()
			.collect(Collectors.toList());

		// 如果没有许可证号，返回空结果
		if (licenseNos.isEmpty()) {
			return ResponseResult.error("数据不允许为空");
		}

		// 入参校验许可证号-统一社会信用代码Map
		Map<String, String> uncheckedLicNoMap = checkList.stream()
			.collect(Collectors.toMap(LicenseCreditCodeCheckDTO::getLicenseNo, LicenseCreditCodeCheckDTO::getCreditCode));

		// 使用现有的许可证验证方法校验许可证号
		ResponseResult<LicenseValidateResponseDTO> validateResult = validateLicenseNoBatch(licenseNos);
		if (!validateResult.isSuccess() || validateResult.getData() == null) {
			return ResponseResult.error(validateResult.getMessage());
		}

		// 校验结果
		LicenseValidateResponseDTO responseDTO = validateResult.getData();

		// 接口返回结果
		Map<String, String> checkedLicNoMap = new HashMap<>();
		if (responseDTO.getSuccNo() != null) {
			checkedLicNoMap = responseDTO.getSuccNo().stream()
				.collect(Collectors.toMap(LicenseItem::getLicNo, LicenseItem::getUnisCID));
		}

		// 准备校验结果
		List<LicNoCreditCodeCheckItemResult> results = new ArrayList<>();
		// 校验通过的许可证号
		List<String> matchedLicNos = new ArrayList<>();
		// 校验成功 许可证编号-统一社会信用代码 Map
		Map<String, String> licNoUnisCIDMap = new HashMap<>();

		for (LicenseCreditCodeCheckDTO checkItem : checkList) {
			LicNoCreditCodeCheckItemResult itemResult = new LicNoCreditCodeCheckItemResult();

			itemResult.setLicenseNo(checkItem.getLicenseNo());
			itemResult.setCreditCode(checkItem.getCreditCode());
			itemResult.setMatched(false); // 默认校验失败

			// 入参对应的信用代码为空
			if (!uncheckedLicNoMap.containsKey(checkItem.getLicenseNo())) {
				itemResult.setErrorMsg("校验前信用代码为空");
				results.add(itemResult);
				continue;
			}

			// 接口返回结果的信用代码为空
			if (!checkedLicNoMap.containsKey(checkItem.getLicenseNo())) {
				itemResult.setErrorMsg("接口未查询到相关信息");
				log.info("接口未查询到许可证号:[{}]相关信息", checkItem.getLicenseNo());
				results.add(itemResult);
				continue;
			}

			String uncheckedUnis = uncheckedLicNoMap.get(checkItem.getLicenseNo());
			String checkedUnis = checkedLicNoMap.get(checkItem.getLicenseNo());
			// 入参的信用代码和接口返回的信用代码一致,校验通过
			boolean isMatch = uncheckedUnis != null && uncheckedUnis.equals(checkedUnis);
			if (isMatch) {
				matchedLicNos.add(checkItem.getLicenseNo());
				licNoUnisCIDMap.put(checkItem.getLicenseNo(), checkedUnis);
			}
			itemResult.setMatched(isMatch);
			results.add(itemResult);
		}

		// 将校验成功的信息推送到三方平台
		if (CollectionUtil.isNotEmpty(matchedLicNos)) {
			log.info("校验成功数据[{}]条", matchedLicNos.size());

			// 许可证编号集合
			if (CollectionUtil.isEmpty(matchedLicNos)) {
				log.info("接口范围许可证编号为空");
				return ResponseResult.error("校验失败，请联系管理员");
			}

			// 转换为接口请求的入参
			String etpsTel;
			if (userList != null && !userList.isEmpty() && userList.get(0).getUsername() != null) {
				etpsTel = AesEncryptUtil.aesDecrypt(userList.get(0).getUsername());
			} else {
				etpsTel = AesEncryptUtil.aesDecrypt(SessionUserUtils.getUser().getUsername());
			}
			List<FoodLicAddUpdateReq> foodLicAddUpdateReqs = new ArrayList<>();
			FoodLicAddUpdateReq foodLicAddUpdateReq = new FoodLicAddUpdateReq();
			LicenseCreditCodeCheckDTO licenseCreditCodeCheckDTO = checkList.get(0);
			foodLicAddUpdateReq.setLicNo(licenseCreditCodeCheckDTO.getLicenseNo());
			foodLicAddUpdateReq.setUnisCID(licenseCreditCodeCheckDTO.getCreditCode());
			foodLicAddUpdateReq.setEtpsPerson(licenseCreditCodeCheckDTO.getEtpsPerson());
			foodLicAddUpdateReq.setEtpsTel(etpsTel);
			if(responseDTO.getSuccNo()!=null){
				foodLicAddUpdateReq.setOperName(responseDTO.getSuccNo().get(0).getOperName());
			}
			foodLicAddUpdateReq.setTimestamp(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
			foodLicAddUpdateReqs.add(foodLicAddUpdateReq);
			// 调用外部接口
			ResponseResult<String> addUpdateResult = addOrUpdateFoodLicense(foodLicAddUpdateReqs);
			if (!addUpdateResult.isSuccess()) { // 推送企业许可证主体信息失败
				return ResponseResult.error("推送企业信息失败: " + addUpdateResult.getMessage());
			}

		}

		// 许可证-企业信用代码校验结果
		LicNoCreditCodeCheckRespDTO result = new LicNoCreditCodeCheckRespDTO();
		result.setItems(results);
		result.setHasFailedItems(results.stream().anyMatch(item -> !item.getMatched()));

		return ResponseResult.success(result);
	}

	@Override
	public ResponseResult<Boolean> checkLicenseNo(List<LicenseCreditCodeCheckDTO> checkList) {
		ResponseResult<LicNoCreditCodeCheckRespDTO> resp = checkLicenseCreditCodeBatch(checkList, null);
		if (!resp.isSuccess() || resp.getData() == null) {
			return ResponseResult.error(resp.getMessage());
		}
		LicNoCreditCodeCheckRespDTO respDTO = resp.getData();
		return ResponseResult.success(!respDTO.getHasFailedItems());
	}

	@Override
	public ResponseResult<List<LicNoUnisCIDRespDTO>> validLicNoBatch(List<String> licNos) {
		// 去重
		Set<String> licNoSet = new HashSet<>(licNos);
		ResponseResult<LicenseValidateResponseDTO> responseDTOResponseResult = validateLicenseNoBatch(licNos);
		if (!responseDTOResponseResult.isSuccess() || responseDTOResponseResult.getData() == null) {
			return ResponseResult.error("查询信用代码信息失败");
		}
		LicenseValidateResponseDTO responseDTO = responseDTOResponseResult.getData();
		if (CollectionUtil.isEmpty(responseDTO.getSuccNo())) {
			return ResponseResult.error("未查询到许可证号相关信息");
		}
		if (responseDTO.getSuccNo().size() != licNoSet.size()) {
			return ResponseResult.error("部分查询许可证号信息失败");
		}
		// 转换返回类
		List<LicNoUnisCIDRespDTO> results = licNoConverter.convertCIDList(responseDTO.getSuccNo());
		return ResponseResult.success(results);
	}

	@Override
	public ResponseResult<String> createCode(GenerateCodeDTO generateCodeDTO) {
		DeviceCodeRequestDTO requestDTO = deviceRequestConverter.convert(generateCodeDTO);
		return generateDeviceCode(requestDTO);
	}

	@Override
	public ResponseResult<String> removeBatchByIds(List<Long> deviceIds) {
//		//筛选出已推送设备
//		LambdaQueryWrapper<VideoEquipment> videoEquipmentLambdaQueryWrapper = new LambdaQueryWrapper<>();
//		videoEquipmentLambdaQueryWrapper.in(VideoEquipment::getId,deviceIds).eq(VideoEquipment::getPushStatus,1)
//			.eq(VideoEquipment::getDeleteStatus,0);
//		List<VideoEquipment> videoEquipmentList = videoEquipmentService.list(videoEquipmentLambdaQueryWrapper);
//		if(videoEquipmentList == null || videoEquipmentList.isEmpty()){
//			return ResponseResult.success("删除三方平台数据成功");
//		}else {
//			deviceIds = videoEquipmentList.stream()
//				.map(VideoEquipment::getId)
//				.collect(Collectors.toList());
//		}
//
//		// 按照id查询实体信息
//		LambdaQueryWrapper<DevicePushMapping> queryWrapper = new LambdaQueryWrapper<>();
//		queryWrapper.in(DevicePushMapping::getInternalDeviceId, deviceIds);
//		List<DevicePushMapping> devicePushMappingList = devicePushMappingMapper.selectList(queryWrapper);
//		// 设备实体类转换为设备基本信息推送请求DTO类
//		List<DeviceDeleteDTO> deleteDTOS = deviceRequestConverter.convertDeleteDTOs(devicePushMappingList);
//		ResponseResult<String> resultR = deleteMonitorDeviceInfo(deleteDTOS);
//		if (!resultResponseResult.isSuccess()) {
//			return ResponseResult.error(resultResponseResult.getMsg());
//		}
//		// 删除平台数据后,取消国标级联
//		ResponseResult<String> res = removeGbCascade(devicePushMappingList);
//		if (!res.isSuccess()) {
//			return ResponseResult.error(res.getMsg());
//		}
		return ResponseResult.success("删除三方平台数据成功");
	}

	@Override
	public ResponseResult<String> pushDeviceInfoBatch(DevicePushReq pushReq) {

		EquipmentCameraEntity entity = null;
		if(pushReq.getData()!=null && pushReq.getData().get(0) !=null) {
			entity = equipmentCameraMapper.selectById(pushReq.getData().get(0).getId());
			if(entity!=null){
			String channel = entity.getChannelId();
			if(!channel.startsWith("43")){
				return ResponseResult.error("通道编号不符合规范");
				}
			}
		}
		// 根据视频中台的通道信息校验
		if(!validateByPlatform(pushReq)) {
			return ResponseResult.error("设备状态错误，请重新同步设备状态");
		}
		// 第一步：校验企业生产经营许可证号-统一社会信用代码
		LicenseCreditCodeCheckDTO checkDTO = new LicenseCreditCodeCheckDTO();
		checkDTO.setCreditCode(pushReq.getUnisCID());
		checkDTO.setLicenseNo(pushReq.getLicNo());
		checkDTO.setEtpsPerson(pushReq.getEtpsPerson());
		List<UserEntity> pushUserList = null;
		if(entity != null && entity.getUserId() != null) {
			UserEntity pushUser = userMapper.getById(entity.getUserId());
			if(pushUser != null) {
				pushUserList = Collections.singletonList(pushUser);
			}
		}
		ResponseResult<LicNoCreditCodeCheckRespDTO> checkResp = checkLicenseCreditCodeBatch(Collections.singletonList(checkDTO), pushUserList);
		if (!checkResp.isSuccess() || checkResp.getData() == null || checkResp.getData().getHasFailedItems()) {
			return ResponseResult.error("生产经营许可证号-信用代码校验失败");
		}

		// 第二步：参数校验
		if (CollectionUtil.isEmpty(pushReq.getData())) {
			return ResponseResult.error("入参数据不允许为空");
		}
		List<DevicePushItem> pushItemList = pushReq.getData();
		// 转换设备为Long列表
		List<Long> deviceIds = pushItemList.stream().map(DevicePushItem::getId).collect(Collectors.toList());
		if (CollectionUtil.isEmpty(deviceIds)) {
			return ResponseResult.error("设备id不允许为空");
		}
		String taskTraceId = "PUSH-" + System.currentTimeMillis() + "-" + pushReq.getLicNo();
		log.info("设备推送任务已提交, taskTraceId: {}, licNo: {}, deviceCount: {}", taskTraceId, pushReq.getLicNo(), deviceIds.size());

		devicePushAsyncTask.executePushTaskAsync(pushReq, taskTraceId);

		return ResponseResult.success("设备推送任务已提交，taskTraceId: " + taskTraceId);
	}

	/**
	 * 根据视频中台查询通道结果校验设备状态
	 * @param pushReq
	 * @return
	 */
	public boolean validateByPlatform(DevicePushReq pushReq) {
		if (CollectionUtil.isEmpty(pushReq.getData())) {
			log.info("入参为空");
			return false;
		}
		// 先查询各个通道id是否已有数据
		List<Long> internalIDs = pushReq.getData().stream().map(DevicePushItem::getId).collect(Collectors.toList());
		if (CollectionUtil.isEmpty(internalIDs)) {
			log.info("入参为空");
			return false;
		}
		List<EquipmentCameraEntity> videoEquipmentList = equipmentCameraMapper.selectBatchIds(internalIDs);
		if (CollectionUtil.isEmpty(videoEquipmentList)) {
			log.info("无设备信息");
			return false;
		}
		Map<Long, String> idChannelIdMap = videoEquipmentList.stream()
			.filter(videoEquipment -> videoEquipment.getId() != null)
			.collect(Collectors.toMap(EquipmentCameraEntity::getId, EquipmentCameraEntity::getChannelId));
		ResponseResult<List<DeviceChannelOld>> infoRepR = getChannelList(videoEquipmentList,"mclz");
		if (!infoRepR.isSuccess() || CollectionUtil.isEmpty(infoRepR.getData())) {
			log.info("视频中台-查询通道信息失败");
			return false;
		}
		Map<String, Integer> channelIdPlatformIdMap = infoRepR.getData().stream()
			.filter(deviceChannelOld -> deviceChannelOld.getChannelId() != null)
			.collect(Collectors.toMap(DeviceChannelOld::getChannelId, DeviceChannelOld::getId));
		for (Long id : internalIDs) {
			if (idChannelIdMap.get(id) == null)
				return false;
			if (channelIdPlatformIdMap.get(idChannelIdMap.get(id)) == null)
				return false;
		}
		return true;
	}

	/**
	 * 处理已推送成功的设备映射数据
	 * @param successPushed 已推送成功的设备映射列表
	 * @param pushReq 推送请求参数
	 * @return 处理后的成功推送列表
	 */
	public List<DevicePushMapping> handleSuccessPushed(List<DevicePushMapping> successPushed, DevicePushReq pushReq) {
		if (CollectionUtil.isEmpty(successPushed)) {
			log.info("许可证号[{}]没有重新推送已推送成功的数据", pushReq.getLicNo());
			return successPushed;
		}

		// 按照设备id分组
		Map<Long, List<DevicePushMapping>> deviceMappingMap = successPushed.stream()
				.collect(Collectors.groupingBy(DevicePushMapping::getInternalDeviceId));

		List<Long> toDeleteIds = new ArrayList<>();

		for (List<DevicePushMapping> mappings : deviceMappingMap.values()) {
			if (CollectionUtil.isEmpty(mappings)) {
				continue;
			}
			// 按ID倒序排列，保留ID最大的
			mappings.sort((m1, m2) -> m2.getId().compareTo(m1.getId()));

			// 其他的加入待删除列表
			for (int i = 1; i < mappings.size(); i++) {
				DevicePushMapping duplicateMapping = mappings.get(i);
				toDeleteIds.add(duplicateMapping.getId());

				try {
					// 1. 先查询国标级联数据是否存在
					// 获取关联的视频设备信息
					EquipmentCameraEntity videoEquipment = equipmentCameraMapper.selectById(duplicateMapping.getInternalDeviceId());
					if (videoEquipment != null && videoEquipment.getChannelId() != null) {
						// 查看是否推送过
						List<DevicePushMapping> pushMappingList = devicePushMappingMapper.selectByInternalBatch(Collections.singleton(duplicateMapping.getInternalDeviceId()));
						if (pushMappingList!=null) {
							// 查看是否推送过
							ResponseResult<String> removeGbRespR = removeGbCascadeApi(pushMappingList);
							if (!removeGbRespR.isSuccess()) {
								log.warn("移除api重复设备映射的国标级联数据失败, 映射ID: {}, 设备ID: {}, 错误: {}",
										duplicateMapping.getId(), duplicateMapping.getInternalDeviceId(), removeGbRespR.getMessage());
							} else {
								log.info("成功移除api重复设备映射的国标级联数据, 映射ID: {}, 设备ID: {}",
										duplicateMapping.getId(), duplicateMapping.getInternalDeviceId());
							}
							ResponseResult<String> removeGbRespMclz = removeGbCascadeMclz(pushMappingList);
							if (!removeGbRespMclz.isSuccess()) {
								log.warn("移除Mclz重复设备映射的国标级联数据失败, 映射ID: {}, 设备ID: {}, 错误: {}",
										duplicateMapping.getId(), duplicateMapping.getInternalDeviceId(), removeGbRespR.getMessage());
							} else {
								log.info("成功移除Mclz重复设备映射的国标级联数据, 映射ID: {}, 设备ID: {}",
										duplicateMapping.getId(), duplicateMapping.getInternalDeviceId());
							}
						} else {
							log.debug("设备映射的国标级联数据在视频中台不存在, 映射ID: {}, 设备ID: {}",
									duplicateMapping.getId(), duplicateMapping.getInternalDeviceId());
						}
					}
				} catch (Exception e) {
					log.error("处理重复设备映射的国标级联数据时发生异常, 映射ID: {}", duplicateMapping.getId(), e);
				}
			}
		}
		// 批量删除重复记录
		if (CollectionUtil.isNotEmpty(toDeleteIds)) {
			devicePushMappingService.deleteBatchIdsWithRemark(toDeleteIds, "清理重复的成功映射记录");
			log.info("清理重复的成功映射记录[{}]条", toDeleteIds.size());
		}
		log.info("许可证号[{}]推送成功设备数据[{}]条", pushReq.getLicNo(), successPushed.size());

		// 返回处理后（去重但保留最新）的映射列表
		List<DevicePushMapping> processedList = new ArrayList<>();
		for (List<DevicePushMapping> mappings : deviceMappingMap.values()) {
			if (CollectionUtil.isNotEmpty(mappings)) {
				// 按ID倒序排列，保留ID最大的
				mappings.sort((m1, m2) -> m2.getId().compareTo(m1.getId()));
				DevicePushMapping latestMapping = mappings.get(0);
				// 更新许可证号到最新的映射记录
				latestMapping.setLicNo(pushReq.getLicNo());
				latestMapping.setUpdateTime(new Date());
				devicePushMappingMapper.updateById(latestMapping);
				processedList.add(latestMapping);
			}
		}
		return processedList;
	}

	@Override
	public ResponseResult<String> handleReadyToPush(List<DevicePushMapping> readyToPush) {
		for (DevicePushMapping devicePushMapping : readyToPush) {
			String originChannelId = devicePushMapping.getPlatformChannelId();
			if(devicePushMapping.getCustomize()==null||!devicePushMapping.getCustomize()){
				// 调用生成编码接口
				try {
					// 1. 构建请求DTO（保持原有业务参数赋值，精简无冗余）
					GenerateCodeRequestDTO requestDTO = new GenerateCodeRequestDTO();
					requestDTO.setPlatformCode(1);
					requestDTO.setChannelId(originChannelId);
					//设备类型编码(118-NVR, 131-摄像机, 132-网络摄像机)
					requestDTO.setDeviceTypeCode("131");
					if(devicePushMapping.getInternalDeviceId()!=null){
						EquipmentCameraEntity entity = equipmentCameraService.getById(devicePushMapping.getInternalDeviceId());
						if (entity.getType()!=null && entity.getType().equals("NVR")){
							requestDTO.setDeviceTypeCode("118");
						}
					}
					requestDTO.setLicNo(devicePushMapping.getLicNo());

					// 2. 构建请求头（链式调用简化，合并赋值，减少临时变量冗余）
					HttpEntity<GenerateCodeRequestDTO> entity = new HttpEntity<>(
							requestDTO,
							new HttpHeaders() {{
								setContentType(MediaType.APPLICATION_JSON);
								set("Authorization", "Bearer " + apiAuthServiceImpl.getAccessToken());							}}
					);

					// 3. 调用接口（简化泛型引用书写，保持核心参数不变）
					ResponseEntity<ResponseResult<GenerateCodeResponseDTO>> response = restTemplate.exchange(
							generateCodeUrl,
							HttpMethod.POST,
							entity,
							new ParameterizedTypeReference<ResponseResult<GenerateCodeResponseDTO>>() {}
					);

					// 4. 响应校验与赋值（合并条件判断，精简逻辑，保留核心业务）
					if (response.getStatusCode().is2xxSuccessful()
							&& response.getBody() != null
							&& response.getBody().isSuccess()) {
						GenerateCodeResponseDTO responseData = response.getBody().getData();
						// 核心赋值+更新操作
						devicePushMapping.setPlatformChannelId(responseData.getPlatformChannelId());
						devicePushMapping.setUpdateTime(new Date());
						devicePushMapping.setCustomize(true);
						devicePushMappingService.updateById(devicePushMapping);

						log.info("生成编码成功, deviceId: {}, platformChannelId: {}",
								devicePushMapping.getInternalDeviceId(), responseData.getPlatformChannelId());
					} else {
						String errorMsg = response.getBody() != null ? response.getBody().getMessage() : "未知错误";
						log.error("生成编码失败, deviceId: {}, 错误信息: {}",
								devicePushMapping.getInternalDeviceId(), errorMsg);
						return ResponseResult.error("生成编码失败: " + errorMsg);
					}
				}catch (Exception e) {
					log.error("调用生成编码接口异常, deviceId: {}, error: {}",
							devicePushMapping.getInternalDeviceId(), e.getMessage(), e);
					return ResponseResult.error("调用生成编码接口异常: " + e.getMessage());
				}
				devicePushMapping.setUpdateTime(new Date());
				devicePushMappingService.updateById(devicePushMapping);
			}
		}
		return ResponseResult.success("生成映射编码成功");
	}

	/**
	 * 处理推送失败的数据
	 * <b>设备无关联企业信息,直接返回错误信息</b>
	 * <p>重新分配不重复的通道编码</p>
	 * <p>重新设置通道的前6位行政编码</p>
	 *
	 * @param failedOrNotPushed 推送失败的映射数据
	 * @param pushReq
	 * @return
	 */
	public ResponseResult<String> handleFailed(List<DevicePushMapping> failedOrNotPushed, DevicePushReq pushReq) {
		if (CollectionUtil.isEmpty(failedOrNotPushed)) {
			log.info("没有推送失败的数据");
			return ResponseResult.success("无推送失败数据");
		}
		// 按照设备id分组
		Map<Long, List<DevicePushMapping>> deviceMappingMap = failedOrNotPushed.stream()
			.collect(Collectors.groupingBy(DevicePushMapping::getInternalDeviceId));

		List<DevicePushMapping> toProcess = new ArrayList<>();
		List<Long> toDeleteIds = new ArrayList<>();

		for (List<DevicePushMapping> mappings : deviceMappingMap.values()) {
			if (CollectionUtil.isEmpty(mappings)) {
				continue;
			}
			// 按ID倒序排列，保留ID最大的
			mappings.sort((m1, m2) -> m2.getId().compareTo(m1.getId()));

			// 加入待处理列表（取第一个）
			toProcess.add(mappings.get(0));

			// 其他的加入待删除列表
			for (int i = 1; i < mappings.size(); i++) {
				toDeleteIds.add(mappings.get(i).getId());
			}
		}
		// 批量删除重复记录
		if (CollectionUtil.isNotEmpty(toDeleteIds)) {
			devicePushMappingMapper.deleteBatchIds(toDeleteIds);
			log.info("清理重复的失败映射记录[{}]条", toDeleteIds.size());
		}
		for (DevicePushMapping devicePushMapping : toProcess) {
			// 更新许可证号到映射记录
			devicePushMapping.setLicNo(pushReq.getLicNo());
			devicePushMapping.setUpdateTime(new Date());

			// 地区编码不以43开头
			if (!devicePushMapping.getPlatformChannelId().startsWith("43")) {
//				// 直接使用设备对应企业的区县编码
//				String countyCode = equipmentCameraMapper.getCountyCodeByDeviceId(devicePushMapping.getInternalDeviceId());
//				if (StringUtils.isEmpty(countyCode)) {
//					log.info("设备id: {} 无相关企业信息!", devicePushMapping.getInternalDeviceId());
//					return ResponseResult.error("生成映射编码失败：设备通道编码[" + devicePushMapping.getPlatformChannelId() + "]不符合国标规范！");
//				}
//				String afterChannelId = countyCode + devicePushMapping.getPlatformChannelId().substring(6);
//				log.info("为映射记录[{}]更正行政编码,更正前通道编码 {} 更正后通道编码 {}",
//					devicePushMapping.getId(), devicePushMapping.getPlatformChannelId(), afterChannelId);
//
//				// 更新内存中的通道编码
//				devicePushMapping.setPlatformChannelId(countyCode + devicePushMapping.getPlatformChannelId().substring(6));
//
//				int updated = devicePushMappingMapper.updateById(devicePushMapping);
//				if (updated > 0) {
//					log.info("映射记录[{}]更正行政编码成功", devicePushMapping.getId());
//				}
			}
			// 网络标识符错误
			if (!"7".equals(devicePushMapping.getPlatformChannelId().substring(13, 14))) {
				StringBuilder stringBuilder = new StringBuilder(devicePushMapping.getPlatformChannelId());
				stringBuilder.replace(13, 14, "7");

				devicePushMapping.setPlatformChannelId(stringBuilder.toString());

				int updated = devicePushMappingMapper.updateById(devicePushMapping);
				if (updated > 0) {
					log.info("映射记录[{}]更正网络标识成功", devicePushMapping.getId());
				}
			}

			// 接入来源编码和行业编码固定
			String subStr = devicePushMapping.getPlatformChannelId().substring(6, 10);
			if (!"0315".equals(subStr)) {
				log.info("映射记录[{}]更正接入来源编码和行业编码", devicePushMapping.getId());
				String after = devicePushMapping.getPlatformChannelId().substring(0, 6) + "0315" + devicePushMapping.getPlatformChannelId().substring(10);
				devicePushMapping.setPlatformChannelId(after);
				int updated = devicePushMappingMapper.updateById(devicePushMapping);
				if (updated > 0) {
					log.info("映射记录[{}]更正接入来源编码和行业编码成功", devicePushMapping.getId());
				}
			}

			// 20位编码,后6位为序列号
			String prefix = devicePushMapping.getPlatformChannelId().substring(0,14);

			// 使用分布式锁确保通道编码唯一性
			ReentrantLock lock = getLock("channel_prefix_lock:" + prefix);
			try {
				// 获取锁，最多等待10秒，锁自动释放时间为30秒
				if (lock.tryLock(10,TimeUnit.SECONDS)) {
					// 起始序列号,避免多次DB, 推送失败默认当前通道编号重复,跳过自身的通道编号
					int serialNo = Integer.parseInt(devicePushMapping.getPlatformChannelId().substring(14)) + 1;
					String channelId;
					do {
						// 生成后六位序列号
						String suffix = EscapeUtil.padNumberWithZeros(serialNo, 6);
						channelId = prefix + suffix;
						serialNo++;
						devicePushMapping.setPlatformChannelId(channelId);
					} while (!devicePushMappingMapper.checkUnique(devicePushMapping));

					if(channelId.equals(devicePushMapping.getPlatformChannelId())){
						log.info("映射记录[{}]映射通道编号[{}]已唯一,跳过更新", devicePushMapping.getId(), devicePushMapping.getPlatformChannelId());
						continue;
					}

					log.info("为映射记录[{}]重新生成映射编码,生成前 {} 生成后 {}", devicePushMapping.getId(), devicePushMapping.getPlatformChannelId(), channelId);
					devicePushMapping.setPlatformChannelId(channelId);

					int generated = devicePushMappingMapper.updateById(devicePushMapping);
					if (generated > 0) {
						log.info("映射记录[{}]重新生成映射编码成功", devicePushMapping.getId());
					}
				} else {
					log.error("获取分布式锁失败，无法生成唯一通道编码，前缀: {}", prefix);
					return ResponseResult.error("生成映射编码失败：无法获取分布式锁");
				}
			} catch (InterruptedException e) {
				log.error("获取分布式锁被中断，前缀: {}", prefix, e);
				Thread.currentThread().interrupt();
				return ResponseResult.error("生成映射编码失败：线程被中断");
			} finally {
				// 确保锁被释放
				if (lock.isHeldByCurrentThread()) {
					lock.unlock();
				}
			}
		}
		return ResponseResult.success("生成映射编码成功");
	}

	/**
	 * 转换为推送省市场监督局的请求参数
	 * @param pushReq MCLZ平台的推送请求入参
	 * @param allMappings 所有设备映射数据
	 * @return 推送省市场监督局的请求参数
	 */
	public List<DeviceRequestDTO> handleAllMappings(DevicePushReq pushReq, List<DevicePushMapping> allMappings) {
		List<Long> internalDeviceId = allMappings.stream().map(DevicePushMapping::getInternalDeviceId).collect(Collectors.toList());
		List<EquipmentCameraEntity> videoEquipments = equipmentCameraMapper.selectBatchIds(internalDeviceId);
		if (CollectionUtil.isEmpty(videoEquipments)) {
			log.info("[handleAllMappings]设备映射数据-未找到设备数据");
			return null;
		}
		// 监控设备id-关键监控环节 Map
		Map<Long, String> monitorMap = pushReq.getData().stream().collect(Collectors.toMap(
			DevicePushItem::getId,
			DevicePushItem::getMonitorName
		));
		Map<Long, EquipmentCameraEntity> videoEquipmentMap = videoEquipments.stream().collect(Collectors.toMap(
				EquipmentCameraEntity::getId,
			Function.identity()
		));
		return deviceRequestConverter.convertRequestDTOsByMapping(allMappings, pushReq, monitorMap, videoEquipmentMap);
	}

	/**
	 * 筛选出不符合省市场监督局的通道编码规范的数据
	 * @param videoEquipments 设备实体列表
	 * @return
	 */
	private List<EquipmentCameraEntity> filterOldEquipments(List<EquipmentCameraEntity> videoEquipments) {
		if (CollectionUtil.isEmpty(videoEquipments)) {
			return Collections.emptyList();
		}
		List<EquipmentCameraEntity> oldList = new ArrayList<>();
		for (EquipmentCameraEntity videoEquipment : videoEquipments) {
			if (StringUtils.isEmpty(videoEquipment.getChannelId())) {
				oldList.add(videoEquipment);
			}
			String channelId = videoEquipment.getChannelId();
			if (channelId.length() != 20) {
				oldList.add(videoEquipment);
			}
			// 行业编码 第9位第10位
			String industryCode = channelId.substring(8, 2);
			if (!Objects.equals(industryCode, "15")) {
				oldList.add(videoEquipment);
			}
			// 类型编码 第11位-第13位
			String typeCode = videoEquipment.getChannelId().substring(10, 3);
			if (!TypeCodeEnum.isValidCode(typeCode)) {
				oldList.add(videoEquipment);
			}
			// 网络标识 固定为 7
			char netChar = videoEquipment.getChannelId().charAt(13);
			if (netChar != '7') {
				oldList.add(videoEquipment);
			}
		}
		return oldList;
	}

	@Override
	public ResponseResult<String> deleteDeviceInfoBatch(DeviceDeleteReq deleteReq, String pushType) {
        return deleteDeviceInfoBatch(deleteReq, pushType, Runnable::run);
    }

    @Override
    public ResponseResult<String> deleteDeviceInfoBatch(DeviceDeleteReq deleteReq, String pushType,
                                                       java.util.function.Consumer<Runnable> localTransaction) {
		if (deleteReq == null || CollectionUtil.isEmpty(deleteReq.getIds())) {
			return ResponseResult.error("入参不允许为空!");
		}
		// 筛选出已推送设备
		LambdaQueryWrapper<EquipmentCameraEntity> videoEquipmentLambdaQueryWrapper = new LambdaQueryWrapper<>();
		videoEquipmentLambdaQueryWrapper.in(EquipmentCameraEntity::getId, deleteReq.getIds())
			.eq(EquipmentCameraEntity::getPushStatus,PushStatusEnum.PUSHED.getCode())
			.eq(EquipmentCameraEntity::getDeleteStatus,0);
		List<EquipmentCameraEntity> videoEquipmentList = equipmentCameraService.list(videoEquipmentLambdaQueryWrapper);
		if(videoEquipmentList == null || videoEquipmentList.isEmpty()){
            localTransaction.accept(() -> {});
			return ResponseResult.success("删除三方平台数据成功");
		}else {
			deleteReq.setIds(videoEquipmentList.stream()
				.map(EquipmentCameraEntity::getId)
				.collect(Collectors.toList()));
		}
		List<DevicePushMapping> pushMappingList = devicePushMappingMapper.selectByInternalBatch(deleteReq.getIds());
		//调用明厨接口删除设备映射编号
		if(pushMappingList!=null && pushMappingList.size()>0){
			DevicePushMapping devicePushMapping = pushMappingList.get(0);
			try {
				// 1. 构建请求DTO（保持原有业务参数赋值，精简无冗余）
				DeleteCodeRequestDTO requestDTO = new DeleteCodeRequestDTO();
				requestDTO.setPlatformCode(1);
				requestDTO.setPlatformChannelId(devicePushMapping.getPlatformChannelId());
				// 2. 构建请求头（链式调用简化，合并赋值，减少临时变量冗余）
				HttpEntity<DeleteCodeRequestDTO> entity = new HttpEntity<>(
						requestDTO,
						new HttpHeaders() {{
							setContentType(MediaType.APPLICATION_JSON);
							set("Authorization", "Bearer " + apiAuthServiceImpl.getAccessToken());							}}
				);

				// 3. 调用接口（简化泛型引用书写，保持核心参数不变）
				ResponseEntity<ResponseResult<Object>> response = restTemplate.exchange(
						deleteCodeUrl,
						HttpMethod.POST,
						entity,
						new ParameterizedTypeReference<ResponseResult<Object>>() {}
				);
				// 4. 响应校验与赋值（合并条件判断，精简逻辑，保留核心业务）
				if (response.getStatusCode().is2xxSuccessful()
						&& response.getBody() != null
						&& response.getBody().isSuccess()) {
					log.info("删除编码成功, deviceId: {}",
							devicePushMapping.getInternalDeviceId());
				} else {
					String errorMsg = response.getBody() != null ? response.getBody().getMessage() : "未知错误";
					log.error("删除编码失败, deviceId: {}, 错误信息: {}",
							devicePushMapping.getInternalDeviceId(), errorMsg);
//					return ResponseResult.error("删除编码失败: " + errorMsg);
				}
			}catch (Exception e) {
				log.error("调用删除编码接口异常, deviceId: {}, error: {}",devicePushMapping.getInternalDeviceId()
						, e.getMessage(), e);
				//这个应该也不能阻塞业务
//				return ResponseResult.error("调用删除编码接口异常: " + e.getMessage());
			}
		}
		if (CollectionUtil.isNotEmpty(pushMappingList)) {
			List<DeviceDeleteDTO> deleteDTOS = deviceRequestConverter.convertDeleteDTOs(pushMappingList);
			//市监局接口取消推送
			ResponseResult<String> delRespR = deleteMonitorDeviceInfo(deleteDTOS);
			// 取消国标级联
			ResponseResult<String> removeGbRespApi = removeGbCascade(pushMappingList,apiCatalogId, apiPlatformId, "api");
			if (!removeGbRespApi.isSuccess()) { // 国标级联不能阻塞业务
				log.info("取消api国标级联失败: {}", removeGbRespApi.getMessage());
			}
			ResponseResult<String> removeGbRespMclz = removeGbCascade(pushMappingList,mclzCatalogId, mclzPlatformId,"mclz");
			if (!removeGbRespMclz.isSuccess()) { // 国标级联不能阻塞业务
				log.info("取消mclz国标级联失败: {}", removeGbRespMclz.getMessage());
			}
			// 平台数据删除失败直接返回错误信息
			if (!delRespR.isSuccess()) {
				pushMappingList.forEach(devicePushMapping -> devicePushMapping.setPushStatus(PushStatusEnum.DELETE_FAILED.getCode()));
				boolean updated = devicePushMappingService.updateBatchById(pushMappingList);
				if (updated) log.info("映射设备数据删除失败[{}]条", pushMappingList.size());
				return delRespR;
			}
		}
        // 外部请求已经结束；旧入口立即执行，P08入口由资源服务合并本地事务。
        localTransaction.accept(() -> {
            if (CollectionUtil.isNotEmpty(pushMappingList)) {
                List<Long> pushIds = pushMappingList.stream().map(DevicePushMapping::getId).collect(Collectors.toList());
                int pushDeleted = devicePushMappingMapper.deleteBatchIds(pushIds);
                log.info("逻辑删除映射数据[{}]条", pushDeleted);
                equipmentCameraService.updatePushStatusByIds(deleteReq.getIds(), PushStatusEnum.NOT_PUSHED.getCode());
            }
        });
		return ResponseResult.success("取消推送设备数据成功");
	}

	@Override
	public ResponseResult<String> addGbCascade(List<DevicePushMapping> devicePushMappingList, DevicePushReq pushReq, String catalogId, String platformId, String pushType) {
		if (CollectionUtil.isEmpty(devicePushMappingList)) {
			return ResponseResult.error("设备数据不允许为空");
		}
		// 先查询各个通道id是否已有数据
		List<Long> internalIDs = devicePushMappingList.stream().map(DevicePushMapping::getInternalDeviceId).collect(Collectors.toList());
		if (CollectionUtil.isEmpty(internalIDs)) {
			return ResponseResult.error("设备数据不允许为空");
		}
		List<EquipmentCameraEntity> videoEquipmentList = equipmentCameraMapper.selectBatchIds(internalIDs);
		if (CollectionUtil.isEmpty(videoEquipmentList)) {
			return ResponseResult.error("设备数据不允许为空");
		}
		List<String> channelIds = videoEquipmentList.stream().map(EquipmentCameraEntity::getChannelId).collect(Collectors.toList());
		// 查询是否有级联信息
		ResponseResult<List<DeviceInfoDTO>> deviceInfoRespResponseResult = getGBChannelList(channelIds, pushType);
		if (!deviceInfoRespResponseResult.isSuccess()) {
			return ResponseResult.error("视频中台-查询国标级联信息失败");
		}
//		if (CollectionUtil.isNotEmpty(deviceInfoRespResponseResult.getData())) {
//			// 取消国标级联	前面有处理逻辑
//			ResponseResult<String> removeGbRespApi = removeGbCascade(devicePushMappingList,catalogId, platformId, pushType);
//			if (!removeGbRespApi.isSuccess()) return ResponseResult.error(removeGbRespApi.getMessage());
//		}
		//这里获取设备的id
		ResponseResult<List<DeviceChannelOld>> infoRepResponseResult =  getChannelList(videoEquipmentList, pushType);
		if (!infoRepResponseResult.isSuccess()) {
			return ResponseResult.error("视频中台-查询通道信息失败");
		}
		List<DeviceChannelOld> deviceInfoDTOS = infoRepResponseResult.getData();
		// 通道id-视频中台id Map
		Map<String, Integer> channelIdMap = deviceInfoDTOS.stream().collect(Collectors.toMap(
			DeviceChannelOld::getChannelId, DeviceChannelOld::getId
		));
		// 推送成功的数据转换为新增级联请求的入参
		EquipmentPushPO pushPO = new EquipmentPushPO();
		pushPO.setCatalogId(catalogId);
		pushPO.setPlatformId(platformId);
		pushPO.setChannelReduces(deviceRequestConverter.convertReduceInfos(videoEquipmentList, channelIdMap, devicePushMappingList,pushType));
		try (Response response = videoPlatformComponent.equipmentPush(pushPO, pushType)){
			if (response.isSuccessful()) {
				logger.info("视频中台-添加国标级联请求成功");
				return ResponseResult.success("添加国标级联成功");
			}
		} catch (Exception e) {
			logger.error("视频中台-添加国标级联请求异常: {}", e.getMessage());
		}
		return ResponseResult.error("添加国标级联失败");
	}

	/**
	 * 直接根据国标级联的查询结果,删除国标级联信息
	 *
	 * @param data 国标级联的查询结果
	 * @param pushType 推送类型
	 * @return
	 */
	private ResponseResult<String> removeGbCascadeByResp(List<DeviceInfoDTO> data,String catalogId, String platformId, String pushType) {
		if (CollectionUtil.isEmpty(data)) {
			return ResponseResult.error("数据不允许为空");
		}
		// 推送成功的数据转换为取消级联请求的入参
		EquipmentPushPO pushPO = new EquipmentPushPO();
		pushPO.setCatalogId(catalogId);
		pushPO.setPlatformId(platformId);
		// 删除时只需要平台id和记录的Id即可
		pushPO.setChannelReduces(deviceRequestConverter.convertReduceInfosByResp(data));
		try (Response response = videoPlatformComponent.cancelEquipmentPush(pushPO, pushType)){
			if (response.isSuccessful()) {
				logger.info("视频中台-取消国标级联请求成功");
				return ResponseResult.success("取消国标级联成功");
			}
		} catch (Exception e) {
			logger.error("视频中台-取消国标级联请求异常: {}", e.getMessage());
		}
		return ResponseResult.error("取消国标级联失败");
	}


	public ResponseResult<String> removeGbCascadeMclz(List<DevicePushMapping> devicePushMappingList) {
		return removeGbCascade(devicePushMappingList,mclzCatalogId,mclzPlatformId, "mclz");
	}
	public ResponseResult<String> removeGbCascadeApi(List<DevicePushMapping> devicePushMappingList) {
		return removeGbCascade(devicePushMappingList,apiCatalogId,apiPlatformId, "api");
	}

	@Override
	public ResponseResult<String> removeGbCascade(List<DevicePushMapping> devicePushMappingList,String catalogId, String platformId, String pushType) {
		if (CollectionUtil.isEmpty(devicePushMappingList)) {
			return ResponseResult.error("设备数据不允许为空");
		}
		List<Long> internalIDs = devicePushMappingList.stream().map(DevicePushMapping::getInternalDeviceId).collect(Collectors.toList());
		if (CollectionUtil.isEmpty(internalIDs)) {
			return ResponseResult.error("设备数据不允许为空");
		}
		List<EquipmentCameraEntity> videoEquipmentList = equipmentCameraMapper.selectBatchIds(internalIDs);
		if (CollectionUtil.isEmpty(videoEquipmentList)) {
			return ResponseResult.error("设备数据不允许为空");
		}
		// 推送成功的数据转换为取消级联请求的入参
		EquipmentPushPO pushPO = new EquipmentPushPO();
		// 先查询各个通道id是否已有数据
		ResponseResult<List<DeviceChannelOld>> infoRepResponseResult = getChannelList(videoEquipmentList, pushType);
		if (!infoRepResponseResult.isSuccess()) {
			return ResponseResult.error("视频中台-查询通道信息失败");
		}
		List<DeviceChannelOld> deviceInfoDTOS = infoRepResponseResult.getData();
		// 通道编码-视频中台id Map
		Map<String, Integer> channelIdMap = deviceInfoDTOS.stream().collect(Collectors.toMap(
			DeviceChannelOld::getChannelId, DeviceChannelOld::getId,
			(exist, replace) -> replace
		));
		pushPO.setPlatformId(platformId);
		pushPO.setChannelReduces(deviceRequestConverter.convertReduceInfos(videoEquipmentList, channelIdMap, devicePushMappingList,pushType));
		try (Response response = videoPlatformComponent.cancelEquipmentPush(pushPO, pushType)){
			if (response.isSuccessful()) {
				logger.info("视频中台-取消国标级联请求成功");
				return ResponseResult.success("取消国标级联成功");
			}
		} catch (Exception e) {
			logger.error("视频中台-取消国标级联请求异常: {}", e.getMessage());
		}
		return ResponseResult.error("取消国标级联失败");
	}

	/**
	 * 获取视频中台通道列表（默认平台）
	 * @param equipmentList 设备信息列表
	 * @return 通道信息列表
	 */
	public ResponseResult<List<DeviceChannelOld>> getChannelList(List<EquipmentCameraEntity> equipmentList) {
		return getChannelList(equipmentList, null);
	}

	@Override
	public ResponseResult<List<DeviceChannelOld>> getChannelList(List<EquipmentCameraEntity> equipmentList, String pushType) {
		if (CollectionUtil.isEmpty(equipmentList)) {
			return ResponseResult.error("设备信息不允许为空");
		}
		List<DeviceChannelOld> deviceChannelOldList = new ArrayList<>();
		for (EquipmentCameraEntity equipment : equipmentList) {
			Response response = videoPlatformComponent.channelsListUri(equipment.getDeviceId(), equipment.getChannelId(), 1, 10, pushType);
			if (response.isSuccessful()) {
				try {
					log.info("查询视频中台-设备id[{}]通道id[{}]数据成功", equipment.getDeviceId(), equipment.getChannelId());
					JSONObject jsonObject = JSONObject.parseObject(response.body().string());
					response.close();
					int jsonLen = jsonObject.getJSONObject("data").getInteger("size");

					if (jsonLen > 0) {
						TypeReference<List<DeviceChannelOld>> typeReference = new TypeReference<List<DeviceChannelOld>>() {};
						JSONArray dataList = jsonObject.getJSONObject("data").getJSONArray("list");
						log.info(dataList.toJSONString());
						List<DeviceChannelOld> parsedData = new ObjectMapper().readValue(dataList.toString(), typeReference);
						log.info("查询视频中台-设备id[{}]通道id[{}]数据解析结果: {}",
							equipment.getDeviceId(), equipment.getChannelId(), parsedData);
						deviceChannelOldList.addAll(parsedData);
					}
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
		// NVR设备存在多个通道,按照ID去重记录
		deviceChannelOldList = deviceChannelOldList.stream()
			.collect(Collectors.collectingAndThen(
				Collectors.toMap(DeviceChannelOld::getId, Function.identity(), (u1, u2) -> u1),
				map -> new ArrayList<>(map.values())
			));
		return ResponseResult.success(deviceChannelOldList);
	}

	/**
	 * 获取视频中台通道列表（默认平台）
	 * @param channelIds 通道编码列表
	 * @return 通道信息列表
	 */
	public ResponseResult<List<DeviceInfoDTO>> getGBChannelListMclz(List<String> channelIds) {
		return getGBChannelList(channelIds, "mclz");
	}
	public ResponseResult<List<DeviceInfoDTO>> getGBChannelListApi(List<String> channelIds) {
		return getGBChannelList(channelIds, "api");
	}

	@Override
	public ResponseResult<List<DeviceInfoDTO>> getGBChannelList(List<String> channelIds, String pushType) {
		if (CollectionUtil.isEmpty(channelIds)) {
			return ResponseResult.error("通道编码不允许为空");
		}
		String platFormId;
		if(!"mclz".equals(pushType)){
			platFormId = apiPlatformId;
		}else {
			platFormId = mclzPlatformId;
		}
		List<DeviceInfoDTO> deviceInfoDTOList = new ArrayList<>();
		for (String channelId : channelIds) {
			Response response = videoPlatformComponent.getChannelListGB(platFormId, channelId, pushType);
			if (response.isSuccessful()) {
				try {
					log.info("查询视频中台-平台id[{}]通道id[{}]数据成功", platFormId, channelId);
					TypeReference<VideoPlatformRespDTO> typeReference = new TypeReference<VideoPlatformRespDTO>() {};
					VideoPlatformRespDTO parsedData = new ObjectMapper().readValue(response.body().string(), typeReference);
					log.info("解析结果: {}", parsedData);
					deviceInfoDTOList.addAll(parsedData.getData().getList());
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
		return ResponseResult.success(deviceInfoDTOList);
	}

	/**
	 * 构建 设备表id-设备名称Map
	 * @param devicePushReq
	 * @return
	 */
	private Map<Long, String> buildEquipmentMap(DevicePushReq devicePushReq) {
		Map<Long, String> equipmentMap = new HashMap<>();
		if (CollectionUtil.isEmpty(devicePushReq.getData())) {
			return equipmentMap;
		}
		List<Long> ids = devicePushReq.getData().stream().map(DevicePushItem::getId).collect(Collectors.toList());
		List<EquipmentCameraEntity> videoEquipments = equipmentCameraMapper.selectBatchIds(ids);
		for (EquipmentCameraEntity videoEquipment : videoEquipments) { // 默认使用设备表的设备名称
			equipmentMap.put(videoEquipment.getId(), videoEquipment.getName());
		}
		if (CollectionUtil.isNotEmpty(devicePushReq.getData())) {
			for (DevicePushItem dp : devicePushReq.getData()) { // 优先使用入参时填写的设备名称
				equipmentMap.put(dp.getId(), dp.getDeviceName());
			}
		}
		return equipmentMap;
	}

	@Override
	public ResponseResult<String> addOrUpdateMonitorDeviceActionInfo(List<DeviceActionInfoDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("实时视频通话信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEVICE_ACTION_INFO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_DEVICE_ACTION_INFO,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("实时视频通话信息添加/更新成功");
				} else {
					return ResponseResult.error("实时视频通话信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<DeviceActionInfoDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DeviceActionInfoDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEVICE_ACTION_INFO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_DEVICE_ACTION_INFO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("实时视频通话信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("实时视频通话信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新实时视频通话信息时出错", e);
			return ResponseResult.error("实时视频通话信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteMonitorDeviceActionInfo(List<DeviceActionInfoDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("实时视频通话信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_DEVICE_ACTION_INFO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_DEVICE_ACTION_INFO,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("实时视频通话信息删除成功");
				} else {
					return ResponseResult.error("实时视频通话信息删除失败");
				}
			} else {
				// 分批处理
				List<List<DeviceActionInfoDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DeviceActionInfoDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_DEVICE_ACTION_INFO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_DEVICE_ACTION_INFO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("实时视频通话信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除实时视频通话信息时出错", e);
			return ResponseResult.error("实时视频通话信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateMonitorDeviceReplay(List<DeviceReplayInfoDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("视频回放信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEVICE_REPLAY);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_DEVICE_REPLAY,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("视频回放信息添加/更新成功");
				} else {
					return ResponseResult.error("视频回放信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<DeviceReplayInfoDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DeviceReplayInfoDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEVICE_REPLAY);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_DEVICE_REPLAY,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("视频回放信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("视频回放信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新视频回放信息时出错", e);
			return ResponseResult.error("视频回放信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteMonitorDeviceReplay(List<DeviceReplayInfoDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("视频回放信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_DEVICE_REPLAY);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_DEVICE_REPLAY,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("视频回放信息删除成功");
				} else {
					return ResponseResult.error("视频回放信息删除失败");
				}
			} else {
				// 分批处理
				List<List<DeviceReplayInfoDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DeviceReplayInfoDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_DEVICE_REPLAY);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_DEVICE_REPLAY,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("视频回放信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除视频回放信息时出错", e);
			return ResponseResult.error("视频回放信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateRiskIdentityInfo(List<RiskIdentityInfoDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("违规识别信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_IDENTITY_INFO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_RISK_IDENTITY_INFO,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规识别信息添加/更新成功");
				} else {
					return ResponseResult.error("违规识别信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<RiskIdentityInfoDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskIdentityInfoDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_IDENTITY_INFO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_RISK_IDENTITY_INFO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("违规识别信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("违规识别信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新违规识别信息时出错", e);
			return ResponseResult.error("违规识别信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteRiskIdentityInfo(List<RiskIdentityInfoDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("违规识别信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_IDENTITY_INFO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_RISK_IDENTITY_INFO,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规识别信息删除成功");
				} else {
					return ResponseResult.error("违规识别信息删除失败");
				}
			} else {
				// 分批处理
				List<List<RiskIdentityInfoDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskIdentityInfoDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_IDENTITY_INFO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_RISK_IDENTITY_INFO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("违规识别信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除违规识别信息时出错", e);
			return ResponseResult.error("违规识别信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateRiskFilePic(List<RiskFilePicDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("违规识别图片证据文件信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_FILE_PIC);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_RISK_FILE_PIC,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规识别图片证据文件信息添加/更新成功");
				} else {
					return ResponseResult.error("违规识别图片证据文件信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<RiskFilePicDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskFilePicDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_FILE_PIC);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_RISK_FILE_PIC,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("违规识别图片证据文件信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("违规识别图片证据文件信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新违规识别图片证据文件信息时出错", e);
			return ResponseResult.error("违规识别图片证据文件信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteRiskFilePic(List<RiskFilePicDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("违规识别图片证据文件信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_FILE_PIC);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_RISK_FILE_PIC,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规识别图片证据文件信息删除成功");
				} else {
					return ResponseResult.error("违规识别图片证据文件信息删除失败");
				}
			} else {
				// 分批处理
				List<List<RiskFilePicDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskFilePicDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_FILE_PIC);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_RISK_FILE_PIC,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("违规识别图片证据文件信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除违规识别图片证据文件信息时出错", e);
			return ResponseResult.error("违规识别图片证据文件信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateRiskFileVideo(List<RiskFileVideoDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("违规识别视频证据文件信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_FILE_VIDEO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_RISK_FILE_VIDEO,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规识别视频证据文件信息添加/更新成功");
				} else {
					return ResponseResult.error("违规识别视频证据文件信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<RiskFileVideoDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskFileVideoDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_FILE_VIDEO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_RISK_FILE_VIDEO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("违规识别视频证据文件信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("违规识别视频证据文件信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新违规识别视频证据文件信息时出错", e);
			return ResponseResult.error("违规识别视频证据文件信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteRiskFileVideo(List<RiskFileVideoDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("违规识别视频证据文件信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_FILE_VIDEO);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_RISK_FILE_VIDEO,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规识别视频证据文件信息删除成功");
				} else {
					return ResponseResult.error("违规识别视频证据文件信息删除失败");
				}
			} else {
				// 分批处理
				List<List<RiskFileVideoDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskFileVideoDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_FILE_VIDEO);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_RISK_FILE_VIDEO,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("违规识别视频证据文件信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除违规识别视频证据文件信息时出错", e);
			return ResponseResult.error("违规识别视频证据文件信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateRiskFileHandle(List<RiskFileHandleDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("违规处理证明文件信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_FILE_HANDLE);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_RISK_FILE_HANDLE,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规处理证明文件信息添加/更新成功");
				} else {
					return ResponseResult.error("违规处理证明文件信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<RiskFileHandleDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskFileHandleDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_RISK_FILE_HANDLE);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_RISK_FILE_HANDLE,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("违规处理证明文件信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("违规处理证明文件信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新违规处理证明文件信息时出错", e);
			return ResponseResult.error("违规处理证明文件信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteRiskFileHandle(List<RiskFileHandleDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("违规处理证明文件信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_FILE_HANDLE);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_RISK_FILE_HANDLE,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("违规处理证明文件信息删除成功");
				} else {
					return ResponseResult.error("违规处理证明文件信息删除失败");
				}
			} else {
				// 分批处理
				List<List<RiskFileHandleDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<RiskFileHandleDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_RISK_FILE_HANDLE);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_RISK_FILE_HANDLE,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("违规处理证明文件信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除违规处理证明文件信息时出错", e);
			return ResponseResult.error("违规处理证明文件信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateDevIpqcResult(List<DevIpqcResultDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("设备检验结果反馈信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEV_IPQC_RESULT);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_DEV_IPQC_RESULT,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("设备检验结果反馈信息添加/更新成功");
				} else {
					return ResponseResult.error("设备检验结果反馈信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<DevIpqcResultDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DevIpqcResultDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEV_IPQC_RESULT);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_DEV_IPQC_RESULT,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("设备检验结果反馈信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("设备检验结果反馈信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新设备检验结果反馈信息时出错", e);
			return ResponseResult.error("设备检验结果反馈信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteDevIpqcResult(List<DevIpqcResultDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("设备检验结果反馈信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_DEV_IPQC_RESULT);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_DEV_IPQC_RESULT,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("设备检验结果反馈信息删除成功");
				} else {
					return ResponseResult.error("设备检验结果反馈信息删除失败");
				}
			} else {
				// 分批处理
				List<List<DevIpqcResultDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DevIpqcResultDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_DEV_IPQC_RESULT);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_DEV_IPQC_RESULT,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("设备检验结果反馈信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除设备检验结果反馈信息时出错", e);
			return ResponseResult.error("设备检验结果反馈信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> addOrUpdateDevIpqcFwf(List<DevIpqcFwfDTO> requestDTOS) {
		try {
			// 如果为空，直接返回成功
			if (requestDTOS == null || requestDTOS.isEmpty()) {
				return ResponseResult.success("服务商设备检验记录信息添加/更新成功");
			}

			if (requestDTOS.size() <= MAX_BATCH_SIZE) {
				// 构造请求参数
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", requestDTOS);

				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEV_IPQC_FWF);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.ADD_UPDATE_DEV_IPQC_FWF,
					requestBody,
					String.class
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("服务商设备检验记录信息添加/更新成功");
				} else {
					return ResponseResult.error("服务商设备检验记录信息添加/更新失败");
				}
			} else {
				// 分批处理
				List<List<DevIpqcFwfDTO>> batches = partitionList(requestDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DevIpqcFwfDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);

					log.info("请求URL: {}", ApiUrlConstants.ADD_UPDATE_DEV_IPQC_FWF);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.ADD_UPDATE_DEV_IPQC_FWF,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("服务商设备检验记录信息添加/更新批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success(String.format("服务商设备检验记录信息添加/更新成功[%d]条", requestDTOS.size()));
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg);
				}
			}
		} catch (Exception e) {
			logger.error("添加或更新服务商设备检验记录信息时出错", e);
			return ResponseResult.error("服务商设备检验记录信息处理过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<String> deleteDevIpqcFwf(List<DevIpqcFwfDeleteDTO> deleteDTOS) {
		try {
			// 如果为空，直接返回成功
			if (deleteDTOS == null || deleteDTOS.isEmpty()) {
				return ResponseResult.success("服务商设备检验记录信息删除成功");
			}
			Map<String, Object> requestBody = new HashMap<>();
			if (deleteDTOS.size() <= MAX_BATCH_SIZE) {
				requestBody.put("data", deleteDTOS);
				// 调用API
				log.info("请求URL: {}", ApiUrlConstants.DELETE_DEV_IPQC_FWF);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				ResponseEntity<String> response = apiAuthServiceImpl.postApi(
					ApiUrlConstants.DELETE_DEV_IPQC_FWF,
					requestBody
				);

				// 解析响应
				if (response.getStatusCode().is2xxSuccessful()) {
					return ResponseResult.success("服务商设备检验记录信息删除成功");
				} else {
					return ResponseResult.error("服务商设备检验记录信息删除失败");
				}
			} else {
				// 分批处理
				List<List<DevIpqcFwfDeleteDTO>> batches = partitionList(deleteDTOS);
				boolean allSuccess = true;
				StringBuilder errorMsg = new StringBuilder();

				for (List<DevIpqcFwfDeleteDTO> batch : batches) {
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.DELETE_DEV_IPQC_FWF);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<String> response = apiAuthServiceImpl.postApi(
						ApiUrlConstants.DELETE_DEV_IPQC_FWF,
						requestBody
					);

					if (!response.getStatusCode().is2xxSuccessful()) {
						allSuccess = false;
						errorMsg.append("批次处理失败;");
					}
				}

				if (allSuccess) {
					return ResponseResult.success("服务商设备检验记录信息删除成功");
				} else {
					return ResponseResult.error("部分批次处理失败: " + errorMsg.toString());
				}
			}
		} catch (Exception e) {
			logger.error("删除服务商设备检验记录信息时出错", e);
			return ResponseResult.error("服务商设备检验记录信息删除过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<List<DevIpqcQueryRespDTO>> queryDevIpqc(List<DevIpqcQueryDTO> queryDTOs) {
		try {
			// 如果为空或不超过最大批次大小，直接处理
			if (queryDTOs == null || queryDTOs.isEmpty()) {
				return ResponseResult.success(Collections.emptyList());
			}

			if (queryDTOs.size() <= MAX_BATCH_SIZE) {
				// 直接调用API
				Map<String, Object> requestBody = new HashMap<>();
				requestBody.put("data", queryDTOs);

				log.info("请求URL: {}", ApiUrlConstants.QUERY_DEV_IPQC);
				try {
					String jsonRequest = objectMapper.writeValueAsString(requestBody);
					log.info("请求参数: {}", jsonRequest);
				} catch (Exception e) {
					log.info("请求参数: {}", requestBody);
				}
				TypeReference<ApiResult<List<DevIpqcQueryRespDTO>>> typeReference = new TypeReference<ApiResult<List<DevIpqcQueryRespDTO>>>() {};
				ResponseEntity<ApiResult<List<DevIpqcQueryRespDTO>>> response = apiAuthServiceImpl.postApiWithRef(
					ApiUrlConstants.QUERY_DEV_IPQC,
					requestBody, typeReference
				);

				ApiResult<List<DevIpqcQueryRespDTO>> responseDTO = response.getBody();
				if (responseDTO == null || !responseDTO.isSuccess()) {
					return ResponseResult.error("查询设备检验结果失败");
				}
				List<DevIpqcQueryRespDTO> result = responseDTO.getData();
				return ResponseResult.success(result != null ? result : new ArrayList<>());
			} else {
				// 分批处理
				List<List<DevIpqcQueryDTO>> batches = partitionList(queryDTOs);
				List<DevIpqcQueryRespDTO> allResults = new ArrayList<>();

				for (List<DevIpqcQueryDTO> batch : batches) {
					Map<String, Object> requestBody = new HashMap<>();
					requestBody.put("data", batch);
					log.info("请求URL: {}", ApiUrlConstants.QUERY_DEV_IPQC);
					try {
						String jsonRequest = objectMapper.writeValueAsString(requestBody);
						log.info("请求参数: {}", jsonRequest);
					} catch (Exception e) {
						log.info("请求参数: {}", requestBody);
					}
					ResponseEntity<ApiResult<List<DevIpqcQueryRespDTO>>> response = apiAuthServiceImpl.postApiWithRef(
						ApiUrlConstants.QUERY_DEV_IPQC,
						requestBody,
						new TypeReference<ApiResult<List<DevIpqcQueryRespDTO>>>() {}
					);

					ApiResult<List<DevIpqcQueryRespDTO>> responseDTO = response.getBody();
					if (responseDTO != null && responseDTO.isSuccess() && responseDTO.getData() != null) {
						allResults.addAll(responseDTO.getData());
					}
				}

				return ResponseResult.success(allResults);
			}
		} catch (Exception e) {
			logger.error("查询设备检验结果时出错", e);
			return ResponseResult.error("查询设备检验结果过程中发生错误: " + e.getMessage());
		}
	}

	@Override
	public ResponseResult<PushDetailResp> getPushDetailByEquipmentId(Long equipmentId) {
		try {
			if (equipmentId == null) {
				return ResponseResult.error("设备ID不能为空");
			}

			EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
			if (camera == null) {
				return ResponseResult.error("设备不存在");
			}

			LambdaQueryWrapper<DevicePushTaskTrace> queryWrapper = new LambdaQueryWrapper<>();
			queryWrapper.eq(DevicePushTaskTrace::getEquipmentCameraId, equipmentId)
					.eq(DevicePushTaskTrace::getTaskStatus, 2)
					.orderByDesc(DevicePushTaskTrace::getId)
					.last("LIMIT 1");

			DevicePushTaskTrace taskTrace = devicePushTaskTraceMapper.selectOne(queryWrapper);
			String resourceId = devicePushMappingMapper.getResourceIdByEquipmentAndType(equipmentId.toString(), PushTypeEnum.CITY_BUREAU.getCode().toString());
			PushDetailResp resp = new PushDetailResp();
			resp.setId(camera.getId());
			resp.setName(camera.getName());
			resp.setResourceId(camera.getResourceId()!=null?camera.getResourceId().toString():null);


			if (taskTrace != null) {
				resp.setLicNo(taskTrace.getLicNo());
				resp.setEnterprisePerson(taskTrace.getEnterprisePerson());
				resp.setEnterpriseName(taskTrace.getEnterpriseName());
				resp.setMonitorName(taskTrace.getMonitorName());
				resp.setMonitorId(taskTrace.getMonitorId());
				resp.setUnisCid(taskTrace.getUnisCid());
				resp.setPushResourceId(resourceId);
			}

			return ResponseResult.success(resp);
		} catch (Exception e) {
			logger.error("查询推送详情时出错", e);
			return ResponseResult.error("查询推送详情过程中发生错误: " + e.getMessage());
		}
	}
}
