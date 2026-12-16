package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 工单严重程度枚举
 */
@Getter
public enum WorkOrderSeverityEnum {

    SERIOUS("serious", "严重"),
    GENERAL("general", "一般"),
    MINOR("minor", "轻微");

    @EnumValue
    private final String code;

    @JsonValue
    private final String name;

    WorkOrderSeverityEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
