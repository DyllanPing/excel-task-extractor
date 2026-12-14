package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ScreenConfigVO {

    @Schema(description = "视频个数: 1/4/9/16")
    private Integer videoGridCount;

    @Schema(description = "是否轮询: 0-否, 1-是")
    private Integer pollingEnabled;

    @Schema(description = "轮询间隔（秒），来自 sys_user.pollingTime")
    private Long pollingTime;
}
