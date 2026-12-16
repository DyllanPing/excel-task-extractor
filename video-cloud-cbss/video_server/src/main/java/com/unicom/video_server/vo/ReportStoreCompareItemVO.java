package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

/**
 * 店铺对比中的单店结果。
 */
@Data
public class ReportStoreCompareItemVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    private String storeName;

    private Integer totalScore;

    private Integer flowScore;

    private Integer alarmHealthScore;

    private String scoreGrade;

    private Integer inflowTotal;

    private Integer outflowTotal;

    private Integer netFlow;

    private Integer peakVal;

    private String peakHour;

    private Integer queueAlarmCount;

    private Integer areaAlarmCount;

    private Integer alarmTotal;

    private Integer yoyInflowTotal;

    private Double yoyPct;

    private Boolean hasData;
}
