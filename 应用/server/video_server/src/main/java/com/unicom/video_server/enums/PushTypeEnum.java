package com.unicom.video_server.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 推送类型枚举
 * <p>{@code device_resource}表{@code push_type}字段</p>
 */
@Getter
@AllArgsConstructor
public enum PushTypeEnum {
    NON_PUSH(0, "非推送包"),
    CITY_BUREAU(1, "市监局"),
    MEITUAN(2, "美团"),
    TAOBAO_FLASH(3, "淘宝闪购"),
    JD(4, "京东"),
    ;

    private final Integer code;
    private final String description;

    public static PushTypeEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (PushTypeEnum type : PushTypeEnum.values()) {
            if (Objects.equals(type.getCode(), code)) {
                return type;
            }
        }
        return null;
    }
}