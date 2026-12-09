package com.unicom.video_server.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 经营报表数据范围配置。
 *
 * report.data.start-date 为上线日：客流日汇总从该日期开始生成，早于该日期的查询返回空态。
 */
@Component
public class ReportDataProperties {

    @Value("${report.data.start-date:2025-01-01}")
    private String startDate;

    public LocalDate getStartDate() {
        return LocalDate.parse(startDate);
    }
}
