package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

// 定义具体类（DTO）
@Data
public class GroupDeviceDTO {
    private Long id;
    private String name;
    private Date createTime;
    private String deviceId;
    private String deviceName;
    private Integer online;
    private String ecId;
    private String channelId;
    private String resourceId;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date keepAliveTime;
    private String ecDeviceId;
    private Boolean deleteStatus;
    private Integer permissionLevel;
    private Boolean isMeituan;
    private String creditCode;
    private String taobaoCreditCode;
    private String deviceDesc;
    private Boolean audioEnabled;
}
