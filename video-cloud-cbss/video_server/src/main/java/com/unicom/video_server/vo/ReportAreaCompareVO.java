package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 区域对比占位。
 *
 * 本期不提供区域级汇总，只返回入口分时客流与依赖说明，placeholder 恒为 true。
 */
@Data
public class ReportAreaCompareVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    private Boolean placeholder;

    private List<Integer> entryHourlyInflow;

    private List<Integer> entryHourlyOutflow;

    private List<String> dependencies;

    private Boolean hasData;

    private String emptyReason;

    private List<ReportAnalysisVO> analysis;
}
