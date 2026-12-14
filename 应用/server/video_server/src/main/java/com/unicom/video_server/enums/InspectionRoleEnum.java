package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 巡店角色枚举
 */
@Getter
public enum InspectionRoleEnum {

    ADMIN("admin", "巡店管理员"),
    INSPECTOR("inspector", "巡检员"),
    STORE_MANAGER("store_manager", "门店员工");

    @EnumValue
    private final String code;

    @JsonValue
    private final String name;

    InspectionRoleEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
