package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.entity.AlarmPushConfigEntity;
import com.unicom.video_server.mapper.AlarmPushConfigMapper;
import com.unicom.video_server.service.AlarmPushConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI预警推送方式配置Service实现
 */
@Slf4j
@Service
public class AlarmPushConfigServiceImpl extends ServiceImpl<AlarmPushConfigMapper, AlarmPushConfigEntity>
        implements AlarmPushConfigService {

    @Override
    public AlarmPushConfigEntity getByEquipmentAndAlgorithm(Long equipmentId, Integer algorithmId) {
        LambdaQueryWrapper<AlarmPushConfigEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlarmPushConfigEntity::getEquipmentId, equipmentId);
        wrapper.eq(AlarmPushConfigEntity::getAlgorithmId, algorithmId);
        wrapper.eq(AlarmPushConfigEntity::getIsDeleted, 0);
        return getOne(wrapper);
    }
}
