package com.unicom.video_server.dto;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 设备编码请求DTO
 * 用于生成20位监管平台设备编码的请求参数
 *
 * @author caiguangzhou
 * @since 2025-11-13
 */
@Data
@ApiModel(value = "DeviceCodeRequestDTO", description = "设备编码请求DTO")
public class DeviceCodeRequestDTO {

	/**
	 * 行政区划编码
	 */
	@ApiModelProperty(value = "行政区划编码", example = "43", required = true)
    private String areaCode;

	/**
	 * 接入来源编码
	 * <p>固定为03</p>
	 */
    @ApiModelProperty(value = "接入来源编码(电信:01,移动:02,联通:03,天玑:04,金和:05,长浩:06)", hidden = true)
    private String accessSourceCode = "03";

	/**
	 * 行业特编码
	 * <p>固定为15</p>
	 */
	@ApiModelProperty(value = "行业特编码", notes = "固定为15", hidden = true)
	public String getIndustryCode = "15";

	/**
	 * 设备类型编码
	 * {@link com.unicom.video_server.enums.TypeCodeEnum}
	 */
    @ApiModelProperty(value = "设备类型编码", example = "132", required = true)
    private String deviceTypeCode;

	/**
	 * 网络标识编码(7为Internet网)
	 */
    @ApiModelProperty(value = "网络标识编码(7为Internet网)", hidden = true)
    private String networkCode = "7";

    @ApiModelProperty(value = "序号(6位)", example = "000001", required = false)
    private String serialNumber;
}
