package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员/地市视角 AI 预警 VO
 */
@Data
public class SupervisorAlarmVO {

    private Long id;

    private String equipmentName;

    private String equipmentCode;

    private String regionId;

    private String regionName;

    private String algorithmName;

    private Integer algorithmId;

    private String alarmContent;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime alarmTime;

    private String imageName;

    private String bucketName;

    private Integer pushStatus;

    private String pushStatusDesc;

    private Integer syncStatus;

    private String syncStatusDesc;

    private Integer pushMethod;

    private String pushMethodDesc;

    private Integer deleteSyncStatus;

    private String deleteSyncStatusDesc;

    private boolean deleteStatus;

    private boolean misreport;

    /**
     * 获取图片URL描述
     */
    public String getImageUrl() {
        if (imageName != null && bucketName != null) {
            return com.unicom.utils.OssUtil.getObjectUrl(imageName, bucketName);
        }
        return null;
    }

    /**
     * 获取推送状态描述
     */
    public String getPushStatusDesc() {
        if (pushStatus == null) return "";
        switch (pushStatus) {
            case 0: return "待推送";
            case 1: return "推送中";
            case 2: return "推送成功";
            case 3: return "推送失败";
            default: return "";
        }
    }

    /**
     * 获取同步状态描述
     */
    public String getSyncStatusDesc() {
        if (syncStatus == null) return "";
        return syncStatus == 0 ? "未同步" : "已同步";
    }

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

    /**
     * 获取删除同步状态描述
     */
    public String getDeleteSyncStatusDesc() {
        if (deleteSyncStatus == null) return "";
        switch (deleteSyncStatus) {
            case 0: return "待同步";
            case 1: return "同步中";
            case 2: return "同步成功";
            case 3: return "同步失败";
            default: return "";
        }
    }
}
