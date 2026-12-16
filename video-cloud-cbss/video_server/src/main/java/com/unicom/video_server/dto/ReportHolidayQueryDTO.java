package com.unicom.video_server.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class ReportHolidayQueryDTO {

    @NotNull(message = "门店ID不能为空")
    private Long storeId;

    /** 年份，缺省为当前年份 */
    private Integer year;

    /** holiday / workday，缺省为 holiday */
    private String view;
}
