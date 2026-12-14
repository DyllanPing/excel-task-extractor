package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/8/9
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class OssRecordInfoDTO {

    @Schema(description = "录像地址")
    private String recordUrl;

    @Schema(description = "日期")
    private String dateDay;

    @Schema(description = "录像文件名称")
    private String name;

    @Schema(description = "开始时间")
    private LocalDate startTime;

    @Schema(description = "结束时间")
    private LocalDate endTime;

    @Schema(description = "录像文件ID")
    private Integer id;

    @Schema(description = "设备ID")
    private String deviceId;

    @Schema(description = "设备主键ID")
    private Integer equipmentId;

    @Schema(description = "通道ID")
    private String channelId;
}
