package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.dto.HumanCountResponseDTO;
import com.unicom.video_server.dto.OverlineStatQueryRequestDTO;
import com.unicom.video_server.entity.TrafficDeviceHourlyEntity;

public interface TrafficDeviceHourlyService extends IService<TrafficDeviceHourlyEntity> {

    HumanCountResponseDTO queryOverlineStat(OverlineStatQueryRequestDTO queryRequest);
}
