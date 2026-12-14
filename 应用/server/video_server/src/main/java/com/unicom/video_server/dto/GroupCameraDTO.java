package com.unicom.video_server.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;

@Data
public class GroupCameraDTO {
    private Integer id;
    private Integer groupId;
    private String cameraId;
    private String channelId;
    private String deviceId;
    private Date bindTime;
    private Integer deleteStatus;
    private String online;
    private String regStatus;
    private String name;
    private String ecId;
    private String snapshot;
    private LocalDateTime snapshotTime;
    private String ssid;
    private String psword;
    private String activationPssword;
    private String isActivation;
    private String networkType;
    private String resourceId;
}
