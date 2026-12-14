package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 周期比对：当前周期与上一同类型周期（或去年同期）的客流/告警差异。
 *
 * inflowDiff = 当前 - 基期；inflowPct 为百分数，保留 1 位小数，基期为 0 或空时为 null。
 */
@Data
public class ReportCompareVO {

    /** day / week / month / year / yoy */
    private String type;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Integer inflowTotal;

    private Integer alarmTotal;

    private Integer inflowDiff;

    private Double inflowPct;

    private Integer alarmDiff;

    private Boolean hasData;
}
