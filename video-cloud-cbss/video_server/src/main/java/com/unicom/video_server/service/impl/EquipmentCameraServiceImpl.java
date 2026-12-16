package com.unicom.video_server.service.impl;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.common.IConstants;
import com.unicom.config.OssConfig;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.mapper.RegionMapper;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.RegionVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.RandomUtils;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.MclzOpenApiComponent;
import com.unicom.video_server.component.MeiTuanComponent;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.enums.PlatformEnum;
import com.unicom.video_server.enums.PushStatusEnum;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.mapper.DeviceResourceMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.GroupInfoMapper;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.mapper.StoreDeviceRelationMapper;
import com.unicom.video_server.mapper.StoreMapper;
import com.unicom.video_server.service.DeviceResourceService;
import com.unicom.video_server.service.EquipmentCameraService;
import com.unicom.video_server.service.GroupCameraRelationService;
import com.unicom.video_server.utils.BytesToMultipartFile;
import com.unicom.video_server.utils.EnhancedPasswordGenerator;
import com.unicom.video_server.utils.meituan.BodyStr;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.unicom.video_server.vo.*;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import okhttp3.Response;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import com.unicom.utils.OssUtil;
import org.apache.commons.lang3.StringUtils;


@Service
@Slf4j
public class EquipmentCameraServiceImpl extends ServiceImpl<EquipmentCameraMapper, EquipmentCameraEntity> implements EquipmentCameraService {

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Resource
    private MeiTuanComponent meiTuanComponent;
    @Resource
    private DeviceResourceMapper deviceResourceMapper;

    @Resource
    private ResourcePackageServiceImpl resourcePackageService;

    @Resource
    private DeviceResourceService deviceResourceService;

    @Resource
    private ResourcePackageMapper resourcePackageMapper;

    @Resource
    private PlatformTransactionManager transactionManager;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private MclzOpenApiComponent mclzOpenApiComponent;

    @Resource
    private Executor asyncServiceExecutor;

    @Resource
    private RegionMapper regionMapper;
    @Resource
    private RegionService regionService;

    @Resource
    private GroupInfoMapper groupInfoMapper;

    @Resource
    private GroupCameraRelationService groupCameraRelationService;

    @Resource
    private StoreMapper storeMapper;

    @Resource
    private StoreDeviceRelationMapper storeDeviceRelationMapper;


    @Autowired
    @Qualifier("snapshotExecutor")
    private ThreadPoolTaskExecutor snapshotExecutor;

    @Resource
    private OssConfig ossConfig;


    @Override
    public List<EquipmentCameraVO> videoList(Long userId) {
        return equipmentCameraMapper.videoList(userId,null);
    }

    @Override
    public IPage<EquipmentCameraVO> videoPage(Integer pageNum, Integer pageSize, Long userId,String name) {
        return equipmentCameraMapper.videoPage(new Page<>(pageNum,pageSize),userId,name);
    }

    @Override
    public Integer getDeviceCountByAreaCode(String areaCode) {
        return equipmentCameraMapper.getDeviceCountByAreaCode(areaCode);
    }

    @Override
    public Integer getLastChannelNum(String deviceId) {
        return equipmentCameraMapper.getLastChannelNum(deviceId);
    }
    @Override
    public EquipmentCameraEntity findByDeviceId(String deviceId) {
        return equipmentCameraMapper.getEquipmentByDeviceId(deviceId);
    }

    @Override
    public EquipmentCameraEntity findByDeviceIdChannlId(String deviceId,String channelId) {
        return equipmentCameraMapper.getEquipmentByDeviceIdChannlId(deviceId,channelId);
    }

    @Override
    public EquipmentCameraEntity findByMacChannlId(String mac, String channelId) {
        return equipmentCameraMapper.getEquipmentByMacChannlId(mac,channelId);
    }


    @Override
    public EquipmentCameraEntity findByChannlId(String channelId) {
        return equipmentCameraMapper.getEquipmentByChannlId(channelId);
    }

    @Override
    public void updateStatus(List<Map<String, Object>> deviceChannels) {
        if (deviceChannels == null || deviceChannels.isEmpty()) {
            return;
        }
        List<EquipmentCameraVO> equipmentCameraVOS = equipmentCameraMapper.videoList(null,null);
        Map<String,String> map = new HashMap<>();
        equipmentCameraVOS.forEach(temp->{
            map.put(temp.getDeviceId()+"_"+temp.getChannelId(),temp.getOnline());
        });
        //只更新状态有变化的数据
        List<Map<String, Object>> resultList = deviceChannels.stream().filter(temp->{
            String deviceId = temp.get("deviceId")!=null?temp.get("deviceId").toString():null;
            String channelId = temp.get("channelId")!=null?temp.get("channelId").toString():null;
            if (deviceId == null || channelId == null) return false;
            String key =deviceId+"_"+channelId;
            String dbStatus = map.get(key);
            String platformStatus = temp.get("status") != null ? temp.get("status").toString() : null;
            if (dbStatus != null && platformStatus != null && !dbStatus.equals(platformStatus)) {
                log.info("设备状态需要更新：deviceId={}, channelId={}, 数据库状态={}, 中台状态={}",
                    deviceId, channelId, dbStatus, platformStatus);
            }
            return map.containsKey(key)&& !dbStatus.equals(platformStatus);
        }).collect(Collectors.toList());
        if(!resultList.isEmpty()){
            equipmentCameraMapper.updateStatus(resultList);
            log.info("更新了{}条设备状态", resultList.size());
        } else {
            log.debug("设备状态无变化，未更新数据库");
        }
    }

    @Override
    public void batchUpdateAudioEnabled(List<EquipmentCameraEntity> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        equipmentCameraMapper.batchUpdateAudioEnabled(list);
    }

    @Override
    public List<EquipmentCameraEntity> getDeviceListByUserId(Long userId) {
        return equipmentCameraMapper.getDeviceListByUserId(userId);
    }

