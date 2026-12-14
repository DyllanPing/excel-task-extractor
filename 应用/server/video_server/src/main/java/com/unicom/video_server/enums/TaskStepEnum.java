package com.unicom.video_server.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskStepEnum {
	VALIDATE_PLATFORM("validatePlatform", "校验平台信息"),
	HANDLE_SUCCESS_PUSHED("handleSuccessPushed", "处理已推送数据"),
	HANDLE_FAILED("handleFailed", "处理推送失败数据"),
	HANDLE_READY_TO_PUSH("handleReadyToPush", "处理待推送数据"),
	HANDLE_ALL_MAPPINGS("handleAllMappings", "处理所有映射数据"),
	GB_CASCADE_MCLZ("gbCascadeMclz", "国标级联到明厨中台"),
	SYNC_MCLZ("syncMclz", "明厨中台刷新"),
	GB_CASCADE_API("gbCascadeApi", "国标级联到市监局"),
	PUSH_DATA("pushData", "推送数据到监管平台"),
	UPDATE_PUSH_STATUS("updatePushStatus", "更新推送状态"),
	UPDATE_DEVICE_TIME("updateDeviceTime", "更新设备时间");

	private final String code;
	private final String description;
}
