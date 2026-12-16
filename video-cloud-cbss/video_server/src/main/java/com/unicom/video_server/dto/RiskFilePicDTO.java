package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 违法违规识别图片固证文件信息DTO
 */
@Data
@ApiModel(value = "RiskFilePicDTO", description = "违法违规识别图片固证文件信息DTO")
public class RiskFilePicDTO {

    @ApiModelProperty(value = "固证文件编码", required = true)
    @NotBlank(message = "gzID不能为空")
    private String gzID;

    @ApiModelProperty(value = "上报原来保存数据库主键", required = true)
    @NotBlank(message = "riskID不能为空")
    private String riskID;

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

    @ApiModelProperty(value = "文件名称", required = true)
    @NotBlank(message = "fileName不能为空")
    private String fileName;

    @ApiModelProperty(value = "文件格式编码", required = true)
    @NotBlank(message = "fileFormat不能为空")
    private String fileFormat; // 1:jpg; 2:png; 3:m3u8

    @ApiModelProperty(value = "图片文件互联网地址", required = true)
    @NotBlank(message = "picFilePath不能为空")
    private String picFilePath;

    @ApiModelProperty(value = "违法违规图片概要值(哈希值)，用于完整性、可信性校验", required = true)
    @NotBlank(message = "ESIG违法违规图片概要值不能为空")
    @JsonProperty("ESIG")
    private String ESIG;

    @ApiModelProperty(value = "数据新增或更新时间戳", required = true)
    @NotBlank(message = "timestamp不能为空")
    private String timestamp; // 格式"yyyy-MM-dd HH:mm:ss"
}
