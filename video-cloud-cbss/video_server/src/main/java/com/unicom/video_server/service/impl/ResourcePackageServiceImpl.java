package com.unicom.video_server.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.common.IConstants;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.MeiTuanComponent;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.utils.meituan.BodyStr;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.dto.AiDeviceConfigDTO;
import com.unicom.video_server.dto.AiPlanDTO;
import com.unicom.video_server.dto.BindDeviceDTO;
import com.unicom.video_server.dto.DeviceDeleteReq;
import com.unicom.video_server.dto.DevicePushItem;
import com.unicom.video_server.dto.DevicePushReq;
import com.unicom.video_server.dto.ResourcePackageDTO;
import com.unicom.video_server.dto.ResourcePackageTypeDTO;
import com.unicom.video_server.dto.UnbindDeviceDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.enums.PushStatusEnum;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.service.*;
import com.unicom.video_server.vo.*;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Response;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * @auth yangmao
 * @date 2024/8/19 15:38
 * @description
 */
@Slf4j
@Service
public class ResourcePackageServiceImpl extends ServiceImpl<ResourcePackageMapper, ResourcePackageEntity> implements ResourcePackageService {

    @Resource
    private ResourcePackageMapper resourcePackageMapper;

    @Resource
    private AiDeviceConfigMapper aiDeviceConfigMapper;

    @Resource
    private AiPlanMapper aiPlanMapper;

    @Resource
    private DeviceResourceMapper deviceResourceMapper;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Resource
    private AiAlgorithmMapper aiAlgorithmMapper;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private UserMapper userMapper;

    @Resource
    private RegionService regionService;

    @Resource
    private PlatformTransactionManager transactionManager;

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;
    @Resource
    private EquipmentCameraService  equipmentCameraService;

    @Resource
    private IRegulatoryPlatformDataService regulatoryPlatformDataService;

    @Resource
    private DeviceResourceService deviceResourceService;

    @Resource
    private IDevicePushMappingService devicePushMappingService;

    @Resource
    private DevicePushTaskTraceMapper devicePushTaskTraceMapper;

    @Resource
    private DevicePushMappingMapper devicePushMappingMapper;

    @Resource
    private CbssOrderInfoService cbssOrderInfoService;

    @Resource
    private MeiTuanComponent meiTuanComponent;

    @Resource
    private com.unicom.video_server.component.ElemeComponent elemeComponent;

    @Resource
    private com.unicom.video_server.service.ElemeService elemeService;

    @Resource
    private com.unicom.video_server.mapper.ElemePushRecordMapper elemePushRecordMapper;

    @Override
    public ResourcePackageTypeDTO getResourcePackageType(Integer resourceTypeId) {
        return resourcePackageMapper.getResourcePackageType(resourceTypeId);
    }

    @Override
    public Integer countUserFreeResource(Long userId) {
        return resourcePackageMapper.countUserFreeResource(userId);
    }

    @Override
    public Integer countUserEffectiveResource(Long userId) {
        return resourcePackageMapper.countUserEffectiveResource(userId);
    }

    @Override
    public List<ResourcePackageVO> listUserFreeResource(Long userId) {
        return resourcePackageMapper.listUserFreeResource(userId);
    }



    @Override
    public void updateUsedCount(Long resourcePackageId,Integer count) {
        resourcePackageMapper.updateUsedCountById(resourcePackageId,count);
    }

    @Override
    public List<UserDeviceServiceListVO> listUserDeviceService(Long userId) {
        return resourcePackageMapper.listUserDeviceService(userId);
    }

    @Override
    public List<AiAlgorithmVO> listUserAlgorithm(Long userId) {
        return resourcePackageMapper.listUserAlgorithm(userId);
    }

    @Override
    public List<AiAlgorithmVO> listEquipmentAlgorithm(Long equipmentId) {
        //改成查询当前所有可用算法
        return resourcePackageMapper.listEquipmentAlgorithm();
    }

    @Override
    public List<AlgorithmSceneConfigurationVO> listEquipmentAlgorithmSceneConfiguration(Long equipmentId) {
        return resourcePackageMapper.listEquipmentAlgorithmSceneConfiguration(equipmentId);
    }

    @Override
    public List<AlgorithmSceneConfigurationVO> listResourceEquipmentAlgorithm(Long resourceId, Long equipmentId) {
        if (resourceId == null || equipmentId == null) {
            return Collections.emptyList();
        }

        // 1. 当前资源包下允许的算法（按 resourceId → scene → algorithm 关系）
        List<AiAlgorithmEntity> resourceAlgorithms = resourcePackageMapper.listResourceAlgorithm(resourceId);
        if (resourceAlgorithms == null || resourceAlgorithms.isEmpty()) {
            return Collections.emptyList();
        }

        // 转成按 algorithmId 映射，便于和设备维度的配置做结合
        Map<Integer, AiAlgorithmEntity> resourceAlgorithmMap = resourceAlgorithms.stream()
                .filter(Objects::nonNull)
                .filter(a -> a.getId() != null)
                .collect(Collectors.toMap(a -> a.getId().intValue(), a -> a, (a, b) -> a));

        // 2. 直接从 ai_device_config 中获取该设备的算法配置（不再依赖 equipment_camera.resource_id）
        List<AiDeviceConfigEntity> configEntities = aiDeviceConfigMapper.selectList(
                new QueryWrapper<AiDeviceConfigEntity>()
                        .eq("equipment_id", equipmentId)
                        .eq("delete_status", 0)
        );
        Map<Integer, AiDeviceConfigEntity> configMap = configEntities == null
                ? Collections.emptyMap()
                : configEntities.stream()
                .filter(Objects::nonNull)
                .filter(c -> c.getAlgorithmId() != null)
                .collect(Collectors.toMap(
                        c -> c.getAlgorithmId().intValue(),
                        c -> c,
                        (existing, replacement) -> existing
                ));

        // 3. 以“资源包算法集合”为主：
        //    - 若设备已有该算法配置，则 configured=true，isStarted 取自配置
        //    - 若设备尚未配置，则返回 configured=false, isStarted=false
        List<AlgorithmSceneConfigurationVO> result = new ArrayList<>();
        for (Map.Entry<Integer, AiAlgorithmEntity> entry : resourceAlgorithmMap.entrySet()) {
            Integer algorithmId = entry.getKey();
            AiAlgorithmEntity algorithm = entry.getValue();

            AiDeviceConfigEntity config = configMap.get(algorithmId);
            if (config != null) {
                AlgorithmSceneConfigurationVO vo = new AlgorithmSceneConfigurationVO();
                vo.setAlgorithmId(algorithmId);
                vo.setAlgorithmName(algorithm.getAlgorithmName());
                vo.setAlgorithmCode(algorithm.getAlgorithmCode());
                vo.setConfigured(Boolean.TRUE);
                vo.setIsStarted(config.getIsStarted() != null ? config.getIsStarted() : Boolean.FALSE);
                vo.setIsNeedIntervalTime(algorithm.getIsNeedIntervalTime());
                vo.setEquipmentId(String.valueOf(equipmentId));
                result.add(vo);
                continue;
            }

            AlgorithmSceneConfigurationVO vo = new AlgorithmSceneConfigurationVO();
            vo.setAlgorithmId(algorithmId);
            vo.setAlgorithmName(algorithm.getAlgorithmName());
            vo.setAlgorithmCode(algorithm.getAlgorithmCode());
            vo.setConfigured(Boolean.FALSE);
            vo.setIsStarted(Boolean.FALSE);
            vo.setIsNeedIntervalTime(algorithm.getIsNeedIntervalTime());
            vo.setEquipmentId(String.valueOf(equipmentId));
            result.add(vo);
        }

        return result;
    }

    @Override
    public List<AiAlgorithmEntity> listResourceAlgorithm(Long resourceId) {
        return resourcePackageMapper.listResourceAlgorithm(resourceId);
    }

    @Override
    public EquipmentResourceVO getEquipmentConfiguredResource(Long equipmentId) {
        return resourcePackageMapper.getEquipmentConfiguredResource(equipmentId);
    }

    @Override
    public List<AlgorithmConfigurationVO> listEquipmentAlgorithmConfiguration(Long equipmentId) {
        return resourcePackageMapper.listEquipmentAlgorithmConfiguration(equipmentId);
    }

    @Override
    public ResourcePackageDTO getCbssInfoByResourceId(Long resourceId) {
        return resourcePackageMapper.getCbssInfoByResourceId(resourceId);
    }

    @Override
    public IPage<PageUserResourceVO> pageUserResource(Long userId, Integer pageNum, Integer pageSize, String resourceInfo, LocalDate startTime, LocalDate endTime, Integer resourceType, String serialNumber, String orderSource) {
        IPage<PageUserResourceVO> page = resourcePackageMapper.pageUserResource(
                new Page<>(pageNum, pageSize), userId, resourceInfo, startTime, endTime, resourceType, serialNumber, orderSource);
        // 对于 AI 资源包（resourceType = 2），展示使用量时按“已启用算法配置条数”统计，
        // 仅统计 delete_status=0 且 is_started=1 的配置，避免“仅配置未启用”也被算作占用额度。
        if (page != null && page.getRecords() != null && !page.getRecords().isEmpty()) {
            page.getRecords().forEach(vo -> {
                if (vo == null || vo.getResourceType() == null || vo.getResourceType() != 2) {
                    return;
                }
                try {
                    Long resId = Long.valueOf(vo.getId());
                    Integer realUsed = resourcePackageMapper.countAiUsedByAlgorithms(resId);
                    if (realUsed == null) {
                        realUsed = 0;
                    }
                    vo.setUsedCount(realUsed);
                    Integer total = vo.getTotalCount();
                    if (total != null) {
                        vo.setUsingStatus(realUsed + "/" + total);
                    }
                } catch (NumberFormatException e) {
                    // ID 非法时跳过该条，不影响整体结果
                }
            });
        }
        return page;
    }

