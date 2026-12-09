package com.unicom.video_server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.unicom.video_server.entity.TrafficDeviceHourlyEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TrafficDeviceHourlyMapper extends BaseMapper<TrafficDeviceHourlyEntity> {

    /**
     * 根据条件查询流量记录
     */
    @Select("SELECT * FROM traffic_device_hourly " +
            "WHERE device_id = #{deviceId} " +
            "AND start_time BETWEEN #{beginTime} AND #{endTime} " +
            "ORDER BY start_time ASC")
    List<TrafficDeviceHourlyEntity> selectByCondition(
            @Param("deviceId") String deviceId,
            @Param("beginTime") LocalDateTime beginTime,
            @Param("endTime") LocalDateTime endTime
    );
}
