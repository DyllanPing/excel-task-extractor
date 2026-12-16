package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI预警推送日志类型枚举
 */
@Getter
public enum AlarmPushLogTypeEnum {

    PUSH(1, "推送"),
    DELETE_SYNC(2, "删除同步");

    @EnumValue
    private final Integer code;

    @JsonValue
    private final String description;

    AlarmPushLogTypeEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AlarmPushLogTypeEnum getByCode(Integer code) {
        for (AlarmPushLogTypeEnum type : AlarmPushLogTypeEnum.values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
