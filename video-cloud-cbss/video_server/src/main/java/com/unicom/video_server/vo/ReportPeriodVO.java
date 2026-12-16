package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 周期报表（日/周/月/年）。
 *
 * 完整周期返回：缺失日期或月份为 null；无数据数值为 null，前端渲染「—」。
 */
@Data
public class ReportPeriodVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    private String storeName;

    /** day / week / month / year */
    private String period;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Boolean hasData;

    private String emptyReason;

    private Integer inflowTotal;

    private Integer outflowTotal;

    private Integer netFlow;

    private Integer peakVal;

    private String peakHour;

    private Integer inflowDailyAvg;

    private Integer dataDays;

    private Integer queueAlarmCount;

    private Integer areaAlarmCount;

    private Integer alarmTotal;

    /** 告警日均，保留 1 位小数 */
    private Double alarmPeriodDailyAvg;

    private Integer alarmValidDays;

    private Integer flowScore;

    private Integer alarmHealthScore;

    private Integer totalScore;

    private String scoreGrade;

    private String scoreGradeLevel;

    private String alarmGrade;

    private String alarmGradeLevel;

    private Integer ref30;

    private Integer histPeak;

    private Integer monthTarget;

    /** 月度目标达成率（百分数，1 位小数） */
    private Double monthAchieveRate;

    private Integer sampleDays30;

    private Integer sampleDays90;

    private ReportCompareVO compare;

    private List<Integer> hourlyInflow;

    private List<Integer> hourlyOutflow;

    private List<ReportDailyPointVO> dailySeries;

    private List<ReportMonthlyPointVO> monthlySeries;

    private ReportWorkdayWeekendVO workdayWeekend;

    private ReportSegmentRhythmVO segmentRhythm;

    private List<ReportQuarterVO> quarterCompare;

    private List<ReportAnalysisVO> analysis;
}
