package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 店铺对比（A vs B）。
 *
 * 任一门店越权时 forbidden=true，不返回门店数据，且不回退为全部门店。
 */
@Data
public class ReportStoreCompareVO {

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Integer days;

    private Boolean forbidden;

    private String emptyReason;

    private ReportStoreCompareItemVO storeA;

    private ReportStoreCompareItemVO storeB;

    private List<ReportCompareRowVO> rows;

    private List<ReportAnalysisVO> analysis;
}
