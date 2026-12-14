package com.unicom.video_server.dto;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 推送方式变更 DTO（支持单条/批量）
 */
@Setter
@Getter
public class PushConfigUpdateDTO {

    /**
     * 批量变更配置列表
     */
    private List<ConfigItem> configs;

    /**
     * 单条变更时设备ID
     */
    private Long equipmentId;

    /**
     * 单条变更时算法ID
     */
    private Integer algorithmId;

    /**
     * 推送方式: 1-立刻推送, 2-人工多选
     */
    @NotNull(message = "推送方式不能为空")
    private Integer pushMethod;

    /**
     * 设备+算法配置项
     */
    @Setter
    @Getter
    public static class ConfigItem {
        private Long equipmentId;
        private Integer algorithmId;
        private Integer pushMethod;
    }
}
