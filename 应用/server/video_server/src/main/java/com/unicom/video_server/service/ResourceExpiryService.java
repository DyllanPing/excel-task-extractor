package com.unicom.video_server.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.unicom.handler.ServiceException;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.component.PlatformServer;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.dto.HumanCountConfigRequest;
import com.unicom.video_server.dto.SyncElemeDeviceDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.enums.PushTypeEnum;
import com.unicom.video_server.mapper.AiDeviceConfigMapper;
import com.unicom.video_server.mapper.ElemePushRecordMapper;
import com.unicom.video_server.mapper.ResourceExpiryMapper;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import com.unicom.video_server.utils.meituan.BodyStr;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Response;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 算法散包按关联释放并补偿；推送散包直接调用既有取消接口，不再单独实现撤回。 */
@Service
@Slf4j
public class ResourceExpiryService {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    @Resource private ResourceExpiryMapper resourceExpiryMapper;
    @Resource private ResourcePackageMapper resourcePackageMapper;
    @Resource private ResourceExpiryLocalTxService resourceExpiryLocalTxService;
    @Resource private ResourceExpiryLockService resourceExpiryLockService;
    @Resource private EquipmentCameraService equipmentCameraService;
    @Resource private ResourcePackageService resourcePackageService;
    @Resource private ElemeService elemeService;
    @Resource private AiDeviceConfigMapper aiDeviceConfigMapper;
    @Resource private VideoPlatformComponent videoPlatformComponent;
    @Resource private PlatformServer platformServer;
    @Resource private ElemePushRecordMapper elemePushRecordMapper;

    public void sweep(boolean retryOnly) {
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        LocalDateTime today = now.toLocalDate().atStartOfDay();
        if (!retryOnly) {
            int invalid = resourceExpiryMapper.countInvalidDates();
            if (invalid > 0) {
                log.warn("散包存在日期异常, resourceCount={}", invalid);
            }
        }
        long afterId = 0;
        List<ResourceExpiryBindingEntity> batch;
        do {
            batch = resourceExpiryMapper.listCandidates(afterId, today, now, retryOnly);
            for (ResourceExpiryBindingEntity candidate : batch) {
                afterId = candidate.getId();
                try {
                    resourceExpiryLockService.withDeviceLock(candidate.getEquipmentId(), () -> {
                        ResourcePackageEntity resource = resourcePackageMapper.selectById(candidate.getResourceId());
                        if (resource != null && Integer.valueOf(3).equals(resource.getResourceType())) {
                            // 既有取消接口内部会解绑并扣减额度，任务不能先释放，否则会重复扣额或因关联已删除而调用失败。
                            cancelPush(candidate);
                            return;
                        }
                        ResourceExpiryBindingEntity binding = resourceExpiryLocalTxService.release(candidate, today);
                        if (binding != null) {
                            try {
                                synchronize(binding);
                            } catch (Exception e) {
                                // 不持久化外部响应/异常消息，避免其中的token、许可证或URL进入审查材料。
                                String error = "pushType=" + binding.getPushType() + "; " + e.getClass().getSimpleName();
                                resourceExpiryLocalTxService.fail(binding.getId(), error);
                                log.warn("散包外部回收待重试, bindingId={}, errorType={}", binding.getId(), e.getClass().getSimpleName());
                            }
                        }
                    });
                } catch (Exception e) {
                    log.warn("散包回收未完成, bindingId={}, errorType={}", candidate.getId(), e.getClass().getSimpleName());
                }
            }
        } while (!batch.isEmpty());
    }

    /**
     * 与订单解绑、取消推送接口使用同一套入口：市监 {@code cancelDevicePushAndRelease}、
     * 美团 {@code unbindMeituanDevice}、淘宝 {@code ElemeService.syncShopVideoDevices}。
     * 已由任务释放过的关联不再调用，避免这些接口再次扣减额度。
     */
    private void cancelPush(ResourceExpiryBindingEntity binding) {
        if (Integer.valueOf(1).equals(binding.getDeleteStatus())) {
            resourceExpiryLocalTxService.complete(binding.getId(), () -> { });
            return;
        }
        EquipmentCameraEntity camera = equipmentCameraService.getById(binding.getEquipmentId());
        if (camera == null) {
            log.warn("散包取消推送时设备不存在, equipmentId={}", binding.getEquipmentId());
            return;
        }
        Integer type = binding.getPushType();
        if (PushTypeEnum.CITY_BUREAU.getCode().equals(type)) {
            try {
                resourcePackageService.cancelDevicePushAndRelease(String.valueOf(binding.getResourceId()),
                        camera.getId(), camera.getUserId(), true, true);
            } catch (Exception e) {
                log.error("删除市监局推送失败: equipmentId={}", camera.getId(), e);
            }
            return;
        }
        if (PushTypeEnum.MEITUAN.getCode().equals(type)) {
            try {
                BodyStr bodyStr = new BodyStr();
                bodyStr.setSyncMode(2);
                bodyStr.setSociallyUniformNum(camera.getCreditCode());
                bodyStr.setDeviceCode(camera.getDeviceId());
                bodyStr.setChannelNo(camera.getChannelId());
                bodyStr.setDeviceDesc(camera.getDeviceDesc());
                equipmentCameraService.unbindMeituanDevice(bodyStr, binding.getResourceId().toString(), true);
            } catch (Exception e) {
                log.error("删除美团推送失败: equipmentId={}", camera.getId(), e);
            }
            return;
        }
        if (PushTypeEnum.TAOBAO_FLASH.getCode().equals(type)) {
            try {
                SyncElemeDeviceDTO syncDTO = new SyncElemeDeviceDTO();
                ElemePushRecord elemePushRecord = elemePushRecordMapper.getPushLic(camera.getId());
                if (elemePushRecord == null || elemePushRecord.getLicenseNo() == null) {
                    syncDTO.setLicenseNo(camera.getTaobaoCreditCode());
                } else {
                    syncDTO.setLicenseNo(elemePushRecord.getLicenseNo());
                }
                syncDTO.setOperateType("3");
                syncDTO.setResourceId(binding.getResourceId());
                syncDTO.setEquipmentCameraId(camera.getId());
                syncDTO.setIsExpired(true);
                syncDTO.setSubType(elemePushRecord != null ? String.valueOf(elemePushRecord.getSubType()) : null);
                JSONObject syncResult = elemeService.syncShopVideoDevices(syncDTO);
                if (syncResult != null && syncResult.getBooleanValue("result")) {
                    log.info("淘宝推送取消成功: equipmentId={}", camera.getId());
                } else {
                    log.warn("淘宝推送取消失败: equipmentId={}", camera.getId());
                }
            } catch (Exception e) {
                log.error("删除淘宝推送失败: equipmentId={}", camera.getId(), e);
            }
            return;
        }
        log.warn("平台类型未支持，未调用取消接口, pushType={}, bindingId={}", type, binding.getId());
    }

