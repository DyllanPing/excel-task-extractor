package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import com.unicom.enums.*;
import com.unicom.role_right_shiro.dto.UserAddDTO;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.MessageUtils;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.ElemePushRecord;
import com.unicom.video_server.entity.EnterpriseEntity;
import com.unicom.video_server.entity.EnterprisePhoneLogEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.entity.UserInspectionRoleEntity;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.mapper.CbssOrderInfoMapper;
import com.unicom.video_server.mapper.DeviceResourceMapper;
import com.unicom.video_server.mapper.ElemePushRecordMapper;
import com.unicom.video_server.mapper.EnterpriseMapper;
import com.unicom.video_server.mapper.EnterprisePhoneLogMapper;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.UserInspectionRoleMapper;
import com.unicom.video_server.po.CbssAttrInfoPO;
import com.unicom.video_server.po.CbssOrderInfoPO;
import com.unicom.video_server.po.CbssRegionPO;
import com.unicom.video_server.po.CbssServiceInfoPO;
import com.unicom.video_server.po.CloudNetworkAiOrderPO;
import com.unicom.video_server.service.*;
import com.unicom.video_server.utils.meituan.BodyStr;
import com.unicom.video_server.vo.CbssUserVerificationVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
/**
 * @author yangmao
 * @date 2025-01-10 04:39
 * @description
 */
@Service
@Slf4j
public class CbssOrderInfoServiceImpl extends ServiceImpl<CbssOrderInfoMapper, CbssOrderInfoPO> implements CbssOrderInfoService {

    @Resource
    private CbssOrderInfoMapper cbssOrderInfoMapper;

    // 1. 定义静态的锁映射表（全局唯一，保证同一个lockKey对应同一把锁）
    private static final ConcurrentHashMap<String, Lock> LOCK_MAP = new ConcurrentHashMap<>();

    @Resource
    private CbssServiceInfoService cbssServiceInfoService;

    @Resource
    private CbssAttrInfoService cbssAttrInfoService;

    @Resource
    private UserService userService;

    @Resource
    private EquipmentCameraService equipmentCameraService;

    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private CbssRegionService cbssRegionService;

    @Resource
    private MessageUtils messageUtils;

    @Resource(name = "taskSecondExecutor")
    private Executor taskSecondExecutor;

    @Resource
    private DeviceResourceMapper deviceResourceMapper;
    
    @Resource
    private CbssServiceResourceMappingService cbssServiceResourceMappingService;

    @Resource
    private CloudNetworkAiOrderService cloudNetworkAiOrderService;

    @Resource
    private ElemeService elemeService;
    @Resource
    private ElemePushRecordMapper elemePushRecordMapper;

    // ==================== 巡店模块（v2.0）相关 ====================
    @Resource
    private EnterpriseMapper enterpriseMapper;

    @Resource
    private com.unicom.video_server.service.InspectionEnterpriseService inspectionEnterpriseService;

    @Resource
    private EnterprisePhoneLogMapper enterprisePhoneLogMapper;

    @Resource
    private UserInspectionRoleMapper userInspectionRoleMapper;

    @Override
    public List<CbssUserMobileDTO> getUserMobileList(String userId, String mobileNumber) {
        return cbssOrderInfoMapper.getUserMobileList(userId, mobileNumber);
    }

    @Override
    public CbssUserVerificationVO userMobileVerify(String userId, String mobileNumber) {
        CbssUserVerificationVO result = new CbssUserVerificationVO();
        boolean verification = true;
        Set<String> userIdSet = new HashSet<>();
        List<CbssUserMobileDTO> list = cbssOrderInfoMapper.getUserMobileList(userId, mobileNumber);
        for (CbssUserMobileDTO cbssUserMobileDTO: list){
            if(StringUtils.equals(mobileNumber, cbssUserMobileDTO.getMobileNumber())
                    && !StringUtils.equals(userId, cbssUserMobileDTO.getUserId())){
                // 手机号相同，用户不同，表示账号被占用；
                userIdSet.add(cbssUserMobileDTO.getUserId());
                verification = verification && false;
            }else if(!StringUtils.equals(mobileNumber, cbssUserMobileDTO.getMobileNumber())
                    && !StringUtils.equals(userId, cbssUserMobileDTO.getUserId())){
                // 手机号和用户均不存在的情况下，返回true
                verification = verification || true;
            }else if(!StringUtils.equals(mobileNumber, cbssUserMobileDTO.getMobileNumber())
                    && StringUtils.equals(userId, cbssUserMobileDTO.getUserId())){
                // 用户相同，手机号不同，则表示变更
                verification = verification && false;
            }
        }
        result.setVerification(verification);
        result.setUserId(userIdSet);
        return result;
    }

    @Override
//    @Transactional(rollbackFor = Exception.class)
    public void orderInfoAdd(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO) {
        if (StringUtils.equals("2", cbssOrderInfoBodyDTO.getOrderSource())) {
            cloudNetworkOrderAdd(cbssOrderInfoBodyDTO);
            return;
        }
        // 先入库，再处理其他逻辑，order,service,attr
        cbssOrderInfoAdd(cbssOrderInfoBodyDTO);
        for(CbssServiceInfoDTO cbssServiceInfoDTO: cbssOrderInfoBodyDTO.getServList()){
            cbssServiceInfoSaveOrUpdate(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
            cbssAttrAdd(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
        }
        UserEntity userEntity = userSaveOrUpdate(cbssOrderInfoBodyDTO);
        List<ResourcePackageEntity> resourcePackageEntityList =resourceTrans(cbssOrderInfoBodyDTO.getServList(), cbssOrderInfoBodyDTO.getUserId(), userEntity);
        for (ResourcePackageEntity resourcePackage : resourcePackageEntityList) {
            resourcePackage.setOrderId(cbssOrderInfoBodyDTO.getOrderId());
        }
        resourcePackageService.saveBatch(resourcePackageEntityList);
//        messageUtils.sendOpenAccountMessage(AesEncryptUtil.aesDecrypt(userEntity.getUsername()), cbssOrderInfoBodyDTO.getOrderTime());
    }

    private void cloudNetworkOrderAdd(CbssOrderInfoBodyDTO dto) {
        validateCloudNetworkRequest(dto);
        if (cloudNetworkOrderAddProcessed(dto)) {
            log.info("云网小微订购已处理，orderId={}", dto.getOrderId());
            return;
        }
        Date now = new Date();
        saveCloudNetworkOrder(dto, now);
        CloudNetworkAiOrderPO acceptance = createCloudNetworkAcceptance(dto, now);
        UserEntity user = userSaveOrUpdate(dto, true);
        List<ResourcePackageEntity> resources = new ArrayList<>();
        for (CbssServiceInfoDTO service : dto.getServList()) {
            setTrialPeriod(service, now);
            cbssServiceInfoSaveOrUpdate(service, dto);
            cbssAttrAdd(service, dto);
            resources.addAll(resourceTransCloudNetwork(service, dto, user, acceptance.getMergerOrderId(), now));
        }
        if (!resources.isEmpty()) {
            resourcePackageService.saveBatch(resources);
        }
//        sendCloudNetworkOpenAccountMessageAfterCommit(dto);
    }

    private void cloudNetworkOrderChange(CbssOrderInfoBodyDTO dto) {
        validateCloudNetworkRequest(dto);
        if (cloudNetworkLifecycleProcessed(dto)) {
            log.info("云网小微变更已处理，orderId={}", dto.getOrderId());
            return;
        }
        boolean requiresOriginalAcceptance = dto.getServList().stream()
                .anyMatch(service -> !StringUtils.equals(CbssModifyTag.ADD.getCode(), service.getModifyTag()));
        Set<String> originalMergerIds = new HashSet<>();
        if (requiresOriginalAcceptance) {
            List<CloudNetworkAiOrderPO> originalAcceptances = listCloudNetworkAcceptances(dto.getOrderId(), "已受理");
            if (originalAcceptances.isEmpty()) {
                throw new RuntimeException("未找到云网小微原订单受理记录，orderId=" + dto.getOrderId()
                        + "；当前请求未提供可用于定位原订单的标识");
            }
            originalMergerIds = acceptanceMergerIds(originalAcceptances, dto.getOrderId());
        }

        Date now = new Date();
        saveCloudNetworkOrder(dto, now);
        CloudNetworkAiOrderPO acceptance = createCloudNetworkAcceptance(dto, now);
        UserEntity user = userSaveOrUpdate(dto);
        for (CbssServiceInfoDTO service : dto.getServList()) {
            String modifyTag = service.getModifyTag();
            if (StringUtils.equals(CbssModifyTag.ADD.getCode(), modifyTag)) {
                setTrialPeriod(service, now);
                cbssServiceInfoSaveOrUpdate(service, dto);
                cbssAttrAdd(service, dto);
                List<ResourcePackageEntity> resources = resourceTransCloudNetwork(
                        service, dto, user, acceptance.getMergerOrderId(), now);
                if (!resources.isEmpty()) {
                    resourcePackageService.saveBatch(resources);
                }
            } else if (StringUtils.equals(CbssModifyTag.CANNCEL.getCode(), modifyTag)) {
                cbssServiceInfoSaveOrUpdate(service, dto);
                updateCloudNetworkResourceEndDate(originalMergerIds, service, service.getEndDate());
            } else if (StringUtils.equals(CbssModifyTag.CHANGE.getCode(), modifyTag)) {
                cbssServiceInfoSaveOrUpdate(service, dto);
                cbssAttrAdd(service, dto);
                changeCloudNetworkResources(originalMergerIds, service);
            } else {
                throw new RuntimeException("不支持的云网小微变更标识: " + modifyTag);
            }
        }
    }

    private void cloudNetworkOrderRevoke(CbssOrderInfoBodyDTO dto) {
        List<CloudNetworkAiOrderPO> acceptances = listCloudNetworkAcceptances(dto.getOrderId(), null);
        if (acceptances.isEmpty()) {
            throw new RuntimeException("未找到云网小微撤单受理记录，orderId=" + dto.getOrderId());
        }
        if (acceptances.stream().anyMatch(item -> StringUtils.equals("撤单", item.getStatus()))) {
            log.info("云网小微订单已撤单，orderId={}", dto.getOrderId());
            return;
        }
        Set<String> mergerIds = acceptanceMergerIds(acceptances, dto.getOrderId());
        List<ResourcePackageEntity> resources = listCloudNetworkResources(mergerIds, null);
        if (resources.isEmpty()) {
            throw new RuntimeException("未找到云网小微撤单关联资源，orderId=" + dto.getOrderId());
        }
        // 解绑资源包绑定的设备（关平台云存、删算法配置、取消市监局推送）
        List<Long> resourceIds = resources.stream().map(ResourcePackageEntity::getId).collect(Collectors.toList());
        List<EquipmentCameraEntity> cameras = equipmentCameraService.list(new LambdaQueryWrapper<EquipmentCameraEntity>()
                .in(EquipmentCameraEntity::getResourceId, resourceIds)
                .eq(EquipmentCameraEntity::getDeleteStatus, false));
        if (!cameras.isEmpty()) {
            unbindEquipment(cameras, false);
        }
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, -1);
        Date endDate = calendar.getTime();
        for (ResourcePackageEntity resource : resources) {
            resource.setEndDate(endDate);
            resource.setUsedCount(0);
            resource.setUpdateTime(new Date());
        }
        resourcePackageService.updateBatchById(resources);
        updateAcceptanceStatus(acceptances, "撤单");
        cbssAttrInfoService.update(new LambdaUpdateWrapper<CbssAttrInfoPO>()
                .set(CbssAttrInfoPO::getValid, 0)
                .eq(CbssAttrInfoPO::getOrderId, dto.getOrderId()));
        LambdaUpdateWrapper<CbssOrderInfoPO> revokeWrapper = new LambdaUpdateWrapper<>();
        revokeWrapper.set(CbssOrderInfoPO::getIsRevoke, "1")
                .eq(CbssOrderInfoPO::getOrderId, dto.getOrderId())
                .eq(CbssOrderInfoPO::getOrderSource, "2");
        this.update(revokeWrapper);
    }

    @Override
//    @Transactional(rollbackFor = Exception.class)
    public void orderInfoRent(CbssOrderInfoBodyDTO dto) {
        if (!StringUtils.equals("2", dto.getOrderSource())) {
            log.warn("起租仅支持云网小微订单: orderId={}, orderSource={}", dto.getOrderId(), dto.getOrderSource());
            return;
        }
        cloudNetworkOrderRent(dto);
    }

    private void cloudNetworkOrderRent(CbssOrderInfoBodyDTO dto) {
        List<CloudNetworkAiOrderPO> acceptances = listCloudNetworkAcceptances(dto.getOrderId(), null);
        if (acceptances.isEmpty()) {
            throw new RuntimeException("未找到云网小微起租受理记录，orderId=" + dto.getOrderId());
        }
        if (acceptances.stream().anyMatch(item -> StringUtils.equals("起租", item.getStatus()))) {
            log.info("云网小微订单已起租，orderId={}", dto.getOrderId());
            return;
        }
        int months = resolveRentMonths(dto);
        Set<String> mergerIds = acceptanceMergerIds(acceptances, dto.getOrderId());
        List<ResourcePackageEntity> resources = listCloudNetworkResources(mergerIds, null);
        if (resources.isEmpty()) {
            throw new RuntimeException("未找到云网小微起租关联资源，orderId=" + dto.getOrderId());
        }
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MONTH, months);
        Date endDate = calendar.getTime();
        for (ResourcePackageEntity resource : resources) {
            resource.setEndDate(endDate);
            resource.setUpdateTime(new Date());
        }
        resourcePackageService.updateBatchById(resources);
        updateAcceptanceStatus(acceptances, "起租");
        cbssAttrInfoService.update(new LambdaUpdateWrapper<CbssAttrInfoPO>()
                .set(CbssAttrInfoPO::getValid, 1)
                .eq(CbssAttrInfoPO::getOrderId, dto.getOrderId()));
        LambdaUpdateWrapper<CbssOrderInfoPO> rentWrapper = new LambdaUpdateWrapper<>();
        rentWrapper.set(CbssOrderInfoPO::getUserStatus, dto.getUserStatus())
                .eq(CbssOrderInfoPO::getOrderId, dto.getOrderId())
                .eq(CbssOrderInfoPO::getOrderSource, "2");
        this.update(rentWrapper);
    }

