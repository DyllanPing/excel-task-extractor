package com.unicom.video_server.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * @auth yangmao
 * @date 2024/8/22 9:08
 * @description
 */

@Getter
@Setter
public class CloudRecordVO {
    private String startTime;

    private String endTime;

    private String recordUrl;
}
