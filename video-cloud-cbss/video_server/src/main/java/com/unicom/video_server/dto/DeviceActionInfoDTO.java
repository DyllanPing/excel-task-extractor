package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 实时视频调用信息DTO
 * 用于可视化视频监控实时调用信息表
 */
@Data
@ApiModel(value = "DeviceActionInfoDTO", description = "实时视频调用信息DTO")
public class DeviceActionInfoDTO {

    @ApiModelProperty(value = "监控设备信息主键", required = true)
    @NotBlank(message = "id不能为空")
    private String id;

    @ApiModelProperty(value = "监控平台设备编码", required = true)
    @NotBlank(message = "devID不能为空")
    private String devID;

    @ApiModelProperty(value = "通道编码", required = true)
    @NotBlank(message = "channelID不能为空")
    private String channelID;

    @ApiModelProperty(value = "统一社会信用代码", required = true)
    @NotBlank(message = "unisCID不能为空")
    private String unisCID;

    @ApiModelProperty(value = "许可证编号", required = true)
    @NotBlank(message = "licNo不能为空")
    private String licNo;

    @ApiModelProperty(value = "在线监控视频地址", required = true)
    @NotBlank(message = "videoURL不能为空")
    private String videoURL;

    @ApiModelProperty(value = "数据新增或更新时间戳", required = true)
    @NotNull(message = "timestamp不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;
}
