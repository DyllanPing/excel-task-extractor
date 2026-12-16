package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 前端分页实体类
 */

@Getter
@Setter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class PageFalseAlarmVO {
    @Schema(description = "id")
    private Long id;

    @Schema(description = "图片文件名")
    private String imageName;

    @Schema(description = "图片url")
    private String imageUrl;

    @Schema(description = "告警类型")
    private String algorithmName;

    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "区域id")
    private String regionId;

    @Schema(description = "区域名称")
    private String regionName;

    @Schema(description = "所属摄像头")
    private String deviceName;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "预警时间")
    private String alarmTime;

    @Schema(description = "确认是否误报")
    private Integer confirmMisreport;

    @Schema(description = "桶名")
    private String bucketName;

}
