package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

@Setter
@Getter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class FalseAlarmDTO {

    /**
     * 预警类型
     */
    @Schema(description = "预警类型")
    private Integer algorithmId;
    /**
     * 设备组织
     */
    @Schema(description = "设备组织")
    private String regionId;
    /**
     * 确认误报
     */
    @Schema(description = "确认误报")
    private Integer confirmMisreport;
    /**
     * 预警开始时间
     */
    @Schema(description = "预警开始时间")
    private String startTime;
    /**
     * 预警结束时间
     */
    @Schema(description = "预警结束时间")
    private String endTime;

    /**
     * 当前页数
     */
    @Schema(description = "当前页数", defaultValue = "1")
    private Integer pageNum;
    /**
     * 页面尺寸
     */
    @Schema(description = "页面尺寸", defaultValue = "10")
    private Integer pageSize;

}
