package com.unicom.video_server.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 商企视界-设备数据推送-平台id枚举
 * <p>
 *    1.ai商企视界
 *    2.ai视界
 *    3.明厨亮灶
 * </p>
 */
@Getter
@AllArgsConstructor
public enum CBSSPlatformEnum {
    AI_BUSINESS(1, "AI商企视界"),
    AI(2, "AI视界"),
    MCLZ(3, "明厨亮灶"),
    ;

    private final Integer code;
    private final String description;

    /**
     * 通过状态码获取枚举实例
     * @param code
     * @return
     */
    public static CBSSPlatformEnum getByCode(Integer code) {
        for (CBSSPlatformEnum status : CBSSPlatformEnum.values()) {
            if (Objects.equals(status.getCode(), code)) {
                return status;
            }
        }
        return null;  // 或抛出 IllegalArgumentException
    }

    // 重写toString()方法
    @Override
    public String toString() {
        return description;
    }
}
