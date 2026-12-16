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
public class AlarmTrendSeriesVO {

    @Schema(description = "算法ID")
    private Integer algorithmId;

    @Schema(description = "算法名称")
    private String algorithmName;

    @Schema(description = "数据点")
    private List<Integer> data;
}
