package com.unicom.role_right_shiro.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.role_right_shiro.entity.RegionMappingEntity;

import java.util.List;

public interface RegionMappingService extends IService<RegionMappingEntity> {
    /**
     * 获取所有数据
     * @return
     */
    List<RegionMappingEntity> selectAll();

    /**
     * 根据cbss的regionid获取系统regionid
     * @param regionCbss
     * @return
     */
    RegionMappingEntity getRegionSysByRegionCbss(String regionCbss);

}
