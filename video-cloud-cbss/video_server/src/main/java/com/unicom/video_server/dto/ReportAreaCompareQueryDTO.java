package com.unicom.video_server.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class ReportAreaCompareQueryDTO {

    @NotNull(message = "门店ID不能为空")
    private Long storeId;

    /** 查询日期，缺省为今天 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;
}
