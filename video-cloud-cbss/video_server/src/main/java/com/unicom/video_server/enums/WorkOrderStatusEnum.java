package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * 工单状态枚举
 */
@Getter
public enum WorkOrderStatusEnum {

    PENDING_ASSIGN("pending_assign", "待指派"),
    ASSIGNED("assigned", "待处理"),
    PROCESSING("processing", "处理中"),
    AUDIT("audit", "待验收"),
    REJECTED("rejected", "已退回"),
    CLOSED("closed", "已关闭");

    @EnumValue
    private final String code;

    @JsonValue
    private final String name;

    WorkOrderStatusEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
