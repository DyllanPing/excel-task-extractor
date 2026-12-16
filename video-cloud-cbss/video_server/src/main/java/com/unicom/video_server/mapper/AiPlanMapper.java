package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.dto.AiPlanDTO;
import com.unicom.video_server.entity.AiPlanEntity;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author marhoosh
 * @description 针对表【ai_plan】的数据库操作Mapper
 * @createDate 2024-08-09 14:24:52
 * @Entity com.unicom.video_server.entity.AiPlanEntity
 */
public interface AiPlanMapper extends BaseMapper<AiPlanEntity> {

    void insertBatchAiPlan(@Param("list") List<AiPlanDTO> aiPlanList);

    void deleteByEquipmentId(Long equipmentId);

    List<AiPlanDTO> getByEquipIdAndAlgorithmId(@Param("equipmentId") Long equipmentId,@Param("algorithmId") Long algorithmId);

    void deleteByEquipIdAndAlgorithmId(@Param("equipmentId") Long equipmentId,@Param("algorithmId") Long algorithmId);

    void updateDeleteStatusByEqIds(@Param("list") List<EquipmentCameraEntity> list, @Param("deleteStatus") int deleteStatus);

    List<AiPlanEntity> getAiPlanByEqIds(List<EquipmentCameraEntity> list);

}




