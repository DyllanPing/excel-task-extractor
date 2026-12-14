package com.unicom.role_right_shiro.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.role_right_shiro.entity.RegionMappingEntity;
import com.unicom.role_right_shiro.mapper.RegionMappingMapper;
import com.unicom.role_right_shiro.service.RegionMappingService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class RegionMappingServiceImpl extends ServiceImpl<RegionMappingMapper, RegionMappingEntity> implements RegionMappingService {

    @Resource
    private RegionMappingMapper regionMappingMapper;

    @Override
    public List<RegionMappingEntity> selectAll() {
        return regionMappingMapper.selectAll();
    }

    @Override
    public RegionMappingEntity getRegionSysByRegionCbss(String regionCbss) {
        return regionMappingMapper.getRegionSysByRegionCbss(regionCbss);
    }
}
