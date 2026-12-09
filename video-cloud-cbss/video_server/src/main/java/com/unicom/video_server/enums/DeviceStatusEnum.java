package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.unicom.video_server.utils.StringUtils;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 设备状态枚举
 * @author caiguangzhou
 */
@Getter
public enum DeviceStatusEnum {

    /**
     * 离线
     */
    OFFLINE("0", "离线"),
    /**
     * 在线
     */
    ONLINE("1", "在线"),
    /**
     * 未注册
     */
    UNREGISTERED("2", "未注册"),
	/**
	 * 停用
	 */
    DISABLED("3", "停用"),
	;

	/**
	 * 注册状态,在线OR离线
	 */
	private static final List<String> REGISTERED_STAUS = Arrays.asList(OFFLINE.code, ONLINE.code);

    @EnumValue
    private final String code;

    @JsonValue
    private final String description;

    DeviceStatusEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据状态码获取枚举
     *
     * @param code 状态码
     * @return 枚举值
     */
    public static DeviceStatusEnum getByCode(String code) {
		if (StringUtils.isEmpty(code)) {
			return null;
		}
        for (DeviceStatusEnum status : DeviceStatusEnum.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断是否为有效的设备状态码
     *
     * @param code 状态码
     * @return 是否有效
     */
    public static boolean isValidCode(String code) {
        return getByCode(code) != null;
    }

	/**
	 * 是否是已注册状态（在线 or 离线）
	 * @param status 设备状态
	 * @return
	 */
	public static boolean isRegistered(String status) {
		return isValidCode(status) && REGISTERED_STAUS.contains(status);
	}
}
