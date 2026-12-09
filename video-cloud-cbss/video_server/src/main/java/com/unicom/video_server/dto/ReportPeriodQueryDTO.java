package com.unicom.video_server.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class ReportPeriodQueryDTO {

    @NotNull(message = "门店ID不能为空")
    private Long storeId;

    /** day / week / month / year */
    @NotBlank(message = "报表周期不能为空")
    private String period;

    /** 周期锚点日期：日报=当天，周报=所在周任意一天，月报=所在月任意一天，年报=所在年任意一天；缺省为今天 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;
}
