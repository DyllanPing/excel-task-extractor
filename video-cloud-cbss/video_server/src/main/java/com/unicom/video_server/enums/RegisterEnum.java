package com.unicom.video_server.enums;

public enum RegisterEnum {
    NOT_OBTAINED(0, "未获取配置"),
    OBTAINED(1, "获取了配置");

    private final Integer statusCode;
    private final String description;

    // 私有构造方法
    private RegisterEnum(int statusCode, String description) {
        this.statusCode = statusCode;
        this.description = description;
    }

    // 获取状态码
    public int getStatusCode() {
        return statusCode;
    }

    // 获取状态描述
    public String getDescription() {
        return description;
    }

    // 通过状态码获取枚举实例
    public static RegisterEnum getByCode(int code) {
        for (RegisterEnum status : RegisterEnum.values()) {
            if (status.getStatusCode() == code) {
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
