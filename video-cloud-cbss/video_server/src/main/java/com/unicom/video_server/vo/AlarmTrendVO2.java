package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AlarmTrendVO2 {

    @Schema(description = "时间维度：day/week/month/year")
    private String dimension;

    @Schema(description = "单位")
    private String unit = "count";

    @Schema(description = "X轴标签")
    private List<String> xAxis;

    @Schema(description = "多系列数据")
    private List<AlarmTrendSeriesVO> series;
}
