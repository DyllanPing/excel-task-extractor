package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 报表总览。
 *
 * 空值语义：无数据的数值为 null，前端渲染「—」，不得用 0 冒充。
 */
@Data
public class ReportOverviewVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    private String storeName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    private String weekday;

    private Boolean isHoliday;

    private Boolean hasData;

    private String emptyReason;

    private Integer flowScore;

    private Integer alarmHealthScore;

    private Integer totalScore;

    private String scoreGrade;

    private String scoreGradeLevel;

    private String alarmGrade;

    private String alarmGradeLevel;

    private Integer todayInflow;

    private Integer todayOutflow;

    private Integer netFlow;

    private Integer peakVal;

    /** HH:00 */
    private String peakHour;

    private Integer lastHourInflow;

    private Integer todayAlarmTotal;

    private Integer queueAlarmCount;

    private Integer areaAlarmCount;

    private Integer ref30;

    private Integer histPeak;

    private Integer sampleDays30;

    private Integer sampleDays90;

    private Integer compareInflowDiff;

    private Double compareInflowPct;

    private List<ReportRealtimeDynamicVO> realtimeDynamics;

    private List<ReportAnalysisVO> analysis;
}
