package com.unicom.video_server.task;

import cn.hutool.core.collection.CollectionUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.converter.DeviceRequestConverter;
import com.unicom.video_server.dto.DevicePushItem;
import com.unicom.video_server.dto.DevicePushReq;
import com.unicom.video_server.dto.DeviceRequestDTO;
import com.unicom.video_server.entity.DevicePushMapping;
import com.unicom.video_server.entity.DevicePushTaskTrace;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.enums.PushStatusEnum;
import com.unicom.video_server.enums.TaskStatusEnum;
import com.unicom.video_server.enums.TaskStepEnum;
import com.unicom.video_server.mapper.DevicePushMappingMapper;
import com.unicom.video_server.mapper.DevicePushTaskTraceMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.IDevicePushMappingService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.service.impl.RegulatoryPlatformDataServiceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class DevicePushAsyncTask {

	@Resource
	private DevicePushTaskTraceMapper devicePushTaskTraceMapper;

	@Resource
	private DevicePushMappingMapper devicePushMappingMapper;

	@Resource
	private IDevicePushMappingService devicePushMappingService;

	@Resource
	private EquipmentCameraMapper equipmentCameraMapper;

	@Resource
	private EquipmentCameraService equipmentCameraService;

	@Resource
	private DeviceRequestConverter deviceRequestConverter;

	@Resource
	private RegulatoryPlatformDataServiceImpl regulatoryPlatformDataService;

	@Resource
	private ResourcePackageService resourcePackageService;

	@Value("${gbCascade.mclz.catalogId}")
	private String mclzCatalogId;

	@Resource
	private VideoPlatformComponent videoPlatformComponent;

	@Async("asyncServiceExecutor")
	public void executePushTaskAsync(DevicePushReq pushReq, String taskTraceId) {
		log.info("开始异步执行设备推送任务, taskTraceId: {}, licNo: {}", taskTraceId, pushReq.getLicNo());

		DevicePushTaskTrace taskTrace = createTaskTrace(pushReq, taskTraceId);
		devicePushTaskTraceMapper.insert(taskTrace);

		long startTime = System.currentTimeMillis();
		try {
			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.VALIDATE_PLATFORM, "开始校验平台信息", null);

			if (!regulatoryPlatformDataService.validateByPlatform(pushReq)) {
				updateTaskStatus(taskTrace, TaskStatusEnum.FAILED, TaskStepEnum.VALIDATE_PLATFORM, "设备状态错误，请重新同步设备状态", null);
				return;
			}

			if (CollectionUtil.isEmpty(pushReq.getData())) {
				updateTaskStatus(taskTrace, TaskStatusEnum.FAILED, TaskStepEnum.VALIDATE_PLATFORM, "入参数据不允许为空", null);
				return;
			}

			List<DevicePushItem> pushItemList = pushReq.getData();
			List<Long> deviceIds = pushItemList.stream().map(DevicePushItem::getId).collect(Collectors.toList());

			if (CollectionUtil.isEmpty(deviceIds)) {
				updateTaskStatus(taskTrace, TaskStatusEnum.FAILED, TaskStepEnum.VALIDATE_PLATFORM, "设备id不允许为空", null);
				return;
			}

			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.HANDLE_SUCCESS_PUSHED, "处理已推送数据", null);
			List<DevicePushMapping> successPushed = devicePushMappingMapper.selectByStatusAndIds(deviceIds, PushStatusEnum.PUSHED.getCode());
			successPushed = regulatoryPlatformDataService.handleSuccessPushed(successPushed, pushReq);

			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.HANDLE_FAILED, "处理推送失败数据", null);
			List<DevicePushMapping> failedPushed = devicePushMappingMapper.selectByStatusAndIds(deviceIds, PushStatusEnum.PUSH_FAILED.getCode());
			List<Long> failedIds = new ArrayList<>();
			if (CollectionUtil.isNotEmpty(failedPushed)) {
				failedIds.addAll(failedPushed.stream().map(DevicePushMapping::getInternalDeviceId).collect(Collectors.toList()));
				log.info("许可证号[{}]推送失败设备数据[{}]条", pushReq.getLicNo(), failedPushed.size());
				ResponseResult<String> handleR = regulatoryPlatformDataService.handleFailed(failedPushed, pushReq);
				if (!handleR.isSuccess()) {
					updateTaskStatus(taskTrace, TaskStatusEnum.FAILED, TaskStepEnum.HANDLE_FAILED, handleR.getMessage(), null);
					return;
				}
			}

			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.HANDLE_READY_TO_PUSH, "处理待推送数据", null);
			List<Long> successDeviceIds = successPushed.stream().map(DevicePushMapping::getInternalDeviceId).collect(Collectors.toList());
			List<Long> noMappingDeviceIds = deviceIds.stream().filter(deviceId ->
					!failedIds.contains(deviceId) && !successDeviceIds.contains(deviceId))
				.collect(Collectors.toList());

			List<DevicePushMapping> readyToPush = new ArrayList<>();
			if (CollectionUtil.isNotEmpty(noMappingDeviceIds)) {
				readyToPush = devicePushMappingMapper.selectByStatusAndIds(noMappingDeviceIds, PushStatusEnum.NOT_PUSHED.getCode());
				List<Long> hasMappingDeviceIds = readyToPush.stream().map(DevicePushMapping::getInternalDeviceId).collect(Collectors.toList());
				noMappingDeviceIds = noMappingDeviceIds.stream().filter(deviceId -> !hasMappingDeviceIds.contains(deviceId)).collect(Collectors.toList());

				List<DevicePushMapping> mappingsToInsert = new ArrayList<>();
				if (CollectionUtil.isNotEmpty(noMappingDeviceIds)) {
					log.info("许可证号{}未推送设备数据[{}]条", pushReq.getLicNo(), noMappingDeviceIds.size());
					List<EquipmentCameraEntity> videoEquipments = equipmentCameraMapper.selectBatchIds(noMappingDeviceIds);
					List<DevicePushMapping> noIDMappings = deviceRequestConverter.convertPushList2(videoEquipments, pushReq);
					readyToPush.addAll(noIDMappings);
					mappingsToInsert.addAll(noIDMappings);
				}

				if (CollectionUtil.isNotEmpty(readyToPush)) {
					if (CollectionUtil.isNotEmpty(mappingsToInsert)) {
						boolean result = devicePushMappingService.saveBatch(mappingsToInsert);
						if (result) log.info("许可证号[{}]保存设备推送映射数据[{}]条", pushReq.getLicNo(), mappingsToInsert.size());
					}
					//生成映射编号
					ResponseResult<String> handleResponseResult = regulatoryPlatformDataService.handleReadyToPush(readyToPush);
					if (!handleResponseResult.isSuccess()) {
						updateTaskStatus(taskTrace, TaskStatusEnum.FAILED, TaskStepEnum.HANDLE_READY_TO_PUSH, handleResponseResult.getMessage(), null);
						return;
					}
				}
			}

			List<DevicePushMapping> allMappings = new ArrayList<>();
			if (CollectionUtil.isNotEmpty(successPushed)) allMappings.addAll(successPushed);
			if (CollectionUtil.isNotEmpty(failedPushed)) allMappings.addAll(failedPushed);
			if (CollectionUtil.isNotEmpty(readyToPush)) allMappings.addAll(readyToPush);

			log.info("许可证[{}]已推送成功[{}]条,推送失败[{}]条,未推送[{}]条,共[{}]条",
				pushReq.getLicNo(), successPushed.size(), failedPushed.size(), readyToPush.size(), allMappings.size());

			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.HANDLE_ALL_MAPPINGS, "处理所有映射数据", null);
			List<DeviceRequestDTO> requestDTOList = regulatoryPlatformDataService.handleAllMappings(pushReq, allMappings);

			if (CollectionUtil.isNotEmpty(allMappings)) {
				updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.GB_CASCADE_MCLZ, "国标级联到明厨中台", null);
				ResponseResult<String> mclzResult = regulatoryPlatformDataService.addGbCascade(allMappings, pushReq, regulatoryPlatformDataService.mclzCatalogId, regulatoryPlatformDataService.mclzPlatformId, "mclz");
				if (!mclzResult.isSuccess()) {
					log.info("添加商企中台级联到明厨中台国标级联失败: {}", mclzResult.getMessage());
				}
				updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.SYNC_MCLZ, "明厨中台刷新", null);
				videoPlatformComponent.channelsSyncUriNew(mclzCatalogId);
				updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.GB_CASCADE_API, "国标级联到市监局", null);
				ResponseResult<String> apiResult = regulatoryPlatformDataService.addGbCascade(allMappings, pushReq, regulatoryPlatformDataService.apiCatalogId, regulatoryPlatformDataService.apiPlatformId, "api");
				if (!apiResult.isSuccess()) {
					log.info("添加国标级联失败: {}", apiResult.getMessage());
				}
			}

			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.PUSH_DATA, "推送数据到监管平台", null);
			ResponseResult<String> pushResResponseResult = regulatoryPlatformDataService.addOrUpdateMonitorDeviceInfo(requestDTOList);

			if (!pushResResponseResult.isSuccess()) {
				updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.UPDATE_PUSH_STATUS, "更新推送失败状态", null);
				List<DevicePushMapping> devicePushMappingList = devicePushMappingMapper.selectByInternalBatch(deviceIds);
				for (DevicePushMapping devicePushMapping : devicePushMappingList) {
					devicePushMapping.setPushStatus(PushStatusEnum.PUSH_FAILED.getCode());
					Date currentDate = new Date();
					devicePushMapping.setPushTime(currentDate);
					devicePushMapping.setUpdateTime(currentDate);
					devicePushMapping.setRemark(pushResResponseResult.getMessage());
				}
				devicePushMappingService.updateBatchById(devicePushMappingList);
				log.info("许可证号[{}]设备推送映射数据-推送失败[{}]条", pushReq.getLicNo(), devicePushMappingList.size());

				updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.UPDATE_DEVICE_TIME, "更新设备时间", null);
				List<EquipmentCameraEntity> videoEquipmentList = equipmentCameraMapper.selectBatchIds(deviceIds);
				Date currentTime = new Date();
				LocalDateTime currentDateTime = currentTime.toInstant()
						.atZone(ZoneId.systemDefault())
						.toLocalDateTime();
				for (EquipmentCameraEntity equipment : videoEquipmentList) {
					equipment.setUpdateTime(currentDateTime);
					equipment.setPushTime(currentTime);
				}
				if (!videoEquipmentList.isEmpty()) {
					equipmentCameraService.updateBatchById(videoEquipmentList);
					log.info("许可证号[{}]推送失败时更新视频设备表mclz_device的更新时间[{}]条", pushReq.getLicNo(), videoEquipmentList.size());
				}

