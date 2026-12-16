package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceDTO {
    private Long parentId;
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
    private Integer online;
    @Schema(description = "最后心跳时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date keepAliveTime;
    private String type;
    private Boolean isMeituan;
    private String creditCode;
    private String deviceDesc;
    @Schema(description = "音频是否开启")
    private Boolean audioEnabled;

}
