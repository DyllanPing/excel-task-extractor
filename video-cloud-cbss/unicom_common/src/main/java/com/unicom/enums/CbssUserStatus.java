package com.unicom.enums;

import lombok.Getter;

/**
 * @author yangmao
 * @date 2024/12/23 9:49
 * @description
 */
@Getter
public enum CbssUserStatus {
    ADD("0", "开户"),

    CHANGE("1","业务变更"),

    STOP("10","停机"),

    RESTART("11", "开机"),

    CANNCEL("12", "销户"),

    REVOKE("13", "撤单"),

    RENT("14", "起租");

    private final String code;

    private final String name;

    CbssUserStatus(String code, String name) {
        this.code = code;
        this.name = name;
    }

}
