package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 生成编码请求DTO
 * 用于调用第三方生成编码接口
 *
 * @author caiguangzhou
 * @since 2026-01-15
 */
@Data
@ApiModel(value = "GenerateCodeRequestDTO", description = "生成编码请求DTO")
public class GenerateCodeRequestDTO {

    /**
     * 平台编码
     */
    @ApiModelProperty(value = "平台编码", example = "1", required = true)
    private Integer platformCode;

    /**
     * 通道ID
     */
    @ApiModelProperty(value = "通道ID", example = "43010303151327000014", required = true)
    private String channelId;

    /**
     * 设备类型编码
     */
    @ApiModelProperty(value = "设备类型编码", example = "118", required = true)
    private String deviceTypeCode;

    /**
     * 许可证号
     */
    @ApiModelProperty(value = "许可证号", example = "01234", required = true)
    private String licNo;
}