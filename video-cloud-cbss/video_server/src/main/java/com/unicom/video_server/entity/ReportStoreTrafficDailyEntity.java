package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门店客流日汇总（T+1 聚合自 traffic_device_hourly）。
 *
 * 空值语义：无数据时四个数值字段保持 null，是否有效由 hasData 标识，禁止用 0 冒充。
 */
@Data
@TableName("report_store_traffic_daily")
public class ReportStoreTrafficDailyEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    private LocalDate statDate;

    private Integer inflowTotal;

    private Integer outflowTotal;

    private Integer netFlow;

    private Integer peakVal;

    private String peakHour;

    /** 逐小时进入分布，JSON 数组字符串，长度 24，无数据位为 null */
    private String hourlyInflow;

    /** 逐小时离开分布，JSON 数组字符串，长度 24，无数据位为 null */
    private String hourlyOutflow;

    /** 1 有数据，0 无数据 */
    private Integer hasData;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
