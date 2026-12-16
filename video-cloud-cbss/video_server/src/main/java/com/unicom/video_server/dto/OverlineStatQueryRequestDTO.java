package com.unicom.video_server.dto;


import lombok.Data;

@Data
public class OverlineStatQueryRequestDTO {
    private String channelId;
    private int tableType;       // 报表类型（0-日报表，1-周报表等）
    private int enterDirection;  // 进入方向（0-顺时针，1-逆时针）
    private long beginTime;      // Unix时间戳（UTC秒数）
    private int timeFlag = 1;    // 默认UTC标记位
}
