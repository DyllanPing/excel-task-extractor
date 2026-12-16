package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.AiPlanDTO;
import com.unicom.video_server.entity.AiPlanEntity;

import java.util.List;

/**
* @author marhoosh
* @description 针对表【ai_plan】的数据库操作Service
* @createDate 2024-08-09 14:24:52
*/
public interface AiPlanService extends IService<AiPlanEntity> {

    void insertOrUpdate(List<AiPlanDTO> aiPlanList);
}
