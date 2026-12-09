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
public class AlarmTrendVO {

    @Schema(description = "时间标签")
    private String timeLabel;

    @Schema(description = "报警数量")
    private Integer count;
}
