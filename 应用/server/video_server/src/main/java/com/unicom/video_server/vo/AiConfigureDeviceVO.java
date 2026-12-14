package com.unicom.video_server.vo;


import com.unicom.video_server.dto.AiPlanDTO;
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
public class AiConfigureDeviceVO {

    private Long equipmentId;

    private Long algorithmId;

    @Schema(description = "区域绘制")
    private String points;

    @Schema(description = "间隔时间")
    private Integer frequency;

    @Schema(description = "算法布放列表，7天数据")
    private List<AiPlanDTO> aiPlanList;
}
