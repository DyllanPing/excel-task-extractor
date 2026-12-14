package com.unicom.video_server.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.BindDeviceDTO;
import com.unicom.video_server.dto.ResourcePackageDTO;
import com.unicom.video_server.dto.UnbindDeviceDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.ResourcePackageService;
import com.unicom.video_server.vo.*;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/resource")
@Api(tags = "资源包管理", value = "包括算法场景资源包和云存储资源包")
@Slf4j
public class ResourceController {

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @GetMapping("/listEquipmentAlgorithm")
    @Operation(summary = "获取设备下的所有算法-包括算法场景信息")
    public ResponseResult<List<AiAlgorithmVO>> listEquipmentAlgorithm(@Parameter(description = "设备id") @RequestParam("equipmentId") Long equipmentId) {
        //权限校验
        equipmentCameraService.checkCameraPermission(equipmentId);

        return ResponseResult.success(resourcePackageService.listEquipmentAlgorithm(equipmentId));
    }

    @GetMapping("/listUserAlgorithm")
    @Operation(summary = "获取某用户下的所有算法")
    public ResponseResult<List<AiAlgorithmEntity>> listUserAlgorithm(){
        //权限校验
        UserInfo user = SessionUserUtils.getUser();
        List<AiAlgorithmVO> aiAlgorithmVOList = resourcePackageService.listUserAlgorithm(user.getId());
        List<AiAlgorithmEntity> aiAlgorithmEntityList = resourcePackageService.listUserAlgorithm(user.getId()).stream().map(aiAlgorithmVO -> {
            AiAlgorithmEntity aiAlgorithmEntity = new AiAlgorithmEntity();
            BeanUtils.copyProperties(aiAlgorithmVO, aiAlgorithmEntity);
            aiAlgorithmEntity.setId(aiAlgorithmVO.getId().intValue());
            return aiAlgorithmEntity;
        }).distinct().collect(Collectors.toList());
        return ResponseResult.success(aiAlgorithmEntityList);
    }

    @GetMapping("/queryService")
    @Operation(summary = "获取用户设备服务")
    public ResponseResult<UserDeviceServiceVO> queryUserDeviceService() {
        //权限校验
        UserInfo user = SessionUserUtils.getUser();
        UserDeviceServiceVO userDeviceServiceVO = new UserDeviceServiceVO();
        List<UserDeviceServiceListVO> userDeviceServiceListVOS = resourcePackageService.listUserDeviceService(user.getId());
// 使用 Stream 过滤并重新赋值
        userDeviceServiceListVOS = userDeviceServiceListVOS.stream()
                .filter(vo -> vo.getResourceId() != null)  // 保留 resourceId 非 null 的元素
                .collect(Collectors.toList());
        //获取用户设备服务列表
        userDeviceServiceVO.setUserDeviceServiceList(userDeviceServiceListVOS);

        //获取用户可配置的资源包数量
        userDeviceServiceVO.setFreeResourceCount(resourcePackageService.countUserFreeResource(user.getId()));

        return ResponseResult.success(userDeviceServiceVO);
    }

    @GetMapping("/getEquipmentConfigured")
    @Operation(summary = "获取某设备已配置的资源包")
    public ResponseResult<EquipmentResourceVO> getEquipmentConfiguredResource(@Parameter(description = "设备id") @RequestParam("equipmentId") Long equipmentId) {
        //权限校验
        equipmentCameraService.checkCameraPermission(equipmentId);
        EquipmentResourceVO equipmentResourceVO = resourcePackageService.getEquipmentConfiguredResource(equipmentId);
        if(equipmentResourceVO == null){
            equipmentResourceVO = new EquipmentResourceVO();
            equipmentResourceVO.setEquipmentName(equipmentCameraService.getById(equipmentId).getName());
            equipmentResourceVO.setEquipmentId(equipmentId.toString());
            equipmentResourceVO.setCloudRecordDays(0);
            equipmentResourceVO.setResourceId("-1");
        }
        //获取设备已配置的资源包
        return ResponseResult.success(equipmentResourceVO);
    }

    @GetMapping("/listAlgorithmConfiguration")
    @Operation(summary = "获取某设备下的所有算法配置情况")
    public ResponseResult<List<AlgorithmConfigurationVO>> listEquipmentAlgorithmConfiguration(@Parameter(description = "设备id") @RequestParam("equipmentId") Long equipmentId) {
        //权限校验
        equipmentCameraService.checkCameraPermission(equipmentId);

        return ResponseResult.success(resourcePackageService.listEquipmentAlgorithmConfiguration(equipmentId));
    }

