package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 年报季度对比。
 */
@Data
public class ReportQuarterVO {

    /** Q1–Q4 */
    private String quarter;

    private Integer inflowTotal;

    private Integer outflowTotal;

    private Integer dataDays;

    private Integer totalScore;

    private Boolean hasData;
}
