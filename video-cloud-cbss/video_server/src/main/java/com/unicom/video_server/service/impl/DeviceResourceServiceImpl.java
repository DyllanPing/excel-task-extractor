package com.unicom.video_server.service.impl;

import com.unicom.video_server.entity.DeviceResourceEntity;
import com.unicom.video_server.mapper.DeviceResourceMapper;
import com.unicom.video_server.service.AiDeviceConfigService;
import com.unicom.video_server.service.DeviceResourceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 设备与资源包绑定（AI算法/平台推送）
 */
@Service
public class DeviceResourceServiceImpl implements DeviceResourceService {

    @Resource
    private DeviceResourceMapper deviceResourceMapper;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindPush(Long resourceId, List<Long> equipmentIds, Integer pushType) {
        if (resourceId == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return;
        }
        List<Long> needBindIds = equipmentIds.stream()
                .filter(eid -> !deviceResourceMapper.existsByEquipmentIdAndResourceIdPush(eid, resourceId, pushType))
                .collect(Collectors.toList());
        if (needBindIds.isEmpty()) {
            return;
        }
        List<DeviceResourceEntity> list = needBindIds.stream()
                .map(eid -> {
                    DeviceResourceEntity e = new DeviceResourceEntity();
                    e.setEquipmentId(eid);
                    e.setResourceId(resourceId);
                    e.setResourceTypeId(null);
                    e.setDeleteStatus(0);
                    e.setDeleteMethod(0);
                    e.setPushType(pushType);
                    return e;
                })
                .collect(Collectors.toList());
        deviceResourceMapper.insertBatch(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindPush(Long resourceId, List<Long> equipmentIds, Integer pushType) {
        if (resourceId == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return;
        }
        deviceResourceMapper.deleteByEquipmentIdsAndResourceIdPush(equipmentIds, resourceId, pushType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindPush(Long resourceId, List<Long> equipmentIds, Integer deleteMethod, Integer pushType) {
        if (resourceId == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return;
        }
        deviceResourceMapper.deleteByEquipmentIdsAndResourceIdPushWithMethod(equipmentIds, resourceId, deleteMethod, pushType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindPush(Long resourceId, Long equipmentId, Integer pushType) {
        if (resourceId == null || equipmentId == null) {
            return;
        }
        deviceResourceMapper.deleteByEquipmentIdAndResourceIdPush(equipmentId, resourceId, pushType);
    }

    @Override
    public int countByResourceIdPush(Long resourceId, Integer pushType) {
        if (resourceId == null) {
            return 0;
        }
        return deviceResourceMapper.countByResourceIdAndPush(resourceId, pushType);
    }

    @Override
    public boolean existsByEquipmentIdAndResourceIdPush(Long equipmentId, Long resourceId, Integer pushType) {
        if (equipmentId == null || resourceId == null) {
            return false;
        }
        return deviceResourceMapper.existsByEquipmentIdAndResourceIdPush(equipmentId, resourceId, pushType);
    }

    @Override
    public List<Long> listEquipmentIdsByResourceIdPush(Long resourceId, Integer pushType) {
        if (resourceId == null) {
            return new ArrayList<>();
        }
        return deviceResourceMapper.listEquipmentIdsByResourceIdAndPush(resourceId, pushType);
    }

    @Override
    public List<Long> listEquipmentIdsByResourceIdPushAll(Long resourceId) {
        if (resourceId == null) {
            return new ArrayList<>();
        }
        return deviceResourceMapper.listEquipmentIdsByResourceIdPushAll(resourceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindAi(Long resourceId, Integer resourceTypeId, List<Long> equipmentIds) {
        if (resourceId == null || resourceTypeId == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return;
        }
        List<Long> needBindIds = equipmentIds.stream()
                .filter(eid -> !deviceResourceMapper.existsByEquipmentIdAndResourceIdAi(eid, resourceId, resourceTypeId))
                .collect(Collectors.toList());
        if (needBindIds.isEmpty()) {
            return;
        }
        List<DeviceResourceEntity> list = needBindIds.stream()
                .map(eid -> {
                    DeviceResourceEntity e = new DeviceResourceEntity();
                    e.setEquipmentId(eid);
                    e.setResourceId(resourceId);
                    e.setResourceTypeId(resourceTypeId);
                    e.setDeleteStatus(0);
                    e.setDeleteMethod(0);
                    return e;
                })
                .collect(Collectors.toList());
        deviceResourceMapper.insertBatch(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindAi(Long resourceId, Integer resourceTypeId, List<Long> equipmentIds) {
        if (resourceId == null || resourceTypeId == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return;
        }
        deviceResourceMapper.deleteByEquipmentIdsAndResourceIdAi(equipmentIds, resourceId, resourceTypeId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindAi(Long resourceId, Integer resourceTypeId, List<Long> equipmentIds, Integer deleteMethod) {
        if (resourceId == null || resourceTypeId == null || equipmentIds == null || equipmentIds.isEmpty()) {
            return;
        }
        // deviceResourceMapper.deleteByEquipmentIdsAndResourceIdAiWithMethod(equipmentIds, resourceId, resourceTypeId, deleteMethod);
        for (Long equipmentId : equipmentIds) {
            aiDeviceConfigService.disableAllByEquipmentId(equipmentId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindAi(Long resourceId, Long equipmentId, Integer resourceTypeId) {
        if (resourceId == null || equipmentId == null || resourceTypeId == null) {
            return;
        }
        deviceResourceMapper.deleteByEquipmentIdAndResourceIdAi(equipmentId, resourceId, resourceTypeId);
    }

    @Override
    public int countByResourceIdAi(Long resourceId, Integer resourceTypeId) {
        if (resourceId == null || resourceTypeId == null) {
            return 0;
        }
        return deviceResourceMapper.countByResourceIdAndResourceTypeId(resourceId, resourceTypeId);
    }

    @Override
    public boolean existsByEquipmentIdAndResourceIdAi(Long equipmentId, Long resourceId, Integer resourceTypeId) {
        if (equipmentId == null || resourceId == null || resourceTypeId == null) {
            return false;
        }
        return deviceResourceMapper.existsByEquipmentIdAndResourceIdAi(equipmentId, resourceId, resourceTypeId);
    }

    @Override
    public List<Long> listEquipmentIdsByResourceIdAi(Long resourceId, Integer resourceTypeId) {
        if (resourceId == null || resourceTypeId == null) {
            return new ArrayList<>();
        }
        return deviceResourceMapper.listEquipmentIdsByResourceIdAndAi(resourceId, resourceTypeId);
    }

    @Override
    public Long getResourceIdByEquipmentIdForPush(Long equipmentId, Integer pushType) {
        if (equipmentId == null || pushType == null) {
            return null;
        }
        return deviceResourceMapper.getResourceIdByEquipmentIdForPush(equipmentId, pushType);
    }

    @Override
    public Long getResourceIdByEquipmentIdForAi(Long equipmentId) {
        if (equipmentId == null) {
            return null;
        }
        return deviceResourceMapper.getResourceIdByEquipmentIdForAi(equipmentId);
    }

    @Override
    public Long getResourceIdByEquipmentIdAndAlgorithmId(Long equipmentId, Long algorithmId) {
        if (equipmentId == null || algorithmId == null) {
            return null;
        }
        return deviceResourceMapper.getResourceIdByEquipmentIdAndAlgorithmId(equipmentId, algorithmId);
    }
}
