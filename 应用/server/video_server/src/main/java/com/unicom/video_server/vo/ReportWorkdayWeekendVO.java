package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 周报工作日 / 周末结构对比。
 */
@Data
public class ReportWorkdayWeekendVO {

    private Integer workdayDailyAvg;

    private Integer weekendDailyAvg;

    /** 周末日均 - 工作日日均 */
    private Integer diff;

    private Double pct;

    private Boolean hasData;
}
