package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;

@Data
public class PageUserResourceDeviceVo {
    @Schema(description = "设备名称")
    private String deviceName;

    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "通道编号")
    private String channelId;

    @Schema(description = "组织")
    private String deviceDept;

    @Schema(description = "设备主键ID")
    private String equipmentId;

    @Schema(description = "设备名称（冗余字段）")
    private String equipmentName;

    @Schema(description = "资源包使用量（当前设备启用的算法配置数量）")
    private Integer resourceUseCount;

    @Schema(description = "绑定时间")
    private LocalDateTime bindTime;

    @Schema(description = "推送时间")
    private Date pushTime;

    @Schema(description = "推送类型：0-非推送包，1-市监局，2-美团，3-淘宝闪购，4-京东")
    private String pushType;
}
