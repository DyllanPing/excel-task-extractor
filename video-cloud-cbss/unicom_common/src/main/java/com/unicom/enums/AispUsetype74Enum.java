package com.unicom.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

/**
 * cbss场景映射
 * @author yangmao
 * @date 2024/12/23 9:49
 * @description
 */
@Getter
public enum AispUsetype74Enum {
    // 无场景
    NO_SCENE("1", 0),

    // 聚类市场
    MARKET("2",1),

    // 明厨亮灶
    KITCHEN("3",2),

    // 企业办公
    OFFICE("4", 3);

    private final String code;

    private final Integer value;

    AispUsetype74Enum(String code, int value) {
        this.code = code;
        this.value = value;
    }

    public static Integer getValueByCode(String code) {
        for (AispUsetype74Enum aispUsetype74Enum : values()) {
            if (StringUtils.equals(code, aispUsetype74Enum.getCode())) {
                return aispUsetype74Enum.value;
            }
        }
        return 0;
    }

}
