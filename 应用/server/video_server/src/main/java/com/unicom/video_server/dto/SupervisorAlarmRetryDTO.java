package com.unicom.video_server.dto;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 重新推送/重新同步删除 DTO
 */
@Setter
@Getter
public class SupervisorAlarmRetryDTO {

    @NotNull(message = "预警ID不能为空")
    private Long alarmId;
}
