package com.unicom.enums;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * @auth yangmao
 * @date 2024/9/4 11:15
 * @description
 */
@Getter
public enum OnlineStatusEnums {

    OFFLINE(0, "离线"),
    ONLINE(1, "在线"),
    UNREGISTER(2, "未注册"),
    DEACTIVATE(3,"停用"),
    REGISTERING(4, "注册中");

    final int code;

    final String status;

    OnlineStatusEnums(int code, String status) {
        this.code = code;
        this.status = status;
    }

    public static String getStatusByCode(int code) {
        for (OnlineStatusEnums enums : OnlineStatusEnums.values()) {
            if (enums.getCode() == code) {
                return enums.status;
            }
        }
        return null;
    }

    public static Map<Integer, String> toLMap() {
        Map<Integer, String> map = new HashMap<>();
        for (OnlineStatusEnums enums : OnlineStatusEnums.values()) {
            map.put(enums.getCode(), enums.getStatus());
        }
        return map;
    }
}
