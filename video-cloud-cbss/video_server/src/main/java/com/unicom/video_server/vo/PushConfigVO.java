package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 推送方式配置 VO（设备×算法维度）
 */
@Data
public class PushConfigVO {

    private Long id;

    private Long equipmentId;

    private String equipmentName;

    private Integer algorithmId;

    private String algorithmName;

    private String regionName;

    private Integer pushMethod;

    /**
     * 获取推送方式描述
     */
    public String getPushMethodDesc() {
        if (pushMethod == null) return "";
        switch (pushMethod) {
            case 0: return "未配置";
            case 1: return "立刻推送";
            case 2: return "人工多选";
            default: return "";
        }
    }
}
