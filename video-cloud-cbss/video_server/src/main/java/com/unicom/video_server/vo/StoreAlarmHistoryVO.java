package com.unicom.video_server.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 历史告警按日聚合结果（来自 ai_alarm_daily_stat，内部查询模型）。
 */
@Data
public class StoreAlarmHistoryVO {

    private LocalDate statDate;

    private Integer queueAlarmCount;

    private Integer areaAlarmCount;

    private Integer misreportCount;
}
