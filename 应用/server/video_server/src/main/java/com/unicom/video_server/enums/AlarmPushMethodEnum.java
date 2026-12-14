package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI预警推送方式枚举
 */
@Getter
public enum AlarmPushMethodEnum {

    NOT_CONFIGURED(0, "未配置"),
    IMMEDIATE(1, "立刻推送"),
    MANUAL(2, "人工多选");

    @EnumValue
    private final Integer code;

    @JsonValue
    private final String description;

    AlarmPushMethodEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AlarmPushMethodEnum getByCode(Integer code) {
        for (AlarmPushMethodEnum method : AlarmPushMethodEnum.values()) {
            if (method.getCode().equals(code)) {
                return method;
            }
        }
        return null;
    }
}
