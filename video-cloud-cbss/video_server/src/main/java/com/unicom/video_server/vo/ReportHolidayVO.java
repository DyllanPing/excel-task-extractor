package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 节假日报表。
 *
 * 节假日与工作日口径来自 report_holiday_config；工作日 = 周一至周五且非法定节假日。
 */
@Data
public class ReportHolidayVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    private String storeName;

    private Integer year;

    /** holiday / workday */
    private String view;

    private Boolean hasData;

    private String emptyReason;

    private Integer holidayDays;

    private Integer workDays;

    private Integer holidayDailyAvgInflow;

    private Integer workdayDailyAvgInflow;

    /** 节假日日均较工作日日均变化百分比，保留 1 位小数 */
    private Double diffRate;

    private String holidayPeakHour;

    private Integer holidayPeakVal;

    private Integer holidayAlarmTotal;

    private Double holidayAlarmDailyAvg;

    private Double workdayAlarmDailyAvg;

    private List<Integer> holidayHourlyInflow;

    private List<Integer> workdayHourlyInflow;

    private List<ReportHolidayFestivalVO> festivals;

    /** 全部节假日日均较上年的变化百分比，保留 1 位小数 */
    private Double compareYoY;

    private List<ReportAnalysisVO> analysis;
}
