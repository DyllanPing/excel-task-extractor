package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门店评分日快照（T+1 计算自门店客流日汇总与门店告警日汇总）。
 *
 * 空值语义：参考值与评分依赖为空时对应字段保持 null，是否有效由 hasData 标识，禁止用 0 冒充。
 */
@Data
@TableName("report_store_score_daily")
public class ReportStoreScoreDailyEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    private LocalDate statDate;

    /** 近 30 天日均进入，窗口 [statDate-30, statDate-1] */
    private Integer ref30;

    /** ref30 实际样本天数 */
    private Integer sampleDays30;

    /** 近 90 天单小时进入最大值，窗口 [statDate-90, statDate-1] */
    private Integer histPeak;

    /** histPeak 实际样本天数 */
    private Integer sampleDays90;

    private Integer flowScore;

    private Integer alarmHealthScore;

    private Integer totalScore;

    /** 评分等级编码：good/ok/warn/bad */
    private String scoreGrade;

    /** 评分等级文案：良好/达标/偏低/偏弱 */
    private String scoreGradeName;

    /** 告警等级编码：good/ok/warn/bad */
    private String alarmGrade;

    /** 告警等级文案：良好/达标/偏多/偏多需关注 */
    private String alarmGradeName;

    /** 月度目标 = 当月 1 日 ref30 × 当月天数 */
    private Integer monthTarget;

    /** 月度达成率（%），保留 1 位小数 */
    private Double monthAchieveRate;

    private String formulaVersion;

    /** 1 有数据，0 无数据 */
    private Integer hasData;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
