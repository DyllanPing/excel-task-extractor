package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 设备巡检结果反馈信息DTO
 */
@Data
@ApiModel(value = "DevIpqcResultDTO", description = "设备巡检结果反馈信息DTO")
public class DevIpqcResultDTO {

    @ApiModelProperty(value = "原省局巡检信息主键", required = true)
    @NotBlank(message = "IPQCID不能为空")
    private String IPQCID;

    @ApiModelProperty(value = "统一社会信用代码", required = true)
    @NotBlank(message = "unisCID不能为空")
    private String unisCID;

    @ApiModelProperty(value = "许可证编号", required = true)
    @NotBlank(message = "licNo不能为空")
    private String licNo;

    @ApiModelProperty(value = "监控平台设备编码", required = true)
    @NotBlank(message = "devID不能为空")
    private String devID;

    @ApiModelProperty(value = "通道编码", required = true)
    @NotBlank(message = "channelID不能为空")
    private String channelID;

    @ApiModelProperty(value = "设备状态编码", required = true)
    @NotBlank(message = "devStatus不能为空")
    private String devStatus; // 1有效在线监控；2在线但无效监控；3摄像头被污染；4摄像头抖动等异常；5离线

    @ApiModelProperty(value = "巡检时间", required = true)
    @NotBlank(message = "IPQCTime不能为空")
    private String IPQCTime; // 格式"YYYY-MM-DD hh-mm-ss"

    @ApiModelProperty(value = "处置结果描述", required = true)
    @NotBlank(message = "QResult不能为空")
    private String QResult;

    @ApiModelProperty(value = "数据新增或更新时间戳", required = true)
    @NotNull(message = "timestamp不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;
}
