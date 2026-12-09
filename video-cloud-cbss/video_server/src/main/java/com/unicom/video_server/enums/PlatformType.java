package com.unicom.video_server.enums;

import lombok.Getter;

/**
 * 平台类型枚举
 * 对应数据库表 mclz_device_push_mapping 中的 platform_type 字段
 *
 * @author caiguangzhou
 */
@Getter
public enum PlatformType {

    /**
     * 省市场监督管理局
     */
    PROVINCIAL_MARKET_SUPERVISION_BUREAU("00", "省市场监督管理局");

    /**
     * 平台代码
     */
    private final String code;

    /**
     * 平台描述
     */
    private final String description;

    PlatformType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据代码获取平台类型
     *
     * @param code 平台代码
     * @return 平台类型枚举
     */
    public static PlatformType fromCode(String code) {
        for (PlatformType type : PlatformType.values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的平台类型代码: " + code);
    }
}
