package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.dto.AiAlgorithmDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author marhoosh
* @description 针对表【ai_algorithm】的数据库操作Mapper
* @createDate 2024-08-09 14:21:57
* @Entity com.unicom.video_server.entity.AiAlgorithmEntity
*/
public interface AiAlgorithmMapper extends BaseMapper<AiAlgorithmEntity> {

    AiAlgorithmEntity getByCode(String code);

    List<AiAlgorithmEntity> getByEquipmentId(Long equipmentId);

    AiAlgorithmDTO getAiAlgorithmDTO(@Param("equipmentId") Long equipmentId,@Param("algorithmCode") String algorithmCode);
}




