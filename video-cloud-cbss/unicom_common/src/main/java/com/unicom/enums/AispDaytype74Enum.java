package com.unicom.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

/**
 * cbss云存枚举，负责将cbss侧的“云存档位编码”转换为实际的云存天数
 * @author yangmao
 * @date 2024/12/23 9:49
 * @description
 */
@Getter
public enum AispDaytype74Enum {
    /**
     * 0天云存：
     *  - 仅用于表示“视频纳管/只绑定资源，不开云存”
     *  - CBSS 传入 CLOUD=0 时，会走到该档位，对应 cloud_record_days=0 的资源包类型
     */
    ZERO_DAY("0", 0),

    // 7天
    SEVEN_DAY("1", 7),

    // 15天
    FIFTEEN_DAY("2", 15),

    // 30天
    THIRTY_DAY("3", 30),

    // 3天
    THREE_DAY("4", 3),

    // 60天
    SIXTY_DAY("5", 60),

    // 90天
    NINETY_DAY("6", 90),

    // 180
    ONE_HUNDRED_EIGHTY_DAY("7", 180),

    // 365
    ONE_HUNDRED_SIXTY_FIVE_DAY("8", 365);

    private final String code;

    private final Integer value;

    AispDaytype74Enum(String code, Integer value) {
        this.code = code;
        this.value = value;
    }

    public static Integer getValueByCode(String code) {
        for (AispDaytype74Enum aispDaytype74Enum : values()) {
            if (StringUtils.equals(code, aispDaytype74Enum.getCode())) {
                return aispDaytype74Enum.value;
            }
        }
        return 0;
    }

}
