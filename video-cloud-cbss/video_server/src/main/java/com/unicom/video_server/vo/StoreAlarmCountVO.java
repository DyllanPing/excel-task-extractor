package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 门店告警聚合结果（内部查询模型，不直接对外）。
 */
@Data
public class StoreAlarmCountVO {

    private Long storeId;

    private Integer queueAlarmCount;

    private Integer areaAlarmCount;

    private Integer misreportCount;
}
