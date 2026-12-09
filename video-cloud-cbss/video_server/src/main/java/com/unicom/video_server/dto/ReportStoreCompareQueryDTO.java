package com.unicom.video_server.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class ReportStoreCompareQueryDTO {

    @NotNull(message = "门店A不能为空")
    private Long storeAId;

    @NotNull(message = "门店B不能为空")
    private Long storeBId;

    /** 缺省为最近 31 天（含结束日） */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
}
