package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.dto.AiDeviceConfigDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.entity.AiDeviceConfigEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.mapper.AiAlgorithmMapper;
import com.unicom.video_server.mapper.AiDeviceConfigMapper;
import com.unicom.video_server.mapper.AiPlanMapper;
import com.unicom.video_server.service.AiDeviceConfigService;
import com.unicom.video_server.vo.AiConfigureDeviceVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author marhoosh
 * @description 针对表【ai_device_config】的数据库操作Service实现
 * @createDate 2024-08-09 14:24:47
 */
@Service
@Slf4j
public class AiDeviceConfigServiceImpl extends ServiceImpl<AiDeviceConfigMapper, AiDeviceConfigEntity>
        implements AiDeviceConfigService {

    @Resource
    private AiDeviceConfigMapper aiDeviceConfigMapper;

    @Resource
    private AiAlgorithmMapper aiAlgorithmMapper;

    @Resource
    private VideoPlatformComponent videoPlatformComponent;

    @Resource
    private AiPlanMapper aiPlanMapper;

    @Override
    public void insertOrUpdate(AiDeviceConfigDTO aiDeviceConfigDTO) {
        aiDeviceConfigMapper.insertOrUpdate(aiDeviceConfigDTO);
    }

    @Override
    public boolean delete(EquipmentCameraEntity camera) {
        List<AiAlgorithmEntity> aiAlgorithmEntities = aiAlgorithmMapper.getByEquipmentId(camera.getId());
        return deleteInternal(camera, aiAlgorithmEntities);
    }

    @Override
    public boolean deleteByAlgorithms(EquipmentCameraEntity camera, List<AiAlgorithmEntity> algorithms) {
        return deleteInternal(camera, algorithms);
    }

    /**
     * 按给定算法列表删除设备上的 AI 配置：
     * - 仅删除这些算法对应的中台配置、计划和本地配置
     * - 若算法列表为空，则认为无需删除，直接返回 true
     */
    private boolean deleteInternal(EquipmentCameraEntity camera, List<AiAlgorithmEntity> algorithms) {
        if (algorithms == null || algorithms.isEmpty()) {
            return true;
        }

        AiConfigureDeviceDTO aiConfigureDeviceDTO = new AiConfigureDeviceDTO();
        aiConfigureDeviceDTO.setDeviceId(camera.getDeviceId());
        aiConfigureDeviceDTO.setChannelId(camera.getChannelId());
        aiConfigureDeviceDTO.setAlgorithmCodes(
                algorithms.stream()
                        .map(AiAlgorithmEntity::getAlgorithmCode)
                        .collect(Collectors.toList())
        );
        try {
            videoPlatformComponent.removeAiConfigByCodes(aiConfigureDeviceDTO);
        } catch (IOException e) {
            log.info("ai配置删除失败" + e.getMessage());
            return false;
        }

        // 逐个算法删除计划与本地配置
        for (AiAlgorithmEntity algorithm : algorithms) {
            if (algorithm == null || algorithm.getId() == null) {
                continue;
            }
            Long algorithmId = algorithm.getId().longValue();
            aiPlanMapper.deleteByEquipIdAndAlgorithmId(camera.getId(), algorithmId);
            aiDeviceConfigMapper.deleteByEquipmentIdAndAlgorithmId(camera.getId(), algorithmId);
        }
        return true;
    }

    @Override
    public AiConfigureDeviceVO getDetail(Long equipmentId, Long algorithmId) {
        return aiDeviceConfigMapper.getDetail(equipmentId, algorithmId);
    }

    @Override
    public AiConfigureDeviceVO getDetailByResource(Long resourceId, Long equipmentId, Long algorithmId) {
        if (resourceId == null || equipmentId == null || algorithmId == null) {
            return null;
        }
        return aiDeviceConfigMapper.getDetailByResource(resourceId, equipmentId, algorithmId);
    }

    @Override
    public void updateIsStarted(Long equipmentId, Long algorithmId,Boolean isStarted) {
        aiDeviceConfigMapper.updateIsStarted(equipmentId,algorithmId,isStarted?1:0);
    }

    @Override
    public void disableAllByEquipmentId(Long equipmentId) {
        aiDeviceConfigMapper.disableAllByEquipmentId(equipmentId);
    }

    @Override
    public void enableAllByEquipmentId(Long equipmentId) {
        aiDeviceConfigMapper.enableAllByEquipmentId(equipmentId);
    }
}