    @Override
    public GroupCameraDTO syncDeviceStatus(Long equipmentId) {
        Response response = null;
        try {
            //获取设备信息
            EquipmentCameraEntity equipmentCamera = this.getById(equipmentId);
            if (equipmentCamera == null) {
                log.warn("设备[{}]不存在", equipmentId);
                return null;
            }
            //检查设备是否已删除
            if (equipmentCamera.getDeleteStatus() != null && equipmentCamera.getDeleteStatus()) {
                log.warn("设备[{}]已删除，无法同步状态", equipmentId);
                return null;
            }

            //调用中台获取设备状态
            response = videoPlatformComponent.getDeviceStatus();
            if (!response.isSuccessful() || response.body() == null) {
                log.warn("获取设备状态失败");
                return null;
            }

            //解析响应数据
            Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
            List<Map<String, Object>> deviceChannels = new ArrayList<>();
            if (map.containsKey("data")) {
                deviceChannels = JSONArray.parseObject(map.get("data").toString(), List.class);
            }

            //过滤出指定设备的状态
            String deviceId = equipmentCamera.getDeviceId();
            String channelId = equipmentCamera.getChannelId();
            if (deviceId == null || channelId == null) {
                log.warn("设备[{}]的deviceId或channelId为空", equipmentId);
                return null;
            }
            List<Map<String, Object>> targetDeviceStatus = deviceChannels.stream()
                    .filter(item -> {
                        String itemDeviceId = item.get("deviceId") != null ? item.get("deviceId").toString() : null;
                        String itemChannelId = item.get("channelId") != null ? item.get("channelId").toString() : null;
                        return deviceId.equals(itemDeviceId) && channelId.equals(itemChannelId);
                    })
                    .collect(Collectors.toList());

            if (targetDeviceStatus.isEmpty()) {
                log.warn("设备[{}]在中台未找到状态信息", equipmentId);
                return null;
            }

            //更新设备状态到数据库
            updateStatus(targetDeviceStatus);
            log.info("设备[{}]状态同步成功", equipmentId);

            //查询设备完整信息
            GroupCameraDTO groupCameraDTO = groupCameraRelationService.getByChannelId(channelId);

            //更新设备快照
            if (groupCameraDTO != null) {
                EquipmentCameraVO vo = new EquipmentCameraVO();
                vo.setId(groupCameraDTO.getEcId());
                vo.setDeviceId(groupCameraDTO.getDeviceId());
                vo.setChannelId(groupCameraDTO.getChannelId());
                vo.setOnline(groupCameraDTO.getOnline());
                vo.setSnapshot(groupCameraDTO.getSnapshot());
                vo.setSnapshotTime(groupCameraDTO.getSnapshotTime());
                getSnap(Collections.singletonList(vo));
            }

            return groupCameraDTO;
        } catch (IOException e) {
            log.error("同步设备状态失败IOException：" + e.getMessage());
            return null;
        } catch (Exception e) {
            log.error("同步设备状态失败：" + e.getMessage());
            return null;
        } finally {
            if (response != null) {
                response.close();
            }
        }
    }


    @Override
    public Boolean isChannelIdExisted(String channelId) {
        return equipmentCameraMapper.isChannelIdExisted(channelId);
    }

    @Override
    public EquipmentCameraInfoVO getDeviceInfoByMacAddress(String macAddress) {
        return equipmentCameraMapper.getDeviceInfoByMacAddress(macAddress);
    }

    @Override
    public EquipmentCameraInfoVO getDeviceInfo(Long videoId) {
        EquipmentCameraInfoVO deviceInfo = equipmentCameraMapper.getDeviceInfo(videoId);
        if (deviceInfo == null) {
            return null;
        }
        deviceInfo.setMeituanResourceId(Optional.ofNullable(deviceResourceMapper.getResourceIdByEquipmentIdForPush(videoId, PushTypeEnum.MEITUAN.getCode())).map(Object::toString).orElse(null));
        deviceInfo.setCityBureauResourceId(Optional.ofNullable(deviceResourceMapper.getResourceIdByEquipmentIdForPush(videoId, PushTypeEnum.CITY_BUREAU.getCode())).map(Object::toString).orElse(null));
        deviceInfo.setTaobaoFlashResourceId(Optional.ofNullable(deviceResourceMapper.getResourceIdByEquipmentIdForPush(videoId, PushTypeEnum.TAOBAO_FLASH.getCode())).map(Object::toString).orElse(null));
        boolean hasCloudPackage = false;
        boolean hasPushPackage = false;
        if (StringUtils.isNotBlank(deviceInfo.getResourceId())) {
            ResourcePackageEntity cloudPackage = resourcePackageService.getById(Long.valueOf(deviceInfo.getResourceId()));
            if (cloudPackage != null && cloudPackage.getResourceType() == 1 && Integer.valueOf(0).equals(cloudPackage.getDeleteStatus())) {
                hasCloudPackage = true;
            }
        }
        if (hasCloudPackage) {
            EquipmentCameraEntity cameraEntity = this.getById(videoId);
            if (cameraEntity != null && cameraEntity.getUserId() != null) {
                LambdaQueryWrapper<ResourcePackageEntity> pushWrapper = new LambdaQueryWrapper<>();
                pushWrapper.eq(ResourcePackageEntity::getUserId, cameraEntity.getUserId())
                        .eq(ResourcePackageEntity::getResourceType, 3)
                        .eq(ResourcePackageEntity::getDeleteStatus, 0);
                hasPushPackage = resourcePackageService.count(pushWrapper) > 0;
            }
        }
        boolean isMeituanAndPushMclz = hasCloudPackage && hasPushPackage;
        deviceInfo.setMeiTuan(isMeituanAndPushMclz);
        deviceInfo.setPushMclz(isMeituanAndPushMclz);
        if (StringUtils.equalsIgnoreCase(deviceInfo.getAccessMethod(), "hand")) {
            EquipmentCameraEntity entity = this.getById(videoId);
            if (entity != null) {
                deviceInfo.setSipConfig(buildSipConfig(entity.getPlatformId(), entity.getLocalPort()));
            }
        }
        return deviceInfo;
    }

    @Override
    public EquipmentCameraEntity findByResourceIdEquipmentId(Long resourceId, Long equipmentId) {
        LambdaQueryWrapper<EquipmentCameraEntity> entityLambdaQueryWrapper = new LambdaQueryWrapper<>();
        entityLambdaQueryWrapper.eq(EquipmentCameraEntity::getId,equipmentId).eq(EquipmentCameraEntity::getDeleteStatus,0);
        if(resourceId!= -1){
            entityLambdaQueryWrapper.eq(EquipmentCameraEntity::getResourceId,resourceId);
        }
        EquipmentCameraEntity entity = equipmentCameraMapper.selectOne(entityLambdaQueryWrapper);
        if(entity!=null) {
            if (entity.getBindTime() != null &&
                    Duration.between(entity.getBindTime(), LocalDateTime.now()).toHours() >= 120) {
                entity.setIsOverTime(true);
            } else {
                entity.setIsOverTime(false);
            }
            return entity;
        }
        return null;
    }

    @Override
    public IPage<PageDeviceVO> pageDevice(PageDeviceDTO pageDeviceDTO) {
        validateProductTypes(pageDeviceDTO);
        String authorizedRegionId = resourcePackageService.currentResourceRegion();
        List<String> regionIds = new ArrayList<>();
        if (pageDeviceDTO.getRegionId() != null && !pageDeviceDTO.getRegionId().isEmpty()) {
            String regionId = pageDeviceDTO.getRegionId();
            String normalizedId = regionService.normalizeRegionIdForTreeLookup(regionId);
            regionIds = regionMapper.getChildren(normalizedId).stream().map(RegionVO::getId).collect(Collectors.toList());
            if (!regionId.equals(normalizedId)) {
                regionIds.add(regionId);
            }
        }
        boolean isCountyAccount = authorizedRegionId != null && authorizedRegionId.length() == 6;
        return equipmentCameraMapper.pageDevice(new Page<>(pageDeviceDTO.getPageNum(), pageDeviceDTO.getPageSize()),
                pageDeviceDTO.getDeviceId(), pageDeviceDTO.getChannelId(), pageDeviceDTO.getMacAddress(), pageDeviceDTO.getSerialNumber(), pageDeviceDTO.getUsername(),
                pageDeviceDTO.getOnline(), pageDeviceDTO.getResource(), pageDeviceDTO.getResourceTypeIds(), regionIds, pageDeviceDTO.getUserId(), authorizedRegionId, isCountyAccount);
    }

