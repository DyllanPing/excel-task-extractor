package com.unicom.video_server.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 管理员/地市视角 AI 预警分页查询 DTO
 */
@Setter
@Getter
@Accessors(chain = true)
public class SupervisorAlarmQueryDTO {

    private String regionId;

    private String equipmentName;

    private Integer algorithmId;

    private Integer pushStatus;

    private String startTime;

    private String endTime;

    private List<Integer> alarmStatus;

    private Integer pageNum = 1;

    private Integer pageSize = 10;
}
