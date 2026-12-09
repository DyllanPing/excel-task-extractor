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
public class DeviceStatusVO {

    @Schema(description = "是否开启AI")
    private Boolean aiEnabled;

    @Schema(description = "设备ID")
    private String deviceId;

    @Schema(description = "通道ID")
    private String channelId;

    @Schema(description = "映射ID（平台通道ID）")
    private String mappingId;

    @Schema(description = "许可证号")
    private String licNo;

    @Schema(description = "推送时间")
    private String pushTime;

    @Schema(description = "推送用户（手机号）")
    private String pushUser;

    @Schema(description = "推送名称（设备名称）")
    private String pushName;

    @Schema(description = "在线状态（0离线,1在线,2未注册）")
    private Integer onlineStatus;

    @Schema(description = "企业名称")
    private String enterpriseName;

    @Schema(description = "推送状态（0未推送,1已推送）")
    private Integer pushStatus;

    @Schema(description = "行政区域编码")
    private String regionCode;
}