    @Override
    public List<PageUserResourceVO> listUserResource(String  resourceId,Long userId, Integer pageNum, Integer pageSize, String resourceInfo, LocalDate startTime, LocalDate endTime) {
        List<PageUserResourceVO> result = resourcePackageMapper.listUserResource( userId, resourceInfo, startTime, endTime);
        // 先纠正 AI 资源包的使用量为“已启用算法配置条数”，仅统计 is_started=1 的配置，
        // 确保“仅配置未启用”的场景不会被计入使用量。
        if (result != null && !result.isEmpty()) {
            result.forEach(vo -> {
                if (vo == null || vo.getResourceType() == null || vo.getResourceType() != 2) {
                    return;
                }
                try {
                    Long resId = Long.valueOf(vo.getId());
                    Integer realUsed = resourcePackageMapper.countAiUsedByAlgorithms(resId);
                    if (realUsed == null) {
                        realUsed = 0;
                    }
                    vo.setUsedCount(realUsed);
                    Integer total = vo.getTotalCount();
                    if (total != null) {
                        int remain = total - realUsed;
                        if (remain < 0) {
                            remain = 0;
                        }
                        // getFreeResource 场景：usingStatus 统一为“剩余/总共”
                        vo.setUsingStatus(remain + "/" + total);
                    }
                } catch (NumberFormatException e) {
                    // 单条异常不影响整体
                }
            });
        }
        LocalDate today = LocalDate.now();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd");

        List<PageUserResourceVO> resourceVOS =  result.stream()
                .filter(vo -> {
                    // 条件1：ID匹配（空值安全处理）
                    boolean idMatch = (resourceId != null)
                            ? resourceId.equals(vo.getId())
                            : false; // 当resourceId为null时，idMatch始终为false

                    // 条件2：时间范围和using_status匹配
                    boolean timeAndStatusMatch = false;
                    try {
                        if (vo.getStartDate() != null && vo.getEndDate() != null) {
                            LocalDate start = LocalDate.parse(vo.getStartDate(), dateFormatter);
                            LocalDate end = LocalDate.parse(vo.getEndDate(), dateFormatter);

                            // 检查时间范围
                            boolean validTimeRange = !start.isAfter(today) && !end.isBefore(today);

                            // 检查using_status格式并比较数值
                            boolean validStatus = false;
                            if (vo.getUsingStatus() != null) {
                                String[] parts = vo.getUsingStatus().split("/");
                                if (parts.length == 2) {
                                    int current = Integer.parseInt(parts[0]);
                                    validStatus = current > 0;
                                }
                            }

                            timeAndStatusMatch = validTimeRange && validStatus;
                        }
                    } catch (DateTimeParseException | NumberFormatException e) {
                        // 记录格式错误日志（实际项目建议使用Logger）
                        log.error("格式错误：" +
                                (e instanceof DateTimeParseException ?
                                        "日期格式错误：" + vo.getStartDate() + "/" + vo.getEndDate() :
                                        "using_status格式错误：" + vo.getUsingStatus()));
                    }
                    // 最终条件：(resourceId不为null && (idMatch || timeAndStatusMatch)) || (resourceId为null && timeAndStatusMatch)
                    return (resourceId != null && (idMatch || timeAndStatusMatch)) ||
                            (resourceId == null && timeAndStatusMatch);
                })
                .collect(Collectors.toList());

        if (resourceVOS == null || resourceVOS.isEmpty()) {
            return Collections.emptyList();
        }
        return resourceVOS.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        PageUserResourceVO::getId,  // 使用id作为key
                        Function.identity(),        // 使用元素本身作为value
                        (existing, replacement) -> existing,  // 冲突时保留先出现的元素
                        LinkedHashMap::new          // 保持插入顺序
                ))
                .values()
                .stream()
                .collect(Collectors.toList());
    }

    @Override
    public IPage<PageResourceVO> pageAlgorithm(Integer pageNum, Integer pageSize, String resource, String orderStart, String orderEnd,
                                               String username, String serialNumber, String resourceId, Integer resourceType, String orderSource) {
        String regionId = currentResourceRegion();
        IPage<PageResourceVO> page = resourcePackageMapper.pageAlgorithm(new Page<>(pageNum, pageSize), resource, orderStart, orderEnd,
                username, AesEncryptUtil.KEY, serialNumber, resourceId, resourceType, orderSource, regionId);
//        page.getRecords().forEach(temp->{
//                    temp.setUsername(AesEncryptUtil.aesDecrypt(temp.getUsername()));
//                });
        return page;
    }

    @Override
    public ResourceDataVO getAlgorithmData(String resource, String orderStart, String orderEnd, String username, String serialNumber, String resourceId) {
        String regionId = currentResourceRegion();
        return resourcePackageMapper.getAlgorithmData(resource, orderStart, orderEnd, username, serialNumber, resourceId, AesEncryptUtil.KEY,
                regionId);
    }

    public String currentResourceRegion() {
        UserInfo current = SessionUserUtils.getUser();
        UserEntity account = current.getId() == null ? null : userMapper.getById(current.getId());
        return resourceRegion(account);
    }

    private String resourceRegion(UserEntity account) {
        if (account == null || account.isDeleteStatus()) {
            throw new ServiceException(IConstants.NO_PERMISSION);
        }
        if (AesEncryptUtil.aesEncrypt("admin").equals(account.getUsername())) {
            return null;
        }
        if (!Integer.valueOf(1).equals(account.getIsCityAccount())
                && !Integer.valueOf(2).equals(account.getIsCityAccount())) {
            throw new ServiceException(IConstants.NO_PERMISSION);
        }
        String regionId = account.getRegionId();
        if (regionId == null || !regionId.matches("[0-9]{4}|[0-9]{6}")
                || regionId.substring(0, 4).endsWith("00")) {
            throw new ServiceException("无法确认账号辖区");
        }
        String normalized = regionService.normalizeRegionIdForTreeLookup(regionId);
        RegionEntity region = regionService.getById(normalized);
        if (region == null || region.isDeleteStatus()) {
            throw new ServiceException("无法确认账号辖区");
        }
        return normalized;
    }


    @Override
    public List<AiAlgorithmVO> listAlgorithm() {
        return resourcePackageMapper.listAlgorithm();
    }

    @Override
    public List<ResourcePackageEntity> getUnExpireResource(Long userId) {
        return resourcePackageMapper.getUnExpireResource(userId);
    }

    @Override
    public List<ResourcePackageEntity> getTodayEnd(){
        return resourcePackageMapper.getTodayEnd();
    }

    @Override
    public EquipmentCameraInfoVO getDeviceByServiceItemId(String serviceItemId) {
        return resourcePackageMapper.getDeviceByServiceItemId(serviceItemId);
    }

    @Override
    public ResourcePackageEntity getResourcePackageByServiceItemId(String serviceItemId) {
        return resourcePackageMapper.getResourcePackageByServiceItemId(serviceItemId);
    }

    @Override
    public void removeEquipmentCamera(List<EquipmentCameraEntity> cameraEntities) {
        List<EquipmentCameraEntity> list =  cameraEntities.stream().map(cameraEntitiy -> {
            cameraEntitiy.setDeleteStatus(true);
            return cameraEntitiy;
        }).collect(Collectors.toList());
        resourcePackageMapper.updateDeleteStatusByIds(list);
    }

    @Override
    public void removeAi(List<EquipmentCameraEntity> cameraEntities) {
//        aiDeviceConfigMapper.updateDeleteStatusByEqIds(cameraEntities, 1);
//        aiPlanMapper.updateDeleteStatusByEqIds(cameraEntities, 1);
        for (EquipmentCameraEntity camera : cameraEntities) {
            //删除定时任务
            aiDeviceConfigService.delete(camera);
        }
    }

    @Override
    public void fixOther() {
        LambdaQueryWrapper<ResourcePackageEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ResourcePackageEntity::getDeleteStatus, 0)
                .eq(ResourcePackageEntity::getResourceType, 1);
        List<ResourcePackageEntity> cloudPackages = this.list(queryWrapper);

        for (ResourcePackageEntity cloudPackage : cloudPackages) {
            ResourcePackageTypeDTO resourcePackageTypeDTO = getResourcePackageType(cloudPackage.getResourceTypeId());
            if (resourcePackageTypeDTO == null || resourcePackageTypeDTO.getSceneId() == null) {
                continue;
            }

            Integer sceneId = resourcePackageTypeDTO.getSceneId();

            if (sceneId == 2) {
                ResourcePackageEntity algorithmPackage = new ResourcePackageEntity();
                algorithmPackage.setUserId(cloudPackage.getUserId());
                algorithmPackage.setServiceId(cloudPackage.getServiceId());
                algorithmPackage.setResourceTypeId(cloudPackage.getResourceTypeId());
                algorithmPackage.setResourceType(2);
                algorithmPackage.setStartDate(cloudPackage.getStartDate());
                algorithmPackage.setEndDate(cloudPackage.getEndDate());
                algorithmPackage.setUserIdCbss(cloudPackage.getUserIdCbss());
                algorithmPackage.setTotalCount(cloudPackage.getTotalCount() * 5);
                algorithmPackage.setUsedCount(0);
                if ("11008462".equals(cloudPackage.getServiceId())) {
                    algorithmPackage.setMeiTuan(1);
                }
                this.save(algorithmPackage);

                ResourcePackageEntity pushPackage = new ResourcePackageEntity();
                pushPackage.setUserId(cloudPackage.getUserId());
                pushPackage.setServiceId(cloudPackage.getServiceId());
                pushPackage.setResourceTypeId(null);
                pushPackage.setResourceType(3);
                pushPackage.setStartDate(cloudPackage.getStartDate());
                pushPackage.setEndDate(cloudPackage.getEndDate());
                pushPackage.setUserIdCbss(cloudPackage.getUserIdCbss());
                pushPackage.setTotalCount(cloudPackage.getTotalCount() * 4);
                pushPackage.setUsedCount(0);
                if ("11008462".equals(cloudPackage.getServiceId())) {
                    pushPackage.setMeiTuan(1);
                }
                this.save(pushPackage);
            } else {
                ResourcePackageEntity algorithmPackage = new ResourcePackageEntity();
                algorithmPackage.setUserId(cloudPackage.getUserId());
                algorithmPackage.setServiceId(cloudPackage.getServiceId());
                algorithmPackage.setResourceTypeId(cloudPackage.getResourceTypeId());
                algorithmPackage.setResourceType(2);
                algorithmPackage.setStartDate(cloudPackage.getStartDate());
                algorithmPackage.setEndDate(cloudPackage.getEndDate());
                algorithmPackage.setUserIdCbss(cloudPackage.getUserIdCbss());
                algorithmPackage.setTotalCount(cloudPackage.getTotalCount() * 7);
                algorithmPackage.setUsedCount(0);
                if ("11008462".equals(cloudPackage.getServiceId())) {
                    algorithmPackage.setMeiTuan(1);
                }
                this.save(algorithmPackage);
            }
        }

        List<DevicePushMapping> latestPushedDevices = devicePushMappingMapper.selectLatestPushedDevices();
        if (latestPushedDevices != null && !latestPushedDevices.isEmpty()) {
            for (DevicePushMapping pushMapping : latestPushedDevices) {
                Long equipmentId = pushMapping.getInternalDeviceId();
                EquipmentCameraEntity equipment = equipmentCameraService.getById(equipmentId);
                if (equipment == null || equipment.getResourceId() == null) {
                    continue;
                }

                Long cloudResourceId = equipment.getResourceId();
                ResourcePackageEntity cloudPackage = this.getById(cloudResourceId);
                if (cloudPackage == null) {
                    continue;
                }

                LambdaQueryWrapper<ResourcePackageEntity> pushPackageQuery = new LambdaQueryWrapper<>();
                pushPackageQuery.eq(ResourcePackageEntity::getServiceId, cloudPackage.getServiceId())
                        .eq(ResourcePackageEntity::getUserIdCbss, cloudPackage.getUserIdCbss())
                        .eq(ResourcePackageEntity::getResourceType, 3)
                        .eq(ResourcePackageEntity::getUserId,cloudPackage.getUserId())
                        .eq(ResourcePackageEntity::getDeleteStatus, false);
                ResourcePackageEntity pushPackage = this.getOne(pushPackageQuery);

                if (pushPackage != null) {
                    pushPackage.setUsedCount(pushPackage.getUsedCount() + 1);
                    this.updateById(pushPackage);

                    DeviceResourceEntity deviceResource = new DeviceResourceEntity();
                    deviceResource.setResourceId(pushPackage.getId());
                    deviceResource.setEquipmentId(equipmentId);
                    deviceResource.setDeleteMethod(0);
                    deviceResourceMapper.insert(deviceResource);
                }

                List<AiDeviceConfigEntity> aiDeviceConfigs = aiDeviceConfigMapper.getAiDeviceConfigByEqIds(Collections.singletonList(equipment));
                if (aiDeviceConfigs != null && !aiDeviceConfigs.isEmpty()) {
                    for (AiDeviceConfigEntity aiConfig : aiDeviceConfigs) {
                        if (aiConfig.getAlgorithmId() == null) {
                            continue;
                        }

                        LambdaQueryWrapper<ResourcePackageEntity> algorithmPackageQuery = new LambdaQueryWrapper<>();
                        algorithmPackageQuery.eq(ResourcePackageEntity::getServiceId, cloudPackage.getServiceId())
                                .eq(ResourcePackageEntity::getUserIdCbss, cloudPackage.getUserIdCbss())
                                .eq(ResourcePackageEntity::getResourceType, 2)
                                .eq(ResourcePackageEntity::getUserId, cloudPackage.getUserId())
                                .eq(ResourcePackageEntity::getDeleteStatus, false);
                        ResourcePackageEntity algorithmPackage = this.getOne(algorithmPackageQuery);

                        if (algorithmPackage != null) {
                            algorithmPackage.setUsedCount(algorithmPackage.getUsedCount() + 1);
                            this.updateById(algorithmPackage);

                            DeviceResourceEntity aiDeviceResource = new DeviceResourceEntity();
                            aiDeviceResource.setResourceId(algorithmPackage.getId());
                            aiDeviceResource.setEquipmentId(equipmentId);
                            aiDeviceResource.setResourceTypeId(algorithmPackage.getResourceTypeId());
                            aiDeviceResource.setDeleteMethod(0);
                            deviceResourceMapper.insert(aiDeviceResource);
                        }
                        break;
                    }
                }
            }
        }
    }

    @Override
    public void openAi(List<EquipmentCameraEntity> cameraEntities) {
        List<AiDeviceConfigEntity> aiDeviceConfigEntities = aiDeviceConfigMapper.getAiDeviceConfigByEqIds(cameraEntities);
        List<AiPlanEntity> aiPlanEntities = aiPlanMapper.getAiPlanByEqIds(cameraEntities);
        LambdaUpdateWrapper<AiAlgorithmEntity> wrapper = new LambdaUpdateWrapper<>();
        List<AiAlgorithmEntity> aiAlgorithmEntities = aiAlgorithmMapper.selectList(wrapper);
        for (AiDeviceConfigEntity aiDeviceConfigEntity: aiDeviceConfigEntities){
            EquipmentCameraEntity equipmentCameraEntity = getEquipmentById(cameraEntities, aiDeviceConfigEntity.getEquipmentId());
            //设置参数
            AiConfigureDeviceDTO aiConfigureDeviceDTO = new AiConfigureDeviceDTO();
            aiConfigureDeviceDTO.setDeviceId(equipmentCameraEntity.getDeviceId());
            aiConfigureDeviceDTO.setChannelId(equipmentCameraEntity.getChannelId());
            aiConfigureDeviceDTO.setAlgorithmCodes(Collections.singletonList(getAlgorithmCodeByAiId(aiAlgorithmEntities, aiDeviceConfigEntity.getAlgorithmId())));
            AiDeviceConfigDTO aiDeviceConfigDTO = new AiDeviceConfigDTO();
            aiDeviceConfigDTO.setPoints(aiDeviceConfigEntity.getPoints());
            aiDeviceConfigDTO.setEquipmentId(aiDeviceConfigEntity.getEquipmentId());
            aiDeviceConfigDTO.setAlgorithmId(Integer.getInteger(aiDeviceConfigEntity.getAlgorithmId().toString()));
            aiConfigureDeviceDTO.setAiDeviceConfigDTO(aiDeviceConfigDTO);

            List<AiPlanEntity> aiPlanEntityList =  getAiPlanByEqIdAndAlId(aiPlanEntities, aiDeviceConfigEntity.getEquipmentId(),
                    Integer.getInteger(aiDeviceConfigEntity.getAlgorithmId().toString()));
            List<AiPlanDTO> aiPlanDTOList = new ArrayList<>();
            for (AiPlanEntity aiPlanEntity: aiPlanEntityList) {
                AiPlanDTO aiPlanDTO = new AiPlanDTO();
                aiPlanDTO.setDeviceId(equipmentCameraEntity.getId());
                aiPlanDTO.setAlgorithmId(Integer.getInteger(aiPlanEntity.getAlgorithmId().toString()));
                aiPlanDTO.setCron(aiPlanEntity.getCron());
                aiPlanDTO.setWeekDay(aiPlanEntity.getWeekDay());
                aiPlanDTOList.add(aiPlanDTO);
            }
            aiConfigureDeviceDTO.setAiPlanList(aiPlanDTOList);

            //本地不同步，视频中台实现
            try {
                Response response = videoPlatformComponent.setAiConfigByCode(aiConfigureDeviceDTO);
            } catch (IOException e) {
                log.error(e.getMessage());
            }
        }

    }

    private List<AiPlanEntity> getAiPlanByEqIdAndAlId(List<AiPlanEntity> list, Long equipmentId, Integer algorithmId){
        List<AiPlanEntity> result = new ArrayList<>();
        for(AiPlanEntity aiPlanDTO: list){
            if(aiPlanDTO.getAlgorithmId().equals(algorithmId) && aiPlanDTO.getEquipmentId().equals(equipmentId)){
                result.add(aiPlanDTO);
            }
        }
        return result;
    }

    private EquipmentCameraEntity getEquipmentById(List<EquipmentCameraEntity> cameraEntities, Long equipmentId){
        for (EquipmentCameraEntity equipmentCameraEntity: cameraEntities) {
            if(equipmentCameraEntity.getId().equals(equipmentId)){
                return equipmentCameraEntity;
            }
        }
        return null;
    }

    private String getAlgorithmCodeByAiId(List<AiAlgorithmEntity> list, Long algorithmId){
        for (AiAlgorithmEntity aiAlgorithmEntity: list) {
            if(aiAlgorithmEntity.getId().equals(algorithmId)){
                return aiAlgorithmEntity.getAlgorithmCode();
            }
        }
        return null;
    }

    @Override
    public ResourcePackageTypeDTO getTypeByCloudAndScene(Integer cloudDays, Integer sceneId) {
        return resourcePackageMapper.getTypeByCloudAndScene(cloudDays, sceneId);
    }

    @Override
    public ResourcePackageTypeDTO getTypeByCloudAndSceneName(Integer cloudDays, String sceneName) {
        return resourcePackageMapper.getTypeByCloudAndSceneName(cloudDays, sceneName);
    }

    @Override
    public List<ResourcePackageEntity> getFreeResourceByCbssInfo(String userIdCbss, String serviceId) {
        return resourcePackageMapper.getFreeResourceByCbssInfo(userIdCbss, serviceId);
    }

    @Override
    public List<EquipmentCameraEntity> getNotFreeResourceByCbssInfo(String userIdCbss, String serviceId) {
        return resourcePackageMapper.getNotFreeResourceByCbssInfo(userIdCbss, serviceId);
    }

    @Override
    public PageUserResourceDeviceResultVO pageUserResourceDevice(Integer pageNum, Integer pageSize, String resourceId, String deviceName, String channelId) {
        IPage<PageUserResourceDeviceVo> page;
        ResourcePackageEntity resourcePackageEntity;
        try {
            resourcePackageEntity = this.getById(Long.valueOf(resourceId));
        } catch (NumberFormatException e) {
            throw new ServiceException("资源包ID不合法");
        }
        String region = requireBindingResource(resourcePackageEntity, SessionUserUtils.getUser().getId());
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1) {
            throw new ServiceException("分页参数不合法");
        }
        pageSize = Math.min(pageSize, 100);

        // 3. 计算资源包余量：总数 - 已使用，并回填 totalCount / usedCount
        Integer totalCount = resourcePackageEntity.getTotalCount();
        Integer usedCount;
        if (resourcePackageEntity.getResourceType() != null && resourcePackageEntity.getResourceType() == 2) {
            // AI 算法资源包：使用量按“已启用算法配置条数”统计（只算 is_started=1），
            // 避免“仅配置未启用”也占用额度。
            Integer realUsed = resourcePackageMapper.countAiUsedByAlgorithms(resourcePackageEntity.getId());
            usedCount = realUsed == null ? 0 : realUsed;
        } else {
            // 其它类型沿用原有 used_count 逻辑
            usedCount = resourcePackageEntity.getUsedCount() == null ? 0 : resourcePackageEntity.getUsedCount();
        }
        Integer resourceRemain = null;
        if (totalCount != null) {
            resourceRemain = totalCount - usedCount;
            // 防御性处理，避免出现负数
            if (resourceRemain < 0) {
                resourceRemain = 0;
            }
        }
        final Integer finalTotalCount = totalCount;
        final Integer finalUsedCount = usedCount;
        final Integer finalResourceRemain = resourceRemain;

        // 2. 根据资源包类型决定基础分页数据来源
        Integer resourceType = resourcePackageEntity.getResourceType();
        if (resourceType != null && resourceType == 2) {
            // AI 算法资源包：默认展示该账号下全部在线/离线设备
            Long userId = resourcePackageEntity.getUserId();
            if (userId == null) {
                page = new Page<>(pageNum, pageSize);
                page.setRecords(new ArrayList<>());
                page.setTotal(0);
            } else {
                page = resourcePackageMapper.pageUserAllDevice(
                        new Page<>(pageNum, pageSize), userId, deviceName, channelId, region);
            }
        } else if (resourceType != null && resourceType == 3) {
            // 平台推送资源包：设备来自 device_resource，按已绑定设备 ID 分页，返回所有 pushType
            page = resourcePackageMapper.pageUserResourceDeviceByResourceIdPushAll(
                    new Page<>(pageNum, pageSize), resourcePackageEntity.getId(), deviceName, channelId, region);
        } else {
            // 云存储等：仅展示 equipment_camera.resource_id 下的设备列表
            page = resourcePackageMapper.pageUserResourceDevice(
                    new Page<>(pageNum, pageSize), resourceId, deviceName, channelId, region);
        }

        // 提前整理当前页的设备主键 ID 列表，避免在循环中多次访问数据库（N+1 查询）
        List<Long> equipmentIds = page.getRecords().stream()
                .map(PageUserResourceDeviceVo::getEquipmentId)
                .filter(Objects::nonNull)
                .map(idStr -> {
                    try {
                        return Long.valueOf(idStr);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        // 3. 根据资源包类型填充不同的详情字段
        if (resourceType != null) {
            if (resourceType == 1) {
                // 云存储资源包下，补充设备绑定时间
                if (!equipmentIds.isEmpty()) {
                    List<EquipmentCameraEntity> cameraList = equipmentCameraMapper.selectBatchIds(equipmentIds);
                    Map<Long, LocalDateTime> bindTimeMap = cameraList.stream()
                            .filter(Objects::nonNull)  // 过滤空的实体对象
                            .collect(Collectors.toMap(
                                    EquipmentCameraEntity::getId,  // key为摄像头ID
                                    // 核心逻辑：bindTime为空则用createTime，否则用bindTime
                                    camera -> camera.getBindTime() != null ? camera.getBindTime() : camera.getCreateTime(),
                                    // 可选：处理重复ID（避免IllegalStateException），保留第一个值
                                    (oldValue, newValue) -> oldValue
                            ));
                    page.getRecords().forEach(vo -> {
                        if (vo.getEquipmentId() == null) {
                            return;
                        }
                        try {
                            Long equipmentIdLong = Long.valueOf(vo.getEquipmentId());
                            LocalDateTime bindTime = bindTimeMap.get(equipmentIdLong);
                            if (bindTime != null) {
                                vo.setBindTime(bindTime);
                            }
                        } catch (NumberFormatException e) {
                            // 忽略格式异常，单条记录不写入绑定时间，不影响整体结果
                        }
                    });
                }
            } else if (resourceType == 2) {
                // AI 算法资源包详情，设备使用量 = 该设备在“当前资源包”下启用的算法配置数量
                if (!equipmentIds.isEmpty()) {
                    // 通过 resourceId + 设备ID列表，在 SQL 层面限定：
                    // - 当前资源包对应场景下的算法集合
                    // - 仅已绑定到当前资源包的设备（device_resource）
                    // - 仅统计 delete_status=0 且 is_started=1 的配置
                    List<Map<String, Object>> usageList =
                            resourcePackageMapper.listAiUsedByAlgorithmsPerDevice(resourcePackageEntity.getId(), equipmentIds);
                    Map<Long, Integer> usedCountMap = usageList == null
                            ? Collections.emptyMap()
                            : usageList.stream()
                            .filter(Objects::nonNull)
                            .filter(m -> m.get("equipmentId") != null)
                            .collect(Collectors.toMap(
                                    m -> Long.valueOf(String.valueOf(m.get("equipmentId"))),
                                    m -> {
                                        Object v = m.get("usedCount");
                                        if (v == null) {
                                            return 0;
                                        }
                                        try {
                                            return Integer.valueOf(String.valueOf(v));
                                        } catch (NumberFormatException e) {
                                            return 0;
                                        }
                                    },
                                    (exist, replace) -> exist
                            ));

                    page.getRecords().forEach(vo -> {
                        if (vo.getEquipmentId() == null) {
                            return;
                        }
                        try {
                            Long equipmentIdLong = Long.valueOf(vo.getEquipmentId());
                                Integer count = usedCountMap.getOrDefault(equipmentIdLong, 0);
                                vo.setResourceUseCount(count);
                        } catch (NumberFormatException e) {
                            // 忽略格式异常，单条记录不写入使用量，不影响整体结果
                        }
                    });
                }
            } else if (resourceType == 3) {
                // 平台推送资源包详情，推送时间已通过SQL(dr.create_time as push_time)直接映射到pushTime字段
            } else {
                // 其它类型资源包：当前仅扩展设备列表信息，资源包汇总信息在外层返回
            }
        } else {
            // 资源包类型为空时，不做额外设备维度扩展，资源包汇总信息在外层返回
        }

        // 4. 组装返回结果（records 已根据资源类型构造完毕）
        return buildPageUserResourceDeviceResult(page, finalTotalCount, finalUsedCount, finalResourceRemain);
    }

    /**
     * 删除AI资源包下某设备在“当前资源包算法集合”下的全部AI配置，并释放资源包额度。
     * 不会影响该设备在其它资源包/其它场景下的AI配置。
     */
    @Override
    @Transactional
    public void removeDeviceAiConfigAndRelease(String resourceId, Long equipmentId, Long userId, boolean isExpired) {
        if (resourceId == null || equipmentId == null || userId == null) {
            throw new ServiceException("参数不能为空");
        }

        Long resourceIdLong;
        try {
            resourceIdLong = Long.valueOf(resourceId);
        } catch (NumberFormatException e) {
            throw new ServiceException("资源包ID格式不正确");
        }

        // 1. 校验资源包归属与类型
        ResourcePackageEntity resourcePackageEntity = this.getById(resourceIdLong);
        if (resourcePackageEntity == null) {
            throw new ServiceException("资源包不存在");
        }
        if (!resourcePackageEntity.getUserId().equals(userId)) {
            throw new ServiceException("无权操作该资源包");
        }
        if (resourcePackageEntity.getResourceType() == null || resourcePackageEntity.getResourceType() != 2) {
            throw new ServiceException("资源包类型必须为AI算法包");
        }

        // 2. 校验设备归属及是否在该资源包下（AI 算法绑定在 device_resource）
        if (!deviceResourceService.existsByEquipmentIdAndResourceIdAi(equipmentId, resourceIdLong, resourcePackageEntity.getResourceTypeId())) {
            throw new ServiceException("设备不在当前资源包下或设备不存在");
        }
        EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
        if (camera == null || !camera.getUserId().equals(userId)) {
            throw new ServiceException("无权操作该设备");
        }

        // 3. 仅删除“当前资源包”对应算法的AI配置（本地 + 视频中台）
        List<AiAlgorithmEntity> algorithms = resourcePackageMapper.listResourceAlgorithm(resourceIdLong);
        if(isExpired) {
            AiConfigureDeviceDTO aiConfigureDeviceDTO = new AiConfigureDeviceDTO();
            aiConfigureDeviceDTO.setDeviceId(camera.getDeviceId());
            aiConfigureDeviceDTO.setChannelId(camera.getChannelId());
            aiConfigureDeviceDTO.setAlgorithmCodes(algorithms.stream()
                    .map(AiAlgorithmEntity::getAlgorithmCode)
                    .collect(Collectors.toList()));
            try {
                videoPlatformComponent.removeAiConfigByCodes(aiConfigureDeviceDTO);
            } catch (IOException e) {
                log.info("ai配置删除失败" + e.getMessage());
            }
        }else {
            boolean deleteSuccess = aiDeviceConfigService.deleteByAlgorithms(camera, algorithms);
            if (!deleteSuccess) {
                throw new ServiceException("删除AI配置失败");
            }
        }

        // 4. 释放资源包额度（used_count - 1，避免减为负数）
        Integer usedCount = resourcePackageEntity.getUsedCount();
        if (usedCount != null && usedCount > 0) {
            resourcePackageMapper.updateUsedCountById(resourcePackageEntity.getId(), -1);
        }

        // 5. 解绑设备与资源包的关系（device_resource 软删除）
        if (isExpired) {
            deviceResourceService.unbindAi(resourceIdLong, resourcePackageEntity.getResourceTypeId(), Collections.singletonList(equipmentId), 1);
        } else {
            deviceResourceService.unbindAi(resourceIdLong, equipmentId, resourcePackageEntity.getResourceTypeId());
        }
    }

    /**
     * 取消平台推送资源包下某设备的推送并释放资源包额度
     */
    @Override
    @Transactional
    public void cancelDevicePushAndRelease(String resourceId, Long equipmentId, Long userId, boolean isExpired, boolean isAdminOrCityAccount) {
        if (resourceId == null || equipmentId == null || userId == null) {
            throw new ServiceException("参数不能为空");
        }

        Long resourceIdLong;
        try {
            resourceIdLong = Long.valueOf(resourceId);
        } catch (NumberFormatException e) {
            throw new ServiceException("资源包ID格式不正确");
        }

        // 1. 校验资源包归属与类型
        ResourcePackageEntity resourcePackageEntity = this.getById(resourceIdLong);
        if (resourcePackageEntity == null) {
            throw new ServiceException("资源包不存在");
        }
        if (!isAdminOrCityAccount && !resourcePackageEntity.getUserId().equals(userId)) {
            throw new ServiceException("无权操作该资源包");
        }
        if (resourcePackageEntity.getResourceType() == null || resourcePackageEntity.getResourceType() != 3) {
            throw new ServiceException("资源包类型必须为平台推送包");
        }

        // 2. 校验设备归属及是否在该资源包下（平台推送绑定在 device_resource）
        if (!deviceResourceService.existsByEquipmentIdAndResourceIdPush(equipmentId, resourceIdLong, PushTypeEnum.CITY_BUREAU.getCode())) {
            throw new ServiceException("设备不在当前资源包下或设备不存在");
        }
        EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
        if (camera == null || (!isAdminOrCityAccount && !camera.getUserId().equals(userId))) {
            throw new ServiceException("无权操作该设备");
        }

        // 3. 先释放资源包额度和解绑关系，确保即使市监局接口调用失败也不会占用推送资源包
        Integer usedCount = resourcePackageEntity.getUsedCount();
        if (usedCount != null && usedCount > 0) {
            resourcePackageMapper.updateUsedCountById(resourcePackageEntity.getId(), -1);
        }

        if (isExpired) {
            deviceResourceService.unbindPush(resourceIdLong, Collections.singletonList(equipmentId),1, PushTypeEnum.CITY_BUREAU.getCode());
        } else {
            deviceResourceService.unbindPush(resourceIdLong, equipmentId, PushTypeEnum.CITY_BUREAU.getCode());
        }

        // 4. 调用监管平台服务取消推送（异步操作，失败不影响资源包额度释放）
        try {
            DeviceDeleteReq deleteReq = new DeviceDeleteReq();
            deleteReq.setIds(Collections.singletonList(equipmentId));
            deleteReq.setDelLogic(Boolean.FALSE);
            ResponseResult<String> cancelResult = regulatoryPlatformDataService.deleteDeviceInfoBatch(deleteReq, null);
            if (cancelResult == null || !cancelResult.isSuccess()) {
                log.warn("取消市监局推送失败（资源包额度已释放）: equipmentId={}, msg={}", equipmentId,
                        cancelResult == null ? "服务异常" : cancelResult.getMessage());
            }
        } catch (Exception e) {
            log.error("取消市监局推送异常（资源包额度已释放）: equipmentId={}", equipmentId, e);
        }

        // 4.1 防御性处理：确保设备推送状态被更新为未推送
        equipmentCameraService.updatePushStatusByIds(Collections.singletonList(equipmentId), PushStatusEnum.NOT_PUSHED.getCode());
    }

    /**
     * 平台推送成功后，将设备绑定到平台推送资源包并占用额度
     */
    @Override
    @Transactional
    public void bindDevicesToPushResource(String resourceId, List<Long> equipmentIds) {
        if (resourceId == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return;
        }

        Long resourceIdLong;
        try {
            resourceIdLong = Long.valueOf(resourceId);
        } catch (NumberFormatException e) {
            throw new ServiceException("资源包ID格式不正确");
        }

        // 1. 校验资源包存在且为平台推送类型
        ResourcePackageEntity resourcePackageEntity = this.getById(resourceIdLong);
        if (resourcePackageEntity == null) {
            throw new ServiceException("资源包不存在");
        }
        if (resourcePackageEntity.getResourceType() == null || resourcePackageEntity.getResourceType() != 3) {
            throw new ServiceException("资源包类型必须为平台推送包");
        }

        // 2. 过滤出本次“新增绑定”的设备（排除已在 device_resource 中绑定该资源包的设备，避免重复占用额度）
        List<EquipmentCameraEntity> equipments = equipmentCameraService.listByIds(equipmentIds);
        if (equipments == null || equipments.isEmpty()) {
            return;
        }
        List<Long> needBindIds = equipments.stream()
                .filter(Objects::nonNull)
                .filter(e -> !deviceResourceService.existsByEquipmentIdAndResourceIdPush(e.getId(), resourceIdLong, PushTypeEnum.CITY_BUREAU.getCode()))
                .map(EquipmentCameraEntity::getId)
                .collect(Collectors.toList());
        if (needBindIds.isEmpty()) {
            return;
        }

        // 3. 校验资源包额度是否足够（仅针对新增绑定的设备数量）
        Integer totalCount = resourcePackageEntity.getTotalCount();
        Integer usedCount = resourcePackageEntity.getUsedCount() == null ? 0 : resourcePackageEntity.getUsedCount();
        if (totalCount != null && usedCount + needBindIds.size() > totalCount) {
            throw new ServiceException("平台推送资源包剩余额度不足");
        }

        // 4. 写入 device_resource（平台推送：resource_type_id 为 NULL）
        deviceResourceService.bindPush(resourceIdLong, needBindIds, PushTypeEnum.CITY_BUREAU.getCode());

        // 5. 增加资源包使用量（只增加新增绑定数量）
        resourcePackageMapper.updateUsedCountById(resourceIdLong, needBindIds.size());
    }

    /**
     * 解析设备历史绑定资源包对应的可用资源包：
     * 原包仍有效则返回原包；原包已逻辑删除则按 service_id + user_id_cbss + user_id + 资源类型
     * 查找同服务下最新的有效包，找不到返回 null。
     */
    private ResourcePackageEntity resolveValidResourcePackage(Long historyPackageId) {
        if (historyPackageId == null) {
            return null;
        }
        ResourcePackageEntity historyPackage = this.getById(historyPackageId);
        if (historyPackage == null) {
            return null;
        }
        if (Integer.valueOf(0).equals(historyPackage.getDeleteStatus())) {
            return historyPackage;
        }
        LambdaQueryWrapper<ResourcePackageEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResourcePackageEntity::getServiceId, historyPackage.getServiceId())
                .eq(ResourcePackageEntity::getUserIdCbss, historyPackage.getUserIdCbss())
                .eq(ResourcePackageEntity::getUserId, historyPackage.getUserId())
                .eq(ResourcePackageEntity::getResourceType, historyPackage.getResourceType())
                .eq(ResourcePackageEntity::getDeleteStatus, 0)
                .orderByDesc(ResourcePackageEntity::getCreateTime)
                .last("LIMIT 1");
        return this.getOne(wrapper, false);
    }

    /**
     * 恢复AI资源包下某设备的AI配置并占用资源包额度
     */
    @Override
    @Transactional
    public void restoreDeviceAiConfigAndOccupy(Long equipmentId) {
        if (equipmentId == null) {
            throw new ServiceException("设备ID不能为空");
        }

        // 1. 查询设备信息
        EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
        if (camera == null) {
            throw new ServiceException("设备不存在");
        }

        // 2. 查询该设备过期删除的AI绑定记录
        List<DeviceResourceEntity> expiredAiBindings = deviceResourceMapper.listExpiredAiByEquipmentId(equipmentId);
        if (expiredAiBindings == null || expiredAiBindings.isEmpty()) {
            return;
        }

        // 幂等：仅当设备存在"停机待恢复"（未启用）的AI配置时才恢复并占用，避免重复开机重复占用
        if (aiDeviceConfigMapper.countDisabledByEquipmentId(equipmentId) == 0) {
            return;
        }

        // 3. 恢复device_resource记录
        for (DeviceResourceEntity binding : expiredAiBindings) {
            // 历史AI资源包已删除时，按同 service_id + user_id_cbss + user_id + 资源类型查找最新有效包；找不到则不恢复
            ResourcePackageEntity targetPackage = resolveValidResourcePackage(binding.getResourceId());
            if (targetPackage == null) {
                log.warn("AI资源包已失效且无可用资源包，跳过恢复: equipmentId={}, resourcePackageId={}", equipmentId, binding.getResourceId());
                continue;
            }
            // 历史包已失效：把绑定改到新的有效包（同步 resource_type_id）
            if (!targetPackage.getId().equals(binding.getResourceId())) {
                deviceResourceMapper.updateResourceIdById(binding.getId(), targetPackage.getId(), targetPackage.getResourceTypeId());
            }

            // 4. 恢复AI配置（启用）
            aiDeviceConfigService.enableAllByEquipmentId(equipmentId);

            // 5. 恢复到视频中台
            List<AiAlgorithmEntity> aiAlgorithmEntities = aiAlgorithmMapper.getByEquipmentId(equipmentId);
            if (aiAlgorithmEntities != null && !aiAlgorithmEntities.isEmpty()) {
                AiConfigureDeviceDTO aiConfigureDeviceDTO = new AiConfigureDeviceDTO();
                aiConfigureDeviceDTO.setDeviceId(camera.getDeviceId());
                aiConfigureDeviceDTO.setChannelId(camera.getChannelId());
                aiConfigureDeviceDTO.setAlgorithmCodes(aiAlgorithmEntities.stream()
                        .map(AiAlgorithmEntity::getAlgorithmCode)
                        .collect(Collectors.toList()));

                List<AiDeviceConfigEntity> aiDeviceConfigEntities = aiDeviceConfigMapper.getAiDeviceConfigByEqIds(Collections.singletonList(camera));
                if (aiDeviceConfigEntities != null && !aiDeviceConfigEntities.isEmpty()) {
                    AiDeviceConfigEntity aiDeviceConfigEntity = aiDeviceConfigEntities.get(0);
                    AiDeviceConfigDTO aiDeviceConfigDTO = new AiDeviceConfigDTO();
                    aiDeviceConfigDTO.setPoints(aiDeviceConfigEntity.getPoints());
//                    aiDeviceConfigDTO.setEquipmentId(aiDeviceConfigEntity.getEquipmentId());
                    aiDeviceConfigDTO.setAlgorithmId(Math.toIntExact(aiDeviceConfigEntity.getAlgorithmId()));
                    aiConfigureDeviceDTO.setAiDeviceConfigDTO(aiDeviceConfigDTO);
                }

                List<AiPlanEntity> aiPlanEntityList = aiPlanMapper.getAiPlanByEqIds(Collections.singletonList(camera));
                List<AiPlanDTO> aiPlanDTOList = new ArrayList<>();
                for (AiPlanEntity aiPlanEntity : aiPlanEntityList) {
                    AiPlanDTO aiPlanDTO = new AiPlanDTO();
//                    aiPlanDTO.setDeviceId(camera.getId());
                    aiPlanDTO.setAlgorithmId(Math.toIntExact(aiPlanEntity.getAlgorithmId()));
                    aiPlanDTO.setCron(aiPlanEntity.getCron());
                    aiPlanDTO.setWeekDay(aiPlanEntity.getWeekDay());
                    aiPlanDTOList.add(aiPlanDTO);
                }
                aiConfigureDeviceDTO.setAiPlanList(aiPlanDTOList);
                Response response ;
                try {
                    response = videoPlatformComponent.setAiConfigByCode(aiConfigureDeviceDTO);
                        if(response==null){
                            log.info("配置失败");
                        }
                    assert response.body() != null;
                    Map<String, Object> data = JSON.parseObject(response.body().string());
                    response.close();
                    if ("0".equals(data.get("code").toString())) {
                        log.info("配置失败");
                    } else {
                        log.error("操作失败");
                    }
                } catch (IOException e) {
                    log.error("恢复AI配置到中台失败: equipmentId={}", equipmentId, e);
                }
            }

            // 6. 增加资源包使用量
            resourcePackageMapper.updateUsedCountById(targetPackage.getId(), 1);
        }
    }

    /**
     * 恢复平台推送资源包下某设备的推送并占用资源包额度
     */
    @Override
    @Transactional
    public void restoreDevicePushAndOccupy(Long equipmentId) {
        if (equipmentId == null) {
            throw new ServiceException("设备ID不能为空");
        }

        // 1. 查询设备信息
        EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
        if (camera == null) {
            throw new ServiceException("设备不存在");
        }

        // 恢复策略：设备当前已有生效的推送绑定（且其资源包仍有效）时，以用户当前绑定为准，跳过恢复，
        // 避免停机期间把设备推送到其它资源包后，再开机把历史推送包一并复活导致重复占用
        Long currentPushResourceId = deviceResourceMapper.getResourceIdByEquipmentIdForPush(equipmentId, PushTypeEnum.CITY_BUREAU.getCode());
        if (currentPushResourceId != null) {
            ResourcePackageEntity currentPushPackage = this.getById(currentPushResourceId);
            if (currentPushPackage != null && Integer.valueOf(0).equals(currentPushPackage.getDeleteStatus())) {
                return;
            }
        }

        // 2. 查询该设备过期删除的推送绑定记录
        List<DeviceResourceEntity> expiredPushBindings = deviceResourceMapper.listExpiredPushByEquipmentId(equipmentId, PushTypeEnum.CITY_BUREAU.getCode());
        if (expiredPushBindings == null || expiredPushBindings.isEmpty()) {
            return;
        }

        // 3. 恢复device_resource记录
        for (DeviceResourceEntity binding : expiredPushBindings) {
            // 历史推送资源包已删除时，按同 service_id + user_id_cbss + user_id + 资源类型查找最新有效包；找不到则不恢复、不重推
            ResourcePackageEntity targetPackage = resolveValidResourcePackage(binding.getResourceId());
            if (targetPackage == null) {
                log.warn("推送资源包已失效且无可用资源包，跳过恢复: equipmentId={}, resourcePackageId={}", equipmentId, binding.getResourceId());
                continue;
            }
            // 历史包已失效：先把绑定改到新的有效包
            if (!targetPackage.getId().equals(binding.getResourceId())) {
                deviceResourceMapper.updateResourceIdById(binding.getId(), targetPackage.getId(), null);
            }
            deviceResourceMapper.restorePush(binding.getId(), targetPackage.getId(), equipmentId, PushTypeEnum.CITY_BUREAU.getCode());

            // 4. 查询该设备之前的推送记录，获取推送所需信息
            DevicePushMapping pushMapping = devicePushMappingMapper.selectByPlatformTypeAndInternalDeviceId("00", equipmentId);
            if (pushMapping != null && pushMapping.getLicNo() != null) {
                // 5. 构建推送请求
                DevicePushReq pushReq = new DevicePushReq();
                pushReq.setLicNo(pushMapping.getLicNo());
                pushReq.setResourceId(targetPackage.getId().toString());

                // 查询推送任务追踪表获取企业信息
                LambdaQueryWrapper<DevicePushTaskTrace> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(DevicePushTaskTrace::getEquipmentCameraId, equipmentId)
                        .orderByDesc(DevicePushTaskTrace::getStartTime)
                        .last("LIMIT 1");
                DevicePushTaskTrace taskTrace = devicePushTaskTraceMapper.selectOne(queryWrapper);
                if (taskTrace != null) {
                    pushReq.setEtpsPerson(taskTrace.getEnterprisePerson());
                    pushReq.setUnisCID(taskTrace.getUnisCid());
                    pushReq.setEtpsName(taskTrace.getEnterpriseName());
                }

                // 构建设备推送项
                DevicePushItem pushItem = new DevicePushItem();
                pushItem.setId(equipmentId);
                pushItem.setDeviceName(camera.getName());

                if (taskTrace != null && taskTrace.getMonitorName()!= null) {
                    pushItem.setMonitorName(taskTrace.getMonitorName());
                    pushItem.setMonitorId(taskTrace.getMonitorId());
                }else {
                    pushItem.setMonitorName("01");
                }

                pushReq.setData(Collections.singletonList(pushItem));

                // 6. 恢复推送
                try {
                    ResponseResult<String> pushResult = regulatoryPlatformDataService.pushDeviceInfoBatch(pushReq);
                    if (pushResult.isSuccess()) {
                        // 7. 恢复推送状态
                        equipmentCameraService.updatePushStatusByIds(Collections.singletonList(equipmentId), PushStatusEnum.PUSHED.getCode());
                        // 8. 增加资源包使用量
                        resourcePackageMapper.updateUsedCountById(targetPackage.getId(), 1);
                    } else {
                        log.error("恢复推送失败，不恢复资源包: equipmentId={}, reason={}", equipmentId, pushResult.getMessage());
                    }
                } catch (Exception e) {
                    log.error("恢复推送失败: equipmentId={}", equipmentId, e);
                }
            }
        }
    }

    @Override
    @Transactional
    public void restoreDeviceMeituanPushAndOccupy(Long equipmentId) {
        if (equipmentId == null) {
            throw new ServiceException("设备ID不能为空");
        }

        EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
        if (camera == null) {
            throw new ServiceException("设备不存在");
        }

        List<DeviceResourceEntity> expiredPushBindings = deviceResourceMapper.listExpiredPushByEquipmentId(equipmentId, PushTypeEnum.MEITUAN.getCode());
        if (expiredPushBindings == null || expiredPushBindings.isEmpty()) {
            return;
        }

        for (DeviceResourceEntity binding : expiredPushBindings) {
            BodyStr bodyStr = new BodyStr();
            bodyStr.setSociallyUniformNum(camera.getCreditCode());
            bodyStr.setDeviceCode(camera.getDeviceId());
            bodyStr.setChannelNo(camera.getChannelId());
            bodyStr.setDeviceDesc(camera.getDeviceDesc());
            bodyStr.setSyncMode(2);

            try (Response response = meiTuanComponent.syncBind(bodyStr)) {
                if (response.code() == 200) {
                    deviceResourceMapper.restorePush(binding.getId(),binding.getResourceId(), equipmentId, PushTypeEnum.MEITUAN.getCode());
                    resourcePackageMapper.updateUsedCountById(binding.getResourceId(), 1);

                    LambdaUpdateWrapper<EquipmentCameraEntity> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.set(EquipmentCameraEntity::getIsMeituan, true)
                            .eq(EquipmentCameraEntity::getId, equipmentId);
                    equipmentCameraService.update(updateWrapper);

                    log.info("恢复美团推送成功: equipmentId={}", equipmentId);
                }
            } catch (Exception e) {
                log.error("恢复美团推送失败: equipmentId={}", equipmentId, e);
            }
        }
    }

    @Override
    @Transactional
    public void restoreDeviceElemePushAndOccupy(Long equipmentId) {
        if (equipmentId == null) {
            throw new ServiceException("设备ID不能为空");
        }

        EquipmentCameraEntity camera = equipmentCameraService.getById(equipmentId);
        if (camera == null) {
            throw new ServiceException("设备不存在");
        }

        List<DeviceResourceEntity> expiredPushBindings = deviceResourceMapper.listExpiredPushByEquipmentId(equipmentId, PushTypeEnum.TAOBAO_FLASH.getCode());
        if (expiredPushBindings == null || expiredPushBindings.isEmpty()) {
            return;
        }

        for (DeviceResourceEntity binding : expiredPushBindings) {
            try {
                com.unicom.video_server.entity.ElemePushRecord elemePushRecord = elemePushRecordMapper.getPushLicIncludeDeleted(equipmentId);
                String licenseNo;
                if (elemePushRecord != null && elemePushRecord.getLicenseNo() != null) {
                    licenseNo = elemePushRecord.getLicenseNo();
                } else {
                    licenseNo = camera.getTaobaoCreditCode();
                }

                com.unicom.video_server.dto.ElemeDeviceInfoDTO deviceInfo = new com.unicom.video_server.dto.ElemeDeviceInfoDTO();
                if (camera.getMacAddress() != null) {
                    deviceInfo.setDeviceSn(camera.getMacAddress());
                } else {
                    deviceInfo.setDeviceSn(camera.getId().toString());
                }
                deviceInfo.setOutChannel(camera.getChannelId());
                deviceInfo.setDeviceName(camera.getName());
                if (elemePushRecord != null && elemePushRecord.getSubType() != null) {
                    deviceInfo.setSubType(elemePushRecord.getSubType());
                }

                com.unicom.video_server.dto.SyncShopVideoDTO syncDTO = new com.unicom.video_server.dto.SyncShopVideoDTO();
                syncDTO.setLicenseNo(licenseNo);
                syncDTO.setOperateType("1");
                syncDTO.setSupplyId("119");
                syncDTO.setDeviceList(Collections.singletonList(deviceInfo));
                if (elemePushRecord != null) {
                    syncDTO.setShopId(elemePushRecord.getShopId());

                }

                com.alibaba.fastjson.JSONObject result = elemeComponent.syncShopVideoDevices(syncDTO);
                if (result != null && result.getBooleanValue("result")) {
                    deviceResourceMapper.restorePush(binding.getId(), binding.getResourceId(), equipmentId, PushTypeEnum.TAOBAO_FLASH.getCode());
                    resourcePackageMapper.updateUsedCountById(binding.getResourceId(), 1);

                    LambdaUpdateWrapper<EquipmentCameraEntity> updateWrapper = new LambdaUpdateWrapper<>();
                    updateWrapper.set(EquipmentCameraEntity::getIsTaobao, true)
                            .eq(EquipmentCameraEntity::getId, equipmentId);
                    equipmentCameraService.update(updateWrapper);

                    elemePushRecordMapper.restoreByEquipmentId(equipmentId);
                    log.info("恢复淘宝推送成功: equipmentId={}", equipmentId);
                }
            } catch (Exception e) {
                log.error("恢复淘宝推送失败: equipmentId={}", equipmentId, e);
            }
        }
    }

    /**
     * 构建包含分页信息和资源包汇总信息的返回结果
     */
    private PageUserResourceDeviceResultVO buildPageUserResourceDeviceResult(IPage<PageUserResourceDeviceVo> page,
                                                                             Integer totalCount,
                                                                             Integer usedCount,
                                                                             Integer resourceRemain) {
        PageUserResourceDeviceResultVO resultVO = new PageUserResourceDeviceResultVO();
        resultVO.setRecords(page.getRecords());
        resultVO.setTotal(page.getTotal());
        resultVO.setSize(page.getSize());
        resultVO.setCurrent(page.getCurrent());
        resultVO.setPages(page.getPages());
        resultVO.setTotalCount(totalCount);
        resultVO.setUsedCount(usedCount);
        resultVO.setResourceRemain(resourceRemain);
        return resultVO;
    }
    @Override
    public List<Map<String, String>> getResourceScenes() {
        return resourcePackageMapper.getResourceScenes();
    }

    @Override
    public List<String> getCloudDays() {
        return resourcePackageMapper.getCloudDays();
    }

    @Override
    public List<Map<String, Object>> getProductTypeOptions() {
        currentResourceRegion();
        return resourcePackageMapper.getProductTypeOptions();
    }

    @Override
    public List<SceneResourceRemainVO> listSceneResourceRemainByUser(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        return resourcePackageMapper.listSceneResourceRemainByUser(userId);
    }

    @Override
    /**
     * 计算某设备在当前账号下“可选择”的算法集合。
     * 可选算法来源于当前账号所有仍有剩余额度的算法场景（与 /resource/sceneRemain 使用同一场景集合），
     * 再结合设备已有的 ai_device_config 配置，为每个算法标记 configured / isStarted 等状态，
     * 以保证返回结构与 listEquipmentAlgorithmSceneConfiguration / /video/getAlgorithmList 完全一致。
     */
    public List<AlgorithmSceneConfigurationVO> listSelectableAlgorithms(Long equipmentId, Long userId) {
        if (equipmentId == null || userId == null) {
            return Collections.emptyList();
        }

        // 1. 获取当前账号下存在剩余额度的场景（与 /sceneRemain 复用同一统计逻辑，保证前后端场景来源一致）
        List<SceneResourceRemainVO> sceneRemainList = listSceneResourceRemainByUser(userId);
        if (sceneRemainList == null || sceneRemainList.isEmpty()) {
            return Collections.emptyList();
        }
        List<Integer> sceneIds = sceneRemainList.stream()
                .map(SceneResourceRemainVO::getSceneId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (sceneIds.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 基于场景ID列表查询对应的算法集合（附带场景名称、是否需要间隔时间标记）
        List<AlgorithmSceneConfigurationVO> baseList =
                resourcePackageMapper.listAlgorithmsBySceneIds(sceneIds);
        if (baseList == null || baseList.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. 查询该设备在 ai_device_config 中的已配置算法，用于后续标记 configured / isStarted
        List<AiDeviceConfigEntity> configEntities = aiDeviceConfigMapper.selectList(
                new QueryWrapper<AiDeviceConfigEntity>()
                        .eq("equipment_id", equipmentId)
                        .eq("delete_status", 0)
        );
        Map<Integer, AiDeviceConfigEntity> configMap = configEntities == null
                ? Collections.emptyMap()
                : configEntities.stream()
                .filter(Objects::nonNull)
                .filter(c -> c.getAlgorithmId() != null)
                .collect(Collectors.toMap(
                        c -> c.getAlgorithmId().intValue(),
                        c -> c,
                        (existing, replacement) -> existing
                ));

        // 4. 按设备维度补齐字段，构造与 /getAlgorithmList 相同结构的结果列表，并填充 resourceId、剩余可用量
        List<AlgorithmSceneConfigurationVO> result = new ArrayList<>(baseList.size());
        for (AlgorithmSceneConfigurationVO base : baseList) {
            AlgorithmSceneConfigurationVO vo = new AlgorithmSceneConfigurationVO();
            vo.setAlgorithmId(base.getAlgorithmId());
            vo.setAlgorithmName(base.getAlgorithmName());
            vo.setAlgorithmCode(base.getAlgorithmCode());
            vo.setResourceAlgorithmSceneName(base.getResourceAlgorithmSceneName());
            vo.setIsNeedIntervalTime(base.getIsNeedIntervalTime());
            vo.setEquipmentId(String.valueOf(equipmentId));

            AiDeviceConfigEntity config = base.getAlgorithmId() == null
                    ? null
                    : configMap.get(base.getAlgorithmId());
            if (config != null) {
                vo.setConfigured(Boolean.TRUE);
                vo.setIsStarted(config.getIsStarted() != null ? config.getIsStarted() : Boolean.FALSE);
            } else {
                vo.setConfigured(Boolean.FALSE);
                vo.setIsStarted(Boolean.FALSE);
            }

            // 算法对应的 resourceId 与剩余可用量：优先设备已绑定且可用有剩余的资源包，否则取用户下任一可用有剩余的资源包
            Long algorithmIdLong = base.getAlgorithmId() == null ? null : base.getAlgorithmId().longValue();
            Long resourceId = algorithmIdLong == null ? null
                    : deviceResourceService.getResourceIdByEquipmentIdAndAlgorithmId(equipmentId, algorithmIdLong);
            if (resourceId == null && algorithmIdLong != null) {
                resourceId = resourcePackageMapper.getOneResourceIdByUserAndAlgorithm(userId, algorithmIdLong);
            }
            if (resourceId != null) {
                vo.setResourceId(resourceId);
                Integer remain = getAiResourceRemainCount(resourceId);
                vo.setRemainCount(remain);
            }

            result.add(vo);
        }

        return result;
    }

    /**
     * admin手动下发资源包
     * @param addResourceVO
     */
    @Override
    @Transactional
    public void adminAddResourcePackage(AddResourceVO addResourceVO) {
        String phone = AesEncryptUtil.aesEncrypt(addResourceVO.getUsername());
        UserEntity user = userMapper.getByUsername(phone);
        if(user == null){
            //新建账号
            Pattern pr = Pattern.compile(IConstants.PHONE_REGEX);
            Matcher m = pr.matcher(addResourceVO.getUsername());
            if(!m.matches()){
                throw new RuntimeException("手机号不符合规范");
            }
            UserEntity userEntity = new UserEntity();
            userEntity.setUsername(phone);
            userMapper.insert(userEntity);
            user = userEntity;
        }
        List<ResourcePackageEntity> result = new ArrayList<>();
        for (AddResourceVO.ResourceInfo resourceInfo:addResourceVO.getResources()) {
            // 校验resourceType是否为空
            if(resourceInfo.getResourceType() == null){
                throw new RuntimeException("资源包类型不能为空");
            }

            ResourcePackageEntity resourcePackageEntity = new ResourcePackageEntity();
            resourcePackageEntity.setUserId(user.getId());
            resourcePackageEntity.setResourceType(resourceInfo.getResourceType());
            resourcePackageEntity.setStartDate(resourceInfo.getStartDate());
            resourcePackageEntity.setEndDate(resourceInfo.getEndDate());
            resourcePackageEntity.setTotalCount(resourceInfo.getNum());

            // 根据resourceType处理不同类型的资源包
            if(resourceInfo.getResourceType() == 1){
                // 云存储类型，只需要云存天数
                ResourcePackageTypeDTO resourcePackageTypeDTO = getTypeByCloudAndScene(resourceInfo.getRecordDays(), resourceInfo.getTypeValue());
                if(resourcePackageTypeDTO == null){
                    throw new RuntimeException("未找到对应的云存天数配置，请检查recordDays参数");
                }
                resourcePackageEntity.setResourceTypeId(resourcePackageTypeDTO.getId());
            } else if(resourceInfo.getResourceType() == 2){
                // AI算法类型，需要云存天数和场景ID
                ResourcePackageTypeDTO resourcePackageTypeDTO = getTypeByCloudAndScene(resourceInfo.getRecordDays(),
                        resourceInfo.getTypeValue());
                if(resourcePackageTypeDTO == null){
                    throw new RuntimeException("未找到对应的云存天数和场景配置，请检查recordDays和typeValue参数");
                }
                resourcePackageEntity.setResourceTypeId(resourcePackageTypeDTO.getId());
            } else if(resourceInfo.getResourceType() == 3){
                // 平台推送类型，不需要关联resource_package_type表
                resourcePackageEntity.setResourceTypeId(null);
            } else {
                throw new RuntimeException("资源包类型不正确，必须为1-云存储，2-AI算法，3-平台推送");
            }

            result.add(resourcePackageEntity);
        }
        saveBatch(result);
    }

    @Override
    public void fixUnbind() {
        List<ResourcePackageEntity> resourcePackage = resourcePackageMapper.fixUnbind();
        for (ResourcePackageEntity r : resourcePackage) {
            // 前置防护1：避免usedCount/totalCount空指针，提前过滤无可用额度的资源包
            if (r.getUsedCount() == null || r.getTotalCount() == null) {
                continue;
            }
            int usedCount = r.getUsedCount();
            int totalCount = r.getTotalCount();
            if (usedCount >= totalCount) {
                continue; // 无可用额度，直接跳过内层循环
            }
            // 2. 查询当前资源包用户的所有未绑定设备
            List<EquipmentCameraEntity> entities = equipmentCameraMapper.unbindEquipments(r.getUserId());
            // 前置防护2：设备列表为空/Null，直接跳过（无设备可绑，无需更新）
            if (entities == null || entities.isEmpty()) {
                continue;
            }
            // 3. 定义设备索引（核心：用于取下一条设备，避免重复绑定同一台，防止索引越界）
            int equipmentIndex = 0;
            // 4. 你的指定循环：按剩余额度循环（usedCount=1，totalCount=3 → 循环2次）
            for (int i = usedCount; i < totalCount; i++) {
                // 防护3：设备已耗尽（当前索引超过设备列表长度），直接退出循环
                if (equipmentIndex >= entities.size()) {
                    break;
                }
                // ---------------------- 循环内核心业务逻辑 ----------------------
                // 步骤1：获取当前要绑定的设备（取下一条设备，通过索引递增实现）
                EquipmentCameraEntity targetEquipment = entities.get(equipmentIndex);
                // 步骤2：将当前资源包ID赋值给设备（更新设备的resource_id）
                targetEquipment.setResourceId(r.getId());
                LambdaUpdateWrapper<EquipmentCameraEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.eq(EquipmentCameraEntity::getId,targetEquipment.getId())
                                .set(EquipmentCameraEntity::getResourceId,r.getId());
                equipmentCameraService.update(lambdaUpdateWrapper);
                // 步骤3：更新资源包的used_count（两种安全方式可选，推荐方式2）
                // 方式1：内存计算后更新（适合无并发场景，直观）
                resourcePackageMapper.updateUsedCountById(r.getId(),1);
                // 步骤4：设备索引递增（核心：取下一条设备，确保下一次循环绑定新设备）
                equipmentIndex++;
                // 可选：日志打印，验证绑定过程
                System.out.printf("资源包%s：已绑定第%d台设备%s，usedCount更新为%d%n",
                        r.getId(), equipmentIndex, targetEquipment.getId(), r.getUsedCount() + 1);
                // ----------------------------------------------------------------
            }
        }
    }

    @Override
    public void fixHistory() {
        List<ResourcePackageEntity> resourcePackage = resourcePackageMapper.fixHistory();
        for (ResourcePackageEntity r : resourcePackage) {
            // 前置防护1：避免usedCount/totalCount空指针，提前过滤无可用额度的资源包
            if (r.getUsedCount() == null || r.getTotalCount() == null) {
                continue;
            }
            int usedCount = r.getUsedCount();
            int totalCount = r.getTotalCount();
            if (usedCount >= totalCount) {
                continue; // 无可用额度，直接跳过内层循环
            }
            // 2. 查询当前资源包用户的所有未绑定设备
            List<EquipmentCameraEntity> entities = equipmentCameraMapper.historyEquipments(r.getUserId());
            // 前置防护2：设备列表为空/Null，直接跳过（无设备可绑，无需更新）
            if (entities == null || entities.isEmpty()) {
                continue;
            }
            // 3. 定义设备索引（核心：用于取下一条设备，避免重复绑定同一台，防止索引越界）
            int equipmentIndex = 0;
            // 4. 你的指定循环：按剩余额度循环（usedCount=1，totalCount=3 → 循环2次）
            for (int i = usedCount; i < totalCount; i++) {
                // 防护3：设备已耗尽（当前索引超过设备列表长度），直接退出循环
                if (equipmentIndex >= entities.size()) {
                    break;
                }
                // ---------------------- 循环内核心业务逻辑 ----------------------
                // 步骤1：获取当前要绑定的设备（取下一条设备，通过索引递增实现）
                EquipmentCameraEntity targetEquipment = entities.get(equipmentIndex);
                // 步骤2：将当前资源包ID赋值给设备（更新设备的resource_id）
                targetEquipment.setResourceId(r.getId());
                LambdaUpdateWrapper<EquipmentCameraEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.eq(EquipmentCameraEntity::getId,targetEquipment.getId())
                        .set(EquipmentCameraEntity::getHistoryResourceId,r.getId());
                equipmentCameraService.update(lambdaUpdateWrapper);
                // 步骤3：更新资源包的used_count（两种安全方式可选，推荐方式2）
                // 方式1：内存计算后更新（适合无并发场景，直观）
//                resourcePackageMapper.updateUsedCountById(r.getId(),1);
                // 步骤4：设备索引递增（核心：取下一条设备，确保下一次循环绑定新设备）
                equipmentIndex++;
                // 可选：日志打印，验证绑定过程
                System.out.printf("资源包%s：已绑定第%d台设备%s，usedCount更新为%d%n",
                        r.getId(), equipmentIndex, targetEquipment.getId(), r.getUsedCount() + 1);
                // ----------------------------------------------------------------
            }
        }
    }

    @Override
    public void fixHistoryPushData() {
        LambdaUpdateWrapper<ResourcePackageEntity> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ResourcePackageEntity::getDeleteStatus, 0)
                .eq(ResourcePackageEntity::getResourceType, 3)
                .setSql("total_count = total_count * 4");
        this.update(updateWrapper);
        log.info("[fixHistoryPushData] 推送包totalCount×4 批量更新完成");

        LambdaQueryWrapper<EquipmentCameraEntity> cameraWrapper = new LambdaQueryWrapper<>();
        cameraWrapper.eq(EquipmentCameraEntity::getIsMeituan, true)
                .eq(EquipmentCameraEntity::getDeleteStatus, false);
        List<EquipmentCameraEntity> meituanCameras = equipmentCameraService.list(cameraWrapper);
        log.info("[fixHistoryPushData] 查询到isMeituan=true的设备数量: {}", meituanCameras.size());

        int fixedCount = 0;
        for (EquipmentCameraEntity camera : meituanCameras) {
            Long existResourceId = deviceResourceMapper.getResourceIdByEquipmentIdForPush(camera.getId(), PushTypeEnum.MEITUAN.getCode());
            if (existResourceId != null) {
                continue;
            }

            ResourcePackageEntity targetPushPackage = null;
            if (camera.getResourceId() != null) {
                ResourcePackageEntity cloudPackage = this.getById(camera.getResourceId());
                if (cloudPackage != null) {
                    LambdaQueryWrapper<ResourcePackageEntity> pushQuery = new LambdaQueryWrapper<>();
                    pushQuery.eq(ResourcePackageEntity::getServiceId, cloudPackage.getServiceId())
                            .eq(ResourcePackageEntity::getUserIdCbss, cloudPackage.getUserIdCbss())
                            .eq(ResourcePackageEntity::getResourceType, 3)
                            .eq(ResourcePackageEntity::getUserId, cloudPackage.getUserId())
                            .eq(ResourcePackageEntity::getDeleteStatus, false);
                    targetPushPackage = this.getOne(pushQuery);
                }
            }

            if (targetPushPackage == null && camera.getHistoryResourceId() != null) {
                ResourcePackageEntity historyCloudPackage = this.getById(camera.getHistoryResourceId());
                if (historyCloudPackage != null) {
                    LambdaQueryWrapper<ResourcePackageEntity> pushQuery = new LambdaQueryWrapper<>();
                    pushQuery.eq(ResourcePackageEntity::getServiceId, historyCloudPackage.getServiceId())
                            .eq(ResourcePackageEntity::getUserIdCbss, historyCloudPackage.getUserIdCbss())
                            .eq(ResourcePackageEntity::getResourceType, 3)
                            .eq(ResourcePackageEntity::getUserId, historyCloudPackage.getUserId())
                            .eq(ResourcePackageEntity::getDeleteStatus, false);
                    targetPushPackage = this.getOne(pushQuery);
                }
            }

            if (targetPushPackage == null) {
                log.warn("[fixHistoryPushData] 设备ID={}未找到对应的推送包, resourceId={}, historyResourceId={}",
                        camera.getId(), camera.getResourceId(), camera.getHistoryResourceId());
                continue;
            }

            DeviceResourceEntity deviceResource = new DeviceResourceEntity();
            deviceResource.setResourceId(targetPushPackage.getId());
            deviceResource.setEquipmentId(camera.getId());
            deviceResource.setResourceTypeId(null);
            deviceResource.setDeleteStatus(0);
            deviceResource.setDeleteMethod(0);
            deviceResource.setPushType(PushTypeEnum.MEITUAN.getCode());
            deviceResourceMapper.insert(deviceResource);

            resourcePackageMapper.updateUsedCountById(targetPushPackage.getId(), 1);
            fixedCount++;
            log.info("[fixHistoryPushData] 补录美团推送绑定: 设备ID={}, 推送包ID={}", camera.getId(), targetPushPackage.getId());
        }
        log.info("[fixHistoryPushData] 处理完成, 美团推送补录数: {}", fixedCount);
    }

    @Override
    public List<BindableDeviceVO> listBindableDevices(Long userId, Long excludeResourceId) {
        ResourcePackageEntity resourcePackage = this.getById(excludeResourceId);
        String region = requireBindingResource(resourcePackage, SessionUserUtils.getUser().getId());
        userId = resourcePackage.getUserId();
        Integer resourceType = resourcePackage.getResourceType();
        List<BindableDeviceVO> devices;
        if (resourceType != null && (resourceType == 2 || resourceType == 3)) {
            // AI 算法 / 平台推送：基于 device_resource 排除已绑定设备
            Integer resourceTypeId = resourceType == 3 ? null : resourcePackage.getResourceTypeId();
            devices = resourcePackageMapper.listBindableDevicesForAiPush(userId, excludeResourceId, resourceTypeId, region);
        } else {
            devices = resourcePackageMapper.listBindableDevices(userId, excludeResourceId, region);
        }
        return devices;
    }

    @Override
    public void checkDeviceBindingPermission(Long resourceId, Long equipmentId, Long operatorId) {
        ResourcePackageEntity resource = getById(resourceId);
        String region = requireBindingResource(resource, operatorId);
        requireBindingDevices(resource, Collections.singletonList(equipmentId), region);
    }

    /** C06：管理角色同时校验资源账号地域和设备实际地域，普通用户仅操作自有资源。 */
    private String requireBindingResource(ResourcePackageEntity resource, Long operatorId) {
        if (resource == null || !Integer.valueOf(0).equals(resource.getDeleteStatus())) {
            throw new ServiceException("资源包不存在或已删除");
        }
        UserEntity operator = operatorId == null ? null : userMapper.getById(operatorId);
        if (operator == null || operator.isDeleteStatus()) {
            throw new ServiceException(IConstants.NO_PERMISSION);
        }
        if (!AesEncryptUtil.aesEncrypt("admin").equals(operator.getUsername())
                && !Integer.valueOf(1).equals(operator.getIsCityAccount())
                && !Integer.valueOf(2).equals(operator.getIsCityAccount())) {
            if (!Objects.equals(operatorId, resource.getUserId())) {
                throw new ServiceException(IConstants.NO_PERMISSION);
            }
            return null;
        }
        String region = resourceRegion(operator);
        UserEntity owner = userMapper.getById(resource.getUserId());
        if (owner == null || owner.isDeleteStatus() || !inBindingRegion(region, owner.getRegionId())) {
            throw new ServiceException(IConstants.NO_PERMISSION);
        }
        return region;
    }

    private boolean inBindingRegion(String region, String actual) {
        return region == null || (actual != null && actual.matches("[0-9]{4}|[0-9]{6}")
                && (region.length() == 4 ? actual.startsWith(region) : actual.equals(region)));
    }

    private List<Long> requireBindingDevices(ResourcePackageEntity resource, List<Long> ids, String region) {
        if (ids == null || ids.isEmpty() || ids.contains(null)) {
            throw new ServiceException("设备ID列表不能为空且不能包含空值");
        }
        List<Long> unique = new ArrayList<>(new LinkedHashSet<>(ids));
        List<EquipmentCameraEntity> devices = equipmentCameraService.listByIds(unique);
        if (devices == null || devices.size() != unique.size()) {
            throw new ServiceException("部分设备不存在");
        }
        for (EquipmentCameraEntity device : devices) {
            if (Boolean.TRUE.equals(device.getDeleteStatus())
                    || !Objects.equals(resource.getUserId(), device.getUserId())
                    || !inBindingRegion(region, device.getAreaCode())) {
                throw new ServiceException("设备已删除、归属不一致或不在授权辖区");
            }
        }
        return unique;
    }

    private void changeBindingQuota(Long resourceId, int delta) {
        if (delta != 0 && resourcePackageMapper.updateUsedCountById(resourceId, delta) != 1) {
            throw new ServiceException("资源包额度更新失败，请刷新后重试");
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean migrateRevokedOrderResources(List<Long> resourceIds) {
        Map<Long, Long> replacements = new LinkedHashMap<>();
        String targetOrderId = null;
        for (Long id : new TreeSet<>(resourceIds)) {
            ResourcePackageEntity source = resourcePackageMapper.selectById(id);
            if (source == null || source.getOrderId() == null || source.getOrderId().trim().isEmpty()
                    || source.getUserIdCbss() == null || source.getUserIdCbss().trim().isEmpty()
                    || source.getServiceId() == null || source.getServiceId().trim().isEmpty()
                    || source.getResourceType() == null) {
                return false;
            }
            ResourcePackageEntity target = resourcePackageMapper.findRevokeReplacement(source, targetOrderId);
            if (target == null) {
                return false;
            }
            targetOrderId = target.getOrderId();
            replacements.put(id, target.getId());
        }
        // 所有包都能接续才迁移；统一按主键顺序锁包，失败由调用方恢复原有撤单流程。
        Set<Long> lockIds = new TreeSet<>(resourceIds);
        lockIds.addAll(replacements.values());
        Map<Long, ResourcePackageEntity> locked = new HashMap<>();
        for (Long id : lockIds) {
            locked.put(id, resourcePackageMapper.lockForBinding(id));
        }
        for (Map.Entry<Long, Long> entry : replacements.entrySet()) {
            ResourcePackageEntity source = locked.get(entry.getKey());
            ResourcePackageEntity target = locked.get(entry.getValue());
            requireMigrationPackages(source, target, targetOrderId);
            int used = source.getUsedCount();
            if (source.getResourceType() == 2
                    && (long) resourcePackageMapper.countAiUsedByAlgorithms(source.getId())
                    + resourcePackageMapper.countAiUsedByAlgorithms(target.getId()) > target.getTotalCount()) {
                throw new ServiceException("接续AI资源包剩余额度不足");
            }
            changeBindingQuota(target.getId(), used);
            if (source.getResourceType() == 1) {
                migrateCloudBindings(source, target);
            } else {
                migrateRelationBindings(source, target);
            }
            if (resourcePackageMapper.update(null, new LambdaUpdateWrapper<ResourcePackageEntity>()
                    .eq(ResourcePackageEntity::getId, source.getId())
                    .eq(ResourcePackageEntity::getDeleteStatus, 0)
                    .eq(ResourcePackageEntity::getUsedCount, used)
                    .set(ResourcePackageEntity::getUsedCount, 0)
                    .set(ResourcePackageEntity::getDeleteStatus, 1)) != 1) {
                throw new ServiceException("撤单资源包回收失败");
            }
        }
        return !replacements.isEmpty();
    }

    private void requireMigrationPackages(ResourcePackageEntity source, ResourcePackageEntity target, String targetOrderId) {
        Date now = new Date();
        if (source == null || target == null || !Integer.valueOf(0).equals(source.getDeleteStatus())
                || !Integer.valueOf(0).equals(target.getDeleteStatus())
                || !Arrays.asList(1, 2, 3).contains(source.getResourceType())
                || source.getUserId() == null || !Objects.equals(source.getUserId(), target.getUserId())
                || !Objects.equals(source.getUserIdCbss(), target.getUserIdCbss())
                || !Objects.equals(source.getServiceId(), target.getServiceId())
                || !Objects.equals(source.getResourceType(), target.getResourceType())
                || !Objects.equals(source.getResourceTypeId(), target.getResourceTypeId())
                || (source.getResourceType() == 2 && source.getResourceTypeId() == null)
                || !Objects.equals(source.getMeiTuan() == null ? 0 : source.getMeiTuan(),
                        target.getMeiTuan() == null ? 0 : target.getMeiTuan())
                || !Objects.equals(targetOrderId, target.getOrderId())
                || Objects.equals(source.getOrderId(), target.getOrderId())
                || target.getStartDate() == null || target.getStartDate().after(now)
                || target.getEndDate() == null || target.getEndDate().before(java.sql.Date.valueOf(LocalDate.now()))
                || source.getUsedCount() == null || source.getUsedCount() < 0
                || target.getUsedCount() == null || target.getUsedCount() < 0 || target.getTotalCount() == null
                || (long) source.getUsedCount() + target.getUsedCount() > target.getTotalCount()) {
            throw new ServiceException("资源包不满足接续条件");
        }
    }

    private void migrateCloudBindings(ResourcePackageEntity source, ResourcePackageEntity target) {
        int migrated = 0;
        while (true) {
            List<EquipmentCameraEntity> devices = equipmentCameraMapper.selectList(new LambdaQueryWrapper<EquipmentCameraEntity>()
                    .select(EquipmentCameraEntity::getId, EquipmentCameraEntity::getUserId)
                    .eq(EquipmentCameraEntity::getResourceId, source.getId())
                    .eq(EquipmentCameraEntity::getDeleteStatus, false)
                    .orderByAsc(EquipmentCameraEntity::getId).last("LIMIT 500 FOR UPDATE"));
            if (devices.isEmpty()) {
                break;
            }
            for (EquipmentCameraEntity device : devices) {
                if (!Objects.equals(source.getUserId(), device.getUserId())) {
                    throw new ServiceException("接续设备归属不一致");
                }
            }
            int changed = equipmentCameraMapper.update(null, new LambdaUpdateWrapper<EquipmentCameraEntity>()
                    .in(EquipmentCameraEntity::getId, devices.stream().map(EquipmentCameraEntity::getId).collect(Collectors.toList()))
                    .eq(EquipmentCameraEntity::getResourceId, source.getId())
                    .eq(EquipmentCameraEntity::getDeleteStatus, false)
                    .set(EquipmentCameraEntity::getResourceId, target.getId())
                    .set(EquipmentCameraEntity::getHistoryResourceId, source.getId())
                    .set(EquipmentCameraEntity::getIsSyncCloud, false));
            if (changed != devices.size()) {
                throw new ServiceException("云存绑定迁移失败");
            }
            migrated += changed;
        }
        if (migrated != source.getUsedCount()) {
            throw new ServiceException("云存资源占用与绑定数量不一致");
        }
    }

    private void migrateRelationBindings(ResourcePackageEntity source, ResourcePackageEntity target) {
        while (true) {
            List<DeviceResourceEntity> bindings = deviceResourceMapper.selectList(new LambdaQueryWrapper<DeviceResourceEntity>()
                    .select(DeviceResourceEntity::getId, DeviceResourceEntity::getEquipmentId,
                            DeviceResourceEntity::getResourceTypeId, DeviceResourceEntity::getPushType)
                    .eq(DeviceResourceEntity::getResourceId, source.getId())
                    .eq(DeviceResourceEntity::getDeleteStatus, 0)
                    .orderByAsc(DeviceResourceEntity::getId).last("LIMIT 500 FOR UPDATE"));
            if (bindings.isEmpty()) {
                return;
            }
            for (DeviceResourceEntity binding : bindings) {
                EquipmentCameraEntity device = equipmentCameraMapper.selectById(binding.getEquipmentId());
                if (device == null || !Boolean.FALSE.equals(device.getDeleteStatus())
                        || !Objects.equals(source.getUserId(), device.getUserId())) {
                    throw new ServiceException("接续设备已删除或归属不一致");
                }
                boolean duplicate;
                if (source.getResourceType() == 2) {
                    if (!Objects.equals(source.getResourceTypeId(), binding.getResourceTypeId())) {
                        throw new ServiceException("接续算法类型不一致");
                    }
                    duplicate = deviceResourceMapper.existsByEquipmentIdAndResourceIdAi(
                            binding.getEquipmentId(), target.getId(), target.getResourceTypeId());
                } else {
                    if (binding.getResourceTypeId() != null) {
                        throw new ServiceException("接续推送绑定类型不一致");
                    }
                    duplicate = deviceResourceMapper.existsByEquipmentIdAndResourceIdPush(
                            binding.getEquipmentId(), target.getId(), binding.getPushType());
                }
                if (duplicate || deviceResourceMapper.updateResourceIdById(
                        binding.getId(), target.getId(), binding.getResourceTypeId()) != 1) {
                    throw new ServiceException("资源绑定重复或迁移失败");
                }
                if (PushTypeEnum.TAOBAO_FLASH.getCode().equals(binding.getPushType())) {
                    // 淘宝推送记录也保存资源包归属，保持许可证和外部推送状态不变。
                    int changed;
                    do {
                        changed = elemePushRecordMapper.update(null, new LambdaUpdateWrapper<ElemePushRecord>()
                                .eq(ElemePushRecord::getEquipmentId, binding.getEquipmentId())
                                .eq(ElemePushRecord::getResourceId, source.getId())
                                .eq(ElemePushRecord::getDeleteStatus, 0)
                                .set(ElemePushRecord::getResourceId, target.getId()).last("LIMIT 500"));
                    } while (changed == 500);
                }
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindDevicesToResource(BindDeviceDTO bindDeviceDTO) {
        Long resourceId = bindDeviceDTO.getResourceId();
        Long operatorId = bindDeviceDTO.getOperatorUserId() == null
                ? SessionUserUtils.getUser().getId() : bindDeviceDTO.getOperatorUserId();
        ResourcePackageEntity resourcePackage = resourcePackageMapper.lockForBinding(resourceId);
        String region = requireBindingResource(resourcePackage, operatorId);
        List<Long> equipmentIds = requireBindingDevices(resourcePackage, bindDeviceDTO.getEquipmentIds(), region);
        log.info("资源绑定, operatorId={}, resourceId={}, equipmentIds={}", operatorId, resourceId, equipmentIds);

        Integer resourceType = resourcePackage.getResourceType();
        if (resourceType != null && resourceType == 2) {
            bindDevicesToResourceAi(resourcePackage, equipmentIds, resourcePackage.getUserId());
            return;
        }
        if (resourceType != null && resourceType == 3) {
            bindDevicesToResourcePush(resourcePackage, equipmentIds);
            return;
        }
        // resource_type=1 或 null：云存储，使用 equipment_camera.resource_id
        bindDevicesToResourceCloud(resourcePackage, equipmentIds);
    }

    /**
     * 云存储资源包：绑定设备到 equipment_camera.resource_id
     */
    private void bindDevicesToResourceCloud(ResourcePackageEntity resourcePackage, List<Long> equipmentIds) {
        Long resourceId = resourcePackage.getId();
        equipmentIds = equipmentCameraService.listByIds(equipmentIds).stream()
                .filter(device -> !resourceId.equals(device.getResourceId()))
                .map(EquipmentCameraEntity::getId).collect(Collectors.toList());
        if (equipmentIds.isEmpty()) {
            return;
        }
        Integer remainingCount = resourcePackage.getTotalCount() - resourcePackage.getUsedCount();
        if (remainingCount < equipmentIds.size()) {
            throw new ServiceException("资源包剩余额度不足，当前剩余：" + remainingCount + "，需要绑定：" + equipmentIds.size());
        }

        List<EquipmentCameraEntity> equipments = equipmentCameraService.listByIds(equipmentIds);
        if (equipments.size() != equipmentIds.size()) {
            throw new ServiceException("部分设备不存在");
        }

        Long currentUserId = resourcePackage.getUserId();
        for (EquipmentCameraEntity equipment : equipments) {
            if (!equipment.getUserId().equals(currentUserId)) {
                throw new ServiceException("设备：" + equipment.getName() + " 不属于当前用户");
            }
        }

        Map<Long, Long> oldResourceIdMap = new HashMap<>();
        for (EquipmentCameraEntity equipment : equipments) {
            if (equipment.getResourceId() != null && !equipment.getResourceId().equals(resourceId)) {
                oldResourceIdMap.put(equipment.getId(), equipment.getResourceId());
            }
        }

        resourcePackageMapper.batchUpdateDeviceResourceId(equipmentIds, resourceId, null);
        changeBindingQuota(resourceId, equipmentIds.size());

        if (!oldResourceIdMap.isEmpty()) {
            Map<Long, Integer> oldResourceCountMap = new HashMap<>();
            for (Long oldResourceId : oldResourceIdMap.values()) {
                oldResourceCountMap.put(oldResourceId, oldResourceCountMap.getOrDefault(oldResourceId, 0) + 1);
            }
            for (Map.Entry<Long, Integer> entry : oldResourceCountMap.entrySet()) {
                changeBindingQuota(entry.getKey(), -entry.getValue());
            }
        }

        ResourcePackageTypeDTO resourcePackageType = resourcePackageMapper.getResourcePackageType(resourcePackage.getResourceTypeId());
        if (resourcePackageType != null && resourcePackageType.getCloudRecordDays() != null) {
            for (Long equipmentId : equipmentIds) {
                try {
                    EquipmentCameraEntity equipment = equipmentCameraService.getById(equipmentId);
                    if (equipment != null) {
                        UpdateWrapper<EquipmentCameraEntity> updateWrapper = new UpdateWrapper<>();
                        updateWrapper.eq("id", equipment.getId());
                        updateWrapper.set("is_sync_cloud", false);
                        equipmentCameraMapper.update(null, updateWrapper);
                        Response response = videoPlatformComponent.updateCloudRecordDays(equipment.getDeviceId(), equipment.getChannelId(),
                                resourcePackageType.getCloudRecordDays());
                        if (response.body() != null) {
                            Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                            response.close();
                            if (!"0".equals(map.get("code").toString())) {
                                log.info("设备云存设置失败,设备编号:{}",equipment.getChannelId());
                            } else {
                                log.info("设备云存设置成功");
                                updateWrapper.set("is_sync_cloud", true);
                                equipmentCameraMapper.update(null, updateWrapper);

                            }
                        }
                    }
                } catch (Exception e) {
                    log.error("更新设备{}云存天数失败", equipmentId, e);
                }
            }
        }
    }

    /**
     * AI 算法资源包：绑定设备到 device_resource
     */
    private void bindDevicesToResourceAi(ResourcePackageEntity resourcePackage, List<Long> equipmentIds, Long operatorUserId) {
        Long resourceId = resourcePackage.getId();
        Integer resourceTypeId = resourcePackage.getResourceTypeId();
        if (resourceTypeId == null) {
            throw new ServiceException("AI算法资源包缺少 resource_type_id 配置");
        }
        List<EquipmentCameraEntity> equipments = equipmentCameraService.listByIds(equipmentIds);
        if (equipments == null || equipments.isEmpty()) {
            return;
        }
        Long currentUserId = operatorUserId != null ? operatorUserId : SessionUserUtils.getUser().getId();
        for (EquipmentCameraEntity e : equipments) {
            if (!e.getUserId().equals(currentUserId)) {
                throw new ServiceException("设备：" + e.getName() + " 不属于当前用户");
            }
        }
        List<Long> needBindIds = equipments.stream()
                .filter(e -> !deviceResourceService.existsByEquipmentIdAndResourceIdAi(e.getId(), resourceId, resourceTypeId))
                .map(EquipmentCameraEntity::getId)
                .collect(Collectors.toList());
        if (needBindIds.isEmpty()) {
            return;
        }
        Integer totalCount = resourcePackage.getTotalCount();
        Integer usedCount = resourcePackage.getUsedCount() == null ? 0 : resourcePackage.getUsedCount();
        if (totalCount != null && usedCount + needBindIds.size() > totalCount) {
            throw new ServiceException("资源包剩余额度不足，当前剩余：" + (totalCount - usedCount) + "，需要绑定：" + needBindIds.size());
        }
        deviceResourceService.bindAi(resourceId, resourceTypeId, needBindIds);
        changeBindingQuota(resourceId, needBindIds.size());
    }

    /**
     * 平台推送资源包：绑定设备到 device_resource
     */
    private void bindDevicesToResourcePush(ResourcePackageEntity resourcePackage, List<Long> equipmentIds) {
        Long resourceId = resourcePackage.getId();
        List<EquipmentCameraEntity> equipments = equipmentCameraService.listByIds(equipmentIds);
        if (equipments == null || equipments.isEmpty()) {
            return;
        }
        Long currentUserId = resourcePackage.getUserId();
        for (EquipmentCameraEntity e : equipments) {
            if (!e.getUserId().equals(currentUserId)) {
                throw new ServiceException("设备：" + e.getName() + " 不属于当前用户");
            }
        }
        List<Long> needBindIds = equipments.stream()
                .filter(e -> !deviceResourceService.existsByEquipmentIdAndResourceIdPush(e.getId(), resourceId, PushTypeEnum.CITY_BUREAU.getCode()))
                .map(EquipmentCameraEntity::getId)
                .collect(Collectors.toList());
        if (needBindIds.isEmpty()) {
            return;
        }
        Integer totalCount = resourcePackage.getTotalCount();
        Integer usedCount = resourcePackage.getUsedCount() == null ? 0 : resourcePackage.getUsedCount();
        if (totalCount != null && usedCount + needBindIds.size() > totalCount) {
            throw new ServiceException("资源包剩余额度不足，当前剩余：" + (totalCount - usedCount) + "，需要绑定：" + needBindIds.size());
        }
        deviceResourceService.bindPush(resourceId, needBindIds, PushTypeEnum.CITY_BUREAU.getCode());
        changeBindingQuota(resourceId, needBindIds.size());
    }

    @Override
    public void unbindDevicesFromResource(UnbindDeviceDTO unbindDeviceDTO) {
        Long resourceId = unbindDeviceDTO.getResourceId();
        ResourcePackageEntity resourcePackage = this.getById(resourceId);
        String region = requireBindingResource(resourcePackage, SessionUserUtils.getUser().getId());
        List<Long> equipmentIds = requireBindingDevices(resourcePackage, unbindDeviceDTO.getEquipmentIds(), region);
        log.info("资源解绑, operatorId={}, resourceId={}, equipmentIds={}", SessionUserUtils.getUser().getId(), resourceId, equipmentIds);

        Integer resourceType = resourcePackage.getResourceType();
        Long currentUserId = resourcePackage.getUserId();
        if (resourceType != null && resourceType == 2) {
            unbindDevicesFromResourceAi(resourcePackage, equipmentIds, currentUserId);
            return;
        }
        if (resourceType != null && resourceType == 3) {
            unbindDevicesFromResourcePush(resourcePackage, equipmentIds, currentUserId);
            return;
        }
        new TransactionTemplate(transactionManager).execute(status -> {
            ResourcePackageEntity locked = resourcePackageMapper.lockForBinding(resourceId);
            List<EquipmentCameraEntity> devices = equipmentCameraService.listByIds(equipmentIds);
            for (EquipmentCameraEntity device : devices) {
                if (!resourceId.equals(device.getResourceId())) {
                    throw new ServiceException("设备未绑定到当前资源包");
                }
            }
            // 保留CBSS云存解绑的联动与外部失败日志补偿；本地写入共同回滚。
            cbssOrderInfoService.unbindEquipment(devices, false);
            ResourcePackageEntity updated = resourcePackageMapper.selectById(resourceId);
            if (updated == null || locked.getUsedCount() == null || updated.getUsedCount() == null
                    || updated.getUsedCount() != locked.getUsedCount() - devices.size()) {
                throw new ServiceException("资源包额度更新失败，请刷新后重试");
            }
            return null;
        });
    }

    @Override
    public List<Integer> getSceneByResourceTypeId() {
        return resourcePackageMapper.getTypeByScene();
    }

    /**
     * 云存储资源包：从 equipment_camera.resource_id 解绑
     */
    private void unbindDevicesFromResourceCloud(ResourcePackageEntity resourcePackage, List<Long> equipmentIds, Long currentUserId) {
        Long resourceId = resourcePackage.getId();
        List<EquipmentCameraEntity> equipments = equipmentCameraService.listByIds(equipmentIds);
        if (equipments.size() != equipmentIds.size()) {
            throw new RuntimeException("部分设备不存在");
        }
        for (EquipmentCameraEntity equipment : equipments) {
            if (!equipment.getUserId().equals(currentUserId)) {
                throw new RuntimeException("设备：" + equipment.getName() + " 不属于当前用户");
            }
            if (!resourceId.equals(equipment.getResourceId())) {
                throw new RuntimeException("设备：" + equipment.getName() + " 未绑定到当前资源包");
            }
        }

        resourcePackageMapper.batchUnbindDevices(equipmentIds);
        resourcePackageMapper.updateUsedCountById(resourceId, -equipmentIds.size());

        for (EquipmentCameraEntity equipment : equipments) {
            try {
                List<EquipmentCameraEntity> equipmentCameraPOList = new ArrayList<>();
                equipmentCameraPOList.add(equipment);
                UpdateWrapper<EquipmentCameraEntity> updateWrapper = new UpdateWrapper<>();
                updateWrapper.eq("id", equipment.getId());
                updateWrapper.set("is_sync_cloud", false);
                equipmentCameraMapper.update(null, updateWrapper);
                Response response = videoPlatformComponent.removeCloudSave(equipmentCameraPOList);
                if (response.body() != null) {
                    Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                    response.close();
                    if (!"0".equals(map.get("code").toString())) {
                        log.info("设备云存设置失败,设备编号:{}",equipment.getChannelId());
                    } else {
                        log.info("设备云存设置成功");
                        updateWrapper.set("is_sync_cloud", true);
                        equipmentCameraMapper.update(null, updateWrapper);

                    }
                }
                log.info("设备{}云存配置已从中台移除", equipment.getName());
            } catch (Exception e) {
                log.error("移除设备{}云存配置失败", equipment.getName(), e);
            }
        }
    }

    /**
     * AI 算法资源包：从 device_resource 解绑，删除 AI 配置
     */
    private void unbindDevicesFromResourceAi(ResourcePackageEntity resourcePackage, List<Long> equipmentIds, Long currentUserId) {
        Long resourceId = resourcePackage.getId();
        Integer resourceTypeId = resourcePackage.getResourceTypeId();
        if (resourceTypeId == null) {
            throw new ServiceException("AI算法资源包缺少 resource_type_id 配置");
        }
        List<EquipmentCameraEntity> equipments = equipmentCameraService.listByIds(equipmentIds);
        if (equipments.size() != equipmentIds.size()) {
            throw new ServiceException("部分设备不存在");
        }
        for (EquipmentCameraEntity equipment : equipments) {
            if (!equipment.getUserId().equals(currentUserId)) {
                throw new ServiceException("设备：" + equipment.getName() + " 不属于当前用户");
            }
            if (!deviceResourceService.existsByEquipmentIdAndResourceIdAi(equipment.getId(), resourceId, resourceTypeId)) {
                throw new ServiceException("设备：" + equipment.getName() + " 未绑定到当前资源包");
            }
        }
        new TransactionTemplate(transactionManager).execute(status -> {
            resourcePackageMapper.lockForBinding(resourceId);
            for (Long id : equipmentIds) {
                if (!deviceResourceService.existsByEquipmentIdAndResourceIdAi(id, resourceId, resourceTypeId)) {
                    throw new ServiceException("设备未绑定到当前资源包");
                }
            }
            // 沿用中台删除失败返回false并记录日志的补偿行为，本地配置与关系共同回滚。
            for (EquipmentCameraEntity equipment : equipments) {
                if (!aiDeviceConfigService.delete(equipment)) {
                    log.warn("设备{}删除AI配置失败，继续解绑", equipment.getName());
                }
            }
            deviceResourceService.unbindAi(resourceId, resourceTypeId, equipmentIds);
            changeBindingQuota(resourceId, -equipmentIds.size());
            return null;
        });
    }

    /**
     * 平台推送资源包：从 device_resource 解绑，取消推送
     */
    private void unbindDevicesFromResourcePush(ResourcePackageEntity resourcePackage, List<Long> equipmentIds, Long currentUserId) {
        Long resourceId = resourcePackage.getId();
        List<EquipmentCameraEntity> equipments = equipmentCameraService.listByIds(equipmentIds);
        if (equipments.size() != equipmentIds.size()) {
            throw new ServiceException("部分设备不存在");
        }
        for (EquipmentCameraEntity equipment : equipments) {
            if (!equipment.getUserId().equals(currentUserId)) {
                throw new ServiceException("设备：" + equipment.getName() + " 不属于当前用户");
            }
            if (!deviceResourceService.existsByEquipmentIdAndResourceIdPush(equipment.getId(), resourceId, PushTypeEnum.CITY_BUREAU.getCode())) {
                throw new ServiceException("设备：" + equipment.getName() + " 未绑定到当前资源包");
            }
        }
        DeviceDeleteReq deleteReq = new DeviceDeleteReq();
        deleteReq.setIds(equipmentIds);
        deleteReq.setDelLogic(Boolean.FALSE);
        ResponseResult<String> cancelResult = regulatoryPlatformDataService.deleteDeviceInfoBatch(deleteReq, null,
                localDeletion -> new TransactionTemplate(transactionManager).execute(status -> {
                    resourcePackageMapper.lockForBinding(resourceId);
                    for (Long id : equipmentIds) {
                        if (!deviceResourceService.existsByEquipmentIdAndResourceIdPush(id, resourceId, PushTypeEnum.CITY_BUREAU.getCode())) {
                            throw new ServiceException("设备未绑定到当前资源包");
                        }
                    }
                    localDeletion.run();
                    equipmentCameraService.updatePushStatusByIds(equipmentIds, PushStatusEnum.NOT_PUSHED.getCode());
                    deviceResourceService.unbindPush(resourceId, equipmentIds, PushTypeEnum.CITY_BUREAU.getCode());
                    changeBindingQuota(resourceId, -equipmentIds.size());
                    return null;
                }));
        if (cancelResult == null || !cancelResult.isSuccess()) {
            throw new ServiceException("取消推送失败：" + (cancelResult == null ? "服务异常" : cancelResult.getMessage()));
        }
    }

    @Override
    public Integer getAiResourceRemainCount(Long resourceId) {
        ResourcePackageEntity entity = getById(resourceId);
        if (entity == null || entity.getResourceType() == null || entity.getResourceType() != 2) {
            return null;
        }
        Integer totalCount = entity.getTotalCount();
        if (totalCount == null) {
            return null;
        }
        Integer usedCount = resourcePackageMapper.countAiUsedByAlgorithms(resourceId);
        int used = usedCount == null ? 0 : usedCount;
        int remain = totalCount - used;
        return Math.max(remain, 0);
    }
}
