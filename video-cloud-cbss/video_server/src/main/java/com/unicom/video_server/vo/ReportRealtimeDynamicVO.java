package com.unicom.video_server.vo;

import lombok.Data;

/**
 * 总览实时动态：取今日已有数据的最近若干小时，不做任何模拟。
 */
@Data
public class ReportRealtimeDynamicVO {

    /** 小时起点，格式 HH:00 */
    private String time;

    private Integer inflow;

    private Integer outflow;

    private Integer netFlow;
}
