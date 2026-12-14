package com.unicom.video_server.dto;

import lombok.Data;

@Data
public class SetVideoStatusDTO {
    private String outChannel;
    private String supplyId;
    private String deviceSn;
    private String deviceStatus;
    private Long statusChangeTime;
    private String deviceStatusChangeReason;
}
