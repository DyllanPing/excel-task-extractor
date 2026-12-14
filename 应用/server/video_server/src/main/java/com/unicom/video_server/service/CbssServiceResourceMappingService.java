package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.entity.CbssServiceResourceMappingEntity;

import java.util.List;

/**
 * @author yangmao
 * @date 2026-03-23
 * @description CBSS服务资源包映射关系Service
 */
public interface CbssServiceResourceMappingService extends IService<CbssServiceResourceMappingEntity> {

    /**
     * 根据serviceId查询资源包类型列表
     * @param serviceId 服务ID
     * @return 资源包类型列表（cloud, algorithm, cascade）
     */
    List<String> getResourceTypesByServiceId(String serviceId);
}
