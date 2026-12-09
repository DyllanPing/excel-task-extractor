package com.unicom.video_server.service;

import com.unicom.video_server.dto.AiDeviceConfigDTO;
import com.unicom.video_server.dto.AiPlanDTO;
import com.unicom.video_server.dto.BindDeviceDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
public class AiConfigureLocalTxService {

    @Resource
    private ResourcePackageService resourcePackageService;

    @Resource
    private DeviceResourceService deviceResourceService;

    @Resource
    private AiDeviceConfigService aiDeviceConfigService;

    @Resource
    private AiPlanService aiPlanService;

    /**
     * 本地落库事务：绑定资源包 + 保存算法配置/布防计划。
     *
     * 约束：只做本地数据库变更，不调用视频中台。
     */
    @Transactional(rollbackFor = Exception.class)
    public void bindAndSaveAiConfig(Long equipmentId,
                                    Long resourceId,
                                    Integer resourceTypeId,
                                    AiDeviceConfigDTO aiDeviceConfigDTO,
                                    List<AiPlanDTO> aiPlanDTOList,
                                    int isStartedValue,
                                    Long operatorUserId) {
        // 若设备已绑定其他 AI 资源包，则先释放旧资源包占用并解绑，再绑定到当前资源包
        Long oldResourceId = deviceResourceService.getResourceIdByEquipmentIdForAi(equipmentId);
        if (oldResourceId != null && !oldResourceId.equals(resourceId) && resourceTypeId != null) {
            deviceResourceService.unbindAi(oldResourceId, resourceTypeId, Collections.singletonList(equipmentId));
        }

        boolean bound = deviceResourceService.existsByEquipmentIdAndResourceIdAi(equipmentId, resourceId, resourceTypeId);
        if (!bound) {
            BindDeviceDTO bindDeviceDTO = new BindDeviceDTO();
            bindDeviceDTO.setResourceId(resourceId);
            bindDeviceDTO.setEquipmentIds(Collections.singletonList(equipmentId));
            bindDeviceDTO.setOperatorUserId(operatorUserId);
            resourcePackageService.bindDevicesToResource(bindDeviceDTO);
        }

        aiDeviceConfigDTO.setEquipmentId(equipmentId);
        aiDeviceConfigDTO.setIsStarted(isStartedValue);
        aiDeviceConfigService.insertOrUpdate(aiDeviceConfigDTO);

        if (!CollectionUtils.isEmpty(aiPlanDTOList)) {
            aiPlanDTOList.forEach(temp -> temp.setDeviceId(equipmentId));
            aiPlanService.insertOrUpdate(aiPlanDTOList);
        }
    }
}

