package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.dto.AiAlgorithmDTO;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import com.unicom.video_server.mapper.AiAlgorithmMapper;
import com.unicom.video_server.service.AiAlgorithmService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
* @author marhoosh
* @description 针对表【ai_algorithm】的数据库操作Service实现
* @createDate 2024-08-09 14:21:57
*/
@Service
public class AiAlgorithmServiceImpl extends ServiceImpl<AiAlgorithmMapper, AiAlgorithmEntity>
    implements AiAlgorithmService{

    @Resource
    private AiAlgorithmMapper aiAlgorithmMapper;

    @Override
    public AiAlgorithmEntity getByCode(String algorithmCode) {
        return aiAlgorithmMapper.getByCode(algorithmCode);
    }

    @Override
    public AiAlgorithmDTO getAiAlgorithmDTO(Long equipmentId, String algorithmCode) {
        return aiAlgorithmMapper.getAiAlgorithmDTO(equipmentId,algorithmCode);
    }
}




