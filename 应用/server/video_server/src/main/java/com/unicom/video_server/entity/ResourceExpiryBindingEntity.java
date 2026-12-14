package com.unicom.video_server.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 回收任务专用的 device_resource 查询结果，不改变旧关联实体及其读写行为。 */
@Getter
@Setter
public class ResourceExpiryBindingEntity extends DeviceResourceEntity {
    /** NULL未回收，0待处理，1完成，2失败。 */
    private Integer expireSyncStatus;
    private Integer expireRetryCount;
    private LocalDateTime expireNextRetryTime;
    private String expireLastError;
}
