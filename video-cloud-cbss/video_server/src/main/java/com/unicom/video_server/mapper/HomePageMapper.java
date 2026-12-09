package com.unicom.video_server.mapper;

import com.unicom.video_server.vo.RegionUserResourceVO;
import com.unicom.video_server.vo.UserResourceVO;
import com.unicom.video_server.vo.WeekUserResourceVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HomePageMapper {


    /**
     * 获取统计数据
     *
     * @return UserResourceVO
     */
    UserResourceVO getUserResourceCount();

    /**
     * 按地市获取统计数据
     *
     * @param regionId 当前城市id（sys_user.region_id）
     * @return UserResourceVO
     */
    UserResourceVO getUserResourceCountByRegion(@Param("regionId") String regionId);

    /**
     * 获取市级区域统计数据
     *
     * @return List<RegionUserResourceVO>
     */
    List<RegionUserResourceVO> getRegionUserResourceCount(@Param("list") List<String> regionId);


    /**
     * 插入每周统计数据
     */
    void insertWeekUserResource(@Param("date") String date);

    /**
     * 每周统计数据展示
     *
     * @return WeekUserResourceVO
     */
    List<WeekUserResourceVO> showWeekUserResourceCount();

    /**
     * 按地市每周统计数据展示（取最近10天，按 su.region_id 过滤）
     *
     * @param regionId 当前城市id（sys_user.region_id）
     * @return WeekUserResourceVO
     */
    List<WeekUserResourceVO> showWeekUserResourceCountByRegion(@Param("regionId") String regionId);

    /**
     * 获取区县级区域统计数据
     *
     * @return List<RegionUserResourceVO>
     */
    List<RegionUserResourceVO> getCountryRegionUserResourceCount(@Param("regionId") String regionId);

    /**
     * 获取区县级统计数据
     *
     * @return UserResourceVO
     */
    UserResourceVO getCountryUserResourceCount(@Param("regionId") String regionId);

    UserResourceVO getUserResourceCountByCounty(@Param("regionId") String regionId);

    List<WeekUserResourceVO> showWeekUserResourceCountByCounty(@Param("regionId") String regionId);
}
