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
public class AlarmStatisticsVO {

    @Schema(description = "今日报警数")
    private Integer todayCount;

    @Schema(description = "今日同比")
    private String todayYoY;

    @Schema(description = "本周报警数")
    private Integer weekCount;

    @Schema(description = "本周同比")
    private String weekYoY;

    @Schema(description = "本月报警数")
    private Integer monthCount;

    @Schema(description = "本月同比")
    private String monthYoY;

    @Schema(description = "本年报警数")
    private Integer yearCount;

    @Schema(description = "本年同比")
    private String yearYoY;
}
