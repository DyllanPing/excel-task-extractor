package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class InspectionCategoryScoreVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "分类ID")
    private Long categoryId;

    @Schema(description = "分类名称")
    private String categoryName;

    @Schema(description = "该分类实际得分")
    private Integer score;

    @Schema(description = "该分类满分")
    private Integer totalScore;

    @Schema(description = "该分类点检项数量")
    private Integer itemCount;
}
