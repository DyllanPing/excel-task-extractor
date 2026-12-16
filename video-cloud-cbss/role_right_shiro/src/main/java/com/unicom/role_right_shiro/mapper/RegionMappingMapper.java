package com.unicom.role_right_shiro.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.entity.RegionMappingEntity;
import com.unicom.role_right_shiro.vo.RegionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RegionMappingMapper extends BaseMapper<RegionMappingEntity> {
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
