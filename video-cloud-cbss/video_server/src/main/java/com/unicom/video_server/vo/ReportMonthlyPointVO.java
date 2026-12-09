package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 年报月序列点；无数据月份数值为 null。
 */
@Data
public class ReportMonthlyPointVO {

    /** 1–12 */
    private Integer month;

    private Integer inflowTotal;

    private Integer outflowTotal;

    private Integer peakVal;

    private Integer alarmTotal;

    private Integer totalScore;

    private Integer dataDays;

    private Boolean hasData;
}
