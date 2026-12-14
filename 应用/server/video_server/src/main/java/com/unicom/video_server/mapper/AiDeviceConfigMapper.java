package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.dto.AiDeviceConfigDTO;
import com.unicom.video_server.entity.AiDeviceConfigEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.vo.AiConfigureDeviceVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author marhoosh
 * @description 针对表【ai_device_config】的数据库操作Mapper
 * @createDate 2024-08-09 14:24:47
 * @Entity com.unicom.video_server.entity.AiDeviceConfigEntity
 */
public interface AiDeviceConfigMapper extends BaseMapper<AiDeviceConfigEntity> {

    void insertOrUpdate(AiDeviceConfigDTO aiDeviceConfigDTO);

    void deleteByEquipmentId(Long equipmentId);

    void deleteByEquipmentIdAndAlgorithmId(@Param("equipmentId") Long equipmentId, @Param("algorithmId") Long algorithmId);

    AiConfigureDeviceVO getDetail(@Param("equipmentId") Long equipmentId, @Param("algorithmId") Long algorithmId);

    /**
     * 按资源包维度查询配置详情：要求
     * - 设备绑定在指定 AI 资源包下（device_resource）
     * - 算法属于该资源包对应场景
     */
    AiConfigureDeviceVO getDetailByResource(@Param("resourceId") Long resourceId,
                                            @Param("equipmentId") Long equipmentId,
                                            @Param("algorithmId") Long algorithmId);

    void updateIsStarted(@Param("equipmentId") Long equipmentId, @Param("algorithmId") Long algorithmId,@Param("isStarted") Integer isStarted);

    void disableAllByEquipmentId(@Param("equipmentId") Long equipmentId);

    void enableAllByEquipmentId(@Param("equipmentId") Long equipmentId);

    /**
     * 统计设备下处于未启用（停机待恢复）状态的AI配置数量
     */
    int countDisabledByEquipmentId(@Param("equipmentId") Long equipmentId);

    void updateDeleteStatusByEqIds(@Param("list") List<EquipmentCameraEntity> list, @Param("deleteStatus") int deleteStatus);

    List<AiDeviceConfigEntity> getAiDeviceConfigByEqIds(List<EquipmentCameraEntity> list);
}




