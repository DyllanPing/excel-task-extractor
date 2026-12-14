package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 门店客流日汇总查询结果。
 *
 * 空值语义：无数据时数值为 null，hasData=false，前端渲染「—」；禁止用 0 冒充。
 * 逐小时数组固定长度 24，无数据位为 null。
 */
@Data
public class ReportTrafficDailyVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    /** 单日序列日期；聚合查询结果为 null */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate statDate;

    private Integer inflowTotal;

    private Integer outflowTotal;

    /** 净客流，有符号整数，可为负 */
    private Integer netFlow;

    private Integer peakVal;

    /** 峰值小时起点，格式 HH:00 */
    private String peakHour;

    private List<Integer> hourlyInflow;

    private List<Integer> hourlyOutflow;

    private Boolean hasData;

    /** 无数据原因：历史数据未接入 / 无数据 / 超出可查询范围 / 查询日期晚于今天 */
    private String emptyReason;
}
