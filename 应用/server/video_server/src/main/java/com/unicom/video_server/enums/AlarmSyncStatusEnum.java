package com.unicom.video_server.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * AI预警市监局同步状态枚举
 */
@Getter
public enum AlarmSyncStatusEnum {

    NOT_SYNCED(0, "未同步"),
    SYNCED(1, "已同步");

    @EnumValue
    private final Integer code;

    @JsonValue
    private final String description;

    AlarmSyncStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AlarmSyncStatusEnum getByCode(Integer code) {
        for (AlarmSyncStatusEnum status : AlarmSyncStatusEnum.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