    private void synchronize(ResourceExpiryBindingEntity binding) throws Exception {
        ResourcePackageEntity resource = resourcePackageMapper.selectById(binding.getResourceId());
        EquipmentCameraEntity camera = equipmentCameraService.getById(binding.getEquipmentId());
        if (resource == null || camera == null) {
            throw new ServiceException("回收对象不存在，需核对历史关联");
        }
        if (Integer.valueOf(2).equals(resource.getResourceType())) {
            synchronizeAlgorithms(binding, camera);
        } else {
            throw new ServiceException("回收资源类型异常");
        }
    }

    private void synchronizeAlgorithms(ResourceExpiryBindingEntity binding, EquipmentCameraEntity camera) throws Exception {
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        List<AiAlgorithmEntity> algorithms = resourceExpiryMapper.listExpiredAlgorithms(binding.getResourceTypeId());
        if (algorithms == null || algorithms.isEmpty() || algorithms.size() == 500) {
            throw new ServiceException("到期包算法定义缺失，不能推断已停用");
        }
        List<Long> disabledIds = new ArrayList<>();
        for (AiAlgorithmEntity algorithm : algorithms) {
            Long algorithmId = algorithm.getId().longValue();
            // shortcut: 此查询不与旧写入口互斥；并发新绑定需后续统一写入口后再协调。
            if (resourceExpiryMapper.hasAlgorithmSupport(camera.getId(), algorithmId, now, now.toLocalDate().atStartOfDay())) {
                continue;
            }
            // 场景包含的算法不一定在设备上配置过，已删除的配置也无需再次关闭。
            if (aiDeviceConfigMapper.selectCount(new LambdaQueryWrapper<AiDeviceConfigEntity>()
                    .eq(AiDeviceConfigEntity::getEquipmentId, camera.getId())
                    .eq(AiDeviceConfigEntity::getAlgorithmId, algorithmId)
                    .eq(AiDeviceConfigEntity::getDeleteStatus, 0)) == 0) {
                continue;
            }
//            if ("people_counting".equals(algorithm.getAlgorithmCode())) {
//                HumanCountConfigRequest request = new HumanCountConfigRequest();
//                HumanCountConfigRequest.AlgParams params = new HumanCountConfigRequest.AlgParams();
//                params.setEnable(0);
//                request.setAlgParams(params);
//                requireSuccess(platformServer.configureOverlineStat(camera.getChannelId(), request));
//            } else {
                AiConfigureDeviceDTO dto = new AiConfigureDeviceDTO();
                dto.setDeviceId(camera.getDeviceId());
                dto.setChannelId(camera.getChannelId());
                dto.setAlgorithmCodes(Collections.singletonList(algorithm.getAlgorithmCode()));
                try (Response response = videoPlatformComponent.removeAiConfigByCodes(dto)) {
                    requireCodeZero(response);
                }
//            }
            disabledIds.add(algorithmId);
        }
        resourceExpiryLocalTxService.complete(binding.getId(), () -> {
            for (Long algorithmId : disabledIds) {
                aiDeviceConfigMapper.updateIsStarted(camera.getId(), algorithmId, 0);
            }
        });
    }

    private void requireSuccess(ResponseResult<?> response) {
        if (response == null || !response.isSuccess()) {
            throw new ServiceException("到期外部回收业务失败");
        }
    }

    private void requireCodeZero(Response response) throws Exception {
        if (response == null || !response.isSuccessful() || response.body() == null) {
            throw new ServiceException("到期外部回收HTTP失败");
        }
        JSONObject body = JSON.parseObject(response.body().string());
        if (body == null || !"0".equals(String.valueOf(body.get("code")))) {
            throw new ServiceException("到期外部回收业务失败");
        }
    }
}
