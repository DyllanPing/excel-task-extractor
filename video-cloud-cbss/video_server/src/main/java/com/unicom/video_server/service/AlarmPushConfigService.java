package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.entity.AlarmPushConfigEntity;

/**
 * AI预警推送方式配置Service
 */
public interface AlarmPushConfigService extends IService<AlarmPushConfigEntity> {

    /**
     * 按设备+算法查询配置（不存在时返回null，视为pushMethod=0）
     */
    AlarmPushConfigEntity getByEquipmentAndAlgorithm(Long equipmentId, Integer algorithmId);
}
