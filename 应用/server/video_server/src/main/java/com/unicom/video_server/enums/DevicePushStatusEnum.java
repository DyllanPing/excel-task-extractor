package com.unicom.video_server.enums;

import lombok.Getter;

/**
 * 设备推送状态枚举
 * 用于表示设备推送和取消推送的状态
 *
 * @author Zj
 * @Date 2026/1/19
 */
@Getter
public enum DevicePushStatusEnum {

	/**
	 * 新受理
	 */
	NEW_PUSHED("1", "新受理"),

    /**
     * 已推流
     */
    PUSHED("2", "已推流"),

	/**
	 * 失效
	 */
    FAILURE("3", "失效"),

    /**
     * 取消推送
     */
    CANCELED("4", "取消推送");

    private final String code;
    private final String description;

    DevicePushStatusEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据代码获取枚举
     * @param code 代码值
     * @return 对应的枚举，如果找不到返回null
     */
    public static DevicePushStatusEnum getByCode(String code) {
        for (DevicePushStatusEnum status : DevicePushStatusEnum.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断代码是否有效
     * @param code 代码值
     * @return 是否有效
     */
    public static boolean isValidCode(String code) {
        return getByCode(code) != null;
    }
}