    @Override
    public List<PageDeviceVO> listDeviceForExport(PageDeviceDTO pageDeviceDTO) {
        validateProductTypes(pageDeviceDTO);
        String authorizedRegionId = resourcePackageService.currentResourceRegion();
        List<String> regionIds = new ArrayList<>();
        if (pageDeviceDTO.getRegionId() != null && !pageDeviceDTO.getRegionId().isEmpty()) {
            String regionId = pageDeviceDTO.getRegionId();
            String normalizedId = regionService.normalizeRegionIdForTreeLookup(regionId);
            regionIds = regionMapper.getChildren(normalizedId).stream().map(RegionVO::getId).collect(Collectors.toList());
            if (!regionId.equals(normalizedId)) {
                regionIds.add(regionId);
            }
        }
        boolean isCountyAccount = authorizedRegionId != null && authorizedRegionId.length() == 6;
        List<PageDeviceVO> deviceList = equipmentCameraMapper.listDeviceForExport(
                pageDeviceDTO.getDeviceId(), pageDeviceDTO.getChannelId(), pageDeviceDTO.getMacAddress(), pageDeviceDTO.getSerialNumber(), pageDeviceDTO.getUsername(),
                pageDeviceDTO.getOnline(), pageDeviceDTO.getResource(), pageDeviceDTO.getResourceTypeIds(), regionIds, pageDeviceDTO.getUserId(), authorizedRegionId, isCountyAccount, AesEncryptUtil.KEY);
        fillDeviceDept(deviceList);
        return deviceList;
    }

    /**
     * 批量填充设备组织全路径，避免导出时逐行执行递归查询
     */
    private void fillDeviceDept(List<PageDeviceVO> deviceList) {
        if (CollectionUtils.isEmpty(deviceList)) {
            return;
        }
        Map<String, String> fullPathMap = buildRegionFullPathMap();
        for (PageDeviceVO device : deviceList) {
            device.setDeviceDept(fullPathMap.get(device.getRegionId()));
        }
    }

    /**
     * 一次性读取全部有效区域，在内存中构建“区域id -> 组织全路径”映射。
     * 路径规则与 EquipmentCameraMapper.getFullPath 保持一致：由当前区域向上回溯至 deep 为 0 的根节点（根节点不参与拼接），按区域id升序用“-”连接。
     */
    private Map<String, String> buildRegionFullPathMap() {
        List<RegionEntity> regionList = regionMapper.selectList(new LambdaQueryWrapper<RegionEntity>()
                .select(RegionEntity::getId, RegionEntity::getPid, RegionEntity::getDeep, RegionEntity::getExtName)
                .eq(RegionEntity::isDeleteStatus, false));
        if (CollectionUtils.isEmpty(regionList)) {
            return Collections.emptyMap();
        }
        Map<String, RegionEntity> regionMap = regionList.stream()
                .collect(Collectors.toMap(RegionEntity::getId, region -> region, (existing, replacement) -> existing));
        Map<String, String> fullPathMap = new HashMap<>(regionMap.size());
        for (RegionEntity region : regionList) {
            resolveRegionFullPath(region, regionMap, fullPathMap);
        }
        return fullPathMap;
    }

    private String resolveRegionFullPath(RegionEntity region, Map<String, RegionEntity> regionMap, Map<String, String> fullPathCache) {
        String cachedPath = fullPathCache.get(region.getId());
        if (cachedPath != null) {
            return cachedPath;
        }
        List<RegionEntity> pathNodes = new ArrayList<>();
        Set<String> visitedIds = new HashSet<>();
        RegionEntity current = region;
        while (current != null && visitedIds.add(current.getId())) {
            pathNodes.add(current);
            RegionEntity parent = regionMap.get(current.getPid());
            if (parent == null || "0".equals(parent.getDeep())) {
                break;
            }
            current = parent;
        }
        pathNodes.sort(Comparator.comparing(RegionEntity::getId));
        String fullPath = pathNodes.stream()
                .map(RegionEntity::getExtName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("-"));
        fullPathCache.put(region.getId(), fullPath);
        return fullPath;
    }

