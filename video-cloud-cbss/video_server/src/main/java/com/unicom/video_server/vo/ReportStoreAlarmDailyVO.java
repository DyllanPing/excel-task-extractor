package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 门店告警日数据（供报表层使用）。
 *
 * 空值语义：某类型无数据时为 null，hasData=false，前端渲染「—」；禁止用 0 冒充。
 */
@Data
public class ReportStoreAlarmDailyVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate statDate;

    private Integer queueAlarmCount;

    private Integer areaAlarmCount;

    private Integer alarmTotal;

    private Integer misreportCount;

    private Boolean hasData;
}
