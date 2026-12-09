package com.unicom.video_server.controller;

import com.github.xiaoymin.knife4j.annotations.ApiOperationSupport;
import com.unicom.common.IConstants;
import com.unicom.utils.ResponseResult;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.service.DeviceResourceService;
import com.unicom.video_server.service.IDevicePushMappingService;
import com.unicom.video_server.service.IRegulatoryPlatformDataService;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.task.DevicePushAsyncTask;
import com.unicom.video_server.utils.FoodMonitoringTreeProvider;
import io.swagger.annotations.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.session.Session;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.DevicePushTaskTrace;
import com.unicom.video_server.mapper.DevicePushTaskTraceMapper;
import com.unicom.video_server.enums.TaskStatusEnum;
import com.unicom.video_server.service.EquipmentCameraService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * 省市场监督管理局平台接口控制器
 * 提供与省市场监督管理局平台交互的API接口
 * 包括：校验企业生产经营许可证号、统一社会信用代码等功能
 *
 * @author caiguangzhou
 * @since 2025-11-13
 */
@Slf4j
@RestController
@RequestMapping("/regulatoryPlatform")
@Api(value = "省市场监督管理局平台接口", tags = "省市场监督管理局平台接口")
public class RegulatoryPlatformController{

    @Resource
    private IRegulatoryPlatformDataService regulatoryPlatformDataService;
	@Resource
	private IDevicePushMappingService devicePushMappingService;
	@Resource
	private FoodMonitoringTreeProvider foodMonitoringTreeProvider;
	@Resource
	private ResourcePackageService resourcePackageService;
	@Resource
	private DeviceResourceService deviceResourceService;
	@Resource
	private EquipmentCameraService equipmentCameraService;
	@Resource
	private DevicePushAsyncTask devicePushAsyncTask;
	@Resource
	private DevicePushTaskTraceMapper devicePushTaskTraceMapper;

	/**
	 * 批量推送设备数据防抖:userId -> 上次请求时间戳(ms)
	 */
	private static final ConcurrentHashMap<Long, Long> PUSH_DEBOUNCE_MAP = new ConcurrentHashMap<>();
	/**
	 * 防抖间隔(ms),同一用户在此间隔内重复提交将被拒绝
	 */
	private static final long PUSH_DEBOUNCE_INTERVAL_MS = 3000L;

