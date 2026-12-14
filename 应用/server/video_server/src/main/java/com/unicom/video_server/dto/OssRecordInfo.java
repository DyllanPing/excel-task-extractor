package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/8
 */

@Setter
@Getter
@Accessors(chain = true)
public class OssRecordInfo {
    @Schema(description = "ID(数据库中)")
    private Long id;

    @Schema(description = "设备编码")
    private String deviceId;

    @Schema(description = "通道编码")
    private String channelId;

    @Schema(description = "录像地址")
    private String recordUrl;

    @Schema(description = "日期")
    private String dateDay;

    @Schema(description = "设备id")
    private Integer equipmentId;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "当前页数", defaultValue = "1")
    private Integer page;

    /**
     * 每页有多少条数据
     */
    @Schema(description = "页面尺寸", defaultValue = "10")
    private Integer row;

}
