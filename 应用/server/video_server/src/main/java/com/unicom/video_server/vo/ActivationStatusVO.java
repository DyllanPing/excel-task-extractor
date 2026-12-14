package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 设备激活状态响应VO
 * <p>
 * 返回设备的激活状态信息，包括设备ID、通道ID、MAC地址和激活状态
 * </p>
 *
 * @author
 */
@Getter
@Setter
@Schema(description = "设备激活状态响应")
public class ActivationStatusVO {
    
    @Schema(description = "设备ID")
    private String deviceId;
    
    @Schema(description = "通道ID")
    private String channelId;
    
    @Schema(description = "MAC地址")
    private String macAddress;
    
    @Schema(description = "激活状态（0：未激活，1：已激活）", example = "1")
    private String isActivation;
    
    @Schema(description = "设备是否存在", example = "true")
    private Boolean exists;
}
