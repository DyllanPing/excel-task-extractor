package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class InspectionHomeStatsVO {

    @Schema(description = "今日巡店次数")
    private Integer todayCount;

    @Schema(description = "今日平均得分")
    private Integer todayAvgScore;

    @Schema(description = "今日问题数")
    private Integer todayProblemCount;

    @Schema(description = "最近5条记录")
    private java.util.List<InspectionRecordVO> recentRecords;
}
