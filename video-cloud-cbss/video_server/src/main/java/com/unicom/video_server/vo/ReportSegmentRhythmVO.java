package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 月报旬度节奏：上旬（1–10 日）与下旬（21 日至月末）日均对比。
 */
@Data
public class ReportSegmentRhythmVO {

    private Integer firstDecadeDailyAvg;

    private Integer lastDecadeDailyAvg;

    private Double pct;

    /** 后段走强 / 前段更强 */
    private String direction;

    private Boolean hasData;
}