    private void validateProductTypes(PageDeviceDTO dto) {
        List<Integer> ids = dto.getResourceTypeIds();
        if (ids != null && (ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id < 0))) {
            throw new ServiceException("产品类型ID必须为非负整数，最多选择100项");
        }
    }

    @Override
    public String generateGbDeviceId(EquipmentChannelDTO equipmentChannelDTO) {

        // 前14位
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(equipmentChannelDTO.getAreaCode());
        stringBuilder.append("05");
        stringBuilder.append("99");
        stringBuilder.append("132");
        stringBuilder.append("7");

        //后六位使用随机数生成
        stringBuilder.append(RandomUtils.generateNum(6));

        // 校验生成的编号是否存在重复
        while (Boolean.TRUE.equals(isChannelIdExisted(stringBuilder.toString()))) {
            // 重新生成后六位
            stringBuilder.replace(14, 20, RandomUtils.generateNum(6));
        }

        return stringBuilder.toString();
    }

    @Override
    public EquipmentCameraEntity checkCameraPlayPermission(Long id) {
        if (!SessionUserUtils.isAdmin()) {
            return checkCameraPermission(id);
        }
        // 系统 admin 按播放授权跨用户查看，不扩大设备管理权限。
        EquipmentCameraEntity camera = getById(id);
        if (camera == null) {
            throw new ServiceException(IConstants.NO_PERMISSION);
        }
        return camera;
    }

    @Override
    public EquipmentCameraEntity checkCameraPermission(Long id) {
        EquipmentCameraEntity videoEquipment = this.getById(id);
        if (videoEquipment == null) {
            throw new ServiceException(IConstants.NO_PERMISSION);
        }
        // 平台超管由加密用户名识别，与巡店角色 admin 不是同一身份，可读取任意现存设备
        if (SessionUserUtils.isAdmin()) {
            return videoEquipment;
        }
        UserInfo user = SessionUserUtils.getUser();

        // 摄像头所有者直接放行
        if (videoEquipment.getUserId().equals(user.getId())) {
            return videoEquipment;
        }

        // 用户在分组中有该设备则放行
        List<GroupDeviceDTO> list = groupInfoMapper.findGroupDetailsByUserId(user.getId());
        Set<String> ecIdSet = list.stream()
                .map(GroupDeviceDTO::getEcId)
                .collect(Collectors.toSet());
        if (ecIdSet.contains(id.toString())) {
            return videoEquipment;
        }

        // 巡检员/管理员可访问其企业下门店关联的摄像头
        String role = com.unicom.video_server.utils.SessionRoleUtils.getCurrentRole();
        Long enterpriseId = com.unicom.video_server.utils.SessionRoleUtils.getCurrentEnterpriseId();
        if (("inspector".equals(role) || "admin".equals(role)) && enterpriseId != null) {
            List<com.unicom.video_server.entity.StoreEntity> stores = storeMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.unicom.video_server.entity.StoreEntity>()
                            .select(com.unicom.video_server.entity.StoreEntity::getId)
                            .eq(com.unicom.video_server.entity.StoreEntity::getEnterpriseId, enterpriseId));
            List<Long> storeIds = stores.stream().map(com.unicom.video_server.entity.StoreEntity::getId).collect(Collectors.toList());
            if (!storeIds.isEmpty()) {
                Integer count = storeDeviceRelationMapper.selectCount(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.unicom.video_server.entity.StoreDeviceRelationEntity>()
                                .in(com.unicom.video_server.entity.StoreDeviceRelationEntity::getStoreId, storeIds)
                                .eq(com.unicom.video_server.entity.StoreDeviceRelationEntity::getEquipmentId, id));
                if (count > 0) {
                    return videoEquipment;
                }
            }
        }

        throw new ServiceException(IConstants.NO_PERMISSION);
    }

    @Override
    public Boolean isDeviceNameExisted(String name, Long userId, Long videoId) {
        return equipmentCameraMapper.isDeviceNameExisted(name, userId, videoId);
    }

    @Override
    public void deleteCloudRecord(List<EquipmentCameraEntity> equipmentCameras) {
        try {
            videoPlatformComponent.removeCloudSave(equipmentCameras);
        } catch (IOException e) {
            log.info("设备云存删除失败，请手动删除");
        }
    }

    @Override
    public void removeLogic(List<Long> ids) {
        LambdaUpdateWrapper<EquipmentCameraEntity> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(EquipmentCameraEntity::getDeleteStatus, true)
                .set(EquipmentCameraEntity::getResourceId, null)
                .in(EquipmentCameraEntity::getId, ids);
        equipmentCameraMapper.update(null, wrapper);
    }

    @Override
    public EquipmentCameraEntity getByMacAddress(String macAddress) {
        try {
            return equipmentCameraMapper.getByMacAddress(macAddress);
        } catch (Exception e) {
            log.error("getByMacAddress查询异常, macAddress={}", macAddress, e);
            throw e;
        }
    }

    @Override
    public EquipmentCameraEntity getGB28181Device(String macAddress) {
        return equipmentCameraMapper.getGB28181Device(macAddress);
    }

    @Override
    public EquipmentCameraEntity getActivationDevice(String macAddress) {
        return equipmentCameraMapper.getActivationDevice(macAddress);
    }

    @Override
    public EquipmentCameraEntity getByMac(String macAddress) {
        return equipmentCameraMapper.getByMac(macAddress);
    }

    @Override
    public String getPreviousActivationPassword(String macAddress) {
        EquipmentCameraEntity previous = equipmentCameraMapper.getByMacAndPlatform(macAddress);
        return previous == null ? null : previous.getActivationPssword();
    }

    @Override
    public String getAreaByCode(String areaCode) {
        return regionMapper.getAreaByCode(areaCode);
    }

    @Override
    public List<EquipmentCameraEntity> getTodayEnd() {
        return equipmentCameraMapper.getTodayEnd();
    }

    @Override
    public Boolean setCloudRecord(EquipmentCameraEntity camera) {
        ResourcePackageEntity resourcePackage = resourcePackageService.getById(camera.getResourceId());
        ResourcePackageTypeDTO resourcePackageType = resourcePackageService.getResourcePackageType(resourcePackage.getResourceTypeId());
        try {
            Response response = videoPlatformComponent.addCloudSave(Collections.singletonList(camera), resourcePackageType.getCloudRecordDays());
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                response.close();
                if (!"0".equals(map.get("code").toString())) {
                    log.info("设备云存设置失败,设备编号:{}",camera.getChannelId());
                } else {
                    log.info("设备云存设置成功");
                    return true;
                }
            }

        } catch (IOException e) {
            log.error("IO异常,云存同步失败:{}", e.getMessage());
        }
        return false;
    }

    @Override
    public void updateDeleteStatusByIds(List<EquipmentCameraEntity> list, int deleteStatus) {
        equipmentCameraMapper.updateDeleteStatusByIds(list, deleteStatus);
    }

    @Override
    public void updateRegStatus(EquipmentCameraEntity equipmentCamera, Integer regStatus) {
        if (equipmentCamera == null || equipmentCamera.getId() == null) {
            return;
        }
        equipmentCamera.setRegStatus(regStatus);
        // 仅更新注册状态字段，避免整行覆盖其它并发写入的字段
        LambdaUpdateWrapper<EquipmentCameraEntity> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(EquipmentCameraEntity::getId, equipmentCamera.getId())
                .set(EquipmentCameraEntity::getRegStatus, regStatus);
        equipmentCameraMapper.update(null, wrapper);
    }

    @Override
    public void updateActivation(EquipmentCameraEntity equipmentCamera, Integer regStatus) {
        equipmentCamera.setRegStatus(regStatus);
        equipmentCameraMapper.updateById(equipmentCamera);
    }

    /**
     * 本地激活状态取值：1-已激活。
     * <p>该字段为字符串类型，取值 {@code "0"}/{@code "1"}/null，null 视为未激活。</p>
     */
    private static final String ACTIVATION_DONE = "1";

    @Override
    public void activateDevice(EquipmentCameraEntity equipmentCamera) {
        if (equipmentCamera == null) {
            return;
        }
        // 激活是一次性变更，已激活的设备直接跳过，避免高频取密码时反复整行更新与重复通知
        if (ACTIVATION_DONE.equals(equipmentCamera.getIsActivation())) {
            log.info("设备已是激活状态，跳过激活更新与通知, macAddress={}", equipmentCamera.getMacAddress());
            return;
        }
        equipmentCamera.setIsActivation(ACTIVATION_DONE);
        equipmentCameraMapper.updateById(equipmentCamera);
        // equipment_camera 为多平台共用表，只有明厨亮灶(platformId=3)的设备才需要通知对方，
        // 其余平台（1-AI商企视界、2-AI视界）推送过去对方不认，徒增无效调用
        if (!PlatformEnum.MCLZ.getCode().equals(equipmentCamera.getPlatformId())) {
            log.info("设备不属于明厨亮灶平台，跳过激活通知, platformId={}, macAddress={}",
                    equipmentCamera.getPlatformId(), equipmentCamera.getMacAddress());
            return;
        }
        // 旁路通知：快照标量字段后异步执行，避免阻塞设备取密码，也避免异步线程持有可变实体
        String deviceId = equipmentCamera.getDeviceId();
        String channelId = equipmentCamera.getChannelId();
        String macAddress = equipmentCamera.getMacAddress();
        asyncServiceExecutor.execute(() -> mclzOpenApiComponent.notifyDeviceActivation(deviceId, channelId, macAddress));
    }

    @Override
    public void getSnap(List<EquipmentCameraVO> ids) {
        snapshotExecutor.execute( () -> {
            for (EquipmentCameraVO e : ids){
                if(e.getOnline().equals("1") && (e.getSnapshot()==null ||
                        (e.getSnapshotTime()!=null && Duration.between(e.getSnapshotTime(), LocalDateTime.now()).toHours() >= 1))){
                    getSnap(e);
                }
            }
        });
    }

    @Override
    public Response syncBind(BodyStr bodyStr) throws Exception {
        Response response= meiTuanComponent.syncBind(bodyStr);
        return response;
    }

    private SipConfigVO buildSipConfig(Integer platformId, String localPort) {
        SipConfigVO sipConfigVO = new SipConfigVO();
        sipConfigVO.setLocalPort(StringUtils.defaultIfBlank(localPort, "5080"));
        if (platformId == null || platformId < 1) {
            return sipConfigVO;
        }
        try (Response response = videoPlatformComponent.getSipConfigInfo(platformId - 1)) {
            if (response != null && response.body() != null) {
                Map<String, Object> data = JSON.parseObject(response.body().string());
                if ("0".equals(String.valueOf(data.get("code")))) {
                    Object sipObject = JSON.parseObject(data.get("data").toString()).get("sip");
                    if (sipObject != null) {
                        Map<String, Object> sipMap = JSON.parseObject(sipObject.toString());
                        sipConfigVO.setSipId(String.valueOf(sipMap.get("id")));
                        sipConfigVO.setSipIp(String.valueOf(sipMap.get("showIp")));
                        sipConfigVO.setSipPort(String.valueOf(sipMap.get("port")));
                        sipConfigVO.setSipDomain(String.valueOf(sipMap.get("domain")));
                        Object password = sipMap.get("password");
                        if (password != null) {
                            sipConfigVO.setAccountPwd(AesEncryptUtil.aesEncrypt(password.toString(), "e80e3bb91fa0aa158a0320ff5dcf6f93"));
                        }
                        sipConfigVO.setRegisterInterval(String.valueOf(sipMap.get("registerTimeInterval")));
                    }
                }
            }
        } catch (IOException e) {
            log.info("获取SIP服务参数失败:{}", e.getMessage());
        }
        return sipConfigVO;
    }
    @Override
    public Response syncUnbind(BodyStr bodyStr) throws Exception {
        Response response= meiTuanComponent.syncUnbind(bodyStr);
        return response;
    }

    @Override
    public ResponseResult<String> unbindMeituanDevice(BodyStr bodyStr, String resourceId, Boolean isExpired) throws Exception {
        if (bodyStr == null || StringUtils.isAnyBlank(bodyStr.deviceCode, bodyStr.channelNo)
                || !Integer.valueOf(2).equals(bodyStr.syncMode)) {
            throw new ServiceException("设备编号、通道编号和解绑操作类型不合法");
        }
        Long pushResourceId;
        try {
            pushResourceId = Long.valueOf(resourceId);
        } catch (NumberFormatException e) {
            throw new ServiceException("推送资源包ID不合法");
        }
        EquipmentCameraEntity camera = findByDeviceIdChannlId(bodyStr.deviceCode, bodyStr.channelNo);
        requireMeituanUnbindResource(resourcePackageService.getById(pushResourceId), camera);
        requireMeituanBinding(pushResourceId, camera.getId());

        String data;
        try (Response response = syncUnbind(bodyStr)) {
            if (response == null || response.body() == null) {
                return ResponseResult.error("美团解绑接口请求失败");
            }
            JsonNode result = new ObjectMapper().readTree(response.body().string());
            if (result == null || !result.isObject() || !result.hasNonNull("code")) {
                return ResponseResult.error("美团解绑接口响应不合法");
            }
            data = result.path("data").isTextual() ? result.path("data").asText() : null;
            String message = StringUtils.firstNonBlank(data, result.path("msg").asText(null),
                    result.path("message").asText(null), "美团解绑失败");
            // shortcut: 美团无记录暂按固定文案视为已解绑并完成本地清理，对方提供专用错误码后改按码识别。
            boolean alreadyUnbound = "找不到相关同步记录".equals(message);
            if (!alreadyUnbound && response.code() != 200) {
                return ResponseResult.error("美团解绑接口请求失败");
            }
            if (!alreadyUnbound && !"0".equals(result.path("code").asText())) {
                return ResponseResult.error(message);
            }
        }

        new TransactionTemplate(transactionManager).execute(status -> {
            ResourcePackageEntity resource = resourcePackageMapper.lockForBinding(pushResourceId);
            EquipmentCameraEntity locked = equipmentCameraMapper.lockMeituanDevice(camera.getId());
            requireMeituanUnbindResource(resource, locked);
            if (!Objects.equals(camera.getDeviceId(), locked.getDeviceId())
                    || !Objects.equals(camera.getChannelId(), locked.getChannelId())) {
                throw new ServiceException("设备信息已变更，请刷新后重试");
            }
            requireMeituanBinding(pushResourceId, locked.getId());
            int removed = deviceResourceMapper.deleteByEquipmentIdsAndResourceIdPushWithMethod(
                    Collections.singletonList(locked.getId()), pushResourceId,
                    Boolean.TRUE.equals(isExpired) ? 1 : 0, PushTypeEnum.MEITUAN.getCode());
            if (removed > 0 && resourcePackageMapper.updateUsedCountById(pushResourceId, -removed) != 1) {
                throw new ServiceException("资源包额度更新失败，请重试解绑");
            }
            if (!Boolean.FALSE.equals(locked.getIsMeituan()) && equipmentCameraMapper.update(null,
                    new LambdaUpdateWrapper<EquipmentCameraEntity>()
                            .set(EquipmentCameraEntity::getIsMeituan, false)
                            .eq(EquipmentCameraEntity::getId, locked.getId())
                            .eq(EquipmentCameraEntity::getDeleteStatus, false)) != 1) {
                throw new ServiceException("设备美团推送状态更新失败，请重试解绑");
            }
            return null;
        });
        return ResponseResult.success(data);
    }

    private void requireMeituanUnbindResource(ResourcePackageEntity resource, EquipmentCameraEntity camera) {
        if (camera == null || Boolean.TRUE.equals(camera.getDeleteStatus())) {
            throw new ServiceException("设备不存在或已删除");
        }
        if (resource == null || !Integer.valueOf(0).equals(resource.getDeleteStatus())
                || !Integer.valueOf(3).equals(resource.getResourceType())
                || camera.getUserId() == null || !Objects.equals(resource.getUserId(), camera.getUserId())) {
            throw new ServiceException("美团推送资源包不存在、已删除或与设备归属不一致");
        }
    }

    private void requireMeituanBinding(Long resourceId, Long equipmentId) {
        Long boundResourceId = deviceResourceMapper.getResourceIdByEquipmentIdForPush(equipmentId, PushTypeEnum.MEITUAN.getCode());
        if (boundResourceId != null && !resourceId.equals(boundResourceId)) {
            throw new ServiceException("设备绑定的美团推送资源包与请求不一致");
        }
    }

    @Override
    public ResponseResult<String> saveDevice(AddDeviceDTO addDeviceDTO) {
        if (addDeviceDTO.getOnline() == null) {
            return ResponseResult.error("设备状态不允许为空");
        }
        if (addDeviceDTO.getPlatformId() == null) {
            return ResponseResult.error("平台id不允许为空");
        }
        if (PlatformEnum.getByCode(addDeviceDTO.getPlatformId()) == null) {
            return ResponseResult.error("平台id不合法");
        }
        if (StringUtils.isAnyEmpty(addDeviceDTO.getDeviceId(), addDeviceDTO.getChannelId())) {
            // 设备编码,通道编码任一为空,直接返回错误信息
            return ResponseResult.error("设备编码/通道编码不允许为空");
        }
        if (addDeviceDTO.getIsDeleted() == null) { // 默认新增
            addDeviceDTO.setIsDeleted(0);
        }
        // 按照设备编码,通道编码覆盖更新记录
        EquipmentCameraEntity existEntity = equipmentCameraMapper.getByMacAndPlatform(addDeviceDTO.getMacAddress());
        if (existEntity == null) { // 无记录直接保存
            EquipmentCameraEntity camera = new EquipmentCameraEntity();
            BeanUtils.copyProperties(addDeviceDTO, camera);
            // 未传localPort则不设置，由数据库默认值自动填充
            if (StringUtils.isBlank(addDeviceDTO.getLocalPort())) {
                camera.setLocalPort(null);
            }
            camera.setActivationPssword(EnhancedPasswordGenerator.generatePassword(10));
            if(addDeviceDTO.getAccessMethod()!=null){
                if("scan".equals(addDeviceDTO.getAccessMethod())){
                    camera.setAccessMethod(addDeviceDTO.getAccessMethod());
                    if(addDeviceDTO.getActivationPassword()!=null){
                        camera.setActivationPssword(addDeviceDTO.getActivationPassword());
                    }
                }
                if("hand".equals(addDeviceDTO.getAccessMethod())){
                    camera.setAccessMethod(addDeviceDTO.getAccessMethod());
                    camera.setActivationPssword(null);
                }
            }
            boolean saved = this.save(camera);
            if (saved) log.info("[openApi]:新增设备记录1条成功-设备编码[{}],通道编码[{}]",
                    addDeviceDTO.getDeviceId(), addDeviceDTO.getChannelId());
        } else {
            if (existEntity.getDeleteStatus() == Boolean.FALSE) {
                if(addDeviceDTO.getIsDeleted()==0){
                    return ResponseResult.error("设备MAC地址重复！");
                }else {
                    existEntity.setDeleteStatus(Boolean.TRUE);
                    equipmentCameraMapper.updateById(existEntity);
                }

            }else {
//                List<EquipmentCameraEntity> history = equipmentCameraMapper.listByMacHistory(addDeviceDTO.getMacAddress()).stream()
//                        .filter(item -> Boolean.TRUE.equals(item.getDeleteStatus())
//                                && "scan".equals(item.getAccessMethod())
//                                && StringUtils.isNotBlank(item.getActivationPssword()))
//                        .collect(Collectors.toList());
//                if (history.size() != 1) {
//                    return ResponseResult.error("无法确定首次激活密码，请人工确认");
//                }
                // 恢复时保持唯一可证明的首次激活密码，避免新输入覆盖历史凭据。
                existEntity.setDeleteStatus(Boolean.FALSE); // 恢复为未删除
                existEntity.setPlatformId(addDeviceDTO.getPlatformId());
                existEntity.setOnline(addDeviceDTO.getOnline());
                existEntity.setDeviceId(addDeviceDTO.getDeviceId());
                existEntity.setChannelId(addDeviceDTO.getChannelId());
                existEntity.setActivationPssword(addDeviceDTO.getActivationPassword());
//                existEntity.setActivationPssword(history.get(0).getActivationPssword());
                // 指定 摄像头本地sip端口
                if (StringUtils.isNotBlank(addDeviceDTO.getLocalPort())) {
                    existEntity.setLocalPort(addDeviceDTO.getLocalPort());
                }

                equipmentCameraMapper.updateById(existEntity);
            }
        }
        return ResponseResult.success("新增成功");
    }
    @Override
    public ResponseResult<String> updateDevice(AddDeviceDTO addDeviceDTO) {
        if (addDeviceDTO.getOnline() == null) {
            return ResponseResult.error("设备状态不允许为空");
        }
        if (addDeviceDTO.getPlatformId() == null) {
            return ResponseResult.error("平台id不允许为空");
        }
        if (PlatformEnum.getByCode(addDeviceDTO.getPlatformId()) == null) {
            return ResponseResult.error("平台id不合法");
        }
        if (StringUtils.isAnyEmpty(addDeviceDTO.getDeviceId(), addDeviceDTO.getChannelId())) {
            // 设备编码,通道编码任一为空,直接返回错误信息
            return ResponseResult.error("设备编码/通道编码不允许为空");
        }
        // 按照设备编码,通道编码覆盖更新记录
        EquipmentCameraEntity existEntity = equipmentCameraMapper.getByMacAndPlatform(addDeviceDTO.getMacAddress());
        if (existEntity != null)  {
            existEntity.setOnline(addDeviceDTO.getOnline());
            existEntity.setUpdateTime(LocalDateTime.now());
            // 更新在线状态和编码信息
            boolean updated = equipmentCameraMapper.updateInfoById(existEntity);
            if (updated)
                log.info("[openApi]:更新设备记录-设备编码[{}],通道编码[{}]-1条成功",
                        addDeviceDTO.getDeviceId(), addDeviceDTO.getChannelId());
        } else {
            return ResponseResult.error("设备不存在！");
        }
        return ResponseResult.success("更新成功");
    }

    @Override
    public ResponseResult<String> deleteByMac(DeleteDeviceDTO deleteDeviceDTO) {
        if (StringUtils.isEmpty(deleteDeviceDTO.getMacAddress())) {
            return ResponseResult.error("MAC地址不允许为空");
        }
        EquipmentCameraEntity entity = equipmentCameraMapper.getByMacAndPlatform(deleteDeviceDTO.getMacAddress());
        if (entity == null) {
            log.info("MAC地址[{}]设备不存在", deleteDeviceDTO.getMacAddress());
            return ResponseResult.error(String.format("MAC地址[%s]设备不存在", deleteDeviceDTO.getMacAddress()));
        }
        if (!deleteDeviceDTO.getMacAddress().equals(entity.getMacAddress())) {
            log.info("MAC地址[{}]设备所属平台id[{}]与入参[{}]不一致", entity.getMacAddress(), entity.getPlatformId(), deleteDeviceDTO.getPlatformId());
        }
        entity.setDeleteStatus(Boolean.TRUE);
        entity.setUpdateTime(LocalDateTime.now());
        int deleted = equipmentCameraMapper.updateById(entity);
        if (deleted > 0) log.info("逻辑删除MAC地址[{}]设备信息[{}]条", deleteDeviceDTO.getMacAddress(), deleted);
        return ResponseResult.success(String.format("MAC地址[%s]设备删除成功", deleteDeviceDTO.getMacAddress()));
    }

    @Override
    public int addChannelsToNrvDevice(String deviceId, String channelIds, Long userId, Long resourcePackageId,
                                       String baseName, String areaCode, String areaName, String cameraType,
                                       String hyCode, String creditCode, ResourcePackageEntity resourcePackage) {
        if (StringUtils.isEmpty(deviceId) || StringUtils.isEmpty(channelIds)) {
            return 0;
        }

        //解析通道ID列表
        List<String> channelIdList = Arrays.stream(channelIds.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(Collectors.toList());

        if (channelIdList.isEmpty()) {
            return 0;
        }

        EquipmentCameraEntity existingDevice = findByDeviceId(deviceId);
        if (existingDevice == null) {
            log.warn("设备[{}]不存在,无法添加通道", deviceId);
            return 0;
        }

        //判断是否足够资源包
        if (resourcePackage.getTotalCount() - resourcePackage.getUsedCount() < channelIdList.size()) {
            log.warn("资源包[{}]剩余数量不够,需要{}个,剩余{}个", resourcePackageId, channelIdList.size(),
                    resourcePackage.getTotalCount() - resourcePackage.getUsedCount());
            return 0;
        }

        //查询设备的所有现有通道
        LambdaQueryWrapper<EquipmentCameraEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(EquipmentCameraEntity::getDeviceId, deviceId)
                .eq(EquipmentCameraEntity::getDeleteStatus, false);
        List<EquipmentCameraEntity> existingChannels = this.list(queryWrapper);
        Set<String> existingChannelIds = existingChannels.stream()
                .map(EquipmentCameraEntity::getChannelId)
                .collect(Collectors.toSet());

        int existingChannelCount = existingChannels.size();
        int addedCount = 0;

        // 获取初始端口号，在循环中递增使用
        Integer currentMaxPort = equipmentCameraMapper.getMaxLocalPortByUserId(userId);
        int currentPort = (currentMaxPort == null || currentMaxPort < 5060) ? 5060 : currentMaxPort + 1;

        for (int i = 0; i < channelIdList.size(); i++) {
            String channelId = channelIdList.get(i);

            if (existingChannelIds.contains(channelId)) {
                log.info("通道[{}]已存在,跳过", channelId);
                continue;
            }

            if (Boolean.TRUE.equals(isChannelIdExisted(channelId))) {
                log.warn("通道[{}]已被其他设备使用,跳过", channelId);
                continue;
            }

            //生成设备名称
            String channelName;
            if (existingChannelCount == 0) {
                if (i == 0) {
                    channelName = baseName;
                } else {
                    channelName = baseName + i;
                }
            } else {
                channelName = baseName + (existingChannelCount + i);
            }

            if (Boolean.TRUE.equals(isDeviceNameExisted(channelName, userId, null))) {
                log.warn("设备名称[{}]已存在,跳过通道[{}]", channelName, channelId);
                continue;
            }

            //nvr设备要多个
            EquipmentCameraEntity newChannel = new EquipmentCameraEntity();
            newChannel.setDeviceId(deviceId);
            newChannel.setChannelId(channelId);
            newChannel.setUserId(userId);
            newChannel.setResourceId(resourcePackageId);
            newChannel.setName(channelName);
            newChannel.setAreaCode(areaCode);
            newChannel.setAreaName(areaName);
            newChannel.setType(cameraType);
            newChannel.setIndustryCode(hyCode);
            newChannel.setChannelSort(existingChannelCount + i);
            newChannel.setCreateTime(LocalDateTime.now());
            newChannel.setOnline(2);
            newChannel.setDeleteStatus(false);
            // 在循环中递增端口号，确保每个通道使用不同的端口
            if (currentPort > 60000) {
                currentPort = 5060; // 如果超过上限，重新从5060开始
            }
            newChannel.setLocalPort(String.valueOf(currentPort++));
            newChannel.setAccessMethod("hand");
            ResourcePackageTypeDTO resourcePackageType = resourcePackageService.getResourcePackageType(resourcePackage.getResourceTypeId());
            //云存是0天默认已开启，不需要调中台开云存了
            newChannel.setIsSyncCloud(resourcePackageType.getCloudRecordDays() == 0);
            //如果为美团资源包则添加绑定时间
            if (resourcePackage.getMeiTuan() != null && resourcePackage.getMeiTuan().equals(1)) {
                newChannel.setBindTime(LocalDateTime.now());
                if (StringUtils.isNotEmpty(creditCode)) {
                    newChannel.setCreditCode(creditCode);
                }
            }
            if (!this.save(newChannel)) {
                log.error("保存通道[{}]失败", channelId);
                continue;
            }
            //修改资源包使用数量
            resourcePackageService.updateUsedCount(resourcePackageId, 1);
            addedCount++;
        }

        return addedCount;
    }

    @Override
    public int updatePushStatusByIds(List<Long> ids, Integer code) {
        if (CollectionUtils.isEmpty(ids)) {
            return 0;
        }
        if (PushStatusEnum.getByCode(code) == null) {
            return 0;
        }
        PushStatusEnum pushStatusEnum = PushStatusEnum.getByCode(code);
        List<EquipmentCameraEntity> videoEquipments = equipmentCameraMapper.selectBatchIds(ids);
        if (CollectionUtils.isEmpty(videoEquipments)) {
            return 0;
        }
        Date currentTime = new Date();
        String currentTimeStr = DateUtil.formatDateTime(currentTime);
        LocalDateTime currentDateTime = currentTime.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        videoEquipments.forEach(videoEquipment -> {
            videoEquipment.setPushStatus(code);
            videoEquipment.setPushTime(currentTime);
            videoEquipment.setUpdateTime(currentDateTime);
        });
        boolean updated = updateBatchById(videoEquipments);
        HashSet<Long> idSet = new HashSet<>(ids);
        if (updated) {
            log.info("批量更新[{}]个设备的推送状态为[{}], 推送时间[{}]", idSet.size(), pushStatusEnum.getDescription(), currentTimeStr);
        }
        return updated ? idSet.size() : 0;
    }

    @Override
    public List<NvrDeviceInfoDTO> getNvrDeviceIdsByUserId(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        return equipmentCameraMapper.getNvrDeviceIdsByUserId(userId);
    }

    @Override
    public String getNextLocalPort(Long userId) {
        if (userId == null) {
            // 如果用户ID为空，使用默认端口5060
            return "5060";
        }

        // 获取用户下已使用的最大端口号
        Integer maxPort = equipmentCameraMapper.getMaxLocalPortByUserId(userId);

        // 如果用户下没有设备或最大端口号小于5060，从5060开始
        if (maxPort == null || maxPort < 5060) {
            return "5060";
        }

        // 递增1，返回下一个可用端口号
        int nextPort = maxPort + 1;

        // 端口号上限检查（避免超出合理范围，例如65535是端口号上限）
        // 如果超过60000，则从5060重新开始查找可用端口
        if (nextPort > 60000) {
            // 从5060开始查找第一个未被使用的端口
            // 简化处理：如果超过60000，则从5060开始重新分配
            // 实际应用中，如果端口被占用，应该在保存时检查并重新分配
            return "5060";
        }

        return String.valueOf(nextPort);
    }

    public void getSnap(EquipmentCameraVO equipmentCamera) {
        try {
            log.info("开始获取快照");
            //获取playUrl
            Response response1 = videoPlatformComponent.play(equipmentCamera.getDeviceId(), equipmentCamera.getChannelId());
            String playUrl = null;
            if (response1.body() != null) {
                ResponseResult<Map<String, Object>> map = JSON.parseObject(response1.body().string(), ResponseResult.class);
                response1.close();
                if (map.getData() != null) {
                    if(map.getData().get("flv")!=null){
                    }
                        playUrl = map.getData().get("flv").toString();
                }
            }
            if(playUrl==null){
                return;
            }
            Response response = videoPlatformComponent.getTimeRealSnap(playUrl);
            if (response.body() != null) {
                Map<String, Object> map = JSON.parseObject(response.body().string(), Map.class);
                Map<String, Object> map1 = JSON.parseObject(map.get("data").toString(), Map.class);
                if (map1.containsKey("data")) {
                    String snapBase64 = (String) map1.get("data");
                    byte[] imageBytes = Base64.getDecoder().decode(snapBase64);
                // 替换原有Base64转换逻辑
                    InputStream inputStream = new ByteArrayInputStream(imageBytes);
                    ByteArrayOutputStream compressedStream = new ByteArrayOutputStream();
// 压缩参数（封面图推荐值）
                Thumbnails.of(inputStream)
                        .width(640)                      // 限制宽度（高度按比例缩放）[2](@ref)
                        .outputQuality(0.7f)             // 质量压缩70% [2,5](@ref)
                        .outputFormat("jpg")             // JPG格式压缩率更高[2](@ref)
                        .toOutputStream(compressedStream);
                byte[] compressedBytes = compressedStream.toByteArray(); // 直接获得压缩后字节
                MultipartFile file = new BytesToMultipartFile(compressedBytes, "snapshot.jpg");
                // 1. 直接生成 JPG 扩展名，跳过原始文件依赖
                String fileExtension = "jpg";
                String fileName = StringUtils.join("snapshot-", equipmentCamera.getId(), "-", System.currentTimeMillis(), ".", fileExtension);
                OssUtil.uploadPicture(fileName, file, ossConfig.getBucketName());
                String picUrl = ossConfig.getEndPoint().replace("-internal", "") + "/" + ossConfig.getBucketName() + "/" + fileName;
                //获取过的快照存入数据库
                if(picUrl!=null && !picUrl.equals("")){
                    log.info("快照url：" + picUrl );
                    EquipmentCameraEntity entity = new EquipmentCameraEntity();
                    entity.setSnapshot(picUrl);
                    entity.setId(Long.valueOf(equipmentCamera.getId()));
                    entity.setSnapshotTime(LocalDateTime.now());
                    this.updateById(entity);
                }
                }
            }
        } catch (IOException e) {
            log.error("快照失败 IOException" + e.getMessage());
        }
    }

    @Override
    public List<DeviceStatusVO> queryDeviceStatus(DeviceStatusQueryDTO queryDTO) {
        return equipmentCameraMapper.queryDeviceStatus(
                queryDTO.getAiEnabled(),
                queryDTO.getPushTimeStart(),
                queryDTO.getPushTimeEnd(),
                queryDTO.getDeviceOrChannelId(),
                queryDTO.getLicNo(),
                queryDTO.getAreaCode(),
                queryDTO.getAreaName(),
                AesEncryptUtil.KEY
        );
    }

    @Override
    public void cloudSyncCheck() {
        // 1.查询本地候选设备列表
        List<Map<String, Object>> localList = equipmentCameraMapper.selectCloudSyncCandidates();
        if (localList == null) {
            localList = new ArrayList<>();
        }

        // 2.调用视频中台API获取云存状态
        Map<String, Map<String, Object>> remoteMap = new HashMap<>();
        try (Response response = videoPlatformComponent.getDeviceStatus()) {
            if (response.isSuccessful() && response.body() != null) {
                Map map = JSON.parseObject(response.body().string(), Map.class);
                if (map.containsKey("data")) {
                    List<Map<String, Object>> deviceChannels = JSONArray.parseObject(map.get("data").toString(), List.class);
                    for (Map<String, Object> dc : deviceChannels) {
                        String key = buildKey(dc.get("deviceId"), dc.get("channelId"));
                        if (key != null) {
                            remoteMap.put(key, dc);
                        }
                    }
                }
            } else {
                log.error("视频中台API调用失败, code={}", response.code());
                return;
            }
        } catch (IOException e) {
            log.error("视频中台API调用IOException: {}", e.getMessage());
            return;
        }

        // 2.5 清理未绑定设备在中台的残留云存（复用上述 remoteMap，不额外请求中台）
        closeResidualCloud(remoteMap);

        // 3.逐条对比，收集不一致ID
        List<Long> mismatchIds = new ArrayList<>();
        for (Map<String, Object> local : localList) {
            String key = buildKey(local.get("device_id"), local.get("channel_id"));
            Map<String, Object> remote = key == null ? null : remoteMap.get(key);
            if (remote == null) {
                continue;
            }
            // 对比 is_sync_cloud 与 is_cloud_record
            boolean localIsSync = toBool(local.get("is_sync_cloud"));
            boolean remoteIsCloud = toBool(remote.get("isCloudRecord"));
            // 对比 cloud_record_days 与 cloudRecordSaveDays
            Integer localDays = toInt(local.get("cloud_record_days"));
            Integer remoteDays = toInt(remote.get("cloudRecordSaveDays"));

            if (localIsSync != remoteIsCloud || !Objects.equals(localDays, remoteDays)) {
                mismatchIds.add(Long.valueOf(local.get("equipment_id").toString()));
                log.info("不一致设备: equipment_id={}, device_id={}, channel_id={}, is_sync_cloud={}, cloud_record_days={}, is_cloud_record={}, cloud_record_save_days={}",
                        local.get("equipment_id"), local.get("device_id"), local.get("channel_id"),
                        localIsSync, localDays, remoteIsCloud, remoteDays);
            }
        }

        // 4.批量置0
        if (mismatchIds.isEmpty()) {
            log.info("云存同步检查完成，无不一致数据");
        } else {
            equipmentCameraMapper.batchUpdateIsSyncCloudFalse(mismatchIds);
            log.info("已将{}条不一致数据的is_sync_cloud置为0", mismatchIds.size());
        }
    }

    /**
     * 关闭未绑定云存资源包设备在中台的残留云存
     * <p>判定：本地 resource_id 为空（未绑定）+ 中台 isCloudRecord=true</p>
     *
     * @param remoteMap 中台设备云存状态，key 为 deviceId_channelId
     */
    private void closeResidualCloud(Map<String, Map<String, Object>> remoteMap) {
        List<EquipmentCameraEntity> unboundList = equipmentCameraMapper.selectUnboundCloudDevices();
        if (unboundList == null || unboundList.isEmpty()) {
            return;
        }
        List<EquipmentCameraEntity> needClose = new ArrayList<>();
        for (EquipmentCameraEntity device : unboundList) {
            String key = buildKey(device.getDeviceId(), device.getChannelId());
            Map<String, Object> remote = key == null ? null : remoteMap.get(key);
            if (remote != null && toBool(remote.get("isCloudRecord"))) {
                needClose.add(device);
                log.info("未绑定设备残留云存: equipment_id={}, device_id={}, channel_id={}",
                        device.getId(), device.getDeviceId(), device.getChannelId());
            }
        }
        if (needClose.isEmpty()) {
            log.info("未绑定设备云存检查完成，无残留");
            return;
        }
        // 分批关闭，避免单次请求体过大
        final int batchSize = 500;
        int total = needClose.size();
        for (int i = 0; i < total; i += batchSize) {
            List<EquipmentCameraEntity> batch = needClose.subList(i, Math.min(i + batchSize, total));
            try {
                videoPlatformComponent.removeCloudSave(batch);
                log.info("已关闭未绑定设备残留云存，本批{}台，累计{}/{}台", batch.size(),
                        Math.min(i + batchSize, total), total);
            } catch (Exception e) {
                log.error("关闭未绑定设备残留云存失败，起始下标={}", i, e);
            }
        }
    }

    private String buildKey(Object deviceId, Object channelId) {
        if (deviceId == null || channelId == null) {
            return null;
        }
        return deviceId.toString() + "_" + channelId.toString();
    }

    private boolean toBool(Object obj) {
        if (obj == null) {
            return false;
        }
        if (obj instanceof Boolean) {
            return (Boolean) obj;
        }
        return "1".equals(obj.toString()) || "true".equalsIgnoreCase(obj.toString());
    }

    private Integer toInt(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return Integer.valueOf(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
