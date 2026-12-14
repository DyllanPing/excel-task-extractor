package com.unicom.video_server.dto;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 手动推送预警 DTO
 */
@Setter
@Getter
public class SupervisorAlarmPushDTO {

    @NotEmpty(message = "预警ID列表不能为空")
    private List<Long> alarmIds;
}