    @Override
    public void orderInfoStop(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO) {
        LambdaUpdateWrapper<CbssOrderInfoPO> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(CbssOrderInfoPO::getUserStatus, cbssOrderInfoBodyDTO.getUserStatus())
                .eq(CbssOrderInfoPO::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId());
        this.update(updateWrapper);
        List<EquipmentCameraEntity> list = cbssServiceInfoService.getEquipmentsByUserIdCbss(cbssOrderInfoBodyDTO.getUserId(), null);
        this.unbindEquipment(list,true);
        // 1. 获取当前日期
        Calendar calendar = Calendar.getInstance();
//// 2. 将日期减1天
        calendar.add(Calendar.DATE, -1);
        LambdaUpdateWrapper<ResourcePackageEntity> projectResourcePOLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        projectResourcePOLambdaUpdateWrapper.set(ResourcePackageEntity::getEndDate, calendar.getTime())
                .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId());
        resourcePackageService.update(projectResourcePOLambdaUpdateWrapper);
        // 账号先不停，因为一个手机号可能有多条宽带
    }

    @Override
    public void orderInfoRestart(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO) {
        LambdaUpdateWrapper<CbssOrderInfoPO> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(CbssOrderInfoPO::getUserStatus, cbssOrderInfoBodyDTO.getUserStatus())
                .eq(CbssOrderInfoPO::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId());
        this.update(updateWrapper);
        LambdaUpdateWrapper<ResourcePackageEntity> projectResourcePOLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        projectResourcePOLambdaUpdateWrapper.set(ResourcePackageEntity::getEndDate, "2029-12-31 23:59:59")
                .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                .eq(ResourcePackageEntity::getDeleteStatus, 0);
        resourcePackageService.update(projectResourcePOLambdaUpdateWrapper);
        // 需要用户自己重新绑定设备(改成恢复设备)
        // 1. 根据CBSS用户ID查找该用户全部资源包（含已逻辑删除，用于判断设备历史绑定的资源包是否已失效）
        LambdaQueryWrapper<ResourcePackageEntity> resourceWrapper = new LambdaQueryWrapper<>();
        resourceWrapper.eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId());
        List<ResourcePackageEntity> resourcePackages = resourcePackageService.list(resourceWrapper);
        if (!CollectionUtils.isEmpty(resourcePackages)) {
            Map<Long, ResourcePackageEntity> packageMap = resourcePackages.stream()
                    .collect(Collectors.toMap(ResourcePackageEntity::getId, packageEntity -> packageEntity, (a, b) -> a));
            // 有效资源包索引：同 service_id + user_id_cbss + user_id + 资源类型，用于历史包被删除后回绑到同服务的有效包（多条时取最新一条）
            Map<String, ResourcePackageEntity> validPackageIndex = new HashMap<>();
            resourcePackages.stream()
                    .filter(packageEntity -> Integer.valueOf(0).equals(packageEntity.getDeleteStatus()))
                    .sorted(Comparator.comparing(ResourcePackageEntity::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())))
                    .forEach(packageEntity -> validPackageIndex.putIfAbsent(buildResourceMatchKey(packageEntity), packageEntity));

            // 2. 根据资源包ID批量查找设备（历史绑定过该用户任一资源包的设备）
            List<Long> resourceIds = resourcePackages.stream()
                    .map(ResourcePackageEntity::getId)
                    .collect(Collectors.toList());

            LambdaQueryWrapper<EquipmentCameraEntity> equipmentWrapper = new LambdaQueryWrapper<>();
            equipmentWrapper.in(EquipmentCameraEntity::getHistoryResourceId, resourceIds).eq(EquipmentCameraEntity::getDeleteStatus, false);
            List<EquipmentCameraEntity> equipmentList = equipmentCameraService.list(equipmentWrapper);

            if (!CollectionUtils.isEmpty(equipmentList)) {
                // 批量加载设备“当前绑定”的资源包，用于判断当前绑定是否仍有效（当前包可能属于其它订单，不在 packageMap 中）
                List<Long> currentResourceIds = equipmentList.stream()
                        .map(EquipmentCameraEntity::getResourceId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList());
                Map<Long, ResourcePackageEntity> currentPackageMap = currentResourceIds.isEmpty()
                        ? Collections.emptyMap()
                        : resourcePackageService.listByIds(currentResourceIds).stream()
                        .collect(Collectors.toMap(ResourcePackageEntity::getId, packageEntity -> packageEntity, (a, b) -> a));
                for (EquipmentCameraEntity equipment : equipmentList) {
                    // 3. 确定目标资源包：历史包仍有效则用历史包；历史包已删除则按同 service_id + user_id_cbss + user_id + 资源类型找有效包，找不到则不绑定
                    ResourcePackageEntity historyPackage = packageMap.get(equipment.getHistoryResourceId());
                    ResourcePackageEntity targetPackage = null;
                    if (historyPackage != null) {
                        if (Integer.valueOf(0).equals(historyPackage.getDeleteStatus())) {
                            targetPackage = historyPackage;
                        } else {
                            targetPackage = validPackageIndex.get(buildResourceMatchKey(historyPackage));
                        }
                    }
                    if (targetPackage == null) {
                        continue;
                    }
                    // 恢复策略：设备当前已绑定有效资源包时，以用户当前绑定为准，不再恢复历史包；
                    // 仅当当前未绑定、或当前绑定的是已逻辑删除/不存在的废包时，才继续恢复历史包，避免跨包开机时旧包额度漏减
                    Long currentResourceId = equipment.getResourceId();
                    if (currentResourceId != null) {
                        ResourcePackageEntity currentPackage = currentPackageMap.get(currentResourceId);
                        if (currentPackage != null && Integer.valueOf(0).equals(currentPackage.getDeleteStatus())) {
                            continue;
                        }
                    }

                    // 4. 将目标资源包重新赋给resourceId
                    equipment.setResourceId(targetPackage.getId());
                    equipment.setIsSyncCloud(false);
                    equipmentCameraService.updateById(equipment);

                    // 5. 增加相应资源包的使用量
                    resourcePackageService.updateUsedCount(targetPackage.getId(), 1);

                    // 6. 恢复算法和推送
                    Long historyResourceId = equipment.getHistoryResourceId();
                    if (historyResourceId != null) {
                        try {
                            resourcePackageService.restoreDeviceAiConfigAndOccupy(equipment.getId());
                        } catch (Exception e) {
                            log.error("恢复算法配置失败: equipmentId={}", equipment.getId(), e);
                        }

                        try {
                            resourcePackageService.restoreDevicePushAndOccupy(equipment.getId());
                        } catch (Exception e) {
                            log.error("恢复推送配置失败: equipmentId={}", equipment.getId(), e);
                        }
                        //  恢复美团推送
//                        try {
//                            resourcePackageService.restoreDeviceMeituanPushAndOccupy(equipment.getId());
//                        } catch (Exception e) {
//                            log.error("恢复美团推送配置失败: equipmentId={}", equipment.getId(), e);
//                        }
//                        // 恢复淘宝(饿了么)推送
//                        try {
//                            resourcePackageService.restoreDeviceElemePushAndOccupy(equipment.getId());
//                        } catch (Exception e) {
//                            log.error("恢复淘宝推送配置失败: equipmentId={}", equipment.getId(), e);
//                        }
                    }
                }
            }
        }

    }

    /**
     * 资源包匹配键：service_id + user_id_cbss + user_id + 资源类型。
     * 用于开机恢复时，在设备历史资源包已被逻辑删除的情况下，按同一服务的有效资源包进行回绑。
     */
    private String buildResourceMatchKey(ResourcePackageEntity packageEntity) {
        return packageEntity.getServiceId() + "#" + packageEntity.getUserIdCbss() + "#"
                + packageEntity.getUserId() + "#" + packageEntity.getResourceType();
    }

    @Override