    @GetMapping("/sceneRemain")
    /**
     * 按场景统计当前登录用户的算法资源包余量。
     * 仅返回“存在AI算法资源包且仍有剩余额度”的场景，用于前端判断哪些场景可继续新增算法配置。
     */
    @Operation(summary = "按场景统计资源包余量", description = "返回当前用户在不同场景下算法资源包的总额度、已用额度和剩余额度（仅包含存在资源包且有剩余额度的场景）")
    public ResponseResult<List<SceneResourceRemainVO>> listSceneResourceRemain() {
        UserInfo user = SessionUserUtils.getUser();
        List<SceneResourceRemainVO> list = resourcePackageService.listSceneResourceRemainByUser(user.getId());
        return ResponseResult.success(list);
    }

    @GetMapping(value = "/page")
    @Operation(summary = "分页查询资源包", description = "用户端，某用户的资源包分页查询")
    public ResponseResult<IPage<PageUserResourceVO>> pageUserResource(
            @Parameter(description = "页面页数") @RequestParam Integer pageNum,
            @Parameter(description = "页面大小") @RequestParam Integer pageSize,
            @Parameter(description = "资源包信息") @RequestParam(required = false) String resourceInfo,
            @Parameter(description = "查询开始时间") @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startTime,
            @Parameter(description = "查询结束时间") @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endTime,
            @Parameter(description = "资源包类型：1-云存储，2-AI算法，3-平台推送") @RequestParam(required = false) Integer resourceType,
            @Parameter(description = "宽带账号") @RequestParam(required = false) String serialNumber,
            @Parameter(description = "下单来源：1普通CBSS，2云网小微") @RequestParam(required = false) String orderSource) {
        //权限校验
        UserInfo user = SessionUserUtils.getUser();

        return ResponseResult.success(resourcePackageService.pageUserResource(user.getId(), pageNum, pageSize, resourceInfo, startTime, endTime, resourceType, serialNumber, orderSource));
    }

    @GetMapping("/listResourceAlgorithm")
    @Operation(summary = "获取某资源包下的所有算法")
    public ResponseResult<List<AiAlgorithmEntity>> listResourceAlgorithm(@Parameter(description = "资源包Id") @RequestParam("resourceId") Long resourceId){
        //权限校验
        UserInfo user = SessionUserUtils.getUser();
        ResourcePackageEntity resourcePackageEntity = resourcePackageService.getById(resourceId);
        if (resourcePackageEntity == null || !resourcePackageEntity.getUserId().equals(user.getId())){
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }

        return ResponseResult.success(resourcePackageService.listResourceAlgorithm(resourceId));
    }

