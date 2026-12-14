package com.unicom.video_server.vo;

import com.alibaba.fastjson.annotation.JSONField;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/16
 */


@Getter
@Setter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class EquipmentCameraInfoVO {
    @Schema(description = "是否分享（0关闭，1开启）")
    private Integer shareStatus;
    @Schema(description = "id")
    private String id;

    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "设备MAC地址")
    private String macAddress;

    @Schema(description = "设备名称")
    private String name;

    @Schema(description = "运行状态,0离线,1在线,2未注册,4已获取配置(未注册+已获取配置)")
    private String online;

    @Schema(description = "音频是否开启")
    private Boolean audioEnabled;

    @Schema(description = "算法资源包ID")
    private String resourceId;

    @Schema(description = "云存天数")
    private String cloudRecordSaveDays;

    @Schema(description = "云存名称")
    private String cloudRecordType;

    @Schema(description = "算法场景名称")
    private String algorithmSceneName;

    @Schema(description = "行政区域编码")
    private String areaCode;

    @Schema(description = "行政区域名称")
    private String areaName;

    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "保活时间（若状态为离线，则为最后离线时间）")
    private LocalDateTime keepaliveTime;

    @Schema(description = "通道编码")
    private String channelId;

    @Schema(description = "通道编号（排序）")
    private Integer channelSort;

    @Schema(description = "是否推送到美团")
    private Boolean isMeituan;

    @Schema(description = "统一社会信用代码(美团)")
    private String creditCode;

    @Schema(description = "淘宝信用代码")
    private String taobaoCreditCode;

    @Schema(description = "设备描述")
    private String deviceDesc;

    @Schema(description = "是否为美团的资源包")
    private Boolean meiTuan;


    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "绑定时间")
    private LocalDateTime bindTime;

    @Schema(description = "是否超过5天")
    private Boolean isOverTime;

    @Schema(description = "接入方式")
    private String accessMethod;

    @Schema(description = "SIP服务参数（仅手动国标配置时返回）")
    private SipConfigVO sipConfig;

    @Schema(description = "是否为明厨场景的资源包（可以推送到市监局）")
    private Boolean pushMclz;

    @Schema(description = "推送状态，设备是否推送(0:未推送,1:已推送)")
    private Integer pushStatus;

    @Schema(description = "推送美团的资源包ID")
    private String meituanResourceId;

    @Schema(description = "推送市监局的资源包ID")
    private String cityBureauResourceId;

    @Schema(description = "推送淘宝的资源包ID")
    private String taobaoFlashResourceId;
    //reminder
    @Schema(description = "是否不再提醒, 0:不提醒,1:提醒")
    private Boolean reminder;
//    @Override
//    public String toString() {
//        return "EquipmentCameraInfoVO{" +
//                "id=" + id +
//                ", deviceId='" + deviceId + '\'' +
//                ", name='" + name + '\'' +
//                ", online='" + online + '\'' +
//                ", resourceId=" + resourceId +
//                ", cloudRecordSaveDays='" + cloudRecordSaveDays + '\'' +
//                ", algorithmSceneName='" + algorithmSceneName + '\'' +
//                ", areaCode='" + areaCode + '\'' +
//                ", areaName='" + areaName + '\'' +
//                ", keepaliveTime='" + keepaliveTime + '\'' +
//                ", channelId='" + channelId + '\'' +
//                '}';
//    }

}
