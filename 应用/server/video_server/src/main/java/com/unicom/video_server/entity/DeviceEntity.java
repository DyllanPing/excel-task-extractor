package com.unicom.video_server.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@TableName(value = "devices")
@Data
public class DeviceEntity {
    
    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "ai检测任务主键")
    private Long id;

    @TableField(value = "device_name")
    private String deviceName;

    @TableField(value = "manufacturer")
    private String manufacturer;

    @TableField(value = "device_type")
    private String deviceType;

    @TableField(value = "serial_number")
    private String serialNumber;

    @TableField(value = "software")
    private String software;

    @TableField(value = "uboot")
    private String uboot;

    @TableField(value = "kernel")
    private String kernel;

    @TableField(value = "hardware")
    private String hardware;

    @TableField(value = "ip_addr")
    private String ipAddr;

    @TableField(value = "channel_id")
    private Integer channelId;

    @TableField(value = "uuid")
    private String uuid;

    @TableField(value = "device_id")
    private String deviceId;

    @TableField(value = "user_name")
    private String userName;

    @TableField(value = "password")
    private String password;

}    
