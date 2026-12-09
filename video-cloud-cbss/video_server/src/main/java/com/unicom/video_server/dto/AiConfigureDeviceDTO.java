package com.unicom.video_server.dto;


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
public class AiConfigureDeviceDTO {

    @Schema(description = "区域绘制")
    private AiDeviceConfigDTO aiDeviceConfigDTO;

    //算法code，唯一标识
    @Schema(description = "codeList")
    private List<String> algorithmCodes;

    @Schema(description = "算法布放列表，7天数据")
    private List<AiPlanDTO> aiPlanList;

    @Schema(description = "设备id")
    private String deviceId;

    @Schema(description = "通道id")
    private String channelId;

}
