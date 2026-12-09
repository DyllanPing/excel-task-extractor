package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 省局设备巡检结果查询响应DTO
 */
@Data
@ApiModel(value = "DevIpqcQueryRespDTO", description = "省局设备巡检结果查询响应DTO")
public class DevIpqcQueryRespDTO {

    @ApiModelProperty(value = "巡检ID")
    private String IPQCID;

    @ApiModelProperty(value = "统一社会信用代码")
    private String unisCID;

    @ApiModelProperty(value = "许可证编号")
    private String licNo;

    @ApiModelProperty(value = "设备编码")
    private String devID;

    @ApiModelProperty(value = "通道编码")
    private String channelID;

    @ApiModelProperty(value = "设备状态")
    private String devStatus;

    @ApiModelProperty(value = "巡检时间")
    private String IPQCTime;

    @ApiModelProperty(value = "数据新增或更新时间戳")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;
}
