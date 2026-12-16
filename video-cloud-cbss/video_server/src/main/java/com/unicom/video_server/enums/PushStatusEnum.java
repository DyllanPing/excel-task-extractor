package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * fileName: PushStatusEnum.java
 * @author caiguangzhou
 */
@Getter
public enum PushStatusEnum {

    /**
     * 未推送
     */
    NOT_PUSHED(0, "未推送"),

    /**
     * 已推送
     */
    PUSHED(1, "已推送"),

    /**
     * 推送失败
     */
    PUSH_FAILED(2, "推送失败"),

    /**
     * 删除失败
     */
    DELETE_FAILED(3, "删除失败");

    @EnumValue
    private final Integer code;

    @JsonValue
    private final String description;

    PushStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据状态码获取枚举
     *
     * @param code 状态码
     * @return 枚举值
     */
    public static PushStatusEnum getByCode(Integer code) {
        for (PushStatusEnum status : PushStatusEnum.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 判断是否为有效的推送状态码
     *
     * @param code 状态码
     * @return 是否有效
     */
    public static boolean isValidCode(Integer code) {
        return getByCode(code) != null;
    }
}
