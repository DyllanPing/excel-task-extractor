package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.dto.AiPlanDTO;
import com.unicom.video_server.entity.AiPlanEntity;
import com.unicom.video_server.mapper.AiPlanMapper;
import com.unicom.video_server.service.AiPlanService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
* @author marhoosh
* @description 针对表【ai_plan】的数据库操作Service实现
* @createDate 2024-08-09 14:24:52
*/
@Service
public class AiPlanServiceImpl extends ServiceImpl<AiPlanMapper, AiPlanEntity>
    implements AiPlanService{

    @Resource
    private AiPlanMapper aiPlanMapper;

    @Override
    public void insertOrUpdate(List<AiPlanDTO> aiPlanList) {
        //先删后增
        aiPlanMapper.deleteByEquipIdAndAlgorithmId(aiPlanList.get(0).getDeviceId(),(long)aiPlanList.get(0).getAlgorithmId());
        aiPlanMapper.insertBatchAiPlan(aiPlanList);
    }
}




