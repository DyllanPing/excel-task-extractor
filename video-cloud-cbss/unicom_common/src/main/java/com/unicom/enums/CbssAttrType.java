package com.unicom.enums;

import lombok.Getter;

/**
 * @author yangmao
 * @date 2024/12/23 9:49
 * @description
 */
@Getter
public enum CbssAttrType {
    // 手机号
    PHONE("aispLink74", "手机号"),

    // 云存类型
    CLOUD("aispDaytype74","云存类型"),

    // 资源包数量
//    COUNT("aispUsernm74","服务数量"),

    SCENE("aispUsetype74", "场景"),

    COUNT("aispUsernm74","数量");

    private final String code;

    private final String name;

    CbssAttrType(String code, String name) {
        this.code = code;
        this.name = name;
    }

}
