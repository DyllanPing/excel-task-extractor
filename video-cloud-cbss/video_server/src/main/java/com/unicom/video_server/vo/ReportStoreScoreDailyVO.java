package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 门店评分日快照查询结果（供报表层历史回看读取）。
 *
 * 空值语义：无数据时数值与分级为 null，hasData=false；禁止用 0 冒充。
 */
@Data
public class ReportStoreScoreDailyVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate statDate;

    private Integer ref30;

    private Integer sampleDays30;

    private Integer histPeak;

    private Integer sampleDays90;

    private Integer flowScore;

    private Integer alarmHealthScore;

    private Integer totalScore;

    /** 评分等级编码 good/ok/warn/bad */
    private String scoreGrade;

    /** 评分等级文案 */
    private String scoreGradeName;

    /** 告警等级编码 good/ok/warn/bad */
    private String alarmGrade;

    /** 告警等级文案 */
    private String alarmGradeName;

    private Integer monthTarget;

    private Double monthAchieveRate;

    private String formulaVersion;

    private Boolean hasData;
}
