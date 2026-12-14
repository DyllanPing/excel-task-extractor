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
public class AlgorithmCountVO {

    @Schema(description = "算法名称")
    private String algorithmName;

    @Schema(description = "报警数量")
    private Integer alarmCount;
}
