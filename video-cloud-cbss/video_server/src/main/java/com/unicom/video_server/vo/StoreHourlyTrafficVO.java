package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 门店 × 小时客流聚合结果（内部查询模型，不直接对外）。
 */
@Data
public class StoreHourlyTrafficVO {

    private Long storeId;

    /** 小时起点，0-23 */
    private Integer statHour;

    private Integer inflow;

    private Integer outflow;
}
