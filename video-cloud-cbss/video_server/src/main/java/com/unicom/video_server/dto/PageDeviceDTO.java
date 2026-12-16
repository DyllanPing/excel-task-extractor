package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;


@Setter
@Getter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class PageDeviceDTO {

    /**
     * 区域id
     */
    @Schema(description = "区域id")
    private String regionId;
    /**
     * 用户id
     */
    @Schema(description = "用户id")
    private Long userId;
    /**
     * 设备编号
     */
    @Schema(description = "设备编号")
    private String deviceId;
    /**
     * 通道编号
     */
    @Schema(description = "通道编号")
    private String channelId;
    /**
     * MAC地址
     */
    @Schema(description = "MAC地址")
    private String macAddress;
    /**
     * 宽带号
     */
    @Schema(description = "宽带号")
    private String serialNumber;
    /**
     * 用户账号
     */
    @Schema(description = "用户账号")
    private String username;
    /**
     * 设备状态
     */
    @Schema(description = "设备状态 0离线,1在线,2未注册")
    private Integer online;

    /**
     * 资源包信息
     */
    @Schema(description = "资源包信息")
    private String resource;

    @Schema(description = "产品类型ID集合，允许0（7天云存储），非空时优先于resource")
    @javax.validation.constraints.Size(max = 100, message = "产品类型最多选择100项")
    private java.util.List<@javax.validation.constraints.NotNull @javax.validation.constraints.PositiveOrZero Integer> resourceTypeIds;
    /**
     * 当前页数
     */
    @Schema(description = "当前页数", defaultValue = "1")
    private Integer pageNum;
    /**
     * 页面尺寸
     */
    @Schema(description = "页面尺寸", defaultValue = "10")
    private Integer pageSize;

}
