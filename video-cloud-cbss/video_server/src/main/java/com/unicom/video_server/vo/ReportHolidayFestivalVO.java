package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 节假日报表中的单个节假日区间。
 */
@Data
public class ReportHolidayFestivalVO {

    private String name;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Integer days;

    private Integer inflowTotal;

    private Integer dailyAvgInflow;

    private Integer alarmTotal;

    /** 较上年同节日日均变化百分比，保留 1 位小数 */
    private Double yoyPct;

    private Boolean hasData;
}
