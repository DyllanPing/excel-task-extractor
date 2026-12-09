package com.unicom.role_right_shiro.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.vo.RegionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RegionMapper extends BaseMapper<RegionEntity> {
    List<RegionVO> selectAll();


    String getIdByCode(String code);

    List<RegionVO> selectUserByRegion(@Param("regionId") String regionId);

    /**
     * 按多个区域 id 查询该区域下的用户（用于 4301/430100 双格式匹配，避免漏查）
     *
     * @param regionIds 区域 id 列表，通常来自 {@link com.unicom.role_right_shiro.service.RegionService#getRegionIdVariantsForMatch}
     */
    List<RegionVO> selectUserByRegionIds(@Param("regionIds") List<String> regionIds);

    List<RegionVO> getChildren(@Param("regionId") String regionId);

    /**
     * 根据地区编码获取地区名称
     * @param areaCode 地区编码
     * @return 区域名称
     */
    String getAreaByCode(String areaCode);
}
