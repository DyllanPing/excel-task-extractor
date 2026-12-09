package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI预警删除同步状态枚举
 */
@Getter
public enum AlarmDeleteSyncStatusEnum {

    PENDING(0, "待同步"),
    SYNCING(1, "同步中"),
    SYNC_SUCCESS(2, "同步成功"),
    SYNC_FAILED(3, "同步失败");

    @EnumValue
    private final Integer code;

    @JsonValue
    private final String description;

    AlarmDeleteSyncStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AlarmDeleteSyncStatusEnum getByCode(Integer code) {
        for (AlarmDeleteSyncStatusEnum status : AlarmDeleteSyncStatusEnum.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
