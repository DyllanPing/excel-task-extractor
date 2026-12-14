package com.unicom.video_server.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Data
public class PollingDTO {
    private List<String> cameraId;
    private Long pollingTime;
}
