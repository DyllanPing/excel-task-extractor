package com.unicom.video_server.entity;

import com.alibaba.fastjson.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.unicom.video_server.enums.PlatformEnum;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.Date;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "equipment_camera")
public class EquipmentCameraEntity {
    @Schema(description = "是否开启设备分享（0关闭，1开启）")
    @TableField(insertStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.NEVER,
            updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.NEVER)
    private Integer shareStatus;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @TableField(select = false, insertStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.NEVER,
            updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.NEVER)
    @com.alibaba.fastjson.annotation.JSONField(serialize = false, deserialize = false)
    @com.alibaba.fastjson2.annotation.JSONField(serialize = false, deserialize = false)
    private String shareToken;

    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "设备主键ID")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @Schema(description = "设备名称")
    private String name;

    @Schema(description = "资源包主键ID")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long resourceId;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "设备ID")
    private String deviceId;

    @Schema(description = "通道ID")
    private String channelId;

    /**
     * MAC地址
     */
    @Schema(description = "MAC地址")
    private String macAddress;

    @Schema(description = "设备状态（0离线,1在线,2未注册）")
    private Integer online;

    @Schema(description = "音频是否开启（0关闭，1开启）")
    private Boolean audioEnabled;

    /**
     * 1.ai商企视界
     * 2.ai视界
     * 3.明厨亮灶
     * {@link PlatformEnum}
     */
    private Integer platformId;

    @Schema(description = "删除状态（0：未删除 1：已删除）")
    private Boolean deleteStatus;

    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "保活时间（若状态为离线，则为最后离线时间）")
    private LocalDateTime keepaliveTime;

    @Schema(description = "设备类型")
    private String type;

    @Schema(description = "行业编码")
    private String industryCode;

    @Schema(description = "接入方式")
    private String accessMethod;
    @Schema(description = "排序")
    private Integer channelSort;
    @Schema(description = "设备地区编码")
    private String areaCode;
    @Schema(description = "设备地区名称")
    private String areaName;

    @Schema(description = "是否开启云存")
    private Boolean isSyncCloud;

//    @Schema(description = "是否开启云存")
//    @TableField(exist = false)
//    private String resourceIdString;

    @Schema(description = "摄像头本地sip端口")
    private String localPort;


    @Schema(description = "注册状态（0未发起请求,1获取到配置）")
    private Integer regStatus;

    @Schema(description = "快照")
    private String snapshot;

    @Schema(description = "快照时间")
    private LocalDateTime snapshotTime;

    @Schema(description = "是否同步云存")
    private Boolean isMeituan;

    @Schema(description = "统一社会信用代码(美团)")
    private String creditCode;

    @Schema(description = "淘宝信用代码")
    private String taobaoCreditCode;

    @Schema(description = "设备描述")
    private String deviceDesc;

    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "绑定时间")
    private LocalDateTime bindTime;

    @TableField(exist = false)
    @Schema(description = "是否超时")
    private Boolean isOverTime;

    @Schema(description = "视频编码格式")
    private String videoFormat;

    @Schema(description = "wifi账号(SSID)，支持emoji表情，长度1-32字节")
    private String ssid;

    @Schema(description = "wifi密码，长度8-64字符")
    private String psword;

    @Schema(description = "激活密码")
    private String activationPssword;

    @Schema(description = "是否获取过激活密码")
    private String isActivation;

    @Schema(description = "接入方式")
    private String networkType;

    @ApiModelProperty(value = "推送状态", notes = "设备是否推送(0:未推送,1:已推送)")
    private Integer pushStatus;

    @ApiModelProperty("设备推送时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date pushTime;

    @Schema(description = "历史资源包主键ID")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long historyResourceId;

    @Schema(description = "是否不再提醒, 0:不提醒,1:提醒")
    private Boolean reminder;

    @Schema(description = "是否推送到淘宝")
    private Boolean isTaobao;

    @Schema(description = "0关闭画面翻转，1开启画面翻转")
    private Integer videoAngle;
}
