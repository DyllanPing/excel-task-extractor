package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class BindableDeviceVO {
    @Schema(description = "设备主键ID")
    private String equipmentId;

    @Schema(description = "设备名称")
    private String deviceName;

    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "通道编号")
    private String channelId;

    @Schema(description = "绑定状态：0-未绑定，1-已绑定其他资源包")
    private Integer bindStatus;

    @Schema(description = "已绑定的资源包ID（如果已绑定）")
    private Long boundResourceId;

    @Schema(description = "已绑定的资源包云存天数（如果已绑定）")
    private Integer boundCloudRecordDays;
}
