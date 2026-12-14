package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("traffic_device_hourly")
public class TrafficDeviceHourlyEntity {
    @TableId
    private String deviceId;         // 设备ID
    private Date startTime;          // 开始时间
    private Date endTime;            // 结束时间
    private Integer inflow;          // 流入人数
    private Integer outflow;         // 流出人数
}
