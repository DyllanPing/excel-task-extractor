package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * 前端分页实体类
 */

@Getter
@Setter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class EquipmentCameraVO {
    @Schema(description = "是否分享（0关闭，1开启）")
    private Integer shareStatus;
    @Schema(description = "id")
    private String id;

    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "通道编号")
    private String channelId;

    @Schema(description = "资源包id")
    private String resourceId;

    @Schema(description = "设备名称")
    private String name;

    @Schema(description = "运行状态,0离线,1在线,2未注册")
    private String online;

    @Schema(description = "音频是否开启")
    private Boolean audioEnabled;

    @Schema(description = "最后心跳时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date keepAliveTime;

    @Schema(description = "云存天数")
    private int cloudRecordDays;

    @Schema(description = "场景信息")
    private String scene;

    @Schema(description = "注册状态,0未获取配置,1注册中")
    private String regStatus;

    @Schema(description = "快照")
    private String snapshot;

    @Schema(description = "快照时间")
    private LocalDateTime snapshotTime;

    @Schema(description = "wifi账号(SSID)，支持emoji表情，长度1-32字节")
    private String ssid;

    @Schema(description = "wifi密码，长度8-64字符")
    private String psword;

    @Schema(description = "激活密码")
    private String activationPssword;
}
