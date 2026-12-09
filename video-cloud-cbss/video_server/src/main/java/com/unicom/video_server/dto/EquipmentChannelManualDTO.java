package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/13
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class EquipmentChannelManualDTO {
    /**
     * 设备地区编码
     */
    @Schema(description = "设备地区编码", required = true)
    private String areaCode;

    @Schema(description = "设备地区名称")
    private String areaName;

    @Schema(description = "行业编码",required = true)
    String hyCode;

    /**
     * 设备国标编号
     */
    @Schema(description = "设备国标编号",required = true)
    private String deviceId;

    /**
     * 设备名称
     */
    @Schema(description = "设备名称", required = true)
    private String name;

    /**
     * 设备类型
     * NRV\ IPS\ 平台
     */
    @Schema(description = "设备类型", required = true)
    private String cameraType;

    /**
     * 资源包主键ID
     */
    @Schema(description = "资源包主键ID", required = false)
    private Long resourcePackageId;

    /**
     * 数据库自增ID
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "数据库自增ID")
    private Long id;

    /**
     * 通道国标编号
     */
    @Schema(description = "通道国标编号集合")
    private String channelId;


    /**
     * MAC地址
     */
    @Schema(description = "MAC地址")
    private String macAddress;






    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private String createTime;

    /**
     * 更新时间
     */
    @Schema(description = "更新时间")
    private String updateTime;

    /**
     * 在线/离线
     * 1在线,0离线，2未注册
     * 默认2未注册
     * 通过定时任务向中台同步状态
     */
    @Schema(description = "在线/离线， 1在线,0离线，2未注册")
    private Integer online;

    /**
     * 设备所绑定的用户ID
     */
    @Schema(description = "设备所绑定的用户ID")
    private Integer userId;


    /**
     * 设备在地图上的具体位置(前端提供)
     */
    @Schema(description = "设备具体位置")
    private String position;

    /**
     * 设备位置经度(前端提供)
     */
    @Schema(description = "设备位置经度")
    private Double longitude;

    /**
     * 设备位置纬度(前端提供)
     */
    @Schema(description = "设备位置纬度")
    private Double latitude;

    /**
     * 在线/离线
     * 1删除,0未删除
     * 默认0未删除
     */
    @Schema(description = "删除状态， 0为未删除，1为已经删除")
    private Integer deleteStatus;

    @Schema(description = "统一社会信用代码")
    private String creditCode;

    /**
     * NVR设备操作类型
     * 0: 新的NVR设备（走原有逻辑）
     * 1: 现有的NVR设备（走新增通道逻辑）
     */
    @Schema(description = "NVR设备操作类型，0-新的NVR设备，1-现有的NVR设备")
    private Integer nvrDeviceType;
}
