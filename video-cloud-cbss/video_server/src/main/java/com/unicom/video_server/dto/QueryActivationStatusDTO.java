package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 查询设备激活状态请求DTO
 * <p>
 * 用于查询设备的激活状态，支持通过设备ID、通道ID或MAC地址进行查询
 * </p>
 *
 * @author
 */
@Getter
@Setter
@Schema(description = "查询设备激活状态请求")
public class QueryActivationStatusDTO {
    
    @Schema(description = "设备ID（deviceId）", example = "34020000001320000001")
    private String deviceId;
    
    @Schema(description = "通道ID（channelId）", example = "34020000001320000001")
    private String channelId;
    
    @Schema(description = "MAC地址", example = "00:11:22:33:44:55")
    private String macAddress;
}
