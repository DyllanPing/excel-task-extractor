package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class StoreMonthlyVO {
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long storeId;
    private String storeName;
    private String region;
    /** 当前查询范围内可见的已完成巡店记录的最近创建时间。 */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastInspectionTime;
    private long recordCount;
    private int targetCount;
    private long scoreSum;
    private long totalScoreSum;
    private long qualifiedCount;
    /** 不合格项与扣分项合计，不含不适用项。 */
    private long problemCount;
    /** 合格数占适用项总数的百分比，零分母为0。 */
    private BigDecimal qualifiedRate;
    private BigDecimal scoreRate;
    private BigDecimal coverageRate;
    private int compositeScore;
}
