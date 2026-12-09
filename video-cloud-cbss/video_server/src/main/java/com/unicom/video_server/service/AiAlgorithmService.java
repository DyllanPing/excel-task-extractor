package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.AiAlgorithmDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;

/**
* @author marhoosh
* @description 针对表【ai_algorithm】的数据库操作Service
* @createDate 2024-08-09 14:21:57
*/
public interface AiAlgorithmService extends IService<AiAlgorithmEntity> {

    AiAlgorithmEntity getByCode(String algorithmCode);

    AiAlgorithmDTO getAiAlgorithmDTO(Long equipmentId,String algorithmCode);
}
