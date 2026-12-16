package com.unicom.video_server.service;

import com.unicom.video_server.vo.*;

import java.util.List;

public interface HomePageService {

    /**
     * 查询摄像头在线、离线、离线率
     *
     * @return DeviceCountVO
     */
    DeviceCountVO queryVideoEquipmentCount();

    /**
     * 获取设备统计数据
     *
     * @return AiCountVO
     */
    List<AlarmCountVO> getAlarmCount();

    /**
     * 获取用户数据包统计数据
     *
     * @return UserResourceVO
     */
    UserResourceVO getUserResourceCount();

    /**
     * 获取市级区域用户数据包统计数据
     *
     * @return RegionUserResourceVO
     */
    List<RegionUserResourceVO> getCityCount();

    /**
     * 每周用户数据包统计数据展示
     *
     * @return WeekUserResourceVO
     */
    List<WeekUserResourceVO> showWeekResourceCount();
    /**
     * 获取区县级区域用户数据包统计数据
     *
     * @return AiCountVO
     */
    List<RegionUserResourceVO> getRegionCount(String regionCode);

}
