package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class DeviceCountVO {
    /**
     * 总数
     */
    @Schema(description = "总数")
    private int count;

    /**
     * 在线数目
     */
    @Schema(description = "在线数目")
    private int onlineCount;
    /**
     * 离线数目
     */
    @Schema(description = "离线数目")
    private int offlineCount;

    /**
     * 在线率
     */
    @Schema(description = "在线率")
    private BigDecimal onRate;
}
