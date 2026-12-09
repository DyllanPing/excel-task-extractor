package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.entity.CbssServiceResourceMappingEntity;
import com.unicom.video_server.mapper.CbssServiceResourceMappingMapper;
import com.unicom.video_server.service.CbssServiceResourceMappingService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author yangmao
 * @date 2026-03-23
 * @description CBSS服务资源包映射关系Service实现
 */
@Service
public class CbssServiceResourceMappingServiceImpl extends ServiceImpl<CbssServiceResourceMappingMapper, CbssServiceResourceMappingEntity> implements CbssServiceResourceMappingService {

    @Override
    public List<String> getResourceTypesByServiceId(String serviceId) {
        if (serviceId == null) {
            return Collections.emptyList();
        }
        
        LambdaQueryWrapper<CbssServiceResourceMappingEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(CbssServiceResourceMappingEntity::getServiceId, serviceId)
                .select(CbssServiceResourceMappingEntity::getResourceType);
        
        List<CbssServiceResourceMappingEntity> mappings = this.list(queryWrapper);
        return mappings.stream()
                .map(CbssServiceResourceMappingEntity::getResourceType)
                .distinct()
                .collect(Collectors.toList());
    }
}
