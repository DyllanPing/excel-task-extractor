package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI预警推送状态枚举
 */
@Getter
public enum AlarmPushStatusEnum {

    PENDING(0, "待推送"),
    PUSHING(1, "推送中"),
    PUSH_SUCCESS(2, "推送成功"),
    PUSH_FAILED(3, "推送失败");

    @EnumValue
    private final Integer code;

    @JsonValue
    private final String description;

    AlarmPushStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AlarmPushStatusEnum getByCode(Integer code) {
        for (AlarmPushStatusEnum status : AlarmPushStatusEnum.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
