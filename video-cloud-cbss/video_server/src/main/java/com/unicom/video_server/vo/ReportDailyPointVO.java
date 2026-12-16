package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 周期报表日序列点；无数据日期数值为 null。
 */
@Data
public class ReportDailyPointVO {

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    /** 周一 … 周日 */
    private String weekday;

    private Boolean isHoliday;

    private Integer inflowTotal;

    private Integer outflowTotal;

    private Integer netFlow;

    private Integer peakVal;

    private String peakHour;

    private Integer queueAlarmCount;

    private Integer areaAlarmCount;

    private Integer alarmTotal;

    private Integer flowScore;

    private Integer alarmHealthScore;

    private Integer totalScore;

    private Boolean hasData;
}
