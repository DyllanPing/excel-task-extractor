package com.unicom.video_server.enums;

import com.unicom.video_server.utils.StringUtils;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * <p>{@link PlatformType#PROVINCIAL_MARKET_SUPERVISION_BUREAU}</p>
 * 省市场监督管理局-平台-设备类型编码枚举类。
 * 编码范围 111~599，用于标识不同类型的设备或服务。
 */
@Getter
@AllArgsConstructor
public enum TypeCodeEnum {

	// --- 111~130 表示前端设备 ---
	VIDEO_SERVER("112", "视频服务器编码"),
	ENCODER_DECODER("113", "编码器/解码器"),
	DECODER("114", "解码器编码"),
	VIDEO_SWITCH_MATRIX("115", "视频切换矩阵编码"),
	AUDIO_SWITCH_MATRIX("116", "音频切换矩阵编码"),
	ALARM_CONTROLLER("117", "报警控制器编码"),
	NETWORK_VIDEO_RECORDER("118", "网络视频录像机 (NVR) 编码"),
	HYBRID_VIDEO_RECORDER("130", "混合硬盘录像机 (HVR) 编码"),

	// --- 131~199 表示为前端外国设备 ---
	CAMERA("131", "摄像机编码"),
	IPC_CAMERA("132", "网络摄像机 (IPC) 编码"),
	ALARM_INPUT_DEVICE("134", "报警输入设备编码 (如红外、烟感、门禁等报警设备)"),
	ALARM_OUTPUT_DEVICE("135", "报警输出设备编码 (如警灯、警铃等设备)"),
	VOICE_INPUT_DEVICE("136", "语音输入设备编码"),
	VOICE_OUTPUT_DEVICE("137", "语音输出设备"),

	// --- 200~299 表示为平台设备 ---
	CENTRAL_SIGNAL_CONTROLLER("200", "中心信令控制器服务器编码"),
	ALARM_SERVER("205", "报警服务器编码"),
	ACCESS_GATEWAY("209", "接入网关编码"),
	MEDIA_STORAGE_SERVER("210", "媒体存储服务器编码"),
	SIGNAL_SECURITY_GATEWAY("211", "信令安全路由网关编码"),

	// --- 300~399 表示为中心用户 ---
	CENTRAL_USER("300", "中心用户"),

	// --- 400~499 表示为终端用户 ---
	TERMINAL_USER("400", "终端用户"),

	// --- 500~599 表示为平台外接服务器 ---
	VIDEO_IMAGE_INTEGRATION_SERVER("500", "视频图像信息综合应用平台信令服务器");

	/**
	 * 设备类型编码 (String 类型)
	 */
	private final String code;

	/**
	 * 编码描述
	 */
	private final String description;

	/**
	 * 根据编码值（String 类型）获取对应的枚举。
	 * @param code 编码值 (String)
	 * @return 对应的 TypeCode 枚举，如果未找到则返回 null
	 */
	public static TypeCodeEnum getByCode(String code) {
		if (code == null) {
			return null;
		}
		for (TypeCodeEnum typeCode : values()) {
			if (typeCode.code.equals(code)) {
				return typeCode;
			}
		}
		return null;
	}

	/**
	 * 校验编码是否合法。
	 * @param code 编码值 (String)
	 * @return true 如果编码合法，false 如果编码非法
	 */
	public static boolean isValidCode(String code) {
		return !StringUtils.isEmpty(code) && code.length() == 3 && getByCode(code) != null;
	}

	/**
	 * 目前明厨允许手动接入的设备类型编码
	 * 摄像机-131
	 * 网络摄像机-132
	 * NVR-118
	 */
	public static final List<String> MCLZ_VALID_CODES = Arrays.asList(CAMERA.getCode(), IPC_CAMERA.getCode(), NETWORK_VIDEO_RECORDER.getCode());

	/**
	 * 校验编码是否在明厨接入的设备类型中
	 * @param code 编码值 (String)
	 * @return true 如果编码合法，false 如果编码非法
	 */
	public static boolean isMclzValidCode(String code) {
		return isValidCode(code) && MCLZ_VALID_CODES.contains(code);
	}
}
