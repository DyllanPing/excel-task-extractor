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
 * 年度节假日配置（经营报表节假日口径）。
 *
 * 一行代表一个节假日区间；isAdjustWorkday=1 表示调休补班日。
 */
@Data
@TableName("report_holiday_config")
public class ReportHolidayConfigEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    private Integer holidayYear;

    private String name;

    private LocalDate startDate;

    private LocalDate endDate;

    /** 1 调休补班日，0 法定节假日/休息日 */
    private Integer isAdjustWorkday;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
