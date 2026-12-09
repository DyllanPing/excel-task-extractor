package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class InspectionCategoryVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "分类ID")
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "所属模板ID")
    private Long templateId;

    @Schema(description = "分类名称")
    private String name;

    @Schema(description = "分类图标")
    private String icon;

    @Schema(description = "排序")
    private Integer sortOrder;

    private Integer totalScore;

    @Schema(description = "点检项数量")
    private Integer itemCount;

    @Schema(description = "点检项列表")
    private List<InspectionItemVO> items;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
