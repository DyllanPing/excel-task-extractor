package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 前端分页实体类
 */

@Getter
@Setter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class PageDeviceVO {
    @Schema(description = "是否分享（0关闭，1开启）")
    private Integer shareStatus;
    @Schema(description = "id")
    private String id;

    @Schema(description = "用户id")
    private String userId;

    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "设备序列号")
    private String serialNumber;

    @Schema(description = "通道编号")
    private String channelId;

    @Schema(description = "MAC地址")
    private String macAddress;

    @Schema(description = "设备名称")
    private String name;

    @Schema(description = "设备组织")
    private String deviceDept;

    @Schema(description = "用户账号")
    private String username;

    @Schema(description = "市监局成功推送记录中的企业名称，未推送或缺失时为空")
    private String enterpriseName;

    @Schema(description = "运行状态,0离线,1在线,2未注册")
    private Integer online;

    @Schema(description = "音频是否开启")
    private Boolean audioEnabled;

    @Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private String createTime;

    @Schema(description = "资源包信息")
    private String resource;

    @Schema(description = "区域id")
    private String regionId;

    @Schema(description = "是否有推送包（设备有云存储包且用户有平台推送包）")
    private Boolean pushMclz;

    @Schema(description = "推送状态，设备是否推送到市监局(0:未推送,1:已推送)")
    private Integer mclzPushStatus;
    @Schema(description = "推送状态，设备是否推送到淘宝(0:未推送,1:已推送)")
    private Integer taobaoPushStatus;
    @Schema(description = "推送状态，设备是否推送到美团(0:未推送,1:已推送)")
    private Integer meituanPushStatus;

    @Schema(description = "生产/经营许可证号（市监）")
    private String licNo;

    @Schema(description = "统一社会信用代码（美团）")
    private String creditCode;

    @Schema(description = "统一社会信用代码（淘宝）")
    private String taobaoCreditCode;
}
