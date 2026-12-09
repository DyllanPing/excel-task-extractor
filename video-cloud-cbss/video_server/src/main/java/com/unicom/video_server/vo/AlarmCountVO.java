package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AlarmCountVO {

    /**
     * 告警类型
     */
    @Schema(description = "告警类型")
    private String alarmName;

    /**
     * 告警数量
     */
    @Schema(description = "告警数量")
    private Integer alarmCount;

    /**
     * 告警占比
     */
    @Schema(description = "告警占比")
    private BigDecimal alarmRate;

    /**
     * 告警总数
     */
    @Schema(description = "告警数量")
    private Integer alarmTotal;
}
