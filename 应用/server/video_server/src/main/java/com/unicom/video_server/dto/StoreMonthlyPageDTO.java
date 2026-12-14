package com.unicom.video_server.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;
import javax.validation.constraints.Pattern;

@Data
@EqualsAndHashCode(callSuper = true)
public class StoreMonthlyPageDTO extends BasePageDTO {
    @Pattern(regexp = "[0-9]{4}-(0[1-9]|1[0-2])", message = "月份格式应为yyyy-MM")
    private String month;
    private Long storeId;
    /** 时间范围：month（本月）、week（本周）、today（今天）、all（全部时间）。为空时使用 month。 */
    private String dateRange;
}
