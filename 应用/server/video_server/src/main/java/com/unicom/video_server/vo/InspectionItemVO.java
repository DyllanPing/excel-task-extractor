package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InspectionItemVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "点检项ID")
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "所属分类ID")
    private Long categoryId;

    @Schema(description = "点检项名称")
    private String name;

    @Schema(description = "检查标准")
    private String standard;

    @Schema(description = "分值")
    private Integer score;

    @Schema(description = "罚款金额")
    private BigDecimal fineAmount;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "上次点检是否合格（仅/template接口返回，其他接口为null）")
    private Boolean lastQualified;

    @Schema(description = "上次巡店状态：qualified/unqualified/deducted/not_applicable；无历史为null，仅巡店template接口返回")
    private String lastStatus;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
