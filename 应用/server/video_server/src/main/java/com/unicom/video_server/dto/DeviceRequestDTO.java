package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 监控设备基本信息 新增/更新 请求DTO
 * 包含监控设备相关信息、许可证信息及AI识别状态等。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel(value = "DeviceRequestDTO", description = "监控设备新增/更新请求参数")
public class DeviceRequestDTO {
	/**
	 * id: 监控设备信息主键 (必传)
	 */
	@ApiModelProperty(value = "监控设备信息主键", example = "1", required = true)
	private String id;

	/**
	 * devId: 监控平台设备编码（根据设备编码规范进行编码）。
	 * 用于数据关联和后期数据更新 (必传)
	 */
	@ApiModelProperty(value = "监控平台设备编码（根据设备编码规范进行编码）", example = "DEV001", required = true)
	private String devID;

	/**
	 * channelID: 通道编码（根据设备编码规范进行编码）。
	 * 每一台设备都有一个唯一码 (必传)
	 */
	@ApiModelProperty(value = "通道编码（根据设备编码规范进行编码）", example = "CH001", required = true)
	private String channelID;

	/**
	 * unisCID: 食品生产经营许可证或销售预包装食品经营者备案信息表上的"统一社会信用代码"。
	 * 用于关联市场经营主体 (必传)
	 */
	@ApiModelProperty(value = "统一社会信用代码，用于关联市场经营主体", example = "9123101076654321XY", required = true)
	private String unisCID;

	/**
	 * licNo: 与主体信息表一致。食品生产经营许可证上的"许可证编号"或仅销售预包装食品经营者"备案编号" (必传)
	 */
	@ApiModelProperty(value = "许可证编号，与主体信息表一致", example = "JY12345678901234", required = true)
	private String licNo;

	/**
	 * aiSign: 非 AI: 0, AI: 1。指的是摄像头本身是否具备 AI 识别功能 (必传)
	 */
	@ApiModelProperty(value = "AI标识，非 AI: 0, AI: 1", example = "1", required = true)
	private String aiSign;

//	/**
//	 * monitorName: 关键监控环节
//	 * {@link DictController#monitoringTree(String, String)}
//	 */
	@ApiModelProperty(value = "关键监控环节", example = "01", required = true)
	private String monitorName;

	/**
	 * devStatus: 0未停用, 1停用 (必传)
	 */
	@ApiModelProperty(value = "设备状态，0未停用, 1停用", example = "0", required = true)
	private String devStatus;

	/**
	 * timestamp: 数据新增或更新时间戳 (必传)
	 */
	@ApiModelProperty(value = "数据新增或更新时间戳", example = "2023-05-20 14:30:00", required = true)
	private String timestamp;
}
