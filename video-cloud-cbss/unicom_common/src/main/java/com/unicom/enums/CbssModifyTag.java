package com.unicom.enums;

import lombok.Getter;

/**
 * @author yangmao
 * @date 2024/12/23 9:49
 * @description
 */
@Getter
public enum CbssModifyTag {
    ADD("0", "订购"),

    CANNCEL("1", "取消"),

    CHANGE("2","变更");

    private final String code;

    private final String name;

    CbssModifyTag(String code, String name) {
        this.code = code;
        this.name = name;
    }

}
