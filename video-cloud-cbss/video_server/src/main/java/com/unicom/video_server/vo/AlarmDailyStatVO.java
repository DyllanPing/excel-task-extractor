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
public class AlarmDailyStatVO {

    @Schema(description = "统计日期 yyyy-MM-dd")
    private String statDate;

    @Schema(description = "预警总量")
    private Integer totalAlarmCount;

    @Schema(description = "设备数")
    private Integer deviceCount;

    @Schema(description = "各算法报警数")
    private List<AlgorithmCountVO> algorithmCounts;

    @Schema(description = "误报数")
    private Integer misreportCount;

    @Schema(description = "误报率（百分比字符串）")
    private String misreportRate;

    @Schema(description = "环比数据，自定义筛选时为 null")
    private DailyCompareVO compare;
}
