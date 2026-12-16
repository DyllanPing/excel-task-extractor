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
 * 门店告警日汇总（T+1 聚合自 ai_alarm_info）。
 *
 * 空值语义：某类型无数据时对应计数保持 null，是否有效由 hasData 标识，禁止用 0 冒充。
 */
@Data
@TableName("report_store_alarm_daily")
public class ReportStoreAlarmDailyEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;

    private LocalDate statDate;

    /** 排队预警（algorithm_id=3）可见告警数 */
    private Integer queueAlarmCount;

    /** 重点区域防护（algorithm_id=21）可见告警数 */
    private Integer areaAlarmCount;

    /** 可见告警总数 = 两类合计 */
    private Integer alarmTotal;

    /** 误报标记数，仅审计用 */
    private Integer misreportCount;

    /** 1 有数据，0 无数据 */
    private Integer hasData;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