//    @Transactional(rollbackFor = Exception.class)
    public void orderInfoChange(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO) {
        if (StringUtils.equals("2", cbssOrderInfoBodyDTO.getOrderSource())) {
            cloudNetworkOrderChange(cbssOrderInfoBodyDTO);
            return;
        }
        this.cbssOrderInfoAdd(cbssOrderInfoBodyDTO);
        // 根据userid获取资源包信息
        for(CbssServiceInfoDTO cbssServiceInfoDTO: cbssOrderInfoBodyDTO.getServList()){
            if(StringUtils.equals(cbssServiceInfoDTO.getModifyTag(), CbssModifyTag.ADD.getCode())){
                cbssServiceInfoSaveOrUpdate(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
                cbssAttrAdd(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
                resourcePackageAdd(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
            }else if(StringUtils.equals(cbssServiceInfoDTO.getModifyTag(), CbssModifyTag.CANNCEL.getCode())){
                this.cbssServiceInfoSaveOrUpdate(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
//                List<EquipmentCameraEntity> list = cbssServiceInfoService.getEquipmentsByUserIdCbss(cbssOrderInfoBodyDTO.getUserId(), cbssServiceInfoDTO.getServiceId());
//                if(!CollectionUtils.isEmpty(list)){
//                    this.unbindEquipment(list);
//                }
                LambdaUpdateWrapper<ResourcePackageEntity> projectResourcePOLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                projectResourcePOLambdaUpdateWrapper.set(ResourcePackageEntity::getEndDate, cbssServiceInfoDTO.getEndDate())
                        .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                        .eq(ResourcePackageEntity::getServiceId, cbssServiceInfoDTO.getServiceId())
                        .eq(ResourcePackageEntity::getDeleteStatus, false);
                resourcePackageService.update(projectResourcePOLambdaUpdateWrapper);
            }else if(StringUtils.equals(cbssServiceInfoDTO.getModifyTag(), CbssModifyTag.CHANGE.getCode())){
                this.cbssServiceInfoSaveOrUpdate(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
                this.cbssAttrAdd(cbssServiceInfoDTO, cbssOrderInfoBodyDTO);
                LambdaQueryWrapper<ResourcePackageEntity> poLambdaQueryWrapper = new LambdaQueryWrapper<>();
                poLambdaQueryWrapper.eq(ResourcePackageEntity::getServiceId, cbssServiceInfoDTO.getServiceId())
                        .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                        .eq(ResourcePackageEntity::getDeleteStatus, false);
                List<ResourcePackageEntity> resourcePackageExistList = resourcePackageService.list(poLambdaQueryWrapper);
                if(CollectionUtils.isEmpty(resourcePackageExistList)){
                    log.error("未获取到ProjectResourcePO，serviceId: {},userIdCbss: {}", cbssServiceInfoDTO.getServiceId(),cbssOrderInfoBodyDTO.getUserId());
                    continue;
                }
//                ResourcePackageEntity resourcePackageEntity = resourcePackageExistList.get(0);
                String phone = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.PHONE.getCode());
                String count = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.COUNT.getCode());
                String cloud = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.CLOUD.getCode());
                String scene = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.SCENE.getCode());
                // 根据变更字段写相应的逻辑
                // 变更前先记录旧的系统用户ID（用于企业管理员换绑检测）
                Long oldUserId = resourcePackageExistList.get(0).getUserId();
                Long userId = phoneUpdate(phone, cbssOrderInfoBodyDTO, cbssServiceInfoDTO.getServiceId());
                // ==================== 企业手机号变更（v2.0巡店模块）：换绑时更新企业管理员并记录日志 ====================
                // 如果手机号变更导致系统用户ID发生变化（例如用户A变为用户B），
                // 需要同步处理三件事：
                // 1. 更新enterprise.admin_user_id：A → B
                // 2. 更新user_inspection_role：删除A的管理员角色，为B新增管理员角色
                // 3. 写入enterprise_phone_log供撤回时回退
                if (oldUserId != null && userId != null && !oldUserId.equals(userId)) {
                    // 同一系统用户可能同时是多个企业的管理员（同一手机号关联多个CBSS宽带账号），
                    // 直接按 admin_user_id 查询可能命中多行，selectOne 会抛 TooManyResultsException，
                    // 导致整个变更方法中断、后续资源包/设备迁移全部丢失。
                    // 优先通过企业手机号变更日志反查本次变更对应的企业，避免误伤其他企业。
                    EnterpriseEntity enterprise = null;
                    EnterprisePhoneLogEntity lastPhoneLog = enterprisePhoneLogMapper.selectOne(
                            new LambdaQueryWrapper<EnterprisePhoneLogEntity>()
                                    .eq(EnterprisePhoneLogEntity::getNewAdminUser, oldUserId)
                                    .eq(EnterprisePhoneLogEntity::getIsRevoked, 0)
                                    .orderByDesc(EnterprisePhoneLogEntity::getId)
                                    .last("limit 1"));
                    if (lastPhoneLog != null) {
                        enterprise = enterpriseMapper.selectById(lastPhoneLog.getEnterpriseId());
                    }
                    if (enterprise == null) {
                        // 兜底：按旧管理员查询，可能多行，取最新一条，避免 selectOne 抛异常
                        List<EnterpriseEntity> enterpriseList = enterpriseMapper.selectList(
                                new LambdaQueryWrapper<EnterpriseEntity>()
                                        .eq(EnterpriseEntity::getAdminUserId, oldUserId)
                                        .orderByDesc(EnterpriseEntity::getId));
                        if (!CollectionUtils.isEmpty(enterpriseList)) {
                            enterprise = enterpriseList.get(0);
                        }
                    }
                    if (enterprise != null) {
                        // 1. 更新企业管理员为新的系统用户ID
                        LambdaUpdateWrapper<EnterpriseEntity> enterpriseUpdateWrapper = new LambdaUpdateWrapper<>();
                        enterpriseUpdateWrapper.set(EnterpriseEntity::getAdminUserId, userId)
                                .eq(EnterpriseEntity::getId, enterprise.getId());
                        enterpriseMapper.update(null, enterpriseUpdateWrapper);

                        // 2. 更新user_inspection_role：
                        //    删除旧管理员A在该企业的admin角色
                        LambdaUpdateWrapper<UserInspectionRoleEntity> deleteOldRoleWrapper = new LambdaUpdateWrapper<>();
                        deleteOldRoleWrapper.set(UserInspectionRoleEntity::getDeleteStatus, 1)
                                .eq(UserInspectionRoleEntity::getUserId, oldUserId)
                                .eq(UserInspectionRoleEntity::getEnterpriseId, enterprise.getId())
                                .eq(UserInspectionRoleEntity::getInspectionRole, "admin");
                        userInspectionRoleMapper.update(null, deleteOldRoleWrapper);
                        //    为新管理员B在该企业新增admin角色（如果不存在）
                        LambdaQueryWrapper<UserInspectionRoleEntity> roleQueryWrapper = new LambdaQueryWrapper<>();
                        roleQueryWrapper.eq(UserInspectionRoleEntity::getUserId, userId)
                                .eq(UserInspectionRoleEntity::getEnterpriseId, enterprise.getId())
                                .eq(UserInspectionRoleEntity::getInspectionRole, "admin");
                        List<UserInspectionRoleEntity> existingRoleList = userInspectionRoleMapper.selectList(roleQueryWrapper);
                        UserInspectionRoleEntity existingRole = CollectionUtils.isEmpty(existingRoleList) ? null : existingRoleList.get(0);
                        if (existingRole == null) {
                            UserInspectionRoleEntity newRole = new UserInspectionRoleEntity();
                            newRole.setUserId(userId);
                            newRole.setEnterpriseId(enterprise.getId());
                            newRole.setInspectionRole("admin");
                            userInspectionRoleMapper.insert(newRole);
                        }

                        // 3. 写入企业手机号变更日志（供CBSS撤回时回退管理员及角色）
                        EnterprisePhoneLogEntity phoneLog = new EnterprisePhoneLogEntity();
                        phoneLog.setEnterpriseId(enterprise.getId());
                        phoneLog.setOrderId(cbssOrderInfoBodyDTO.getOrderId());
                        phoneLog.setOldAdminUser(oldUserId);
                        phoneLog.setNewAdminUser(userId);
                        phoneLog.setIsRevoked(0);
                        enterprisePhoneLogMapper.insert(phoneLog);
                    }
                }
                // ==================== 企业手机号变更日志记录结束 ====================
                cloudUpdate(resourcePackageExistList, cloud);
                sceneUpdate(resourcePackageExistList, scene);
                countUpdate(resourcePackageExistList, count, cbssOrderInfoBodyDTO.getUserId(), cbssServiceInfoDTO.getServiceId());
                // 更新资源包类型id
                Integer resourceTypeId = getResourceTypeId(scene, cloud, resourcePackageExistList.get(0));
                //云存包
                LambdaUpdateWrapper<ResourcePackageEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                lambdaUpdateWrapper.set(ResourcePackageEntity::getResourceTypeId, resourceTypeId)
                        .eq(ResourcePackageEntity::getResourceType,1)
                        .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                        .eq(ResourcePackageEntity::getServiceId, cbssServiceInfoDTO.getServiceId());
                //算法包
                LambdaUpdateWrapper<ResourcePackageEntity> algorithmWrapper = new LambdaUpdateWrapper<>();
                algorithmWrapper.set(ResourcePackageEntity::getResourceTypeId, resourceTypeId)
                        .eq(ResourcePackageEntity::getResourceType,2)
                        .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                        .eq(ResourcePackageEntity::getServiceId, cbssServiceInfoDTO.getServiceId());
                //推送包
                LambdaUpdateWrapper<ResourcePackageEntity> pushWrapper = new LambdaUpdateWrapper<>();
                pushWrapper.eq(ResourcePackageEntity::getResourceType,3)
                        .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                        .eq(ResourcePackageEntity::getServiceId, cbssServiceInfoDTO.getServiceId());
                if(userId!=null && StringUtils.isNotBlank(userId.toString())){
                    lambdaUpdateWrapper.set(ResourcePackageEntity::getUserId,userId);
                    algorithmWrapper.set(ResourcePackageEntity::getUserId,userId);
                    pushWrapper.set(ResourcePackageEntity::getUserId,userId);
                    //把已存在资源包下面的摄像头同步过来
                    LambdaQueryWrapper<ResourcePackageEntity> lambdaQueryWrapper = new LambdaQueryWrapper<>();
                    lambdaQueryWrapper.eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                            .eq(ResourcePackageEntity::getServiceId, cbssServiceInfoDTO.getServiceId());
                    List<ResourcePackageEntity> packageEntityList = resourcePackageService.list(lambdaQueryWrapper);
                    List<Long> idList = packageEntityList.stream()
                            // 用lambda表达式映射每个元素的id（也可用方法引用ResourcePackageEntity::getId）
                            .map(entity -> entity.getId())
                            .collect(Collectors.toList());
                    LambdaUpdateWrapper<EquipmentCameraEntity> equipmentWrapper = new LambdaUpdateWrapper<>();
                    equipmentWrapper.eq(EquipmentCameraEntity::getUserId,resourcePackageExistList.get(0).getUserId())
                            .eq(EquipmentCameraEntity::getDeleteStatus,false)
                            .in(EquipmentCameraEntity::getResourceId,idList)
                            .set(EquipmentCameraEntity::getUserId,userId);
                    equipmentCameraService.update(equipmentWrapper);

                }
                if(StringUtils.isNotBlank(count)){
                    lambdaUpdateWrapper.set(ResourcePackageEntity::getTotalCount,count);
                    if(resourcePackageService.getSceneByResourceTypeId().contains(resourceTypeId)){
                        // 先将字符串count转为整数，再乘以7
                        algorithmWrapper.set(ResourcePackageEntity::getTotalCount, Integer.parseInt(count) * 7);
                    }else {
                        // 先将字符串count转为整数，再乘以5
                        algorithmWrapper.set(ResourcePackageEntity::getTotalCount, Integer.parseInt(count) * 5);
                    }
                    pushWrapper.set(ResourcePackageEntity::getTotalCount,count);
                }
                resourcePackageService.update(lambdaUpdateWrapper);
                resourcePackageService.update(algorithmWrapper);
                //防止没有set报错
                if(userId!=null && StringUtils.isNotBlank(userId.toString()) || StringUtils.isNotBlank(count)) {
                    resourcePackageService.update(pushWrapper);
                }
            }
        }
    }

    /**
     * 根据场景和云存档位编码获取资源包类型ID
     *  - sceneId / cloud 为 cbss 传入的“编码”（例如 cloud=0/1/2...），需要先通过枚举转换成具体天数/场景
     *  - 当 cloud 为空时，默认按 0 天处理（仅视频纳管），避免变更场景时出现空指针
     */
    private Integer getResourceTypeId(Object sceneId, Object cloud, ResourcePackageEntity resourcePackage){
        if(null == sceneId && null == cloud){
            return resourcePackage.getResourceTypeId();
        } else if(null != sceneId && null != cloud){
            String safeCloudCode = cloud == null ? "0" : cloud.toString();
            String safeSceneCode = sceneId == null ? null : sceneId.toString();
            ResourcePackageTypeDTO typeDTO = resourcePackageService.getTypeByCloudAndScene(
                    AispDaytype74Enum.getValueByCode(safeCloudCode),
                    AispUsetype74Enum.getValueByCode(safeSceneCode));
            if (typeDTO == null) {
                throw new RuntimeException(String.format("未匹配到资源包类型，cloud=%s, scene=%s", cloud, sceneId));
            }
            return typeDTO.getId();
        }else {
            ResourcePackageTypeDTO resourcePackageTypeDTO = resourcePackageService.getResourcePackageType(resourcePackage.getResourceTypeId());
            Integer sceneIdChange = (null == sceneId?
                    resourcePackageTypeDTO.getSceneId(): AispUsetype74Enum.getValueByCode(sceneId.toString()));
            Integer cloudChange = (null == cloud?
                    resourcePackageTypeDTO.getCloudRecordDays(): AispDaytype74Enum.getValueByCode(cloud.toString()));
            ResourcePackageTypeDTO typeDTO = resourcePackageService.getTypeByCloudAndScene(cloudChange, sceneIdChange);
            if (typeDTO == null) {
                throw new RuntimeException(String.format("未匹配到资源包类型，cloud=%s, scene=%s", cloudChange, sceneIdChange));
            }
            return typeDTO.getId();
        }
    }

    private Long phoneUpdate(String phone, CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO, String serviceId){
        if(StringUtils.isNotBlank(phone)) {
//            LambdaQueryWrapper<CbssServiceInfoPO> serviceInfoPOLambdaQueryWrapper = new LambdaQueryWrapper<>();
//            serviceInfoPOLambdaQueryWrapper.eq(CbssServiceInfoPO::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId());
//            List<CbssServiceInfoPO> list = cbssServiceInfoService.list(serviceInfoPOLambdaQueryWrapper);
//            String mobileNumber = list.stream().findFirst().map(CbssServiceInfoPO::getMobileNumber).orElse(null);

//            LambdaUpdateWrapper<UserEntity> userPOLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
//            userPOLambdaUpdateWrapper.set(UserEntity::getUsername, AesEncryptUtil.aesEncrypt(phone))
//                    .eq(UserEntity::getUsername, AesEncryptUtil.aesEncrypt(mobileNumber));
//            userService.update(userPOLambdaUpdateWrapper);

            CbssRegionPO cbssRegionPO = cbssRegionService.getById(cbssOrderInfoBodyDTO.getCountyCode());
// 业务逻辑代码
            String lockKey = "user:saveOrUpdate:" + phone;
// 替换Redis锁获取逻辑：不存在则创建ReentrantLock，存在则复用
            Lock lock = LOCK_MAP.computeIfAbsent(lockKey, k -> new ReentrantLock());
            UserAddDTO userAddDTO = new UserAddDTO(phone, null == cbssRegionPO ? cbssOrderInfoBodyDTO.getCountyCode() : cbssRegionPO.getExtId().toString());
            UserEntity byUsername;
            try {
                lock.lock(); // 加锁逻辑不变
                byUsername = userService.addUser(userAddDTO, cbssOrderInfoBodyDTO.getOrderTime());
            } finally {
                lock.unlock(); // 解锁逻辑不变
            }
            String mobileNumber = AesEncryptUtil.aesDecrypt(byUsername.getUsername());
            if(StringUtils.isNotBlank(mobileNumber) && !StringUtils.equals(phone, mobileNumber)){
                LambdaUpdateWrapper<CbssServiceInfoPO> serviceInfoPOLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                serviceInfoPOLambdaUpdateWrapper.set(CbssServiceInfoPO::getMobileNumber, phone)
                        .eq(CbssServiceInfoPO::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                        .eq(CbssServiceInfoPO::getServiceId, serviceId);
                cbssServiceInfoService.update(serviceInfoPOLambdaUpdateWrapper);
            }
            return byUsername.getId();
        }
        return null;
    }

    private void countUpdate(List<ResourcePackageEntity> resourcePackageExistList, String count, String userIdCbss, String serviceId){
        if(StringUtils.isNotBlank(count)){
            List<EquipmentCameraEntity> list = resourcePackageService.getNotFreeResourceByCbssInfo(userIdCbss, serviceId);
            Map<Long,List<EquipmentCameraEntity>> map = new HashMap<>();
            list.forEach(temp->{
                if(!map.containsKey(temp.getResourceId())){
                    List<EquipmentCameraEntity> tempList = new ArrayList<>();
                    tempList.add(temp);
                    map.put(temp.getResourceId(),tempList);
                }else {
                    map.get(temp.getResourceId()).add(temp);
                }
            });
            resourcePackageExistList.forEach(temp->{
                if(map.containsKey(temp.getId())&&map.get(temp.getId()).size()>Integer.parseInt(count)){
                    int size = map.get(temp.getId()).size() - Integer.parseInt(count);
//                    unbindEquipment(map.get(temp.getId()).subList(0,size),false);
                } else {
                    if(temp.getResourceType() != null && temp.getResourceType() == 3){
                        // 推送包数量 = 路数 * 4（与创建逻辑保持一致）
                        temp.setTotalCount(Integer.parseInt(count) * 4);
                    } else {
                        temp.setTotalCount(Integer.parseInt(count));
                    }
                }
            });
//            //todo 设备列表对应的可能是不同的资源包
//            if(list.size() > Integer.parseInt(count)) {
//                int size = list.size() - Integer.parseInt(count);
//                List<EquipmentCameraEntity> unbindList = new ArrayList<>(list.subList(0, size));
//                unbindEquipment(unbindList);
//            }
//            if(resourcePackageExistList.size() > Integer.parseInt(count)){
//                List<ResourcePackageEntity> resourcePackageEntityList = resourcePackageService.getFreeResourceByCbssInfo(userIdCbss, serviceId);
//                List<ResourcePackageEntity> deleteList = new ArrayList<>(resourcePackageEntityList.subList(0,
//                        resourcePackageExistList.size() - Integer.parseInt(count)));
//                deleteList.stream().forEach(resourcePackage -> resourcePackage.setDeleteStatus(1));
//                resourcePackageService.updateBatchById(deleteList);
//            }else if(resourcePackageExistList.size() < Integer.parseInt(count)){
//                List<ResourcePackageEntity> addList = new ArrayList<>();
//                for(int index = 0; index < Integer.parseInt(count) - resourcePackageExistList.size(); index++){
//                    ResourcePackageEntity resourcePackage = new ResourcePackageEntity();
//                    BeanUtils.copyProperties(resourcePackageExistList.get(0), resourcePackage);
//                    resourcePackage.setId(null);
//                    resourcePackage.setCreateTime(new Date());
//                    addList.add(resourcePackage);
//                }
//                resourcePackageService.saveBatch(addList);
//            }
        }
    }

    private void cloudUpdate(List<ResourcePackageEntity> resourcePackageExistList, String cloud) {
        if(StringUtils.isNotBlank(cloud)){
            LambdaQueryWrapper<EquipmentCameraEntity> equipmentCameraPOLambdaQueryWrapper = new LambdaQueryWrapper<>();
            equipmentCameraPOLambdaQueryWrapper.in(EquipmentCameraEntity::getResourceId,
                    resourcePackageExistList.stream().map(ResourcePackageEntity::getId).collect(Collectors.toList()));
            List<EquipmentCameraEntity> equipmentCameraPOList = equipmentCameraService.list(equipmentCameraPOLambdaQueryWrapper);
            if(CollectionUtils.isEmpty(equipmentCameraPOList)){
                return;
            }
            try {
                videoPlatformComponent.removeCloudSave(equipmentCameraPOList);
                videoPlatformComponent.addCloudSave(equipmentCameraPOList, Integer.parseInt(cloud));
            }catch (IOException e){
                log.error("停/启云存失败");
            }
        }
    }

    private void sceneUpdate(List<ResourcePackageEntity> resourcePackageExistList, String scene) {
        if(StringUtils.isNotBlank(scene)){
            ResourcePackageEntity cloudResourcePackage = resourcePackageExistList.stream()
                    .filter(pkg -> pkg.getResourceType() == 1)
                    .findFirst()
                    .orElse(null);
            
            if (cloudResourcePackage == null) {
                return;
            }
            
            String cloudDays = null;
            ResourcePackageTypeDTO resourcePackageTypeDTO = resourcePackageService.getResourcePackageType(cloudResourcePackage.getResourceTypeId());
            if (resourcePackageTypeDTO != null) {
                cloudDays = String.valueOf(resourcePackageTypeDTO.getCloudRecordDays());
            }
            
            String safeCloudCode = StringUtils.isBlank(cloudDays) ? "0" : cloudDays;
            String safeSceneCode = StringUtils.isBlank(scene) ? null : scene;
            
            ResourcePackageTypeDTO newResourcePackageTypeDTO = resourcePackageService.getTypeByCloudAndScene(
                    AispDaytype74Enum.getValueByCode(safeCloudCode),
                    AispUsetype74Enum.getValueByCode(safeSceneCode));
            
            if (newResourcePackageTypeDTO == null) {
                log.error("未匹配到资源包类型，cloud={}, scene={}", cloudDays, scene);
                return;
            }
            
            Integer newSceneId = newResourcePackageTypeDTO.getSceneId();
            
            LambdaQueryWrapper<ResourcePackageEntity> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ResourcePackageEntity::getServiceId, cloudResourcePackage.getServiceId())
                    .eq(ResourcePackageEntity::getUserIdCbss, cloudResourcePackage.getUserIdCbss())
                    .in(ResourcePackageEntity::getResourceType, Arrays.asList(2, 3))
                    .eq(ResourcePackageEntity::getDeleteStatus, false);
            List<ResourcePackageEntity> oldAlgorithmAndPushPackages = resourcePackageService.list(queryWrapper);
            
            ResourcePackageEntity algorithmResourcePackage = oldAlgorithmAndPushPackages.stream()
                    .filter(pkg -> pkg.getResourceType() == 2)
                    .findFirst()
                    .orElse(null);
            
            ResourcePackageEntity pushResourcePackage = oldAlgorithmAndPushPackages.stream()
                    .filter(pkg -> pkg.getResourceType() == 3)
                    .findFirst()
                    .orElse(null);
            
            LambdaQueryWrapper<EquipmentCameraEntity> equipmentCameraPOLambdaQueryWrapper = new LambdaQueryWrapper<>();
            equipmentCameraPOLambdaQueryWrapper.in(EquipmentCameraEntity::getResourceId,
                    resourcePackageExistList.stream().map(ResourcePackageEntity::getId).collect(Collectors.toList()));
            List<EquipmentCameraEntity> equipmentCameraPOList = equipmentCameraService.list(equipmentCameraPOLambdaQueryWrapper);
//            if(!CollectionUtils.isEmpty(equipmentCameraPOList)){
//                resourcePackageService.removeAi(equipmentCameraPOList);
//            }
            
            Integer algorithmCount = getAlgorithmCountByScene(newSceneId);
            List<String> re = cbssServiceResourceMappingService.getResourceTypesByServiceId(cloudResourcePackage.getServiceId());
            //如果是下的不是散包才更新
            if (!(newSceneId.equals(0) && (re!=null || re.size()>0))) {
                if (algorithmResourcePackage == null) {
                    algorithmResourcePackage = new ResourcePackageEntity();
                    algorithmResourcePackage.setUserId(cloudResourcePackage.getUserId());
                    algorithmResourcePackage.setServiceId(cloudResourcePackage.getServiceId());
                    algorithmResourcePackage.setResourceType(2);
                    algorithmResourcePackage.setStartDate(cloudResourcePackage.getStartDate());
                    algorithmResourcePackage.setEndDate(cloudResourcePackage.getEndDate());
                    algorithmResourcePackage.setUserIdCbss(cloudResourcePackage.getUserIdCbss());
                    algorithmResourcePackage.setUsedCount(0);
                    if ("11008462".equals(cloudResourcePackage.getServiceId())) {
                        algorithmResourcePackage.setMeiTuan(1);
                    }
                }
                algorithmResourcePackage.setResourceTypeId(newResourcePackageTypeDTO.getId());
                algorithmResourcePackage.setTotalCount(cloudResourcePackage.getTotalCount() * algorithmCount);
                if(algorithmCount>0){
                    resourcePackageService.saveOrUpdate(algorithmResourcePackage);
                }
            }
            if ((newSceneId != null && newSceneId == 2) || "11008462".equals(cloudResourcePackage.getServiceId())) {
                if (pushResourcePackage == null) {
                    pushResourcePackage = new ResourcePackageEntity();
                    pushResourcePackage.setUserId(cloudResourcePackage.getUserId());
                    pushResourcePackage.setServiceId(cloudResourcePackage.getServiceId());
                    pushResourcePackage.setResourceTypeId(null);
                    pushResourcePackage.setResourceType(3);
                    pushResourcePackage.setStartDate(cloudResourcePackage.getStartDate());
                    pushResourcePackage.setEndDate(cloudResourcePackage.getEndDate());
                    pushResourcePackage.setUserIdCbss(cloudResourcePackage.getUserIdCbss());
                    pushResourcePackage.setUsedCount(0);
                    if("11008462".equals(cloudResourcePackage.getServiceId())){
                        pushResourcePackage.setMeiTuan(1);
                    }
                }
                pushResourcePackage.setTotalCount(cloudResourcePackage.getTotalCount() * 4);
                resourcePackageService.saveOrUpdate(pushResourcePackage);
            }
        }
    }

    @Override
//    @Transactional(rollbackFor = Exception.class)
    public void  orderInfoRevoke(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO) {
        if (StringUtils.equals("2", cbssOrderInfoBodyDTO.getOrderSource())) {
            //cbss下单不存在一个手机号对应多个cbss_id，但是云网小微存在，所以撤回逻辑分开；
            // 而且云网小微不存在变更（目前）；变更相关代码先保留
            cloudNetworkOrderRevoke(cbssOrderInfoBodyDTO);
            return;
        }
        // 1、update订单
        LambdaUpdateWrapper<CbssOrderInfoPO> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(CbssOrderInfoPO::getIsRevoke, "1")
                .eq(CbssOrderInfoPO::getOrderId, cbssOrderInfoBodyDTO.getOrderId());
        this.update(updateWrapper);
        // 2、invalid订单相关的属性
        LambdaQueryWrapper<CbssAttrInfoPO> attrInfoPOLambdaQueryWrapper = new LambdaQueryWrapper<>();
        attrInfoPOLambdaQueryWrapper.eq(CbssAttrInfoPO::getOrderId, cbssOrderInfoBodyDTO.getOrderId());
        List<CbssAttrInfoPO> attrInfoPOList = cbssAttrInfoService.list(attrInfoPOLambdaQueryWrapper);
        List<CbssAttrInfoPO> modifyAttrInfoLIst = attrInfoPOList.stream().peek(attr -> attr.setValid(0)).collect(Collectors.toList());
        cbssAttrInfoService.updateBatchById(modifyAttrInfoLIst);

        // 3、取第一条属性，change resource_package
//        LambdaQueryWrapper<CbssServiceInfoPO> serviceInfoPOLambdaQueryWrapper = new LambdaQueryWrapper<>();
//        serviceInfoPOLambdaQueryWrapper.eq(CbssServiceInfoPO::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId());
//        List<CbssServiceInfoPO> serviceInfoPOList = cbssServiceInfoService.list(serviceInfoPOLambdaQueryWrapper);
        //todo 这里有可能撤一期的单，会导致把所有订单的资源包都撤掉，先注释掉了
//        if(CollectionUtils.isEmpty(serviceInfoPOList)){
//            this.orderInfoStop(cbssOrderInfoBodyDTO);
//        }
        //根据订单id去查对应的userCbss账号
        List<CbssOrderInfoPO> cbssOrderInfoList = cbssOrderInfoMapper.selectList(
                new LambdaQueryWrapper<CbssOrderInfoPO>().eq(CbssOrderInfoPO::getOrderId, cbssOrderInfoBodyDTO.getOrderId()));
        if(CollectionUtils.isEmpty(cbssOrderInfoList)){
            log.error("根据订单没有查到对应的userCbssId,订单编号是：{}",cbssOrderInfoBodyDTO.getOrderId());
            return;
        }
        //设置userIdCbss
        cbssOrderInfoBodyDTO.setUserId(cbssOrderInfoList.get(0).getUserIdCbss());
        //根据订单查出来的属性，对应一条订单
        Set<String> serviceIdSet = attrInfoPOList.stream().map(CbssAttrInfoPO::getServiceId).collect(Collectors.toSet());
        for(String serviceId: serviceIdSet) {
            // 取最新的一条属性
            List<CbssAttrInfoPO> attrInfoPOS = cbssServiceInfoService.getAttrsByServiceInfo(cbssOrderInfoBodyDTO.getUserId(), serviceId);
            // ====================== 【本次新增代码·开始】保留"服务维度有效属性"快照 ======================
            // 【为什么要留这份快照】
            //   下面会按 order_id 把 attrInfoPOS 覆盖成"本订单自己的属性"。
            //   撤「变更单（改手机号）」时，本订单属性里的手机号是"变更后的新号"，
            //   而这里保存的是覆盖前按 user_id_cbss + service_id + valid=1 查到的属性，
            //   变更单的属性在第 2 步已被置为 valid=0，所以查到的正是"变更前那张下单订单"的属性，
            //   里面的 aispLink74 就是"变更前的旧手机号"。
            // 【用途】撤单回退资源包归属时，必须用旧手机号去反查用户，不能用新号（用新号等于没回退）。
            List<CbssAttrInfoPO> attrInfoPOSByService = attrInfoPOS;
            // ====================== 【本次新增代码·结束】 ======================
            // 优先按订单号查本订单的属性，匹配得上则覆盖
            List<CbssAttrInfoPO> attrInfoPOSByOrder = cbssServiceInfoService.getAttrsByOrderId(cbssOrderInfoBodyDTO.getOrderId(), serviceId);
            if (!CollectionUtils.isEmpty(attrInfoPOSByOrder)) {
                attrInfoPOS = attrInfoPOSByOrder;
            }
            LambdaQueryWrapper<ResourcePackageEntity> resourcePOLambdaQueryWrapper = new LambdaQueryWrapper<>();
            resourcePOLambdaQueryWrapper.eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                    .eq(ResourcePackageEntity::getServiceId, serviceId)
                    .eq(ResourcePackageEntity::getDeleteStatus, 0);
            List<ResourcePackageEntity> resourcePackageExistList = resourcePackageService.list(resourcePOLambdaQueryWrapper);
            // ====================== 【本次新增代码·开始】按订单维度精确回收资源包 ======================
            // 【要解决的问题】
            //   同一个 service 下可以下多张单。例如：
            //     订单 A 下单 → 生成 A 组资源包（cloud / algorithm / push 各一条，order_id = A）
            //     订单 B 下单 → 生成 B 组资源包（order_id = B）
            //   此时撤销订单 A，只回收 A 组；若 B 能承接绑定，则迁移后再回收 A。
            //
            // 【原来的问题出在哪】
            //   上面那句查询只按「user_id_cbss + service_id」圈范围，也就是只认"人 + 服务"，不带订单维度，
            //   它会把该 service 下 A、B 两张单的包全都捞进来。
            //   而下面的删除分支用的正是这个"大范围"列表 → 撤销 A 时会把 B 的包一起删掉。
            //
            // 【怎么做到精确定位】
            //   下单时每张订单都会给它创建的每个资源包写入自己的 order_id，
            //   因此用 order_id 查一次，查到的正好就是"这张单带来的那组包"。
            // ---- 查询：按 order_id 查本订单的资源包 ----
            LambdaQueryWrapper<ResourcePackageEntity> resourcePackageOrderWrapper = new LambdaQueryWrapper<ResourcePackageEntity>()
                    .eq(ResourcePackageEntity::getOrderId, cbssOrderInfoBodyDTO.getOrderId())
                    .eq(ResourcePackageEntity::getServiceId, serviceId);
            List<ResourcePackageEntity> resourcePackageByOrderList = resourcePackageService.list(resourcePackageOrderWrapper);
            // 本订单是否有"自己的"资源包（即上面这次查询有没有查到东西）
            //   有   = 本次要撤的是"下单类订单"，它自带资源包，撤单就应该回收这一组
            //   没有 = 本单本身没有产生过资源包，有两种可能：
            //          a) 变更类订单（例如改手机号）：只修改原有包，不新建包，所以包里找不到本单的 order_id
            //          b) 历史老数据：早期版本下单不写 order_id（该字段为 NULL），按 order_id 自然查不到
            //          这两种情况都没法用订单界定范围，只能继续走下面的旧兜底逻辑
            if (!CollectionUtils.isEmpty(resourcePackageByOrderList)) {
                // 命中本订单：把处理范围从"该服务下所有订单的包"收窄成"本订单自己的包"。
                // 注意这里是覆盖赋值 —— 后面所有用到 resourcePackageExistList 的地方，
                // 处理对象都跟着变成"本订单的包"，不会再波及同服务下的其它订单。
                // 保留已删除包的订单归属，重复撤单不能落入按服务回收其他订单的兜底分支。
                resourcePackageExistList = resourcePackageByOrderList.stream()
                        .filter(resource -> Integer.valueOf(0).equals(resource.getDeleteStatus()))
                        .collect(Collectors.toList());
            }
            if(CollectionUtils.isEmpty(resourcePackageExistList)){
                continue;
            }
            // ====================== 【本次新增代码】命中本订单时，执行撤单回收 ======================
            // 走的场景就是开头说的：先下单 A、再下单 B、现在撤销 A。
            // 优先迁移到同服务的有效订单，迁移不可用时仍按原流程回收 A。
            // 判断条件与上面那个 if 完全相同：只有查到了"本订单自己的包"，才做回收。
            if (!CollectionUtils.isEmpty(resourcePackageByOrderList)) {
                // 第 1 步：把本订单资源包的 id 收集起来。
                // 为什么要 id：设备表 equipment_camera 不是直接挂在订单上，而是通过 resource_id 挂在资源包上，
                // 所以必须先拿到包 id，才能反查出"这些包上挂了哪些摄像头"。
                List<Long> revokeResourceIds = resourcePackageExistList.stream().map(ResourcePackageEntity::getId).collect(Collectors.toList());
                try {
                    if (resourcePackageService.migrateRevokedOrderResources(revokeResourceIds)) {
                        log.info("撤单资源迁移完成: orderId={}, serviceId={}, resourceIds={}",
                                cbssOrderInfoBodyDTO.getOrderId(), serviceId, revokeResourceIds);
                        continue;
                    }
                } catch (Exception e) {
                    // 在独立事务边界外捕获查询、写入及提交异常，继续原有撤单。
                    log.warn("撤单资源迁移失败，继续原有回收流程: orderId={}, serviceId={}",
                            cbssOrderInfoBodyDTO.getOrderId(), serviceId, e);
                }
                // 第 2 步：用包 id 反查设备，只取仍处于绑定状态（delete_status = false）的设备记录。
                List<EquipmentCameraEntity> cameras = equipmentCameraService.list(new LambdaQueryWrapper<EquipmentCameraEntity>()
                        .in(EquipmentCameraEntity::getResourceId, revokeResourceIds)
                        .eq(EquipmentCameraEntity::getDeleteStatus, false));
                if (!CollectionUtils.isEmpty(cameras)) {
                    // 第 3 步：解绑这些设备（调用本方法内已有的公共解绑方法，不是本次新增的逻辑）。
                    // 它内部会依次做：关闭平台云存 → 删除算法配置并释放算法占用 → 取消市监局/美团推送，
                    // 最后把这些设备记录上挂的 resource_id 清空（batchUpdateHistoryAndClearResourceId），
                    // 让设备与资源包彻底脱离关系。
                    // 沿用撤单原有的主动解绑方式，包含第三方推送清理。
                    unbindEquipment(cameras, false);
                }
                // 第 4 步：逻辑删除本订单的资源包。
                // 只把 delete_status 置为 1，不做物理 delete —— 数据留在库里便于对账和追溯。
                resourcePackageExistList.stream().forEach(resourcePackage -> resourcePackage.setDeleteStatus(1));
                resourcePackageService.updateBatchById(resourcePackageExistList);
                // 第 5 步：回收完成后直接 continue，进入下一个 serviceId。
                // 为什么必须在这里截断（本段最关键的一点）：
                //   如果继续往下执行，会走到本方法末尾那段"按 user_id_cbss + service_id 全量更新"的代码，
                //   它更新 resource_type_id、total_count 时条件里没有 order_id，
                //   会把同一 service 下其它订单（例如 B）的资源包一起改掉 ——
                //   结果是 B 的包虽然没被删，但包里的类型/数量被改脏了。
                //   所以命中本订单并完成回收后，必须在这里结束本次循环。
                continue;
            }
            // ====================== 【本次新增代码·结束】 ======================
            if (CollectionUtils.isEmpty(attrInfoPOS)) {
                resourcePackageExistList.stream().forEach(resourcePackage -> resourcePackage.setDeleteStatus(1));
                resourcePackageService.updateBatchById(resourcePackageExistList);
            }
            String phone = getAttrFromAttrs(attrInfoPOS, CbssAttrType.PHONE.getCode());
            //历史数据里查不到count这个类型的数据
            String count = getAttrFromAttrs(attrInfoPOS, CbssAttrType.COUNT.getCode());
            if(count == null){
                count = "1";
            }
            String cloud = getAttrFromAttrs(attrInfoPOS, CbssAttrType.CLOUD.getCode());
            String scene = getAttrFromAttrs(attrInfoPOS, CbssAttrType.SCENE.getCode());
            countUpdate(resourcePackageExistList, count, cbssOrderInfoBodyDTO.getUserId(), serviceId);
            sceneUpdate(resourcePackageExistList, scene);
            cloudUpdate(resourcePackageExistList, cloud);
            phoneUpdate(phone, cbssOrderInfoBodyDTO, serviceId);
            //手机号更改撤回补充资源包逻辑
            // 1. 第一步：筛选出attrCode等于指定值的元素
            List<CbssAttrInfoPO> filteredList = attrInfoPOList.stream()
                    .filter(attrInfoPO -> CbssAttrType.PHONE.getCode().equals(attrInfoPO.getAttrCode()))
                    .collect(Collectors.toList());
            if (!filteredList.isEmpty()){
                // 1. 获取第一个手机号属性对象（简化变量名，保留核心）
                CbssAttrInfoPO phoneAttr = filteredList.get(0);
// 2. 加密手机号并获取用户ID
                // ====================== 【本次新增代码·开始】回退目标改用"变更前的旧手机号" ======================
                // 【原来的问题】
                //   原来直接加密 phone 去反查用户。而 phone 取的是 attrInfoPOS（本订单属性）里的手机号，
                //   撤「变更单（改手机号）」时它就是"变更后的新号"，
                //   查出来的用户还是变更后的新账号，导致资源包 user_id "被刷成自己"，看着像没回退。
                // 【现在的做法】
                //   优先从 attrInfoPOSByService（覆盖前的"服务维度有效属性"）里取 aispLink74，
                //   撤变更单时它正是"变更前的旧手机号"，用它反查就能拿到变更前的旧账号，
                //   下面的资源包、摄像头 user_id 才会真正刷回旧账号。
                //   取不到（非变更单场景或属性缺失）时，退回原来的 phone，保证与原有行为一致。
                String rollbackPhone = getAttrFromAttrs(attrInfoPOSByService, CbssAttrType.PHONE.getCode());
                if (StringUtils.isBlank(rollbackPhone)) {
                    rollbackPhone = phone;
                }
                Long userId = userService.getByUsername(AesEncryptUtil.aesEncrypt(rollbackPhone)).getId();
                // ====================== 【本次新增代码·结束】 ======================
// 3. 构建通用查询条件
                LambdaQueryWrapper<ResourcePackageEntity> queryWrapper = new LambdaQueryWrapper<ResourcePackageEntity>()
                        .eq(ResourcePackageEntity::getUserIdCbss, phoneAttr.getUserIdCbss())
                        .eq(ResourcePackageEntity::getServiceId, phoneAttr.getServiceId());
                resourcePackageService.update(new LambdaUpdateWrapper<ResourcePackageEntity>()
                        .set(ResourcePackageEntity::getUserId, userId)
                        .eq(ResourcePackageEntity::getUserIdCbss, phoneAttr.getUserIdCbss())
                        .eq(ResourcePackageEntity::getServiceId, phoneAttr.getServiceId())); // 复用查询条件作为更新条件
// 5. 查询资源包ID并更新摄像头的userId（简化stream映射，用方法引用）
                List<Long> idList = resourcePackageService.list(queryWrapper).stream()
                        .map(ResourcePackageEntity::getId) // 方法引用替代lambda，更简洁
                        .collect(Collectors.toList());
// 6. 更新摄像头关联的userId（简化wrapper构建，合并链式调用）
                equipmentCameraService.update(new LambdaUpdateWrapper<EquipmentCameraEntity>()
                        .eq(EquipmentCameraEntity::getDeleteStatus, false)
                        .in(EquipmentCameraEntity::getResourceId, idList)
                        .set(EquipmentCameraEntity::getUserId, userId));

                // ==================== 企业手机号变更日志撤回（v2.0巡店模块） ====================
                // 撤回CBSS订单时，需要将企业管理员回退到变更前的用户
                // 通过order_id查询该订单对应的未撤回变更日志
                // 将enterprise.admin_user_id回退为old_admin_user，并标记日志为已撤回
                LambdaQueryWrapper<EnterprisePhoneLogEntity> phoneLogQueryWrapper = new LambdaQueryWrapper<>();
                phoneLogQueryWrapper.eq(EnterprisePhoneLogEntity::getOrderId, cbssOrderInfoBodyDTO.getOrderId())
                        .eq(EnterprisePhoneLogEntity::getIsRevoked, 0);
                List<EnterprisePhoneLogEntity> phoneLogList = enterprisePhoneLogMapper.selectList(phoneLogQueryWrapper);
                if (!CollectionUtils.isEmpty(phoneLogList)) {
                    for (EnterprisePhoneLogEntity phoneLog : phoneLogList) {
                        // 1. 将企业管理员回退到变更前的用户ID
                        LambdaUpdateWrapper<EnterpriseEntity> enterpriseUpdateWrapper = new LambdaUpdateWrapper<>();
                        enterpriseUpdateWrapper.set(EnterpriseEntity::getAdminUserId, phoneLog.getOldAdminUser())
                                .eq(EnterpriseEntity::getId, phoneLog.getEnterpriseId());
                        enterpriseMapper.update(null, enterpriseUpdateWrapper);

                        // 2. 回退user_inspection_role：
                        //    删除新管理员B在该企业的admin角色
                        LambdaUpdateWrapper<UserInspectionRoleEntity> deleteNewRoleWrapper = new LambdaUpdateWrapper<>();
                        deleteNewRoleWrapper.set(UserInspectionRoleEntity::getDeleteStatus, 1)
                                .eq(UserInspectionRoleEntity::getUserId, phoneLog.getNewAdminUser())
                                .eq(UserInspectionRoleEntity::getEnterpriseId, phoneLog.getEnterpriseId())
                                .eq(UserInspectionRoleEntity::getInspectionRole, "admin");
                        userInspectionRoleMapper.update(null, deleteNewRoleWrapper);
                        //    恢复旧管理员A在该企业的admin角色
                        LambdaQueryWrapper<UserInspectionRoleEntity> roleQueryWrapper = new LambdaQueryWrapper<>();
                        roleQueryWrapper.eq(UserInspectionRoleEntity::getUserId, phoneLog.getOldAdminUser())
                                .eq(UserInspectionRoleEntity::getEnterpriseId, phoneLog.getEnterpriseId())
                                .eq(UserInspectionRoleEntity::getInspectionRole, "admin");
                        List<UserInspectionRoleEntity> oldRoleList = userInspectionRoleMapper.selectList(roleQueryWrapper);
                        UserInspectionRoleEntity existingRole = CollectionUtils.isEmpty(oldRoleList) ? null : oldRoleList.get(0);
                        if (existingRole != null) {
                            // 如果记录存在（逻辑删除状态），恢复它
                            existingRole.setDeleteStatus(0);
                            userInspectionRoleMapper.updateById(existingRole);
                        } else {
                            // 如果记录不存在，重新插入
                            UserInspectionRoleEntity newRole = new UserInspectionRoleEntity();
                            newRole.setUserId(phoneLog.getOldAdminUser());
                            newRole.setEnterpriseId(phoneLog.getEnterpriseId());
                            newRole.setInspectionRole("admin");
                            userInspectionRoleMapper.insert(newRole);
                        }

                        // 3. 标记该变更日志为已撤回
                        phoneLog.setIsRevoked(1);
                        enterprisePhoneLogMapper.updateById(phoneLog);
                    }
                }
                // ==================== 企业手机号变更日志撤回结束 ====================
            }
            // 更新资源包类型id
            Integer resourceTypeId = getResourceTypeId(scene, cloud, resourcePackageExistList.get(0));
            LambdaUpdateWrapper<ResourcePackageEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            lambdaUpdateWrapper.set(ResourcePackageEntity::getResourceTypeId, resourceTypeId)
                    .in(ResourcePackageEntity::getResourceType,Arrays.asList(1, 2))
                    .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                    .eq(ResourcePackageEntity::getServiceId, serviceId);
            resourcePackageService.update(lambdaUpdateWrapper);
            //更新云存包数量
            LambdaUpdateWrapper<ResourcePackageEntity> wrapper = new LambdaUpdateWrapper<>();
            wrapper.set(ResourcePackageEntity::getTotalCount, count)
                    .in(ResourcePackageEntity::getResourceType,Arrays.asList(1))
                    .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                    .eq(ResourcePackageEntity::getServiceId, serviceId);
            resourcePackageService.update(wrapper);

        }
        // 当前订单有取消的，需要单独处理
        LambdaQueryWrapper<CbssServiceInfoPO> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(CbssServiceInfoPO::getOrderId, cbssOrderInfoBodyDTO.getOrderId())
                .eq(CbssServiceInfoPO::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                .eq(CbssServiceInfoPO::getModifyTag, CbssModifyTag.CANNCEL.getCode());
        List<CbssServiceInfoPO> cancelList = cbssServiceInfoService.list(lambdaQueryWrapper);
        if(!CollectionUtils.isEmpty(cancelList)){
            LambdaUpdateWrapper<ResourcePackageEntity> resourcePackageEntityLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            resourcePackageEntityLambdaUpdateWrapper.set(ResourcePackageEntity::getEndDate, "2029-12-31 23:59:59")
                    .eq(ResourcePackageEntity::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId())
                    .in(ResourcePackageEntity::getServiceId, cancelList.stream().map(CbssServiceInfoPO::getServiceId).collect(Collectors.toList()));
            resourcePackageService.update(resourcePackageEntityLambdaUpdateWrapper);

        }
    }

    private boolean cloudNetworkOrderAddProcessed(CbssOrderInfoBodyDTO dto) {
        LambdaQueryWrapper<CbssOrderInfoPO> orderWrapper = new LambdaQueryWrapper<>();
        orderWrapper.eq(CbssOrderInfoPO::getOrderId, dto.getOrderId())
                .eq(CbssOrderInfoPO::getOrderSource, "2")
                .eq(CbssOrderInfoPO::getUserStatus, CbssUserStatus.ADD.getCode());
        if (count(orderWrapper) == 0) {
            return false;
        }
        List<CloudNetworkAiOrderPO> acceptances = listCloudNetworkAcceptances(dto.getOrderId(), null);
        if (acceptances.isEmpty()) {
            throw new RuntimeException("云网小微订购存在不完整数据，缺少受理记录，orderId=" + dto.getOrderId());
        }
        Set<String> mergerIds = acceptanceMergerIds(acceptances, dto.getOrderId());
        List<ResourcePackageEntity> resources = listCloudNetworkResources(mergerIds, null);
        for (CbssServiceInfoDTO service : dto.getServList()) {
            for (Integer resourceType : resolveCloudNetworkResourceTypes(service)) {
                int expectedCount = resolveCloudNetworkCount(service, resourceType);
                boolean resourceExists = resources.stream().anyMatch(resource ->
                        StringUtils.equals(service.getServiceId(), resource.getServiceId())
                                && resourceType.equals(resource.getResourceType())
                                && Integer.valueOf(expectedCount).equals(resource.getTotalCount()));
                if (!resourceExists) {
                    throw new RuntimeException("云网小微订购存在不完整数据，缺少匹配资源，serviceId="
                            + service.getServiceId() + ", resourceType=" + resourceType);
                }
            }
        }
        return true;
    }

    private boolean cloudNetworkLifecycleProcessed(CbssOrderInfoBodyDTO dto) {
        LambdaQueryWrapper<CbssOrderInfoPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CbssOrderInfoPO::getOrderId, dto.getOrderId())
                .eq(CbssOrderInfoPO::getOrderSource, "2")
                .eq(CbssOrderInfoPO::getUserStatus, dto.getUserStatus());
        if (count(wrapper) == 0) {
            return false;
        }
        if (!StringUtils.equals(CbssUserStatus.CHANGE.getCode(), dto.getUserStatus())) {
            return true;
        }
        for (CbssServiceInfoDTO service : dto.getServList()) {
            LambdaQueryWrapper<CbssServiceInfoPO> serviceWrapper = new LambdaQueryWrapper<>();
            serviceWrapper.eq(CbssServiceInfoPO::getOrderId, dto.getOrderId())
                    .eq(CbssServiceInfoPO::getUserIdCbss, dto.getUserId())
                    .eq(CbssServiceInfoPO::getServiceId, service.getServiceId())
                    .eq(CbssServiceInfoPO::getModifyTag, service.getModifyTag());
            if (cbssServiceInfoService.count(serviceWrapper) == 0) {
                return false;
            }
        }
        return true;
    }

    private void validateCloudNetworkRequest(CbssOrderInfoBodyDTO dto) {
        if (StringUtils.isBlank(dto.getOrderId()) || StringUtils.isBlank(dto.getUserId())) {
            throw new RuntimeException("云网小微订单号和用户编号不能为空");
        }
        if (CollectionUtils.isEmpty(dto.getServList())) {
            throw new RuntimeException("云网小微服务列表不能为空");
        }
        String phone = getValueFromAttrDto(dto, "aispLink74");
        if (StringUtils.isBlank(phone)) {
            throw new RuntimeException("云网小微联系人手机号不能为空");
        }
        for (CbssServiceInfoDTO service : dto.getServList()) {
            if (StringUtils.isBlank(service.getServiceId()) || CollectionUtils.isEmpty(service.getAttrList())) {
                throw new RuntimeException("云网小微服务标识和属性不能为空");
            }
        }
    }

    private void saveCloudNetworkOrder(CbssOrderInfoBodyDTO dto, Date now) {
        CbssOrderInfoPO order = new CbssOrderInfoPO();
        BeanUtils.copyProperties(dto, order, "orderTime");
        order.setUserIdCbss(dto.getUserId());
        order.setOrderSource("2");
        order.setOrderTime(now);
        order.setCreateTime(now);
        order.setUpdateTime(now);
        save(order);
    }

    private CloudNetworkAiOrderPO createCloudNetworkAcceptance(CbssOrderInfoBodyDTO dto, Date now) {
        String suffix = String.format("%06d", System.currentTimeMillis() % 1000000);
        CloudNetworkAiOrderPO acceptance = new CloudNetworkAiOrderPO();
        acceptance.setOrderId(dto.getOrderId());
        acceptance.setAiOrderNo(dto.getOrderId() + suffix);
        acceptance.setStatus("已受理");
        acceptance.setAccessNumber(dto.getSerialNumber());
        acceptance.setContactPhone(getValueFromAttrDto(dto, "aispLink74"));
        acceptance.setCity(dto.getEparchyCode());
        acceptance.setDistrict(dto.getCountyCode());
        acceptance.setOrderTime(now);
        acceptance.setCreateTime(now);
        acceptance.setUpdateTime(now);
        cloudNetworkAiOrderService.save(acceptance);
        acceptance.setMergerOrderId(acceptance.getAiOrderNo() + "-" + acceptance.getId());
        acceptance.setUpdateTime(new Date());
        cloudNetworkAiOrderService.updateById(acceptance);
        return acceptance;
    }

    private List<CloudNetworkAiOrderPO> listCloudNetworkAcceptances(String orderId, String status) {
        LambdaQueryWrapper<CloudNetworkAiOrderPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CloudNetworkAiOrderPO::getOrderId, orderId)
                .isNotNull(CloudNetworkAiOrderPO::getMergerOrderId);
        if (StringUtils.isNotBlank(status)) {
            wrapper.eq(CloudNetworkAiOrderPO::getStatus, status);
        }
        return cloudNetworkAiOrderService.list(wrapper);
    }

    private Set<String> acceptanceMergerIds(List<CloudNetworkAiOrderPO> acceptances, String orderId) {
        Set<String> mergerIds = acceptances.stream()
                .map(CloudNetworkAiOrderPO::getMergerOrderId)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        if (mergerIds.isEmpty()) {
            throw new RuntimeException("云网小微受理记录缺少合并订单号，orderId=" + orderId);
        }
        return mergerIds;
    }

    private void updateAcceptanceStatus(List<CloudNetworkAiOrderPO> acceptances, String status) {
        Date now = new Date();
        for (CloudNetworkAiOrderPO acceptance : acceptances) {
            acceptance.setStatus(status);
            acceptance.setUpdateTime(now);
        }
        cloudNetworkAiOrderService.updateBatchById(acceptances);
    }

    private void sendCloudNetworkOpenAccountMessageAfterCommit(CbssOrderInfoBodyDTO dto) {
        String phone = getValueFromAttrDto(dto, CbssAttrType.PHONE.getCode());
        String orderTime = dto.getOrderTime();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
            @Override
            public void afterCommit() {
                try {
                    taskSecondExecutor.execute(() -> {
                        try {
                            messageUtils.sendOpenAccountMessage(phone, orderTime);
                        } catch (Exception e) {
                            log.error("云网小微开户通知短信发送失败, orderId={}", dto.getOrderId(), e);
                        }
                    });
                } catch (RuntimeException e) {
                    log.error("云网小微开户通知短信异步任务提交失败, orderId={}", dto.getOrderId(), e);
                }
            }
        });
    }

    private void setTrialPeriod(CbssServiceInfoDTO service, Date now) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        calendar.add(Calendar.MONTH, 12);
        service.setStartDate(now);
        service.setEndDate(calendar.getTime());
    }

    private List<ResourcePackageEntity> resourceTransCloudNetwork(CbssServiceInfoDTO service,
            CbssOrderInfoBodyDTO dto, UserEntity user, String mergerOrderId, Date now) {
        Set<Integer> resourceTypes = resolveCloudNetworkResourceTypes(service);
        List<ResourcePackageEntity> resources = new ArrayList<>();
        for (Integer resourceType : resourceTypes) {
            ResourcePackageEntity resource = new ResourcePackageEntity();
            resource.setOrderId(dto.getOrderId());
            resource.setUserId(user.getId());
            resource.setServiceId(service.getServiceId());
            resource.setUserIdCbss(dto.getUserId());
            resource.setResourceType(resourceType);
            resource.setResourceTypeId(resolveCloudNetworkResourceTypeId(service, resourceType));
            resource.setTotalCount(resolveCloudNetworkCount(service, resourceType));
            resource.setUsedCount(0);
            resource.setStartDate(service.getStartDate());
            resource.setEndDate(service.getEndDate());
            resource.setCreateTime(now);
            resource.setUpdateTime(now);
            resource.setDeleteStatus(0);
            resource.setDistributeType("yunwangxiaowei");
            resource.setYunWangOrderId(mergerOrderId);
            resources.add(resource);
        }
        return resources;
    }

    private Set<Integer> resolveCloudNetworkResourceTypes(CbssServiceInfoDTO service) {
        String value = getValueFromAttrDto(service, "aispResourceType");
        if (StringUtils.isBlank(value)) {
            throw new RuntimeException("云网小微资源类型不能为空，serviceId=" + service.getServiceId());
        }
        Set<Integer> result = new LinkedHashSet<>();
        for (String item : value.split(",")) {
            if (StringUtils.equals("0", item.trim())) {
                result.add(1);
            } else if (StringUtils.equals("1", item.trim())) {
                result.add(2);
            } else if (StringUtils.equals("2", item.trim())) {
                result.add(3);
            } else {
                throw new RuntimeException("不支持的云网小微资源类型: " + item);
            }
        }
        return result;
    }

    private int resolveCloudNetworkCount(CbssServiceInfoDTO service, int resourceType) {
        String attrCode = resourceType == 1 ? "aispYCUsernm" : resourceType == 2 ? "aispAIUsernm" : "aispJLUsernm";
        int count = parsePositiveInt(getValueFromAttrDto(service, attrCode), attrCode);
        return resourceType == 3 ? Math.multiplyExact(count, 4) : count;
    }

    private int parsePositiveInt(String value, String attrCode) {
        try {
            int result = Integer.parseInt(value);
            if (result <= 0) {
                throw new NumberFormatException();
            }
            return result;
        } catch (RuntimeException e) {
            throw new RuntimeException(attrCode + "必须为正整数", e);
        }
    }

    private Integer resolveCloudNetworkResourceTypeId(CbssServiceInfoDTO service, int resourceType) {
        if (resourceType == 3) {
            return null;
        }
        ResourcePackageTypeDTO type;
        if (resourceType == 2) {
            type = resourcePackageService.getTypeByCloudAndSceneName(0, "通用");
        } else {
            String cloud = getValueFromAttrDto(service, CbssAttrType.CLOUD.getCode());
            String scene = getValueFromAttrDto(service, CbssAttrType.SCENE.getCode());
            type = resourcePackageService.getTypeByCloudAndScene(
                    AispDaytype74Enum.getValueByCode(StringUtils.defaultIfBlank(cloud, "0")),
                    AispUsetype74Enum.getValueByCode(scene));
        }
        if (type == null) {
            throw new RuntimeException("未匹配到云网小微资源包类型，serviceId=" + service.getServiceId());
        }
        return type.getId();
    }

    private List<ResourcePackageEntity> listCloudNetworkResources(Set<String> mergerIds, String serviceId) {
        LambdaQueryWrapper<ResourcePackageEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ResourcePackageEntity::getDistributeType, "yunwangxiaowei")
                .in(ResourcePackageEntity::getYunWangOrderId, mergerIds);
        if (StringUtils.isNotBlank(serviceId)) {
            wrapper.eq(ResourcePackageEntity::getServiceId, serviceId);
        }
        return resourcePackageService.list(wrapper);
    }

    private void updateCloudNetworkResourceEndDate(Set<String> mergerIds, CbssServiceInfoDTO service, Date endDate) {
        if (endDate == null) {
            throw new RuntimeException("云网小微取消服务结束时间不能为空，serviceId=" + service.getServiceId());
        }
        List<ResourcePackageEntity> resources = listCloudNetworkResources(mergerIds, service.getServiceId());
        if (resources.isEmpty()) {
            throw new RuntimeException("未找到云网小微原订单关联资源，serviceId=" + service.getServiceId());
        }
        for (ResourcePackageEntity resource : resources) {
            resource.setEndDate(endDate);
            resource.setUpdateTime(new Date());
        }
        resourcePackageService.updateBatchById(resources);
    }

    private void changeCloudNetworkResources(Set<String> mergerIds, CbssServiceInfoDTO service) {
        Set<Integer> resourceTypes = resolveCloudNetworkResourceTypes(service);
        List<ResourcePackageEntity> resources = listCloudNetworkResources(mergerIds, service.getServiceId());
        if (resources.isEmpty()) {
            throw new RuntimeException("未找到云网小微原订单关联资源，serviceId=" + service.getServiceId());
        }
        Map<Integer, ResourcePackageEntity> resourceMap = resources.stream()
                .filter(item -> item.getResourceType() != null)
                .collect(Collectors.toMap(ResourcePackageEntity::getResourceType, item -> item, (left, right) -> left));
        for (Integer resourceType : resourceTypes) {
            ResourcePackageEntity resource = resourceMap.get(resourceType);
            if (resource == null) {
                throw new RuntimeException("未找到云网小微指定类型资源，serviceId=" + service.getServiceId()
                        + ", resourceType=" + resourceType);
            }
            int newCount = resolveCloudNetworkCount(service, resourceType);
            releaseExcessBindings(resource, newCount);
            resource.setTotalCount(newCount);
            if (service.getStartDate() != null) {
                resource.setStartDate(service.getStartDate());
            }
            if (service.getEndDate() != null) {
                resource.setEndDate(service.getEndDate());
            }
            resource.setResourceTypeId(resolveCloudNetworkResourceTypeId(service, resourceType));
            resource.setUpdateTime(new Date());
            resourcePackageService.updateById(resource);
        }
    }

    private void releaseExcessBindings(ResourcePackageEntity resource, int newCount) {
        int usedCount = resource.getUsedCount() == null ? 0 : resource.getUsedCount();
        int releaseCount = usedCount - newCount;
        if (releaseCount <= 0) {
            return;
        }
        if (Integer.valueOf(1).equals(resource.getResourceType())) {
            LambdaQueryWrapper<EquipmentCameraEntity> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(EquipmentCameraEntity::getResourceId, resource.getId())
                    .eq(EquipmentCameraEntity::getDeleteStatus, false)
                    .last("LIMIT " + releaseCount);
            List<Long> equipmentIds = equipmentCameraService.list(wrapper).stream()
                    .map(EquipmentCameraEntity::getId)
                    .collect(Collectors.toList());
            if (!equipmentIds.isEmpty()) {
                equipmentCameraMapper.batchUpdateHistoryAndClearResourceId(equipmentIds);
            }
        } else if (Integer.valueOf(2).equals(resource.getResourceType())) {
            List<Long> equipmentIds = deviceResourceMapper.listEquipmentIdsByResourceIdAndAi(
                            resource.getId(), resource.getResourceTypeId()).stream()
                    .limit(releaseCount)
                    .collect(Collectors.toList());
            if (!equipmentIds.isEmpty()) {
                deviceResourceMapper.deleteByEquipmentIdsAndResourceIdAi(
                        equipmentIds, resource.getId(), resource.getResourceTypeId());
            }
        } else if (Integer.valueOf(3).equals(resource.getResourceType())) {
            List<Long> equipmentIds = deviceResourceMapper.listEquipmentIdsByResourceIdAndPush(
                            resource.getId(), PushTypeEnum.CITY_BUREAU.getCode()).stream()
                    .limit(releaseCount)
                    .collect(Collectors.toList());
            if (!equipmentIds.isEmpty()) {
                deviceResourceMapper.deleteByEquipmentIdsAndResourceIdPush(
                        equipmentIds, resource.getId(), PushTypeEnum.CITY_BUREAU.getCode());
            }
        } else {
            throw new RuntimeException("不支持的云网小微资源类型: " + resource.getResourceType());
        }
        resource.setUsedCount(newCount);
    }

    private int resolveRentMonths(CbssOrderInfoBodyDTO dto) {
        String months = null;
        for (CbssServiceInfoDTO service : dto.getServList()) {
            String current = getValueFromAttrDto(service, "aispMonth");
            if (StringUtils.isNotBlank(current)) {
                if (months != null && !StringUtils.equals(months, current)) {
                    throw new RuntimeException("同一起租订单的aispMonth必须一致");
                }
                months = current;
            }
        }
        return parsePositiveInt(months, "aispMonth");
    }

    /**
     * cbss资源包转换成本地资源包-批量
     * @param cbssServiceInfoDTOList
     * @return
     */
    private List<ResourcePackageEntity> resourceTrans(List<CbssServiceInfoDTO> cbssServiceInfoDTOList, String userIdCbss, UserEntity userEntity){
        List<ResourcePackageEntity> result = new ArrayList<>();
        for(CbssServiceInfoDTO cbssServiceInfoDTO: cbssServiceInfoDTOList){
            result.addAll(resourceTrans(cbssServiceInfoDTO, userIdCbss, userEntity));
        }
        return result;
    };

    /**
     * cbss资源包转换成本地资源包-单个
     * @param cbssServiceInfoDTO
     * @return
     */
    /**
     * 将单个 cbss 服务项转换为本地资源包
     *  - COUNT：资源数量
     *  - CLOUD：云存档位编码，需要通过 AispDaytype74Enum 转换为“云存天数”（支持 0 天）
     *  - SCENE：场景编码，需要通过 AispUsetype74Enum 转换为具体场景
     *  - safeCloudCode / safeSceneCode 处理空值，避免历史数据缺字段时抛出 NPE
     */
    private List<ResourcePackageEntity> resourceTrans(CbssServiceInfoDTO cbssServiceInfoDTO, String userIdCbss, UserEntity userEntity){
        List<ResourcePackageEntity> result = new ArrayList<>();
        
        // 查询cbss_service_resource_mapping表，判断是否配置了单独包
        List<String> resourceTypes = cbssServiceResourceMappingService.getResourceTypesByServiceId(cbssServiceInfoDTO.getServiceId());
        
        // 如果没有配置，使用套包逻辑
        if (resourceTypes == null || resourceTypes.isEmpty()) {
            return resourceTransBundle(cbssServiceInfoDTO, userIdCbss, userEntity);
        }
        
        // 根据配置的资源包类型创建对应的资源包
        String count = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.COUNT.getCode());
        Integer totalCount = count != null ? Integer.parseInt(count) : 1;
        
        for (String resourceType : resourceTypes) {
            ResourcePackageEntity resourcePackage = new ResourcePackageEntity();
            resourcePackage.setUserId(userEntity.getId());
            resourcePackage.setServiceId(cbssServiceInfoDTO.getServiceId());
            resourcePackage.setStartDate(cbssServiceInfoDTO.getStartDate());
            resourcePackage.setEndDate(cbssServiceInfoDTO.getEndDate());
            resourcePackage.setUserIdCbss(userIdCbss);
            resourcePackage.setTotalCount(totalCount);
            
            if("11008462".equals(cbssServiceInfoDTO.getServiceId())){
                resourcePackage.setMeiTuan(1);
            }
            
            if ("cloud".equalsIgnoreCase(resourceType)) {
                // 云存包
                String cloudDays = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.CLOUD.getCode());
                String scene = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.SCENE.getCode());
                String safeCloudCode = StringUtils.isBlank(cloudDays) ? "0" : cloudDays;
                String safeSceneCode = StringUtils.isBlank(scene) ? null : scene;
                
                ResourcePackageTypeDTO resourcePackageTypeDTO = resourcePackageService.getTypeByCloudAndScene(
                        AispDaytype74Enum.getValueByCode(safeCloudCode),
                        AispUsetype74Enum.getValueByCode(safeSceneCode));
                if (resourcePackageTypeDTO == null) {
                    throw new RuntimeException(String.format("未匹配到资源包类型，cloud=%s, scene=%s", cloudDays, scene));
                }
                
                resourcePackage.setResourceTypeId(resourcePackageTypeDTO.getId());
                resourcePackage.setResourceType(1);
            } else if ("algorithm".equalsIgnoreCase(resourceType)) {
                // 算法包（散包为通用场景的算法包）
                ResourcePackageTypeDTO resourcePackageTypeDTO = resourcePackageService.getTypeByCloudAndSceneName(
                        0, "通用");
                resourcePackage.setResourceTypeId(resourcePackageTypeDTO.getId());
                resourcePackage.setResourceType(2);
            } else if ("cascade".equalsIgnoreCase(resourceType)) {
                // 推送包
                resourcePackage.setResourceTypeId(null);
                resourcePackage.setResourceType(3);
            } else {
                throw new RuntimeException(String.format("不支持的资源包类型: %s", resourceType));
            }
            
            result.add(resourcePackage);
        }
        
        return result;
    }
    
    private List<ResourcePackageEntity> resourceTransBundle(CbssServiceInfoDTO cbssServiceInfoDTO, String userIdCbss, UserEntity userEntity){
        List<ResourcePackageEntity> result = new ArrayList<>();
        String count = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.COUNT.getCode());
        String cloudDays = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.CLOUD.getCode());
        String scene = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.SCENE.getCode());
        String safeCloudCode = StringUtils.isBlank(cloudDays) ? "0" : cloudDays;
        String safeSceneCode = StringUtils.isBlank(scene) ? null : scene;
        
        ResourcePackageTypeDTO resourcePackageTypeDTO = resourcePackageService.getTypeByCloudAndScene(
                AispDaytype74Enum.getValueByCode(safeCloudCode),
                AispUsetype74Enum.getValueByCode(safeSceneCode));
        if (resourcePackageTypeDTO == null) {
            throw new RuntimeException(String.format("未匹配到资源包类型，cloud=%s, scene=%s", cloudDays, scene));
        }

        Integer totalCount = count != null ? Integer.parseInt(count) : 1;
        Integer sceneId = resourcePackageTypeDTO.getSceneId();

        ResourcePackageEntity cloudResourcePackage = new ResourcePackageEntity();
        cloudResourcePackage.setUserId(userEntity.getId());
        cloudResourcePackage.setServiceId(cbssServiceInfoDTO.getServiceId());
        cloudResourcePackage.setResourceTypeId(resourcePackageTypeDTO.getId());
        cloudResourcePackage.setResourceType(1);
        cloudResourcePackage.setStartDate(cbssServiceInfoDTO.getStartDate());
        cloudResourcePackage.setEndDate(cbssServiceInfoDTO.getEndDate());
        cloudResourcePackage.setUserIdCbss(userIdCbss);
        cloudResourcePackage.setTotalCount(totalCount);
        if("11008462".equals(cbssServiceInfoDTO.getServiceId())){
            cloudResourcePackage.setMeiTuan(1);
        }
        if (sceneId != null && sceneId == 2) {
            cloudResourcePackage.setMeiTuan(1);
        }
        result.add(cloudResourcePackage);

        Integer algorithmCount = getAlgorithmCountByScene(sceneId);
        ResourcePackageEntity algorithmResourcePackage = new ResourcePackageEntity();
        algorithmResourcePackage.setUserId(userEntity.getId());
        algorithmResourcePackage.setServiceId(cbssServiceInfoDTO.getServiceId());
        algorithmResourcePackage.setResourceTypeId(resourcePackageTypeDTO.getId());
        algorithmResourcePackage.setResourceType(2);
        algorithmResourcePackage.setStartDate(cbssServiceInfoDTO.getStartDate());
        algorithmResourcePackage.setEndDate(cbssServiceInfoDTO.getEndDate());
        algorithmResourcePackage.setUserIdCbss(userIdCbss);
        algorithmResourcePackage.setTotalCount(totalCount * algorithmCount);
        if("11008462".equals(cbssServiceInfoDTO.getServiceId())){
            algorithmResourcePackage.setMeiTuan(1);
        }
        if(algorithmCount>0){
            result.add(algorithmResourcePackage);
        }

        if ((sceneId != null && sceneId == 2) || "11008462".equals(cbssServiceInfoDTO.getServiceId())) {
            ResourcePackageEntity pushResourcePackage = new ResourcePackageEntity();
            pushResourcePackage.setUserId(userEntity.getId());
            pushResourcePackage.setServiceId(cbssServiceInfoDTO.getServiceId());
            pushResourcePackage.setResourceTypeId(null);
            pushResourcePackage.setResourceType(3);
            pushResourcePackage.setStartDate(cbssServiceInfoDTO.getStartDate());
            pushResourcePackage.setEndDate(cbssServiceInfoDTO.getEndDate());
            pushResourcePackage.setUserIdCbss(userIdCbss);
            pushResourcePackage.setTotalCount(totalCount*4);
            if("11008462".equals(cbssServiceInfoDTO.getServiceId())){
                pushResourcePackage.setMeiTuan(1);
            }
            result.add(pushResourcePackage);
        }

        return result;
    };

    private Integer getAlgorithmCountByScene(Integer sceneId) {
        if (sceneId == null) {
            return 0;
        }
        switch (sceneId) {
            case 1:
                return 5;
            case 3:
                return 5;
            case 2:
                return 7;
            default:
                return 0;
        }
    }

    /**
     * 获取属性中的手机号
     * @param cbssOrderInfoBodyDTO
     * @return
     */
    private String getValueFromAttrDto(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO, String attrCode){
        for(CbssServiceInfoDTO cbssServiceInfoDTO: cbssOrderInfoBodyDTO.getServList()){
            for(CbssAttrInfoDTO cbssAttrInfoDTO: cbssServiceInfoDTO.getAttrList()){
                if(StringUtils.equals(cbssAttrInfoDTO.getAttrCode(),attrCode)){
                    return cbssAttrInfoDTO.getAttrValue();
                }
            }
        }
        return StringUtils.EMPTY;
    }

    /**
     * 从属性集合里获取手机号
     * @param serviceInfoDTO
     * @return
     */
    private String getValueFromAttrDto(CbssServiceInfoDTO serviceInfoDTO, String attrCode){
        for(CbssAttrInfoDTO cbssAttrInfoDTO:serviceInfoDTO.getAttrList()){
            if(StringUtils.equals(cbssAttrInfoDTO.getAttrCode(), attrCode)){
                return cbssAttrInfoDTO.getAttrValue();
            }
        }
        return null;
    }

    /**
     * 根据用户编号查询service
     * @param userIdCbss
     * @return
     */
    @SuppressWarnings("unused")
    private List<CbssServiceInfoPO> getServiceListByUserIdCbss(String userIdCbss){
        LambdaQueryWrapper<CbssServiceInfoPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(CbssServiceInfoPO::getUserIdCbss, userIdCbss);
        return cbssServiceInfoService.list(wrapper);
    }

    /**
     * 资源包转换
     * @param cbssServiceInfoDTO
     * @return
     */
    private void resourcePackageAdd(CbssServiceInfoDTO cbssServiceInfoDTO, CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO){
        UserEntity userEntity = userSaveOrUpdate(cbssOrderInfoBodyDTO);
        List<ResourcePackageEntity> resourcePackageEntityList = resourceTrans(cbssServiceInfoDTO, cbssOrderInfoBodyDTO.getUserId(), userEntity);
        for (ResourcePackageEntity resourcePackage : resourcePackageEntityList) {
            resourcePackage.setOrderId(cbssOrderInfoBodyDTO.getOrderId());
        }
        resourcePackageService.saveBatch(resourcePackageEntityList);
    }


    /**
     * 新增order
     * @param cbssOrderInfoBodyDTO
     */
    private void cbssOrderInfoAdd(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO){
        CbssOrderInfoPO cbssOrderInfoPO = new CbssOrderInfoPO();
        BeanUtils.copyProperties(cbssOrderInfoBodyDTO, cbssOrderInfoPO);
        cbssOrderInfoPO.setUserIdCbss(cbssOrderInfoBodyDTO.getUserId());
        save(cbssOrderInfoPO);
    }

    /**
     * service新增
     */
    private void cbssServiceInfoSaveOrUpdate(CbssServiceInfoDTO cbssServiceInfoDTO, CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO){
        LambdaQueryWrapper<CbssServiceInfoPO> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(CbssServiceInfoPO::getServiceId, cbssServiceInfoDTO.getServiceId())
                .eq(CbssServiceInfoPO::getUserIdCbss, cbssOrderInfoBodyDTO.getUserId());
        List<String> resourceTypes = cbssServiceResourceMappingService.getResourceTypesByServiceId(cbssServiceInfoDTO.getServiceId());
        CbssServiceInfoPO cbssServiceInfoPOExist = cbssServiceInfoService.getOne(lambdaQueryWrapper);
        CbssServiceInfoPO cbssServiceInfoPO = cbssServiceInfoService.cbssServInfoDtoTrans(cbssServiceInfoDTO, cbssOrderInfoBodyDTO.getOrderId());
        if(null != cbssServiceInfoPOExist){
            cbssServiceInfoPO.setId(cbssServiceInfoPOExist.getId());
        }
        cbssServiceInfoPO.setUserIdCbss(cbssOrderInfoBodyDTO.getUserId());
        // 新增的时候从属性里面获取手机号
        String mobileNumber = getValueFromAttrDto(cbssServiceInfoDTO, CbssAttrType.PHONE.getCode());
        if (StringUtils.isBlank(mobileNumber) && cbssServiceInfoPOExist != null) {
            mobileNumber = cbssServiceInfoPOExist.getMobileNumber();
        }
        if (StringUtils.isBlank(mobileNumber)
                && StringUtils.equals("2", cbssOrderInfoBodyDTO.getOrderSource())) {
            mobileNumber = getValueFromAttrDto(cbssOrderInfoBodyDTO, CbssAttrType.PHONE.getCode());
        }
        if (resourceTypes != null && !resourceTypes.isEmpty()) {
            cbssServiceInfoPO.setType(resourceTypes.get(0));
        }
        cbssServiceInfoPO.setMobileNumber(mobileNumber);
        cbssServiceInfoPO.setOrderId(cbssOrderInfoBodyDTO.getOrderId());
        cbssServiceInfoService.saveOrUpdate(cbssServiceInfoPO);
    }

    /**
     * 属性新增
     */
    private void cbssAttrAdd(CbssServiceInfoDTO cbssServiceInfoDTO, CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO){
        List<CbssAttrInfoPO> cbssAttrInfoPOList = new ArrayList<>();
        for(CbssAttrInfoDTO cbssAttrInfoDTO: cbssServiceInfoDTO.getAttrList()){
            CbssAttrInfoPO cbssAttrInfoPO = cbssAttrInfoService.cbssAttrInfoDtoTrans(cbssAttrInfoDTO);
            cbssAttrInfoPO.setServiceId(cbssServiceInfoDTO.getServiceId());
            cbssAttrInfoPO.setUserIdCbss(cbssOrderInfoBodyDTO.getUserId());
            cbssAttrInfoPO.setOrderId(cbssOrderInfoBodyDTO.getOrderId());
            cbssAttrInfoPOList.add(cbssAttrInfoPO);
        }
        cbssAttrInfoService.saveBatch(cbssAttrInfoPOList);
    }


    /**
     * 批量解绑设备
     * @param list
     */
    @Override
    public void unbindEquipment(List<EquipmentCameraEntity> list,boolean isExpired){
        Map<Long,List<EquipmentCameraEntity>> map = new HashMap<>();
        for(EquipmentCameraEntity equipmentCameraPO: list){
//            unbind(equipmentCameraPO);
            if(equipmentCameraPO.getResourceId()!=null){
                if(!map.containsKey(equipmentCameraPO.getResourceId())){
                    List<EquipmentCameraEntity> cameraEntityList = new ArrayList<>();
                    cameraEntityList.add(equipmentCameraPO);
                    map.put(equipmentCameraPO.getResourceId(),cameraEntityList);
                } else {
                    map.get(equipmentCameraPO.getResourceId()).add(equipmentCameraPO);
                }
            }
        }
        //解绑后恢复数量，所以使用数量减少，这里要加一个负数
        map.forEach((k,v)->{
            ResourcePackageEntity resource = resourcePackageService.getById(k);
            ResourcePackageTypeDTO resourcePackageTypeDTO = resourcePackageService.getResourcePackageType(resource.getResourceTypeId());
            LambdaUpdateWrapper<EquipmentCameraEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            if (resourcePackageTypeDTO.getCloudRecordDays().intValue() > 0) {
                lambdaUpdateWrapper.set(EquipmentCameraEntity::getIsSyncCloud,false);
                try {
                    videoPlatformComponent.removeCloudSave(v);
                } catch (Exception e) {
                    log.error("关闭云存失败: resourcePackageId={}", k, e);
                }
            }
            if (resourcePackageTypeDTO.getSceneId().intValue() > 0) {
                //  删除算法和设备的关联表
                for (EquipmentCameraEntity e : v){
                    try {
                        List<Long> ids= deviceResourceMapper.getResourceIdsByEquipmentIdForAi(e.getId());
                        for (Long id : ids){
                            resourcePackageService.removeDeviceAiConfigAndRelease(String.valueOf(id), e.getId(),e.getUserId(), isExpired);
                        }
                    } catch (Exception e1) {
                        log.error("删除AI配置失败: equipmentId={}", e.getId(), e1);
                    }
                }
            }
            //  删除推送和设备的关联表（如果推送了就取消推送）
                for (EquipmentCameraEntity e : v){
                    //市监局取消推送
                    try {
                    Long id = deviceResourceMapper.getResourceIdByEquipmentIdForPush(e.getId(), PushTypeEnum.CITY_BUREAU.getCode());
                    if(id!=null){
                        resourcePackageService.cancelDevicePushAndRelease(String.valueOf(id), e.getId(),e.getUserId(), isExpired, true);
                    }
                    } catch (Exception e1) {
                        log.error("删除市监局推送失败: equipmentId={}", e.getId(), e1);
                    }
                    if(!isExpired){
                    // TODO 美团取消推送
                    try {
                        Long id = deviceResourceMapper.getResourceIdByEquipmentIdForPush(e.getId(), PushTypeEnum.MEITUAN.getCode());
                        if(id!=null){
                            BodyStr bodyStr = new BodyStr();
                            bodyStr.setSyncMode(2);
                            bodyStr.setSociallyUniformNum(e.getCreditCode());
                            bodyStr.setDeviceCode(e.getDeviceId());
                            bodyStr.setChannelNo(e.getChannelId());
                            bodyStr.setDeviceDesc(e.getDeviceDesc());
                            equipmentCameraService.unbindMeituanDevice(bodyStr,id.toString(),isExpired);
                        }
                    } catch (Exception e1) {
                        log.error("删除美团推送失败: equipmentId={}", e.getId(), e1);
                    }
                    // 淘宝(饿了么)取消推送
                    try {
                        Long taobaoId = deviceResourceMapper.getResourceIdByEquipmentIdForPush(e.getId(), PushTypeEnum.TAOBAO_FLASH.getCode());
                        if (taobaoId != null) {
                            SyncElemeDeviceDTO syncDTO = new SyncElemeDeviceDTO();
                            ElemePushRecord elemePushRecord = elemePushRecordMapper.getPushLic(e.getId());
                            if(elemePushRecord ==null || elemePushRecord.getLicenseNo()==null){
                                syncDTO.setLicenseNo(e.getTaobaoCreditCode());
                            }else {
                                syncDTO.setLicenseNo(elemePushRecord.getLicenseNo());
                            }
                            syncDTO.setOperateType("3");
                            syncDTO.setResourceId(taobaoId);
                            syncDTO.setEquipmentCameraId(e.getId());
                            syncDTO.setIsExpired(isExpired);
                            syncDTO.setSubType(elemePushRecord != null ? String.valueOf(elemePushRecord.getSubType()) : null);
                            com.alibaba.fastjson.JSONObject syncResult = elemeService.syncShopVideoDevices(syncDTO);
                            if (syncResult != null && syncResult.getBooleanValue("result")) {
                                log.info("淘宝推送取消成功: equipmentId={}", e.getId());
                            } else {
                                log.warn("淘宝推送取消失败: equipmentId={}", e.getId());
                            }
                        }
                    } catch (Exception e1) {
                        log.error("删除淘宝推送失败: equipmentId={}", e.getId(), e1);
                    }
                }
                }
            lambdaUpdateWrapper.in(EquipmentCameraEntity::getId,
                    v.stream().map(EquipmentCameraEntity::getId).collect(Collectors.toList()));
            //更新云存
            if (resourcePackageTypeDTO.getCloudRecordDays().intValue() > 0) {
            equipmentCameraService.update(lambdaUpdateWrapper);
            }
            //更新历史资源包
            equipmentCameraMapper.batchUpdateHistoryAndClearResourceId(
                    v.stream().map(EquipmentCameraEntity::getId).collect(Collectors.toList()));
            resourcePackageService.updateUsedCount(k,-v.size());
        });
    }

    /**
     * 资源的解绑/删除
     *
     * @param equipmentCameraEntity
     */
    @Override
    public void unbind(EquipmentCameraEntity equipmentCameraEntity) {
//        ResourcePackageEntity resource = resourcePackageService.getById(equipmentCameraEntity.getResourceId());
//        ResourcePackageTypeDTO resourcePackageTypeDTO = resourcePackageService.getResourcePackageType(resource.getResourceTypeId());
//        if (resource == null) {
//            return;
//        }
////        LambdaUpdateWrapper<EquipmentCameraEntity> wrapper = new LambdaUpdateWrapper<>();
////        wrapper.set(EquipmentCameraEntity::getOnline, OnlineStatusEnums.DEACTIVATE.getCode())
////                .set(EquipmentCameraEntity::getResourceId, null).eq(EquipmentCameraEntity::getId, equipmentCameraEntity.getId());
////        equipmentCameraService.update(wrapper);
//        if (resourcePackageTypeDTO.getCloudRecordDays().intValue() > 0) {
//            try {
//                videoPlatformComponent.removeCloudSave(Collections.singletonList(equipmentCameraEntity));
//            } catch (IOException e) {
//                log.info(e.getMessage());
//            }
//        }
//        if (resourcePackageTypeDTO.getSceneId().intValue() > 0) {
//            resourcePackageService.removeAi(Collections.singletonList(equipmentCameraEntity));
//        }
//        LambdaUpdateWrapper<EquipmentCameraEntity> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
//        lambdaUpdateWrapper.set(EquipmentCameraEntity::getResourceId, null)
//                .set(EquipmentCameraEntity::getDeleteStatus, true);
//        equipmentCameraService.update(lambdaUpdateWrapper);

    }

    private String getAttrFromAttrs(List<CbssAttrInfoPO> list, String type){
        for(CbssAttrInfoPO cbssAttrInfoPO: list){
            if(StringUtils.equals(type, cbssAttrInfoPO.getAttrCode())){
                return cbssAttrInfoPO.getAttrValue();
            }
        }
        return null;
    }

    /**
     * CBSS用户保存或更新
     * <p>
     * 根据CBSS下单信息创建或更新系统用户。
     * v2.0巡店模块：新建用户时自动创建默认企业 + 巡店管理员角色
     * - 企业ID与用户ID保持一致（一对一关系）
     * - 企业名称默认使用"手机号+的企业"
     * - 用户角色默认为"admin"（巡店管理员）
     * </p>
     */
    public UserEntity userSaveOrUpdate(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO){
        return userSaveOrUpdate(cbssOrderInfoBodyDTO, true);
    }

    private UserEntity userSaveOrUpdate(CbssOrderInfoBodyDTO cbssOrderInfoBodyDTO,
            boolean sendOpenAccountMessage) {
        String phone = getValueFromAttrDto(cbssOrderInfoBodyDTO, CbssAttrType.PHONE.getCode());
        // 2. 生成分布式锁Key（确保同一手机号请求串行）
        String lockKey = "user:saveOrUpdate:" + phone;
        Lock lock = LOCK_MAP.computeIfAbsent(lockKey, k -> new ReentrantLock());
        try {
            lock.lock();
        // 锁内重新查询用户，避免锁外查到 null 后并发请求都进入新建分支导致重复创建 sys_user
        // 云网小微订单以手机号作为用户唯一标识，普通 CBSS 订单仍按 CBSS 用户标识判存
        UserEntity userEntity = StringUtils.equals("2", cbssOrderInfoBodyDTO.getOrderSource())
                ? userService.getByUsername(AesEncryptUtil.aesEncrypt(phone))
                : userService.getUserByUserIdCbss(cbssOrderInfoBodyDTO.getUserId());
        if(userEntity == null){
            // ==================== 新用户创建 ====================
            CbssRegionPO cbssRegionPO = cbssRegionService.getById(cbssOrderInfoBodyDTO.getCountyCode());
            UserAddDTO userAddDTO = new UserAddDTO(phone, null == cbssRegionPO? cbssOrderInfoBodyDTO.getCountyCode(): cbssRegionPO.getExtId().toString());
            userEntity = userService.addUser(
                    userAddDTO, cbssOrderInfoBodyDTO.getOrderTime(), sendOpenAccountMessage);

            // ==================== 巡店模块v2.0：为新用户创建默认企业 + 管理员角色 ====================
            // 检查该用户是否已经有关联的企业（防止重复创建，按主键查询，避免换号后admin_user_id被转移导致主键冲突）
            inspectionEnterpriseService.initialize(userEntity.getId(), phone + "的企业");
            // ==================== 巡店模块默认企业创建结束 ====================
        }else if(!StringUtils.equals(userEntity.getUsername(), AesEncryptUtil.aesEncrypt(phone))
                || userEntity.isDeleteStatus()){
            // ==================== 已存在用户手机号变更 / 已删除用户重新激活 ====================
            UserEntity existUser = userService.getByUsername(AesEncryptUtil.aesEncrypt(phone));
            if (existUser != null && !existUser.getId().equals(userEntity.getId())) {
                // 新手机号已被其他用户占用，切换到该用户
                userEntity = existUser;
            } else {
                // 用户重新激活：恢复deleteStatus，更新手机号
                userEntity.setDeleteStatus(false);
                userEntity.setUsername(AesEncryptUtil.aesEncrypt(phone));
                userService.updateById(userEntity);

                // ==================== 巡店模块v2.0：重新激活时补建企业 ====================
                // 用户可能之前被删除过，需要检查并补建企业（按主键查询，避免换号后admin_user_id被转移导致主键冲突）
                inspectionEnterpriseService.initialize(userEntity.getId(), phone + "的企业");
                // ==================== 补建企业结束 ====================
            }
        }
        return userEntity;
        }
        finally {
            lock.unlock();
        }
    }

}