//				updateTaskStatus(taskTrace, TaskStatusEnum.FAILED, TaskStepEnum.PUSH_DATA, "", null);
				return;
			}

			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.UPDATE_PUSH_STATUS, "更新推送成功状态", null);
			List<DevicePushMapping> devicePushMappingList = devicePushMappingMapper.selectByInternalBatch(deviceIds);
			for (DevicePushMapping devicePushMapping : devicePushMappingList) {
				devicePushMapping.setPushStatus(PushStatusEnum.PUSHED.getCode());
				Date currentDate = new Date();
				devicePushMapping.setPushTime(currentDate);
				devicePushMapping.setUpdateTime(currentDate);
				devicePushMapping.setLicNo(pushReq.getLicNo());
				devicePushMapping.setRemark(PushStatusEnum.PUSHED.getDescription());
			}
			devicePushMappingService.updateBatchById(devicePushMappingList);
			log.info("许可证号[{}]设备推送映射数据-推送成功[{}]条", pushReq.getLicNo(), devicePushMappingList.size());

			updateTaskStatus(taskTrace, TaskStatusEnum.PROCESSING, TaskStepEnum.UPDATE_DEVICE_TIME, "更新设备时间", null);
			int statusUpdated = equipmentCameraService.updatePushStatusByIds(deviceIds, PushStatusEnum.PUSHED.getCode());

			successPushed.forEach(devicePushMapping -> {
				devicePushMapping.setUpdateTime(new Date());
				devicePushMapping.setPushTime(new Date());
			});
			boolean refresh = devicePushMappingService.updateBatchById(successPushed);
			if (refresh) log.info("许可证号[{}]刷新已推送成功的记录更新时间和推送时间[{}]条", pushReq.getLicNo(), successPushed.size());
			if (statusUpdated > 0) {
				log.info("许可证号[{}]设备推送状态更新数据[{}]条", pushReq.getLicNo(), statusUpdated);
			}

			// 若选择了平台推送资源包，则在推送成功后绑定资源包并占用额度
			if (pushReq.getResourceId() != null && !pushReq.getResourceId().trim().isEmpty()) {
				try {
					resourcePackageService.bindDevicesToPushResource(pushReq.getResourceId(), deviceIds);
					log.info("许可证号[{}]已将设备绑定到平台推送资源包[{}]", pushReq.getLicNo(), pushReq.getResourceId());
				} catch (Exception e) {
					log.error("绑定平台推送资源包失败, resourceId={}, error={}", pushReq.getResourceId(), e.getMessage(), e);
				}
			}

			long duration = System.currentTimeMillis() - startTime;
			updateTaskStatus(taskTrace, TaskStatusEnum.SUCCESS, TaskStepEnum.UPDATE_DEVICE_TIME, "推送成功", null);
			taskTrace.setDuration(duration);
			taskTrace.setEndTime(new Date());
			devicePushTaskTraceMapper.updateById(taskTrace);

		} catch (Exception e) {
			log.error("设备推送异常, taskTraceId: {}, error: {}", taskTraceId, e.getMessage(), e);
			updateTaskStatus(taskTrace, TaskStatusEnum.FAILED,  null, "推送失败: " + e.getMessage(), null);
		}

		log.info("异步设备推送任务完成, taskTraceId: {}, licNo: {}", taskTraceId, pushReq.getLicNo());
	}

	private DevicePushTaskTrace createTaskTrace(DevicePushReq pushReq, String taskTraceId) {
		DevicePushTaskTrace taskTrace = new DevicePushTaskTrace();
		taskTrace.setTaskTraceId(taskTraceId);
		taskTrace.setLicNo(pushReq.getLicNo());
		taskTrace.setUnisCid(pushReq.getUnisCID());
		taskTrace.setEquipmentCameraId(pushReq.getData().get(0).getId());
		taskTrace.setTaskStatus(TaskStatusEnum.PENDING.getCode());
		taskTrace.setCurrentStep(TaskStepEnum.VALIDATE_PLATFORM.getCode());
		taskTrace.setStartTime(new Date());
		taskTrace.setEnterpriseName(pushReq.getEtpsName());
		taskTrace.setEnterprisePerson(pushReq.getEtpsPerson());
		taskTrace.setMonitorName(pushReq.getData().get(0).getMonitorName());
		taskTrace.setMonitorId(pushReq.getData().get(0).getMonitorId());
		return taskTrace;
	}

	public ResponseResult<String> pushDeviceInfoToRegulatoryPlatform(List<DeviceRequestDTO> requestDTOList) {
		log.info("手动推送设备信息到市监局, 数据条数: {}", requestDTOList != null ? requestDTOList.size() : 0);
		try {
			if (CollectionUtil.isEmpty(requestDTOList)) {
				log.warn("推送设备信息到市监局失败: 请求参数为空");
				return ResponseResult.error("请求参数不允许为空");
			}
			ResponseResult<String> result = regulatoryPlatformDataService.addOrUpdateMonitorDeviceInfo(requestDTOList);
			if (result.isSuccess()) {
				log.info("手动推送设备信息到市监局成功, 数据条数: {}", requestDTOList.size());
			} else {
				log.warn("手动推送设备信息到市监局失败: {}", result.getMessage());
			}
			return result;
		} catch (Exception e) {
			log.error("手动推送设备信息到市监局异常, 数据条数: {}, error: {}", requestDTOList != null ? requestDTOList.size() : 0, e.getMessage(), e);
			return ResponseResult.error("推送设备信息到市监局异常: " + e.getMessage());
		}
	}

	private void updateTaskStatus(DevicePushTaskTrace taskTrace, TaskStatusEnum status, TaskStepEnum step, String detail, String errorMessage) {
		taskTrace.setTaskStatus(status.getCode());
		if(step!=null){
			taskTrace.setCurrentStep(step.getCode());
		}
		taskTrace.setStepDetail(detail);
		taskTrace.setErrorMessage(errorMessage);
		taskTrace.setUpdateTime(new Date());
		devicePushTaskTraceMapper.updateById(taskTrace);
		log.info("任务状态更新: taskTraceId={}, status={}, step={}, detail={}", 
			taskTrace.getTaskTraceId(), status.getDescription(), step.getDescription(), detail);
	}

	/**
	 * 定时重试推送失败到市监局的设备数据
	 * <p>查询条件：equipment_camera 中 delete_status=0, push_status=0(未推送), platform_id=1, user_id 不为空，
	 * 且 mclz_device_push_task_trace 中 task_status != 2(非成功) 的设备（每个 equipment_camera_id 只取最新一条追踪记录）</p>
	 * <p>每天晚上23:00执行一次，可通过配置 video.push.retry.cron 自定义</p>
	 */
	@Scheduled(cron = "${video.push.retry.cron:0 0 23 * * ?}")
	public void retryFailedPushTask() {
		log.info("开始执行推送市监局失败重试定时任务");
		try {
			// 1. 查询任务追踪表中未成功的记录（task_status != 2），按开始时间倒序
			LambdaQueryWrapper<DevicePushTaskTrace> traceWrapper = new LambdaQueryWrapper<>();
			traceWrapper.ne(DevicePushTaskTrace::getTaskStatus, TaskStatusEnum.SUCCESS.getCode());
			traceWrapper.isNotNull(DevicePushTaskTrace::getLicNo);
			traceWrapper.isNotNull(DevicePushTaskTrace::getEquipmentCameraId);
			traceWrapper.orderByDesc(DevicePushTaskTrace::getStartTime);
			List<DevicePushTaskTrace> failedTraces = devicePushTaskTraceMapper.selectList(traceWrapper);

			if (CollectionUtil.isEmpty(failedTraces)) {
				log.info("无未成功的推送任务追踪记录，跳过重试");
				return;
			}

			// 2. 每个 equipment_camera_id 只取最新一条任务追踪记录
			Map<Long, DevicePushTaskTrace> latestTraceMap = new LinkedHashMap<>();
			for (DevicePushTaskTrace trace : failedTraces) {
				if (trace.getEquipmentCameraId() == null) {
					continue;
				}
				latestTraceMap.putIfAbsent(trace.getEquipmentCameraId(), trace);
			}

			if (latestTraceMap.isEmpty()) {
				log.info("无有效的待重试设备，跳过重试");
				return;
			}

			// 3. 查询符合重试条件的设备（delete_status=0, push_status=0, platform_id=1, user_id 不为空）
			List<Long> deviceIds = new ArrayList<>(latestTraceMap.keySet());
			LambdaQueryWrapper<EquipmentCameraEntity> cameraWrapper = new LambdaQueryWrapper<>();
			cameraWrapper.in(EquipmentCameraEntity::getId, deviceIds);
			cameraWrapper.eq(EquipmentCameraEntity::getDeleteStatus, false);
			cameraWrapper.eq(EquipmentCameraEntity::getPushStatus, PushStatusEnum.NOT_PUSHED.getCode());
			cameraWrapper.eq(EquipmentCameraEntity::getPlatformId, 1);
			cameraWrapper.isNotNull(EquipmentCameraEntity::getUserId);
			List<EquipmentCameraEntity> cameras = equipmentCameraMapper.selectList(cameraWrapper);

			if (CollectionUtil.isEmpty(cameras)) {
				log.info("无符合重试条件的设备，跳过重试");
				return;
			}

			log.info("查询到符合重试条件的设备[{}]台", cameras.size());

			// 4. 查询每个设备对应用户是否有可用的平台推送包（resourceType=3, deleteStatus=0, 有剩余额度）
			Map<Long, String> deviceResourceIdMap = new HashMap<>();
			for (EquipmentCameraEntity camera : cameras) {
				try {
					String resourceId = getAvailablePushResourceId(camera.getUserId());
					if (resourceId != null) {
						deviceResourceIdMap.put(camera.getId(), resourceId);
					}
				} catch (Exception e) {
					log.warn("查询设备[{}]用户[{}]可用推送包异常: {}", camera.getId(), camera.getUserId(), e.getMessage());
				}
			}

			// 5. 按 (licNo + resourceId) 分组，构建推送请求并重试
			Map<String, List<EquipmentCameraEntity>> groupMap = new LinkedHashMap<>();
			for (EquipmentCameraEntity camera : cameras) {
				DevicePushTaskTrace trace = latestTraceMap.get(camera.getId());
				if (trace == null || trace.getLicNo() == null) {
					continue;
				}
				String resourceId = deviceResourceIdMap.get(camera.getId());
				if (resourceId == null) {
					log.info("设备[{}]用户[{}]无可用推送包，跳过重试", camera.getId(), camera.getUserId());
					continue;
				}
				// 按 licNo + resourceId 分组
				String groupKey = trace.getLicNo() + "@@" + resourceId;
				groupMap.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(camera);
			}

			if (groupMap.isEmpty()) {
				log.info("无有可用推送包的待重试设备，跳过重试");
				return;
			}

			// 6. 逐组执行重试推送（调用 pushDeviceInfoBatch 完整推送流程，包含资源包绑定）
			for (Map.Entry<String, List<EquipmentCameraEntity>> entry : groupMap.entrySet()) {
				String groupKey = entry.getKey();
				List<EquipmentCameraEntity> groupCameras = entry.getValue();
				try {
					retryPushGroup(groupKey, groupCameras, latestTraceMap);
				} catch (Exception e) {
					log.error("分组[{}]重试推送异常: {}", groupKey, e.getMessage(), e);
				}
			}

			log.info("推送市监局失败重试定时任务完成");
		} catch (Exception e) {
			log.error("推送市监局失败重试定时任务异常", e);
		}
	}

	/**
	 * 查询用户可用的平台推送资源包ID
	 * <p>查询条件：resourceType=3(平台推送包), deleteStatus=0(未删除), 有剩余额度(usedCount < totalCount)</p>
	 * @param userId 用户ID
	 * @return 可用推送包ID字符串，无则返回null
	 */
	private String getAvailablePushResourceId(Long userId) {
		if (userId == null) {
			return null;
		}
		LambdaQueryWrapper<ResourcePackageEntity> wrapper = new LambdaQueryWrapper<>();
		wrapper.eq(ResourcePackageEntity::getUserId, userId);
		wrapper.eq(ResourcePackageEntity::getResourceType, 3);
		wrapper.eq(ResourcePackageEntity::getDeleteStatus, 0);
		// 有剩余额度：usedCount < totalCount
		wrapper.apply("(used_count is null or total_count is null or used_count < total_count)");
		wrapper.orderByDesc(ResourcePackageEntity::getCreateTime);
		wrapper.last("LIMIT 1");
		ResourcePackageEntity pushPackage = resourcePackageService.getOne(wrapper);
		return pushPackage == null ? null : pushPackage.getId().toString();
	}

	/**
	 * 重试推送一组设备数据到市监局
	 * <p>调用 {@link RegulatoryPlatformDataServiceImpl#pushDeviceInfoBatch(DevicePushReq)} 完整推送流程，
	 * 内部会异步执行校验、映射、级联、推送、状态更新、资源包绑定全流程</p>
	 * @param groupKey 分组键（licNo@@resourceId）
	 * @param cameras  当前分组的设备列表
	 * @param latestTraceMap 设备ID -> 最新任务追踪记录
	 */
	private void retryPushGroup(String groupKey, List<EquipmentCameraEntity> cameras,
								Map<Long, DevicePushTaskTrace> latestTraceMap) {
		// 取分组中第一个设备的任务追踪记录作为推送参数来源
		EquipmentCameraEntity firstCamera = cameras.get(0);
		DevicePushTaskTrace trace = latestTraceMap.get(firstCamera.getId());
		if (trace == null) {
			log.warn("分组[{}]未找到任务追踪记录，跳过重试", groupKey);
			return;
		}

		// 解析 licNo 和 resourceId
		String[] parts = groupKey.split("@@", -1);
		String licNo = parts[0];
		String resourceId = parts.length > 1 && !parts[1].isEmpty() ? parts[1] : null;

		// 构建推送请求
		DevicePushReq pushReq = new DevicePushReq();
		pushReq.setLicNo(licNo);
		pushReq.setUnisCID(trace.getUnisCid());
		pushReq.setEtpsName(trace.getEnterpriseName());
		pushReq.setEtpsPerson(trace.getEnterprisePerson());
		pushReq.setResourceId(resourceId);

		List<DevicePushItem> pushItems = new ArrayList<>();
		for (EquipmentCameraEntity camera : cameras) {
			DevicePushTaskTrace cameraTrace = latestTraceMap.get(camera.getId());
			DevicePushItem item = new DevicePushItem();
			item.setId(camera.getId());
			item.setDeviceName(camera.getName());
			item.setMonitorId(cameraTrace != null ? cameraTrace.getMonitorId() : null);
			item.setMonitorName(cameraTrace != null ? cameraTrace.getMonitorName() : null);
			pushItems.add(item);
		}
		pushReq.setData(pushItems);

		log.info("开始重试推送分组[{}], 设备[{}]台, resourceId={}", groupKey, cameras.size(), resourceId);

		// 调用 pushDeviceInfoBatch 触发完整推送流程（内部会异步执行 executePushTaskAsync，包含资源包绑定）
		ResponseResult<String> result = regulatoryPlatformDataService.pushDeviceInfoBatch(pushReq);
		if (result.isSuccess()) {
			log.info("分组[{}]重试推送任务已提交: {}", groupKey, result.getMessage());
		} else {
			log.warn("分组[{}]重试推送失败: {}", groupKey, result.getMessage());
		}
	}
}
