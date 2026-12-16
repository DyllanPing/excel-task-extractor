package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 工单问题分类枚举。
 * <p>
 * 当前仅做分类值说明，业务代码中未引用此枚举。
 * WorkOrderEntity.category 和 WorkOrderSaveDTO.category 为 String 类型，直接接受前端传值，未做枚举校验。
 */
@Getter
public enum WorkOrderCategoryEnum {

    ENVIRONMENT("环境卫生", "环境卫生"),
    DISPLAY("陈列规范", "陈列规范"),
    SAFETY("安全隐患", "安全隐患"),
    EQUIPMENT("设备维护", "设备维护"),
    SERVICE("服务质量", "服务质量"),
    OTHER("其他", "其他");

    @EnumValue
    private final String code;

    @JsonValue
    private final String name;

    WorkOrderCategoryEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