	//无爆红测试
	@GetMapping("/validLicNo")
	@ApiOperationSupport(order = 1)
	@ApiOperation(value = "校验许可证号", notes = "返回信用代码,企业名称")
	@ApiResponse(code = 200, message = "成功", response = LicNoUnisCIDRespDTO.class)
	public ResponseResult<LicNoUnisCIDRespDTO> validLicNo(@RequestParam String licNo) {
		ResponseResult<List<LicNoUnisCIDRespDTO>> resp = regulatoryPlatformDataService.validLicNoBatch(Collections.singletonList(licNo));
		if (resp.isSuccess()) {
			return ResponseResult.success(resp.getData().get(0));
		}else {
			return ResponseResult.error(resp.getMessage());
		}
	}
	/**
	 * 获取监控环节级联选择树形结构
	 *
	 * @return 监控环节级联树
	 */
	@GetMapping("/monitoring-tree")
	@ApiOperationSupport(order = 7)
	@ApiOperation(value = "监控环节级联选择", notes = "获取监控环节级联选择树形结构")
	@ApiImplicitParams({
			@ApiImplicitParam(name = "entCategoryAllLevel", value = "主体业态明细"),
			@ApiImplicitParam(name = "entClassify", value = "主体业态")
	})
	public ResponseResult<List<LabelValueDTO>> monitoringTree(@RequestParam("entCategoryAllLevel") String entCategoryAllLevel,
												 @RequestParam("entClassify") String entClassify) {
		return ResponseResult.success(foodMonitoringTreeProvider.getMonitoringTree(entCategoryAllLevel, entClassify));
	}
	//应该不需要
    @PostMapping("/checkLicNoCreditCode")
    @ApiOperationSupport(order = 2)
    @ApiOperation(value = "校验许可证号与统一社会信用代码", notes = "校验许可证号与统一社会信用代码是否匹配")
    @ApiResponse(code = 200, message = "成功", response = Boolean.class)
    public ResponseResult<Boolean> checkLicNoCreditCode(@Valid @RequestBody LicenseCreditCodeCheckDTO reqDTO) {
        return regulatoryPlatformDataService.checkLicenseNo(Collections.singletonList(reqDTO));
    }
//	//应该不需要
//	@PostMapping("/checkLicNoCreditCodeBatch")
//	@ApiOperationSupport(order = 3)
//	@ApiOperation(value = "批量校验许可证号与统一社会信用代码", notes = "批量校验许可证号与统一社会信用代码是否匹配")
//	@ApiResponse(code = 200, message = "成功", response = Boolean.class)
//	public ResponseResult<Boolean> checkLicNoCreditCodeBatch(@Valid @RequestBody List<LicenseCreditCodeCheckDTO> reqDTOs) {
//		return regulatoryPlatformDataService.checkLicenseNo(reqDTOs);
//	}
	@PostMapping("/pushDeviceDataBatch")
	@ApiOperationSupport(order = 4)
	@ApiOperation(value = "批量推送设备数据", notes = "监控设备管理页批量推送设备数据")
	@ApiResponse(code = 200, message = "成功", response = String.class)
	public ResponseResult<String> pushDeviceDataBatch(@Valid @RequestBody DevicePushReq pushReq) {
		// 加在最前面 —— 防抖:同一用户在 PUSH_DEBOUNCE_INTERVAL_MS 内重复提交将被拒绝
		UserInfo debounceUser = SessionUserUtils.getUser();
		final long now = System.currentTimeMillis();
		AtomicBoolean rejected = new AtomicBoolean(false);
		PUSH_DEBOUNCE_MAP.compute(debounceUser.getId(), (k, lastTime) -> {
			if (lastTime != null && now - lastTime < PUSH_DEBOUNCE_INTERVAL_MS) {
				rejected.set(true);
				return lastTime;
			}
			return now;
		});
		if (rejected.get()) {
			return ResponseResult.error("操作过于频繁,请稍后再试");
		}

		// 检查是否有设备正在推送中
		if (pushReq.getData() != null && !pushReq.getData().isEmpty()) {
			List<Long> deviceIds = pushReq.getData().stream()
					.map(DevicePushItem::getId)
					.collect(Collectors.toList());
			if (!deviceIds.isEmpty()) {
				LambdaQueryWrapper<DevicePushTaskTrace> wrapper = new LambdaQueryWrapper<>();
				wrapper.in(DevicePushTaskTrace::getTaskStatus, TaskStatusEnum.PENDING.getCode(), TaskStatusEnum.PROCESSING.getCode())
						.in(DevicePushTaskTrace::getEquipmentCameraId, deviceIds);
				Integer pushingCount = devicePushTaskTraceMapper.selectCount(wrapper);
				if (pushingCount != null && pushingCount > 0) {
					return ResponseResult.error("设备正在推送中，请等待推送完成后再试");
				}
			}
		}

		if (pushReq.getResourceId() == null || pushReq.getResourceId().trim().isEmpty()) {
			return ResponseResult.error("请选择平台推送资源包");
		}
		// 如果前端选择了平台推送资源包，则在推送前先做资源包与额度校验
		if (pushReq.getResourceId() != null && !pushReq.getResourceId().trim().isEmpty()) {
			UserInfo user = SessionUserUtils.getUser();
			boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
					|| (user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
			Long resourceIdLong;
			try {
				resourceIdLong = Long.valueOf(pushReq.getResourceId());
			} catch (NumberFormatException e) {
				return ResponseResult.error("资源包ID格式不正确");
			}

			ResourcePackageEntity resourcePackage = resourcePackageService.getById(resourceIdLong);
			if(!isAdminOrCityAccount){
			if (resourcePackage == null || !resourcePackage.getUserId().equals(user.getId())) {
				return ResponseResult.error(IConstants.NO_PERMISSION);
			}
			}
			if (resourcePackage.getResourceType() == null || resourcePackage.getResourceType() != 3) {
				return ResponseResult.error("资源包类型必须为平台推送包");
			}

			// 计算本次“新增绑定”的设备数量（排除已绑定该资源包的设备），避免重复占用额度
			// 平台推送绑定关系保存在 device_resource（equipment_camera.resource_id 为云存储资源包），
			// 因此需按推送绑定判断，避免更新推送被误判为新增占用而报额度不足
			int needCount = 0;
			if (pushReq.getData() != null && !pushReq.getData().isEmpty()) {
				List<Long> deviceIds = pushReq.getData().stream()
						.map(DevicePushItem::getId)
						.filter(Objects::nonNull)
						.distinct()
						.collect(Collectors.toList());
				Set<Long> boundEquipmentIds = new HashSet<>(deviceResourceService.listEquipmentIdsByResourceIdPush(
						resourceIdLong, PushTypeEnum.CITY_BUREAU.getCode()));
				needCount = (int) deviceIds.stream()
						.filter(id -> !boundEquipmentIds.contains(id))
						.count();
			}
			Integer totalCount = resourcePackage.getTotalCount();
			Integer usedCount = resourcePackage.getUsedCount() == null ? 0 : resourcePackage.getUsedCount();
			if (totalCount != null && needCount > (totalCount - usedCount)) {
				return ResponseResult.error("平台推送资源包剩余额度不足");
			}
		}

		return regulatoryPlatformDataService.pushDeviceInfoBatch(pushReq);
	}

	@GetMapping("/pushDeviceDetail")
	@ApiOperationSupport(order = 8)
	@ApiOperation(value = "查询设备推送详情", notes = "根据设备ID查询推送详情信息")
	@ApiResponse(code = 200, message = "成功", response = PushDetailResp.class)
	public ResponseResult<PushDetailResp> getPushDeviceDetail(@RequestParam Long equipmentId) {
		UserInfo user = SessionUserUtils.getUser();
		boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
				|| (user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
		if(!isAdminOrCityAccount){
			EquipmentCameraEntity entity = equipmentCameraService.getById(equipmentId);
			if (entity == null || !entity.getUserId().equals(user.getId())) {
				return ResponseResult.error(IConstants.NO_PERMISSION);
			}
		}
		return regulatoryPlatformDataService.getPushDetailByEquipmentId(equipmentId);
	}
	//同下
	@PostMapping("/deleteDeviceDataBatch")
	@ApiOperationSupport(order = 5)
	@ApiOperation(value = "批量删除设备数据", notes = "删除已推送的设备基本数据,包括设备表的数据")
	@ApiResponse(code = 200, message = "成功", response = String.class)
	public ResponseResult<String> deleteDeviceDataBatch(@Valid @RequestBody DeviceDeleteReq deleteReq) {
		deleteReq.setDelLogic(Boolean.TRUE);
  		return regulatoryPlatformDataService.deleteDeviceInfoBatch(deleteReq,null);
	}

	//无爆红要测试
	@PostMapping("/cancelDeviceDataBatch")
	@ApiOperationSupport(order = 6)
	@ApiOperation(value = "取消推送设备数据", notes = "仅删除已推送的设备数据")
	@ApiResponse(code = 200, message = "成功", response = String.class)
	public ResponseResult<String> cancelDeviceDataBatch(@Valid @RequestBody DeviceDeleteReq deleteReq) {
		deleteReq.setDelLogic(Boolean.FALSE);
		return regulatoryPlatformDataService.deleteDeviceInfoBatch(deleteReq,null);
	}
	//不用管
	@PostMapping("/deleteFoodLicBatch")
	@ApiOperationSupport(order = 7)
	@ApiOperation(value = "删除企业已推送的许可证信息", notes = "目前调用接口报错'权限未开放！', 平台那边回复是不让删除")
	@ApiResponse(code = 200, message = "成功", response = String.class)
	public ResponseResult<String> deleteFoodLicBatch(@Valid @RequestBody List<FoodLicDeleteReq> deleteReqs) {
		return regulatoryPlatformDataService.deleteFoodLicense(deleteReqs);
	}

	@PostMapping("/pushDeviceInfoManual")
	@ApiOperationSupport(order = 9)
	@ApiOperation(value = "手动推送设备信息到市监局", notes = "直接推送设备信息到省市场监督管理局平台")
	@ApiResponse(code = 200, message = "成功", response = String.class)
	public ResponseResult<String> pushDeviceInfoManual(@Valid @RequestBody List<DeviceRequestDTO> requestDTOList) {
		return devicePushAsyncTask.pushDeviceInfoToRegulatoryPlatform(requestDTOList);
	}
//	//这个不清楚
//	@GetMapping("/exportStreamingStatistics")
//	@ApiOperationSupport(order = 8)
//	@ApiOperation(value = "导出推流统计信息", notes = "按地市分组导出本周推流企业数、本周推流路数、累计推流企业数、累计推流路数")
//	public void exportStreamingStatistics(HttpServletResponse response) throws IOException {
//		try {
//			List<StreamingStatisticsDTO> statistics = devicePushMappingService.exportStreamingStatistics();
//			exportSimpleExcel(response, statistics, StreamingStatisticsDTO.class, "推流统计信息导出", "推流统计信息");
//		} catch (Exception e) {
//			// 统一异常处理，避免二次写出响应
//			if (!response.isCommitted()) {
//				e.printStackTrace();
//				response.reset();
//				response.setContentType(MediaType.APPLICATION_JSON_VALUE);
//				response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
//				// 使用项目已有全局的返回封装类转换成jsonString返回
//				ResponseResult<String> errorResult = ResponseResult.error("导出失败: " + e.getMessage());
//				response.getWriter().write(JSON.toJSONString(errorResult));
//			}
//		}
//	}
}
