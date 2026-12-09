package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 点检项结果状态枚举
 */
@Getter
public enum ItemStatusEnum {

    QUALIFIED("qualified", "合格"),
    UNQUALIFIED("unqualified", "不合格"),
    DEDUCTED("deducted", "减分"),
    NOT_APPLICABLE("not_applicable", "不适用");

    @EnumValue
    private final String code;

    @JsonValue
    private final String name;

    ItemStatusEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
