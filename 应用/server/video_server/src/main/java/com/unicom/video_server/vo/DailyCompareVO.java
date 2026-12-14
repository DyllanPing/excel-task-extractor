package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DailyCompareVO {

    @Schema(description = "预警总量增减")
    private Integer totalAlarmChange;

    @Schema(description = "预警总量增减率")
    private String totalAlarmRate;

    @Schema(description = "设备数增减")
    private Integer deviceChange;

    @Schema(description = "设备数增减率")
    private String deviceRate;

    @Schema(description = "误报数增减")
    private Integer misreportChange;

    @Schema(description = "误报数增减率")
    private String misreportRateChange;
}
