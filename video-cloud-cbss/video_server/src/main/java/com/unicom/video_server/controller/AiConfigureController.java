package com.unicom.video_server.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.PlatformServer;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.service.AiConfigureLocalTxService;
import com.unicom.video_server.service.*;
import com.unicom.video_server.utils.StringUtils;
import com.unicom.video_server.vo.AiConfigureDeviceVO;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Response;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/aiConfigure")
@Api(tags = "Ai配置")
@Slf4j
public class AiConfigureController {
    // 定义常量
    public static final String PEOPLE_COUNTING_ALGORITHM_CODE = "people_counting";

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Resource
    private AiPlanService aiPlanService;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private com.unicom.video_server.service.DeviceResourceService deviceResourceService;

    @Resource
    private AiConfigureLocalTxService aiConfigureLocalTxService;

    @Resource
    private AiAlgorithmService aiAlgorithmService;



    @Resource
    private PlatformServer platformServer;

    @Operation(summary = "ai配置",description = "ai配置接口")
    @PostMapping("/set")
    public ResponseResult<String> configureDeviceAi(@RequestBody AiConfigSetDTO aiConfigsetDTO) {
        EquipmentCameraEntity camera = equipmentCameraService.checkCameraPermission(aiConfigsetDTO.getEquipmentId());
        if (camera.getResourceId() == null) {
            return ResponseResult.error("需要绑定云存，才能配置算法");
        }
        // 是否开启算法包：true 视为开启，其它（false/null）视为关闭
        Boolean startedFlag = aiConfigsetDTO.getIsStarted();
        int isStartedValue = (startedFlag != null && startedFlag) ? 1 : 0;
        // 根据前端传入的资源包ID进行校验（当前操作的是哪个AI资源包）
        Long resourceId = aiConfigsetDTO.getResourceId();
        if (resourceId == null) {
            return ResponseResult.error("资源包ID不能为空");
        }

        // 校验资源包存在且为AI算法包
        ResourcePackageEntity resourcePackageEntity;
        try {
            resourcePackageEntity = resourcePackageService.getById(resourceId);
        } catch (NumberFormatException e) {
            return ResponseResult.error("资源包ID格式不正确");
        }
        if (resourcePackageEntity == null) {
            return ResponseResult.error("资源包不存在");
        }
        if (resourcePackageEntity.getResourceType() == null || resourcePackageEntity.getResourceType() != 2) {
            return ResponseResult.error("资源包类型必须为AI算法包");
        }
        // 校验资源包归属与设备所属用户一致
        if (!Objects.equals(resourcePackageEntity.getUserId(), camera.getUserId())) {
            return ResponseResult.error("资源包不属于当前设备所属用户");
        }
        // 开启算法时校验资源包是否还有剩余额度
        if (isStartedValue == 1) {
            Integer remain = resourcePackageService.getAiResourceRemainCount(resourceId);
            if (remain != null && remain <= 0) {
                return ResponseResult.error("当前资源包已无剩余额度，无法开启算法");
            }
        }
        Integer resourceTypeId = resourcePackageEntity.getResourceTypeId();
        if (resourceTypeId == null) {
            return ResponseResult.error("AI算法资源包缺少类型配置");
        }
        // 请求开始时获取当前用户ID，后续事务内不再读 Session，避免调中台耗时导致 Session 过期
        Long operatorUserId = SessionUserUtils.getUser().getId();

        // 使用当前资源包下的算法列表做后续校验
        List<AiAlgorithmEntity> algorithmList = resourcePackageService.listResourceAlgorithm(resourceId);
        AiAlgorithmEntity algorithm = aiAlgorithmService.getById(aiConfigsetDTO.getAlgorithmId());
        AiDeviceConfigDTO aiDeviceConfigDTO = new AiDeviceConfigDTO();
        aiDeviceConfigDTO.setPoints(aiConfigsetDTO.getPoints());
//        aiDeviceConfigDTO.setEquipmentId(aiConfigsetDTO.getEquipmentId());
        aiDeviceConfigDTO.setAlgorithmId(aiConfigsetDTO.getAlgorithmId());
        aiDeviceConfigDTO.setFrequency(aiConfigsetDTO.getFrequency());
        //人流统计逻辑
        if(PEOPLE_COUNTING_ALGORITHM_CODE.equals(algorithm.getAlgorithmCode())
                && !algorithmList.stream().noneMatch(ai -> Objects.equals(ai.getId(), aiConfigsetDTO.getAlgorithmId()))){
            HumanCountConfigRequest humanCountConfigRequest = new HumanCountConfigRequest();
            HumanCountConfigRequest.AlgParams algParams = new HumanCountConfigRequest.AlgParams();
            algParams.setEnable(1);
            HumanCountConfigRequest.RefLine refLine = new HumanCountConfigRequest.RefLine();
            HumanCountConfigRequest.Pos startPoint = new HumanCountConfigRequest.Pos();
            HumanCountConfigRequest.Pos endPoint = new HumanCountConfigRequest.Pos();
            // 使用 Jackson 解析字符串
            ObjectMapper objectMapper = new ObjectMapper();
            List<List<Integer>> pointList;
            try {
                pointList = objectMapper.readValue(aiConfigsetDTO.getPoints(), List.class);
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
// 提取第一个点作为起点，并进行坐标转换
            List<Integer> start = pointList.get(0);
            startPoint.setPosX(convertX(start.get(0)));
            startPoint.setPosY(convertY(start.get(1)));

// 提取第二个点作为终点，并进行坐标转换
            List<Integer> end = pointList.get(1);
            endPoint.setPosX(convertX(end.get(0)));
            endPoint.setPosY(convertY(end.get(1)));
            // 设置到 refLine 中
            refLine.setStartPoint(startPoint);
            refLine.setEndPoint(endPoint);
            // 设置到 algParams 中
            algParams.setRefLine(refLine);
            // 设置到 humanCountConfigRequest 中
            humanCountConfigRequest.setAlgParams(algParams);
            ResponseResult responseResult;
            //根据设备id查通道id，通过通道id查是否存在
            try {
                responseResult= platformServer.configureOverlineStat(camera.getChannelId(),humanCountConfigRequest);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            if(200 == responseResult.getCode()){
                //不走视频中台；本地落库 +（必要时）绑定资源包放在同一事务里
                try {
                    aiConfigureLocalTxService.bindAndSaveAiConfig(
                            camera.getId(),
                            resourceId,
                            resourceTypeId,
                            aiDeviceConfigDTO,
                            null,
                            isStartedValue,
                            operatorUserId
                    );
                } catch (Exception e) {
                    log.error("人流统计本地保存失败, equipmentId={}, resourceId={}, error={}",
                            camera.getId(), resourceId, e.getMessage(), e);
                    return ResponseResult.error("配置失败");
                }
                return ResponseResult.success("配置成功");
            }else {
                return ResponseResult.error("配置失败");
            }
        }
        //传参校验
        if (StringUtils.isBlank(aiConfigsetDTO.getPoints()) || aiConfigsetDTO.getAiPlanList()==null || aiConfigsetDTO.getAiPlanList().isEmpty()) {
            return ResponseResult.error("请确定检测区域或布防时段");
        }
        List<List<Integer>> points = JSON.parseObject(aiConfigsetDTO.getPoints(), new TypeReference<List<List<Integer>>>() {});
        if(points.size()<3){
            return ResponseResult.error("请至少绘制3个锚点");
        }
        if (algorithmList.stream().noneMatch(ai -> Objects.equals(ai.getId(), aiConfigsetDTO.getAlgorithmId()))) {
            return ResponseResult.error("当前资源包没有该算法");
        }

        //设置参数
        AiConfigureDeviceDTO aiConfigureDeviceDTO = new AiConfigureDeviceDTO();
        aiConfigureDeviceDTO.setDeviceId(camera.getDeviceId());
        aiConfigureDeviceDTO.setChannelId(camera.getChannelId());
        aiConfigureDeviceDTO.setAlgorithmCodes(Collections.singletonList(algorithm.getAlgorithmCode()));
        aiConfigureDeviceDTO.setAiDeviceConfigDTO(aiDeviceConfigDTO);

//        AiPlanDTO aiPlanDTO = new AiPlanDTO();
////        aiPlanDTO.setDeviceId(camera.getId());
//        aiPlanDTO.setAlgorithmId(algorithm.getId());
//        aiPlanDTO.setCron(aiConfigsetDTO.getCron());
//        aiPlanDTO.setWeekDay(0);
//        List<AiPlanDTO> aiPlanDTOList = new ArrayList<>();
//        aiPlanDTOList.add(aiPlanDTO);
        List<AiPlanDTO> aiPlanDTOList = aiConfigsetDTO.getAiPlanList();
        aiConfigureDeviceDTO.setAiPlanList(aiPlanDTOList);

        // 先同步中台成功后再做本地落库/绑定，确保中台失败不会产生任何本地写入
        try (Response response = videoPlatformComponent.setAiConfigByCode(aiConfigureDeviceDTO)) {
            if (response == null || response.body() == null) {
                return ResponseResult.error("配置失败");
            }
            Map<String, Object> data = JSON.parseObject(response.body().string());
            Object code = data == null ? null : data.get("code");
            if (!"0".equals(String.valueOf(code))) {
                return ResponseResult.error("配置失败");
            }
        } catch (IOException e) {
            log.info(e.getMessage());
            return ResponseResult.error("配置失败");
        }

        try {
            aiConfigureLocalTxService.bindAndSaveAiConfig(
                    camera.getId(),
                    resourceId,
                    resourceTypeId,
                    aiConfigureDeviceDTO.getAiDeviceConfigDTO(),
                    aiPlanDTOList,
                    isStartedValue,
                    operatorUserId
            );
            return ResponseResult.success("配置成功");
        } catch (Exception e) {
            // 本地事务失败：尽力回滚中台配置，避免“中台有配置、本地无配置”
            log.error("本地保存失败，尝试回滚中台配置, equipmentId={}, resourceId={}, error={}",
                    camera.getId(), resourceId, e.getMessage(), e);
            try (Response rollbackResp = videoPlatformComponent.removeAiConfigByCodes(aiConfigureDeviceDTO)) {
                if (rollbackResp != null && rollbackResp.body() != null) {
                    Map<String, Object> rollbackData = JSON.parseObject(rollbackResp.body().string());
                    Object rollbackCode = rollbackData == null ? null : rollbackData.get("code");
                    if (!"0".equals(String.valueOf(rollbackCode))) {
                        log.warn("中台回滚失败, equipmentId={}, resourceId={}, resp={}",
                                camera.getId(), resourceId, rollbackData);
                    }
                }
            } catch (Exception ex) {
                log.warn("调用中台回滚异常, equipmentId={}, resourceId={}, error={}",
                        camera.getId(), resourceId, ex.getMessage(), ex);
            }
            return ResponseResult.error("配置失败");
        }
    }

    @GetMapping("/detail")
    @Operation(summary = "获取某算法配置信息")
    public ResponseResult<AiConfigureDeviceVO> getDetail(@RequestParam Long algorithmId, @RequestParam Long equipmentId) {
        //权限校验
        equipmentCameraService.checkCameraPermission(equipmentId);

        //获取区域绘制信息和布放信息
        AiConfigureDeviceVO aiConfigureDeviceVO = aiDeviceConfigService.getDetail(equipmentId,algorithmId);

        return ResponseResult.success(aiConfigureDeviceVO);
    }

    @GetMapping("/getResourceId")
    @Operation(summary = "根据设备ID和算法ID查询对应的资源包ID", description = "用于在调用/set等接口前获取必填的resourceId；仅返回当前设备已绑定且包含该算法的AI资源包ID")
    public ResponseResult<Long> getResourceIdByEquipmentAndAlgorithm(
            @RequestParam Long equipmentId,
            @RequestParam Long algorithmId) {
        if (equipmentId == null) {
            return ResponseResult.error("设备ID不能为空");
        }
        if (algorithmId == null) {
            return ResponseResult.error("算法ID不能为空");
        }
        equipmentCameraService.checkCameraPermission(equipmentId);
        Long resourceId = deviceResourceService.getResourceIdByEquipmentIdAndAlgorithmId(equipmentId, algorithmId);
        return ResponseResult.success(resourceId);
    }

    @GetMapping("/changeConfigStatus")
    @Operation(summary = "开启或者关闭算法配置")
    public ResponseResult<String> changeConfigStatus(@RequestParam Long algorithmId, @RequestParam Long equipmentId,
                                                     @RequestParam Boolean isStarted){
        if (algorithmId == null || equipmentId == null || isStarted == null) {
            return ResponseResult.error("参数不完整");
        }
        //权限校验：管理员与地市管理员放行，企业用户校验设备归属
        UserInfo user = SessionUserUtils.getUser();
        boolean isAdminOrCityAccount = SessionUserUtils.isAdmin()
                || (user != null && user.getIsCityAccount() != null && user.getIsCityAccount() == 1);
        if (!isAdminOrCityAccount) {
            equipmentCameraService.checkCameraPermission(equipmentId);
        }
        //设置数据格式
        EquipmentCameraEntity videoEquipment = equipmentCameraService.getById(equipmentId);
        if (videoEquipment == null) {
            return ResponseResult.error("设备不存在");
        }
        AiAlgorithmEntity algorithm = aiAlgorithmService.getById(algorithmId);
        if (algorithm == null) {
            return ResponseResult.error("算法不存在");
        }
        AiConfigureDeviceVO aiConfigureDeviceVO = aiDeviceConfigService.getDetail(equipmentId,algorithmId);
        if (aiConfigureDeviceVO == null) {
            return ResponseResult.error("该设备未配置此算法");
        }
        AiConfigureDeviceDTO aiConfigureDeviceDTO = new AiConfigureDeviceDTO();
        aiConfigureDeviceDTO.setDeviceId(videoEquipment.getDeviceId());
        aiConfigureDeviceDTO.setChannelId(videoEquipment.getChannelId());
        aiConfigureDeviceDTO.setAlgorithmCodes(Collections.singletonList(algorithm.getAlgorithmCode()));
        AiDeviceConfigDTO aiDeviceConfigDTO = new AiDeviceConfigDTO();
        aiDeviceConfigDTO.setPoints(aiConfigureDeviceVO.getPoints());
        aiDeviceConfigDTO.setAlgorithmId(Math.toIntExact(algorithmId));
        aiConfigureDeviceDTO.setAiDeviceConfigDTO(aiDeviceConfigDTO);
        List<AiPlanDTO> aiPlanList = aiConfigureDeviceVO.getAiPlanList() == null
                ? Collections.emptyList() : aiConfigureDeviceVO.getAiPlanList();
        aiConfigureDeviceDTO.setAiPlanList(aiPlanList.stream().map(temp->
        {temp.setDeviceId(null); return temp;}).collect(Collectors.toList()));
        Response response ;
        try {
            if(isStarted){
                response = videoPlatformComponent.setAiConfigByCode(aiConfigureDeviceDTO);
            } else {
                response = videoPlatformComponent.removeAiConfigByCodes(aiConfigureDeviceDTO);
                if(response==null){
                    return ResponseResult.error("配置失败");
                }
            }
            assert response.body() != null;
            Map<String, Object> data = JSON.parseObject(response.body().string());
            response.close();
            if ("0".equals(data.get("code").toString())) {
                aiDeviceConfigService.updateIsStarted(equipmentId,algorithmId,isStarted);
                return ResponseResult.success("配置成功");
            } else {
                log.error("操作失败");
                return ResponseResult.error("配置失败");
            }
        } catch (IOException e) {
            log.error("操作失败" + e.getMessage());
            return ResponseResult.error("操作失败");
        }

    }
    private int convertX(int x) {
        return (int) Math.round((x / 1920.0) * 352);
    }

    private int convertY(int y) {
        return (int) Math.round((y / 1080.0) * 288);
    }
}
