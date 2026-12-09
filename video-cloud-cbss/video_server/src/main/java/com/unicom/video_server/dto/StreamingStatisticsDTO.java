package com.unicom.video_server.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

/**
 * fileName: StreamingStatisticsDTO.java
 * @author
 * @date: 2025年12月30日
 * description: 推流统计导出DTO，包含本周推流企业数、本周推流路数、累计推流企业数、累计推流路数
 */
@Data
@ColumnWidth(20)
public class StreamingStatisticsDTO {

    @ExcelProperty(value = "地市", index = 0)
    private String city;

    @ExcelProperty(value = "本周推流企业数", index = 1)
    private Long currentWeekCompanies;

    @ExcelProperty(value = "本周推流路数", index = 2)
    private Long currentWeekChannels;

    @ExcelProperty(value = "累计推流企业数", index = 3)
    private Long cumulativeCompanies;

    @ExcelProperty(value = "累计推流路数", index = 4)
    private Long cumulativeChannels;
}
