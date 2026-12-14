package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeviceShareVO {
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long equipmentId;
    private String token;
}