    @GetMapping("/getById")
    @Operation(summary = "根据ID获取资源包详情")
    public ResponseResult<ResourcePackageDTO> getById(@Parameter(description = "资源包Id") @RequestParam("resourceId") Long resourceId) {
        UserInfo user = SessionUserUtils.getUser();
        ResourcePackageEntity resourcePackageEntity = resourcePackageService.getById(resourceId);
        if (resourcePackageEntity == null) {
            return ResponseResult.error("资源包不存在");
        }
        boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
                || (user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
        if (!isAdminOrCityAccount && !resourcePackageEntity.getUserId().equals(user.getId())) {
            return ResponseResult.error(IConstants.NO_PERMISSION);
        }
        ResourcePackageDTO dto = new ResourcePackageDTO();
        BeanUtils.copyProperties(resourcePackageEntity, dto);
        dto.setId(String.valueOf(resourcePackageEntity.getId()));
        // 补充宽带接入号和下单来源
        ResourcePackageDTO cbssInfo = resourcePackageService.getCbssInfoByResourceId(resourceId);
        if (cbssInfo != null) {
            dto.setSerialNumber(cbssInfo.getSerialNumber());
            dto.setOrderSource(cbssInfo.getOrderSource());
        }
        return ResponseResult.success(dto);
    }

    @GetMapping("/getFreeResourceAdd")
    @Operation(summary = "获取可用资源包列表")
    public ResponseResult<List<ResourcePackageVO>> getFreeResource(@Parameter(description = "设备名称") @RequestParam(required = false) Long  resourceId){
        UserInfo user = SessionUserUtils.getUser();
        List<ResourcePackageVO> result= resourcePackageService.listUserFreeResource(user.getId());
        return ResponseResult.success(result);
    }

    @GetMapping("/getFreeResource")
    @Operation(summary = "获取可用资源包列表")
    public ResponseResult<List<PageUserResourceVO>> getFreeResourceAdd(@Parameter(description = "资源包id") @RequestParam(required = false) String  resourceId){
        UserInfo user = SessionUserUtils.getUser();
        List<PageUserResourceVO> result = resourcePackageService.listUserResource(resourceId, user.getId(), 1, 100000, null, null, null);
        // 仅返回云存储资源包（resourceType = 1）
        List<PageUserResourceVO> filtered = result == null ? null : result.stream()
                .filter(vo -> vo != null && vo.getResourceType() != null && vo.getResourceType() == 1)
                .collect(Collectors.toList());
        return ResponseResult.success(filtered);
    }

    @GetMapping("/listAvailablePushResource")
    @Operation(summary = "获取当前账号下可用的平台推送资源包")
    public ResponseResult<List<PageUserResourceVO>> listAvailablePushResource(@Parameter(description = "用户id") @RequestParam(required = false) String  userId) {
        // 获取当前登录用户
        UserInfo user = SessionUserUtils.getUser();
        boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
                || (user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
        if(isAdminOrCityAccount && userId!=null && !userId.equals("")){
            user.setId(Long.valueOf(userId));
        }
        // 复用现有查询逻辑：获取当前用户下所有“可用”的资源包（时间有效且额度未用完）
        List<PageUserResourceVO> allAvailableResources =
                resourcePackageService.listUserResource(null, user.getId(), 1, 100000, null, null, null);

        // 仅保留平台推送类型资源包（resourceType = 3）
        List<PageUserResourceVO> pushResources = allAvailableResources.stream()
                .filter(vo -> vo.getResourceType() != null && vo.getResourceType() == 3)
                .collect(Collectors.toList());

        // 无可用平台推送资源包时给出提示
        if (pushResources == null || pushResources.isEmpty()) {
            return ResponseResult.error("暂无可用资源包");
        }

        // 返回当前账号下的可用平台推送资源包列表
        return ResponseResult.success(pushResources);
    }

    @GetMapping("/listResourceDevice")
    @Operation(summary = "获取某资源包下的所有设备")
    public ResponseResult<PageUserResourceDeviceResultVO> listResourceDevice(
            @Parameter(description = "页面页数") @RequestParam Integer pageNum,
            @Parameter(description = "页面大小") @RequestParam Integer pageSize,
            @Parameter(description = "资源包Id") @RequestParam String resourceId,
            @Parameter(description = "设备名称") @RequestParam(required = false) String deviceName,
            @Parameter(description = "通道编号") @RequestParam(required = false) String channelId){
        // 其余业务逻辑（余量计算、AI算法使用量、推送时间等）在 Service 实现层统一处理
        return ResponseResult.success(
                resourcePackageService.pageUserResourceDevice(pageNum, pageSize, resourceId, deviceName, channelId)
        );
    }

    @PostMapping("/removeAiDeviceConfig")
    @Operation(summary = "删除AI资源包下某设备全部AI配置并释放资源包额度")
    public ResponseResult<String> removeAiDeviceConfig(@Parameter(description = "资源包ID") @RequestParam("resourceId") String resourceId, @Parameter(description = "设备主键ID") @RequestParam("equipmentId") Long equipmentId) {
        UserInfo user = SessionUserUtils.getUser();
        resourcePackageService.removeDeviceAiConfigAndRelease(resourceId, equipmentId, user.getId(),false);
        return ResponseResult.success("删除成功");
    }

    @PostMapping("/cancelDevicePush")
    @Operation(summary = "取消平台推送资源包下某设备的推送并释放资源包额度")
    public ResponseResult<String> cancelDevicePush(@Parameter(description = "资源包ID") @RequestParam("resourceId") String resourceId, @Parameter(description = "设备主键ID") @RequestParam("equipmentId")  Long equipmentId) {
        UserInfo user = SessionUserUtils.getUser();
        boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
                || (user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
        if (!isAdminOrCityAccount) {
            return ResponseResult.error("仅管理员或地市账号可取消市监局推送");
        }
        resourcePackageService.cancelDevicePushAndRelease(resourceId, equipmentId, user.getId(), false, isAdminOrCityAccount);
        return ResponseResult.success("取消推送成功");
    }

    @GetMapping("/listBindableDevices")
    @Operation(summary = "获取可绑定设备列表", description = "获取当前用户下可绑定到指定资源包的设备列表（排除当前资源包下的设备）")
    public ResponseResult<List<BindableDeviceVO>> listBindableDevices(
            @Parameter(description = "资源包ID") @RequestParam("resourceId") Long resourceId) {
        UserInfo user = SessionUserUtils.getUser();
        return ResponseResult.success(resourcePackageService.listBindableDevices(user.getId(), resourceId));
    }

    @PostMapping("/bindDevices")
    @Operation(summary = "绑定设备到资源包", description = "将选定的设备绑定到指定的云存资源包")
    public ResponseResult<String> bindDevicesToResource(@Valid @RequestBody BindDeviceDTO bindDeviceDTO) {
        // 请求中的操作人不能覆盖服务端身份；内部AI配置调用仍可传入已捕获身份。
        bindDeviceDTO.setOperatorUserId(SessionUserUtils.getUser().getId());
        resourcePackageService.bindDevicesToResource(bindDeviceDTO);
        return ResponseResult.success("绑定成功");
    }

    @PostMapping("/unbindDevices")
    @Operation(summary = "解绑设备从资源包", description = "将选定的设备从云存资源包解绑")
    public ResponseResult<String> unbindDevicesFromResource(@Valid @RequestBody UnbindDeviceDTO unbindDeviceDTO) {
        resourcePackageService.unbindDevicesFromResource(unbindDeviceDTO);
        return ResponseResult.success("解绑成功");
    }
}
