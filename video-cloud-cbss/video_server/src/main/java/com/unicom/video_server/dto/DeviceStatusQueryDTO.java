package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DeviceStatusQueryDTO {

    @Schema(description = "是否开启AI")
    private Boolean aiEnabled;

    @Schema(description = "推送起始时间 yyyy-MM-dd HH:mm:ss")
    private String pushTimeStart;

    @Schema(description = "推送结束时间 yyyy-MM-dd HH:mm:ss")
    private String pushTimeEnd;

    @Schema(description = "设备/通道编号")
    private String deviceOrChannelId;

    @Schema(description = "许可证号")
    private String licNo;

    @Schema(description = "行政区域编码")
    private String areaCode;

    @Schema(description = "行政区域名称")
    private String areaName;
}