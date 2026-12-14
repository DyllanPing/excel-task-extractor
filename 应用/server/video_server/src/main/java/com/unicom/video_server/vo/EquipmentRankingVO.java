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
public class EquipmentRankingVO {

    @Schema(description = "排名")
    private Integer rank;

    @Schema(description = "设备ID")
    private String equipmentId;

    @Schema(description = "设备名称")
    private String equipmentName;

    @Schema(description = "报警数量")
    private Integer alarmCount;

    @Schema(description = "区域名称")
    private String regionName;
}
