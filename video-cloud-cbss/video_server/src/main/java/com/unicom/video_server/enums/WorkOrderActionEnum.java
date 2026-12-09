package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 工单操作枚举
 */
@Getter
public enum WorkOrderActionEnum {

    CREATE("create", "创建工单"),
    ASSIGN("assign", "指派责任人"),
    REASSIGN("reassign", "改派责任人"),
    START("start", "开始处理"),
    SUBMIT("submit", "提交整改"),
    APPROVE("approve", "验收通过"),
    REJECT("reject", "验收退回");

    @EnumValue
    private final String code;

    @JsonValue
    private final String name;

    WorkOrderActionEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
