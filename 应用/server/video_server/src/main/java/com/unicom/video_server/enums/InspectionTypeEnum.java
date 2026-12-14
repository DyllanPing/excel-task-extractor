package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 巡店类型枚举
 */
@Getter
public enum InspectionTypeEnum {

    REMOTE("remote", "远程巡店"),
    ONSITE("onsite", "现场巡店");

    @EnumValue
    private final String code;

    @JsonValue
    private final String name;

    InspectionTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
