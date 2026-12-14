package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class StoreDeviceVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "设备ID")
    private Long equipmentId;

    @Schema(description = "设备名称")
    private String equipmentName;

    @Schema(description = "设备状态: 0-离线 1-在线 2-未注册")
    private Integer online;

    @Schema(description = "设备ID(国标编码)")
    private String deviceId;

    @Schema(description = "是否已被其他门店占用")
    private Boolean occupied;

    @Schema(description = "占用门店名称")
    private String occupiedStoreName;
}
